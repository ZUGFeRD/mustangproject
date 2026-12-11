/**
 * *********************************************************************
 * <p>
 * Copyright 2026 Jochen Staerk
 * <p>
 * Use is subject to license terms.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy
 * of the License at http://www.apache.org/licenses/LICENSE-2.0.
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * <p>
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * <p>
 * **********************************************************************
 */
package org.mustangproject.ZUGFeRD;

import org.apache.fop.apps.FOPException;
import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.io.ResourceResolverFactory;
import org.apache.fop.configuration.Configuration;
import org.apache.fop.configuration.ConfigurationException;
import org.apache.fop.configuration.DefaultConfigurationBuilder;
import org.apache.xmlgraphics.util.MimeConstants;
import org.mustangproject.ClasspathResolverURIAdapter;
import org.mustangproject.XMLTools;

import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Templates;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.URIResolver;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.URL;
import java.util.concurrent.ConcurrentHashMap;

/***
 * JVM-wide caches for the expensive, thread-safe parts of the visualization: compiled XSLT
 * {@link Templates} (compiled on first use only) and the {@link FopFactory}
 */
final class VisualizationResources {

	static final ClassLoader CLASS_LOADER = VisualizationResources.class.getClassLoader();

	private static final ConcurrentHashMap<String, LazyTemplates> TEMPLATES = new ConcurrentHashMap<>();

	private VisualizationResources() {
	}

	/***
	 * @param path classpath location of the stylesheet
	 * @param withSystemId true if the stylesheet includes others relative to itself or uses
	 *                     document(''), i.e. needs to know its own location
	 * @return the compiled stylesheet, compiled on the first call and cached for the lifetime of the JVM
	 * @throws TransformerConfigurationException if the stylesheet can not be compiled
	 */
	static Templates getTemplates(String path, boolean withSystemId) throws TransformerConfigurationException {
		// the holder is created cheaply inside computeIfAbsent, the (slow) compilation happens outside
		// of it so that compiling one stylesheet does not block lookups of others
		return TEMPLATES.computeIfAbsent(path, p -> new LazyTemplates(p, withSystemId)).get();
	}

	/***
	 * renders XSL-FO to PDF/A-3b. The FO is not serialized in between: whatever the producer writes
	 * into the given result is directly consumed by FOP.
	 * @param out where the PDF is written to, not closed
	 * @param foProducer writes the XSL-FO as SAX events into the result passed to it
	 * @throws TransformerException if producing the FO fails
	 * @throws IOException if the PDF can not be written
	 */
	static void renderPDF(OutputStream out, FOProducer foProducer) throws TransformerException, IOException {
		FopFactory fopFactory = FopFactoryHolder.FACTORY;
		FOUserAgent userAgent = fopFactory.newFOUserAgent();
		userAgent.getRendererOptions().put("pdf-a-mode", "PDF/A-3b");
		BufferedOutputStream bufferedOut = new BufferedOutputStream(out);
		try {
			Fop fop = fopFactory.newFop(MimeConstants.MIME_PDF, userAgent, bufferedOut);
			foProducer.produce(new SAXResult(fop.getDefaultHandler()));
		} catch (FOPException e) {
			throw new TransformerException("Failed to create PDF", e);
		}
		bufferedOut.flush();
	}

	/***
	 * a step writing XSL-FO into a {@link Result}
	 */
	@FunctionalInterface
	interface FOProducer {
		/***
		 * @param foResult where the XSL-FO is written to
		 * @throws TransformerException if the transformation fails
		 * @throws IOException if the input can not be read
		 */
		void produce(Result foResult) throws TransformerException, IOException;
	}

	private static StreamSource getStylesheetSource(String path, boolean withSystemId) {
		if (!withSystemId) {
			return new StreamSource(CLASS_LOADER.getResourceAsStream(path));
		}
		URL url = CLASS_LOADER.getResource(path);
		return new StreamSource(CLASS_LOADER.getResourceAsStream(path), url != null ? url.toExternalForm() : null);
	}

	private static final class LazyTemplates {
		private final String path;
		private final boolean withSystemId;
		private volatile Templates templates;

		LazyTemplates(String path, boolean withSystemId) {
			this.path = path;
			this.withSystemId = withSystemId;
		}

		Templates get() throws TransformerConfigurationException {
			Templates result = templates;
			if (result == null) {
				synchronized (this) {
					result = templates;
					if (result == null) {
						// TransformerFactory is not thread-safe, so use a fresh one per compilation
						TransformerFactory factory = XMLTools.getTransformerFactory();
						factory.setURIResolver(new ClasspathResourceURIResolver());
						result = factory.newTemplates(getStylesheetSource(path, withSystemId));
						templates = result;
					}
				}
			}
			return result;
		}
	}

	/***
	 * the FopFactory is thread-safe and expensive to build (configuration, fonts), so it is built once
	 * on first use
	 */
	private static final class FopFactoryHolder {
		static final FopFactory FACTORY = build();

		private static FopFactory build() {
			Configuration cfg;
			try {
				cfg = new DefaultConfigurationBuilder().build(CLASS_LOADER.getResourceAsStream("fop-config.xconf"));
			} catch (ConfigurationException e) {
				throw new IllegalStateException(e);
			}
			FopFactory fopFactory = new FopFactoryBuilder(new File(".").toURI(), new ClasspathResolverURIAdapter())
				.setConfiguration(cfg).build();
			fopFactory.getFontManager().setResourceResolver(
				ResourceResolverFactory.createInternalResourceResolver(
					new File(".").toURI(),
					new ClasspathResolverURIAdapter()));
			return fopFactory;
		}
	}

	private static class ClasspathResourceURIResolver implements URIResolver {
		ClasspathResourceURIResolver() {
			// Do nothing, just prevents synthetic access warning.
		}

		@Override
		public Source resolve(String href, String base) throws TransformerException {
			boolean hasBase = base != null && !base.isEmpty();
			if (hasBase || URI.create(href).isAbsolute()) {
				// resolve relative to the including stylesheet, e.g. within stylesheets/visualization-extended/
				try {
					URL url;
					if (hasBase && href.isEmpty()) {
						// document('') refers to the stylesheet itself. new URL(jarURL, "") would resolve to
						// the enclosing directory within a jar (e.g. in the CLI), so use the base directly
						url = new URL(base);
					} else {
						url = hasBase ? new URL(new URL(base), href) : new URL(href);
					}
					return new StreamSource(url.openStream(), url.toExternalForm());
				} catch (IOException e) {
					throw new TransformerException("Could not resolve " + href + " relative to " + base, e);
				}
			}
			return new StreamSource(CLASS_LOADER.getResourceAsStream("stylesheets/" + href));
		}
	}
}
