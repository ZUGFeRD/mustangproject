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


import org.mustangproject.EStandard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.transform.Result;
import javax.xml.transform.Templates;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * renders invoice XML as HTML or PDF.
 * <p>
 * The stylesheets are compiled on first use only and then cached for the lifetime of the JVM,
 * shared between all instances, so creating a new instance per invoice is cheap.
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
	private static final Logger LOGGER = LoggerFactory.getLogger(ZUGFeRDVisualizer.class);

	private static final String XSL_UBL = "stylesheets/ubl-invoice-xr.xsl";
	private static final String XSL_UBL_CREDITNOTE = "stylesheets/ubl-creditnote-xr.xsl";
	private static final String XSL_CIO = "stylesheets/cio-xr.xsl";
	private static final String XSL_ZF1_HTML = "stylesheets/ZUGFeRD_1p0_c1p0_s1p0.xslt";
	private static final String XSL_XR_PDF = "stylesheets/xr-pdf.xsl";
	/** the extended stylesheet includes further stylesheets from its own directory, so it needs a systemId */
	private static final String XSL_CII_HTML = "stylesheets/visualization-extended/ZUGFeRD_EXTENDED_html.xsl";
	/** the FO stylesheet reads its embedded labels and code lists via document(''), so it needs a systemId */
	private static final String XSL_CII_FO = "stylesheets/visualization-extended/ZUGFeRD_EXTENDED_fo.xsl";

	private boolean showBTs;

	/**
	 * creates a visualizer
	 */
	public ZUGFeRDVisualizer() {
		// stylesheets are compiled lazily, see VisualizationResources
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
		byte[] xml = inputXml.readAllBytes();

		try {
			EStandard thestandard = detectStandard(xml);

			ByteArrayOutputStream htmlOutput = new ByteArrayOutputStream();
			ByteArrayInputStream xmlContentStream = new ByteArrayInputStream(xml);

			if (thestandard == EStandard.ZUGFERD) {
				applyZF1XSLT(xmlContentStream, htmlOutput);
				return htmlOutput.toString(StandardCharsets.UTF_8);
			} else if (thestandard == EStandard.FACTUR_X) {
				//zf2 or fx: the extended visualization creates the HTML in one step
				applyCIIXSLT(xmlContentStream, htmlOutput, lang);
				return htmlOutput.toString(StandardCharsets.UTF_8);
			} else if (thestandard == EStandard.UBL) {
				applyUBL2XSLT(xmlContentStream, htmlOutput, lang);
			} else if (thestandard == EStandard.UBL_CREDITNOTE) {
				applyUBLCreditNote2XSLT(xmlContentStream, htmlOutput, lang);
			} else if (thestandard == EStandard.ORDER_X) {
				applyCIO2XSLT(xmlContentStream, htmlOutput);
			} else {
				throw new IllegalArgumentException("File does not look like CII or UBL");
			}
			// second step: the intermediate XRechnung-like XML to HTML
			ByteArrayOutputStream htmlOutStream = new ByteArrayOutputStream();
			applyXSLTToHTML(new ByteArrayInputStream(htmlOutput.toByteArray()), htmlOutStream, lang);
			return htmlOutStream.toString(StandardCharsets.UTF_8);

		} catch (Exception e) {
			LOGGER.error(e.getMessage(), e);
			return null;
		}

	}

	/***
	 * only the standard is needed here, so don't parse the whole invoice
	 */
	private static EStandard detectStandard(byte[] xml) throws Exception {
		ZUGFeRDImporter zi = new ZUGFeRDImporter();
		zi.setRawXML(xml, false);
		return zi.getStandard();
	}

	protected String toFOP(String xmlFilename, Language lang) {
		try {
			byte[] xml = Files.readAllBytes(Paths.get(xmlFilename));
			return toFOP(new ByteArrayInputStream(xml), detectStandard(xml), lang);
		} catch (Exception e) {
			LOGGER.error(e.getMessage(), e);
			return null;
		}
	}

	protected String toFOP(InputStream is, EStandard theStandard, Language lang)
		throws TransformerException, IOException {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		writeFO(is, theStandard, lang, new StreamResult(baos));
		return baos.toString(StandardCharsets.UTF_8);
	}

	/***
	 * transforms the invoice into XSL-FO
	 * @param is the invoice XML
	 * @param theStandard the standard of the invoice
	 * @param lang the language of the rendering
	 * @param foResult where the XSL-FO is written to, e.g. directly into FOP
	 */
	private void writeFO(InputStream is, EStandard theStandard, Language lang, Result foResult)
		throws TransformerException, IOException {
		if (theStandard == EStandard.FACTUR_X) {
			//zf2 or fx: the extended FO stylesheet already creates the final XSL-FO in one step
			applyCIIFOPXSLT(is, foResult, lang);
			return;
		}
		ByteArrayOutputStream iaos = new ByteArrayOutputStream();
		if (theStandard == EStandard.UBL) {
			applyUBL2XSLT(is, iaos, lang);
		} else if (theStandard == EStandard.UBL_CREDITNOTE) {
			applyUBLCreditNote2XSLT(is, iaos, lang);
		} else {
			throw new TransformerException("PDF rendering is not supported for " + theStandard);
		}
		applyXSLTToPDF(new ByteArrayInputStream(iaos.toByteArray()), foResult, lang);
	}

	/***
	 * renders the invoice XML to PDF, the XSL-FO is streamed into FOP without being serialized
	 */
	private byte[] renderPDF(byte[] xml, Language lang) throws Exception {
		EStandard theStandard = detectStandard(xml);
		ByteArrayOutputStream pdf = new ByteArrayOutputStream();
		VisualizationResources.renderPDF(pdf,
			foResult -> writeFO(new ByteArrayInputStream(xml), theStandard, lang, foResult));
		return pdf.toByteArray();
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
		byte[] pdf;
		try {
			pdf = renderPDF(Files.readAllBytes(Paths.get(xmlFilename)), lang);
		} catch (Exception e) {
			// rendered in memory first so that no truncated PDF is left behind
			LOGGER.error("Could not render {}, no PDF written", xmlFilename, e);
			return;
		}
		try {
			Files.write(Paths.get(pdfFilename), pdf);
		} catch (IOException e) {
			LOGGER.error("Failed to create PDF", e);
		}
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
	 * @return the invoice rendered as PDF, null if it could not be rendered
	 */
	public byte[] toPDF(String xmlContent, Language lang) {
		try {
			return renderPDF(xmlContent.getBytes(StandardCharsets.UTF_8), lang);
		} catch (Exception e) {
			LOGGER.error("Failed to create PDF", e);
			return null;
		}
	}

	protected void applyCIIFOPXSLT(final InputStream xmlFile, final OutputStream htmlOutStream, Language lang)
		throws TransformerException {
		applyCIIFOPXSLT(xmlFile, new StreamResult(htmlOutStream), lang);
	}

	private void applyCIIFOPXSLT(final InputStream xmlFile, final Result foResult, Language lang)
		throws TransformerException {
		Transformer transformer = templates(XSL_CII_FO, true).newTransformer();
		transformer.setParameter("lang", (lang == null ? Language.DE : lang).name().toLowerCase());
		transformer.setParameter("showBT", showBTs ? "true" : "false");
		// shown in the footer and used as the PDF creator ("Visualization by Mustang v...")
		transformer.setParameter("mustangVersion", Version.VERSION);

		transformer.transform(new StreamSource(xmlFile), foResult);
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
		Transformer transformer = templates(XSL_CII_HTML, true).newTransformer();
		transformer.setParameter("lang", (lang == null ? Language.DE : lang).name().toLowerCase());
		transformer.setParameter("showBT", showBTs ? "true" : "false");
		// shown in the footer and in the generator meta tag ("Visualization by Mustang v...")
		transformer.setParameter("mustangVersion", Version.VERSION);

		transformer.transform(new StreamSource(xmlFile), new StreamResult(htmlOutStream));
	}

	protected void applyCIO2XSLT(final InputStream xmlFile, final OutputStream htmlOutstream)
		throws TransformerException {
		transform(XSL_CIO, xmlFile, htmlOutstream);
	}

	protected void applyUBL2XSLT(final InputStream xmlFile, final OutputStream htmlOutStream)
		throws TransformerException {
		applyUBL2XSLT(xmlFile, htmlOutStream, Language.DE);
	}

	/***
	 * transforms a UBL invoice into the intermediate XRechnung-like XML
	 * @param xmlFile the UBL XML
	 * @param htmlOutStream where the intermediate XML is written to
	 * @param lang language of the code names in the intermediate XML (e.g. country names), null defaults to German
	 * @throws TransformerException if the transformation fails
	 */
	protected void applyUBL2XSLT(final InputStream xmlFile, final OutputStream htmlOutStream, Language lang)
		throws TransformerException {
		transform(XSL_UBL, xmlFile, htmlOutStream, lang);
	}

	protected void applyUBLCreditNote2XSLT(final InputStream xmlFile, final OutputStream htmlOutStream)
		throws TransformerException {
		applyUBLCreditNote2XSLT(xmlFile, htmlOutStream, Language.DE);
	}

	/***
	 * transforms a UBL credit note into the intermediate XRechnung-like XML
	 * @param xmlFile the UBL XML
	 * @param htmlOutStream where the intermediate XML is written to
	 * @param lang language of the code names in the intermediate XML (e.g. country names), null defaults to German
	 * @throws TransformerException if the transformation fails
	 */
	protected void applyUBLCreditNote2XSLT(final InputStream xmlFile, final OutputStream htmlOutStream, Language lang)
		throws TransformerException {
		transform(XSL_UBL_CREDITNOTE, xmlFile, htmlOutStream, lang);
	}

	protected void applyZF1XSLT(final InputStream xmlFile, final OutputStream htmlOutStream)
		throws TransformerException {
		transform(XSL_ZF1_HTML, xmlFile, htmlOutStream);
	}

	protected void applyXSLTToHTML(final InputStream xmlFile, final OutputStream htmlOutStream, Language lang)
		throws TransformerException, IOException {
		transform("stylesheets/xrechnung-html." + lang.name().toLowerCase() + ".xsl", xmlFile, htmlOutStream);
		xmlFile.close();
	}

	protected void applyXSLTToPDF(final InputStream xmlFile, final OutputStream PDFOutstream, Language lang)
		throws TransformerException, IOException {
		applyXSLTToPDF(xmlFile, new StreamResult(PDFOutstream), lang);
	}

	private void applyXSLTToPDF(final InputStream xmlFile, final Result foResult, Language lang)
		throws TransformerException, IOException {
		Transformer transformer = templates(XSL_XR_PDF, false).newTransformer();
		transformer.setParameter("lang", lang.name().toLowerCase());
		transformer.setParameter("showBT", showBTs ? "true" : "false");

		transformer.transform(new StreamSource(xmlFile), foResult);
		xmlFile.close();
	}

	private static void transform(String stylesheet, InputStream xmlFile, OutputStream out) throws TransformerException {
		templates(stylesheet, false).newTransformer().transform(new StreamSource(xmlFile), new StreamResult(out));
	}

	private static void transform(String stylesheet, InputStream xmlFile, OutputStream out, Language lang) throws TransformerException {
		Transformer transformer = templates(stylesheet, false).newTransformer();
		transformer.setParameter("lang", (lang == null ? Language.DE : lang).name().toLowerCase());
		transformer.transform(new StreamSource(xmlFile), new StreamResult(out));
	}

	private static Templates templates(String path, boolean withSystemId) throws TransformerException {
		return VisualizationResources.getTemplates(path, withSystemId);
	}
}
