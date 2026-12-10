package org.mustangproject.ZUGFeRD;

import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import javax.xml.transform.Result;
import javax.xml.transform.TransformerException;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * renders the XML report of the validator as PDF
 */
public class ValidationLogVisualizer {
	/**
	 * the language of the rendering
	 */
	public enum Language {
		EN,
		FR,
		DE
	}

	static final ClassLoader CLASS_LOADER = ValidationLogVisualizer.class.getClassLoader();
	private static final Logger LOGGER = LoggerFactory.getLogger(ValidationLogVisualizer.class);
	private static final String XSL_RESULT_PDF = "stylesheets/result-pdf.xsl";


	/**
	 * creates a visualizer
	 */
	public ValidationLogVisualizer() {
		// the stylesheet is compiled lazily, see VisualizationResources
	}

	protected void applyXSLTToPDF(final String xmlContent, final OutputStream PDFOutstream)
		throws TransformerException {
		applyXSLTToPDF(xmlContent, new StreamResult(PDFOutstream));
	}

	private void applyXSLTToPDF(final String xmlContent, final Result foResult)
		throws TransformerException {
		VisualizationResources.getTemplates(XSL_RESULT_PDF, false).newTransformer()
			.transform(new StreamSource(new StringReader(xmlContent)), foResult);
	}

	protected String toFOP(final String xmlContent) {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		try {
			applyXSLTToPDF(xmlContent, baos);
		} catch (Exception e1) {
			LOGGER.error("Failed to create PDF", e1);
		}
		return baos.toString(StandardCharsets.UTF_8);
	}

	/**
	 * @param xmlLogfileContent the XML report of the validator
	 * @return the report rendered as PDF
	 */
	public byte[] createPDFBytes(String xmlLogfileContent) {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		try {
			// the FO is streamed into FOP without being serialized in between
			VisualizationResources.renderPDF(baos, foResult -> applyXSLTToPDF(xmlLogfileContent, foResult));
		} catch (IOException | TransformerException e) {
			LOGGER.error("Failed to create PDF", e);
		}
		return baos.toByteArray();
	}

	/**
	 * @param xmlLogfileContent the XML report of the validator
	 * @return the report rendered as PDF
	 */
	public byte[] toPDF(String xmlLogfileContent) {
		return createPDFBytes(xmlLogfileContent);
	}

	/**
	 * @param xmlLogfileContent the XML report of the validator
	 * @param pdfFilename the name of the PDF file to write
	 */
	public void toPDF(String xmlLogfileContent, String pdfFilename) {
		byte[] pdfData = createPDFBytes(xmlLogfileContent);
		try (FileOutputStream fos = new FileOutputStream(pdfFilename)) {
			fos.write(pdfData);
		} catch (IOException e) {
			LOGGER.error("Failed to write PDF to file", e);
		}
	}
}
