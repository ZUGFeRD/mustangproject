/**
 * *********************************************************************
 * <p>
 * Copyright 2018 Jochen Staerk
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
import org.mustangproject.EStandard;
import org.mustangproject.XMLTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Templates;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.URIResolver;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.EnumMap;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * renders invoice XML as HTML or PDF
 */
public class ZUGFeRDVisualizer {

	/**
	 * the language of the rendering
	 */
	public enum Language {
		EN,
		FR,
		DE
	}

	static final ClassLoader CLASS_LOADER = ZUGFeRDVisualizer.class.getClassLoader();
	private static final String RESOURCE_PATH = "";
	private static final Logger LOGGER = LoggerFactory.getLogger(ZUGFeRDVisualizer.class);
	// private static File createTempFileResult(final Transformer transformer, final
	// StreamSource toTransform,
	// final String suffix) throws TransformerException, IOException {
	// File result = File.createTempFile("ZUV_", suffix);
	// result.deleteOnExit();
	//
	// try (FileOutputStream fos = new FileOutputStream(result)) {
	// transformer.transform(toTransform, new StreamResult(fos));
	// }
	// return result;
	// }
	private TransformerFactory mFactory;
	private Templates mXsltCIITemplate;
	private Templates mXsltCIIFOPTemplate;
	private Templates mXsltUBLTemplate;
	private Templates mXsltUBLCreditNoteTemplate;
	private Templates mXsltCIOTemplate;
	private EnumMap<Language, Templates> mXsltHTMLTemplates;
	private Templates mXsltPDFTemplate;
	private Templates mXsltZF1HTMLTemplate;

	private boolean showBTs;

	/**
	 * creates a visualizer
	 */
	public ZUGFeRDVisualizer() {
		mFactory = XMLTools.getTransformerFactory();
		mFactory.setURIResolver(new ClasspathResourceURIResolver());
	}

	/***
	 * display business term IDs next to field names
	 * */
	public ZUGFeRDVisualizer setShowBTs(boolean showBTs) {
		this.showBTs = showBTs;
		return this;
	}


	/**
	 * @param xmlFilename the name of the XML file
	 * @param lang the language of the rendering
	 * @return the invoice rendered as HTML
	 * @throws IOException if the file can not be read
	 * @throws TransformerException if the transformation fails
	 */
	public String visualize(String xmlFilename, Language lang)
		throws IOException, TransformerException {
		try (FileInputStream fis = new FileInputStream(xmlFilename)) {
			return visualize(fis, lang);
		}
	}

	/**
	 * @param inputXml the XML, the stream is not closed
	 * @param lang the language of the rendering
	 * @return the invoice rendered as HTML
	 * @throws IOException if the stream can not be read
	 * @throws TransformerException if the transformation fails
	 */
	public String visualize(InputStream inputXml, Language lang)
		throws IOException, TransformerException {
		initTemplates(lang);

		String fileContent = new String(inputXml.readAllBytes(), StandardCharsets.UTF_8);

		try {
			ZUGFeRDImporter zi = new ZUGFeRDImporter();
			// only standard and profile are needed here, so don't parse the whole invoice
			zi.setRawXML(fileContent.getBytes(StandardCharsets.UTF_8), false);
			EStandard thestandard = zi.getStandard();

			ByteArrayOutputStream htmlOutput = new ByteArrayOutputStream();

			boolean needsTwoSteps = true;

			ByteArrayInputStream xmlContentStream = new ByteArrayInputStream(fileContent.getBytes(StandardCharsets.UTF_8));


			if (thestandard == EStandard.ZUGFERD) {
				applyZF1XSLT(xmlContentStream, htmlOutput);
				return htmlOutput.toString(StandardCharsets.UTF_8);
			} else if (thestandard == EStandard.FACTUR_X) {
				//zf2 or fx: the extended visualization creates the HTML in one step
					applyCIIXSLT(xmlContentStream, htmlOutput, lang);
					needsTwoSteps = false;
			} else if (thestandard == EStandard.UBL) {
				//zf2 or fx
				applyUBL2XSLT(xmlContentStream, htmlOutput);
			} else if (thestandard == EStandard.UBL_CREDITNOTE) {
				//zf2 or fx
				applyUBLCreditNote2XSLT(xmlContentStream, htmlOutput);
			} else if (thestandard == EStandard.ORDER_X) {
				//zf2 or fx
				applyCIO2XSLT(xmlContentStream, htmlOutput);
			} else {
				throw new IllegalArgumentException("File does not look like CII or UBL");
			}
			Optional<InputStream> in = copyStream(htmlOutput);
			ByteArrayOutputStream htmlOutStream = new ByteArrayOutputStream();
			if (needsTwoSteps) {

				if (in.isPresent()) {
					applyXSLTToHTML(in.get(), htmlOutStream, lang);
				}

			} else {
				htmlOutStream = htmlOutput;
			}

			return htmlOutStream.toString(StandardCharsets.UTF_8);

		} catch (Exception e) {
			LOGGER.error(e.getMessage(), e);
			return null;
		}

	}

	/**
	 * makes the result of the first transformation step readable for the second one.
	 * A plain copy, no piped stream: a writer thread blocked on a pipe nobody reads
	 * (e.g. if the second step is skipped) would keep the JVM from exiting.
	 */
	private Optional<InputStream> copyStream(ByteArrayOutputStream byteArrayOutputStream) {
		return Optional.of(new ByteArrayInputStream(byteArrayOutputStream.toByteArray()));
	}


	private void initTemplates(Language lang) throws TransformerConfigurationException {
		if (mXsltUBLTemplate == null) {
			mXsltUBLTemplate = mFactory.newTemplates(
				new StreamSource(CLASS_LOADER.getResourceAsStream(RESOURCE_PATH + "stylesheets/ubl-invoice-xr.xsl")));
		}

		if (mXsltCIITemplate == null) {
			mXsltCIITemplate = mFactory.newTemplates(getCIIStylesheetSource());
		}
		if (mXsltCIIFOPTemplate == null) {
			mXsltCIIFOPTemplate = mFactory.newTemplates(getCIIFOPStylesheetSource());
		}

		if (mXsltHTMLTemplates == null) {
			mXsltHTMLTemplates = new EnumMap<>(Language.class);
		}
		mXsltHTMLTemplates.putIfAbsent(lang, mFactory.newTemplates(new StreamSource(CLASS_LOADER.getResourceAsStream(RESOURCE_PATH + "stylesheets/xrechnung-html." + lang.name().toLowerCase() + ".xsl"))));
		if (mXsltZF1HTMLTemplate == null) {
			mXsltZF1HTMLTemplate = mFactory.newTemplates(new StreamSource(
				CLASS_LOADER.getResourceAsStream(RESOURCE_PATH + "stylesheets/ZUGFeRD_1p0_c1p0_s1p0.xslt")));
		}
	}

	protected String toFOP(String xmlFilename, Language lang) {
		ZUGFeRDImporter zi = new ZUGFeRDImporter();
		zi.doIgnoreCalculationErrors();


		try {
			zi.setRawXML(Files.readAllBytes(Paths.get(xmlFilename)));
			EStandard theStandard = zi.getStandard();
			try (FileInputStream fis = new FileInputStream(xmlFilename)) {
				return toFOP(fis, theStandard, lang);
			}

		} catch (Exception e) {
			LOGGER.error(e.getMessage(), e);
			return null;
		}

	}

	protected String toFOP(InputStream is, EStandard theStandard, Language lang)
		throws TransformerException, IOException {

		try {
			if (mXsltPDFTemplate == null) {
				mXsltPDFTemplate = mFactory.newTemplates(
					new StreamSource(CLASS_LOADER.getResourceAsStream(RESOURCE_PATH + "stylesheets/xr-pdf.xsl")));
			}
		} catch (TransformerConfigurationException ex) {
			LOGGER.error("Failed to init XSLT templates", ex);
		}

		ByteArrayOutputStream iaos = new ByteArrayOutputStream();

		//zf2 or fx: the extended FO stylesheet already creates the final XSL-FO in one step
		if (theStandard == EStandard.FACTUR_X) {
			applyCIIFOPXSLT(is, iaos, lang);
			return iaos.toString(StandardCharsets.UTF_8);
		} else if (theStandard == EStandard.UBL) {
			applyUBL2XSLT(is, iaos);
		} else if (theStandard == EStandard.UBL_CREDITNOTE) {
			applyUBLCreditNote2XSLT(is, iaos);
		}


		Optional<InputStream> in = copyStream(iaos);
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		if (in.isPresent()) {
			applyXSLTToPDF(in.get(), baos, lang);
		}
		return baos.toString(StandardCharsets.UTF_8);
	}

	/**
	 * render the invoice as PDF in German
	 * @param xmlFilename the name of the XML file
	 * @param pdfFilename the name of the PDF file to write
	 */
	public void toPDF(String xmlFilename, String pdfFilename) {
		toPDF(xmlFilename, pdfFilename, Language.DE);
	}

	/**
	 * @param xmlFilename the name of the XML file
	 * @param pdfFilename the name of the PDF file to write
	 * @param lang the language of the rendering
	 */
	public void toPDF(String xmlFilename, String pdfFilename, Language lang) {

		// the writing part
		File XMLinputFile = new File(xmlFilename);

		String fopInput = null;

			/* remove file endings so that tests can also pass after checking
			   out from git with arbitrary options (which may include CSRF changes)
			 */
		fopInput = this.toFOP(XMLinputFile.getAbsolutePath(), lang);
		if (fopInput == null) {
			// don't leave a truncated PDF behind
			LOGGER.error("Could not create the FO input for {}, no PDF written", xmlFilename);
			return;
		}

		toPDFfromFOP(fopInput, () -> {
			try {
				return Files.newOutputStream(Paths.get(pdfFilename));
			} catch (IOException e) {
				LOGGER.error("Failed to create PDF", e);
			}
			return null;
		}, (OutputStream out) -> {
		});
	}

	/**
	 * @param xmlContent the XML of the invoice
	 * @return the invoice rendered as PDF in German
	 */
	public byte[] toPDF(String xmlContent) {
		return toPDF(xmlContent, Language.DE);
	}

	/**
	 * @param xmlContent the XML of the invoice
	 * @param lang the language of the rendering
	 * @return the invoice rendered as PDF
	 */
	public byte[] toPDF(String xmlContent, Language lang) {

		String fopInput = null;

		try {
			ZUGFeRDImporter zi = new ZUGFeRDImporter();
			// only the standard is needed here, so don't parse the whole invoice
			zi.setRawXML(xmlContent.getBytes(StandardCharsets.UTF_8), false);
			EStandard theStandard = zi.getStandard();


			/* remove file endings so that tests can also pass after checking
			   out from git with arbitrary options (which may include CSRF changes)
			 */
			try {
				ByteArrayInputStream fis = new ByteArrayInputStream(xmlContent.getBytes(StandardCharsets.UTF_8));
				fis = new ByteArrayInputStream(xmlContent.getBytes(StandardCharsets.UTF_8)); //rewind :-(

				fopInput = toFOP(fis, theStandard, lang);
			} catch (TransformerException | IOException e) {
				LOGGER.error("Failed to apply FOP", e);
			}
			if (fopInput == null) {
				LOGGER.error("Could not create the FO input, no PDF written");
				return null;
			}

			AtomicReference<byte[]> byteHolder = new AtomicReference<>();
			ByteArrayOutputStream os = new ByteArrayOutputStream();
			toPDFfromFOP(fopInput, () -> new BufferedOutputStream(os), (OutputStream out) -> {

				try {
					out.flush();
				} catch (IOException e) {
					LOGGER.error("Failed to create PDF", e);
				}
				byteHolder.set(os.toByteArray());
			});

			return byteHolder.get();
		} catch (Exception e) {
			LOGGER.error(e.getMessage(), e);
			return null;
		}

	}

	@SuppressWarnings("unchecked")
	private void toPDFfromFOP(String fopInput, Supplier<OutputStream> outputStreamDelegate, Consumer<OutputStream> consumerDelegate) {

		DefaultConfigurationBuilder cfgBuilder = new DefaultConfigurationBuilder();

		Configuration cfg = null;
		try {
			cfg = cfgBuilder.build(CLASS_LOADER.getResourceAsStream("fop-config.xconf"));
		} catch (ConfigurationException e) {
			throw new RuntimeException(e);
		}

		FopFactoryBuilder builder = new FopFactoryBuilder(new File(".").toURI(), new ClasspathResolverURIAdapter()).setConfiguration(cfg);
		// Step 1: Construct a FopFactory by specifying a reference to the configuration file
		// (reuse if you plan to render multiple documents!)

		FopFactory fopFactory = builder.build(); //FopFactory.newInstance(new File("c:\\Users\\jstaerk\\temp\\fop-config.xconf"));

		fopFactory.getFontManager().setResourceResolver(
			ResourceResolverFactory.createInternalResourceResolver(
				new File(".").toURI(),
				new ClasspathResolverURIAdapter()));

		FOUserAgent userAgent = fopFactory.newFOUserAgent();

		userAgent.getRendererOptions().put("pdf-a-mode", "PDF/A-3b");

		// Step 2: Set up output stream.
		// Note: Using BufferedOutputStream for performance reasons (helpful with FileOutputStreams).

		try (OutputStream out = new BufferedOutputStream(outputStreamDelegate.get())) {

			// Step 3: Construct fop with desired output format
			Fop fop = fopFactory.newFop(MimeConstants.MIME_PDF, userAgent, out);

			// Step 4: Setup JAXP using identity transformer
			TransformerFactory factory = XMLTools.getTransformerFactory();
			Transformer transformer = factory.newTransformer(); // identity transformer

			// Step 5: Setup input and output for XSLT transformation
			// Setup input stream
			Source src = new StreamSource(new ByteArrayInputStream(fopInput.getBytes(StandardCharsets.UTF_8)));

			// Resulting SAX events (the generated FO) must be piped through to FOP
			Result res = new SAXResult(fop.getDefaultHandler());

			// Step 6: Start XSLT transformation and FOP processing
			transformer.transform(src, res);

			consumerDelegate.accept(out);

		} catch (FOPException | IOException | TransformerException e) {
			LOGGER.error("Failed to create PDF", e);
		}
	}

	protected void applyCIIFOPXSLT(final InputStream xmlFile, final OutputStream htmlOutStream, Language lang)
		throws TransformerException {
		if (mXsltCIIFOPTemplate == null) {
			mXsltCIIFOPTemplate = mFactory.newTemplates(getCIIFOPStylesheetSource());
		}

		Transformer transformer = mXsltCIIFOPTemplate.newTransformer();
		transformer.setParameter("lang", (lang == null ? Language.DE : lang).name().toLowerCase());
		transformer.setParameter("showBT", showBTs ? "true" : "false");

		transformer.transform(new StreamSource(xmlFile), new StreamResult(htmlOutStream));
	}

	/***
	 * transforms a CII (ZUGFeRD 2/Factur-X, all profiles including EXTENDED) directly into HTML
	 * @param xmlFile the CII XML
	 * @param htmlOutStream where the HTML is written to
	 * @param lang language of the labels, null defaults to German
	 * @throws TransformerException if the transformation fails
	 */
	protected void applyCIIXSLT(final InputStream xmlFile, final OutputStream htmlOutStream, Language lang)
		throws TransformerException {
		if (mXsltCIITemplate == null) {
			mXsltCIITemplate = mFactory.newTemplates(getCIIStylesheetSource());
		}
		Transformer transformer = mXsltCIITemplate.newTransformer();
		transformer.setParameter("lang", (lang == null ? Language.DE : lang).name().toLowerCase());
		transformer.setParameter("showBT", showBTs ? "true" : "false");

		transformer.transform(new StreamSource(xmlFile), new StreamResult(htmlOutStream));
	}

	protected void applyCIO2XSLT(final InputStream xmlFile, final OutputStream htmlOutstream)
		throws TransformerException {
		if (mXsltCIOTemplate == null) {
			mXsltCIOTemplate = mFactory.newTemplates(
				new StreamSource(CLASS_LOADER.getResourceAsStream(RESOURCE_PATH + "stylesheets/cio-xr.xsl")));
		}
		Transformer transformer = mXsltCIOTemplate.newTransformer();

		transformer.transform(new StreamSource(xmlFile), new StreamResult(htmlOutstream));
	}

	protected void applyUBL2XSLT(final InputStream xmlFile, final OutputStream htmlOutStream)
		throws TransformerException {
		if (mXsltUBLTemplate == null) {
			mXsltUBLTemplate = mFactory.newTemplates(
				new StreamSource(CLASS_LOADER.getResourceAsStream(RESOURCE_PATH + "stylesheets/ubl-invoice-xr.xsl")));
		}
		Transformer transformer = mXsltUBLTemplate.newTransformer();

		transformer.transform(new StreamSource(xmlFile), new StreamResult(htmlOutStream));
	}

	protected void applyUBLCreditNote2XSLT(final InputStream xmlFile, final OutputStream htmlOutStream)
		throws TransformerException {
		if (mXsltUBLCreditNoteTemplate == null) {
			mXsltUBLCreditNoteTemplate = mFactory.newTemplates(
				new StreamSource(CLASS_LOADER.getResourceAsStream(RESOURCE_PATH + "stylesheets/ubl-creditnote-xr.xsl")));
		}
		Transformer transformer = mXsltUBLCreditNoteTemplate.newTransformer();

		transformer.transform(new StreamSource(xmlFile), new StreamResult(htmlOutStream));
	}

	protected void applyZF1XSLT(final InputStream xmlFile, final OutputStream htmlOutStream)
		throws TransformerException {
		Transformer transformer = mXsltZF1HTMLTemplate.newTransformer();

		transformer.transform(new StreamSource(xmlFile), new StreamResult(htmlOutStream));
	}

	protected void applyXSLTToHTML(final InputStream xmlFile, final OutputStream htmlOutStream, Language lang)
		throws TransformerException, IOException {
		Transformer transformer = mXsltHTMLTemplates.get(lang).newTransformer();

		transformer.transform(new StreamSource(xmlFile), new StreamResult(htmlOutStream));
		xmlFile.close();
	}

	protected void applyXSLTToPDF(final InputStream xmlFile, final OutputStream PDFOutstream, Language lang)
		throws TransformerException, IOException {
		Transformer transformer = mXsltPDFTemplate.newTransformer();
		transformer.setParameter("lang", lang.name().toLowerCase());
		transformer.setParameter("showBT", showBTs ? "true" : "false");

		transformer.transform(new StreamSource(xmlFile), new StreamResult(PDFOutstream));
		xmlFile.close();
	}

	/***
	 * the extended stylesheet includes further stylesheets from its own directory, so it needs a
	 * systemId for the relative hrefs to be resolved against
	 */
	private static StreamSource getCIIStylesheetSource() {
		return getStylesheetSourceWithSystemId(RESOURCE_PATH + "stylesheets/visualization-extended/ZUGFeRD_EXTENDED_html.xsl");
	}

	/***
	 * the FO stylesheet reads its embedded labels and code lists via document(''), so it needs a
	 * systemId pointing to itself
	 */
	private static StreamSource getCIIFOPStylesheetSource() {
		return getStylesheetSourceWithSystemId(RESOURCE_PATH + "stylesheets/visualization-extended/ZUGFeRD_EXTENDED_fo.xsl");
	}

	private static StreamSource getStylesheetSourceWithSystemId(String path) {
		URL url = CLASS_LOADER.getResource(path);
		return new StreamSource(CLASS_LOADER.getResourceAsStream(path), url != null ? url.toExternalForm() : null);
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
			return new StreamSource(CLASS_LOADER.getResourceAsStream(RESOURCE_PATH + "stylesheets/" + href));
		}
	}
}
