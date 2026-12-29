/**
 * *********************************************************************
 * <p>
 * Copyright 2019 Jochen Staerk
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentNameDictionary;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.filespecification.PDComplexFileSpecification;
import org.apache.pdfbox.pdmodel.interactive.action.PDAction;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionJavaScript;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotation;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.mustangproject.ZUGFeRD.ZUGFeRDVisualizer.Language;
import org.mustangproject.util.ByteArraySearcher;

import javax.xml.transform.TransformerException;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@TestMethodOrder(MethodOrderer.MethodName.class)
public class VisualizationTest extends ResourceCase {

	private static final String TARGET_PDF_CII = "./target/testout-Visualization-cii.pdf";
	private static final String TARGET_PDF_UBL = "./target/testout-Visualization-ubl.pdf";
	private static final String TARGET_PDF_UBL_CREDIT_NOTE = "./target/testout-Visualization-ubl-credit-note.pdf";
	private static final String TARGET_PDF_CII_EMPTY_TAX_POINT_DATE = "./target/testout-Visualization-cii-empty-tax-point-date.pdf";

	/*
	 * Proof-of-concept invoices of GHSA-5mj9-cgm5-f5x2: an additional supporting document whose
	 * reference (BT-122), external location (BT-124) and attachment file name try to break out
	 * into script. CII is rendered by the extended visualization, UBL by the XRechnung stylesheets.
	 * Attachments are only offered/embedded for the permitted MIME types (BT-125-1 and XML), with a
	 * file name reduced to [A-Za-z0-9._-] and an extension matching the MIME type.
	 */
	private static final String PROBE_FILENAME_HTML = "a');alert('PROBE-FILE.html";
	/** PROBE_FILENAME_HTML reduced to [A-Za-z0-9._-] */
	private static final String PROBE_FILENAME_HTML_SAFE = "a___alert__PROBE-FILE.html";
	private static final String PROBE_FILENAME_PDF = "a&quot;});app.alert(&quot;PROBE-DQ&quot;);({x:&quot;.png";
	/** PROBE_FILENAME_PDF reduced to [A-Za-z0-9._-] */
	private static final String PROBE_FILENAME_SAFE = "a____app.alert__PROBE-DQ_____x__.png";
	/** base64 of an HTML page running alert('PROBE-ATT') */
	private static final String PROBE_ATTACHMENT = "PGh0bWw+PHNjcmlwdD5hbGVydCgnUFJPQkUtQVRUJyk8L3NjcmlwdD48L2h0bWw+";
	private static final String BLOCKED_DE = "nicht angeboten: Dateityp nicht zulässig";
	/** stands for {@link Version#VERSION} in the expected HTML files, so they need no update on a release */
	private static final String MUSTANG_VERSION_PLACEHOLDER = "@@MUSTANG_VERSION@@";

	@Test
	public void testCIIVisualizationBasic() {
		this.runZUGFeRDVisualization(new ZUGFeRDVisualizer(), "factur-x.xml", "factur-x-vis.fr.html", Language.FR);
	}

	private String ciiScriptInjectionProbe(String mimeCode, String attachmentFilename) throws IOException {
		String xml = Files.readString(getResourceAsFile("ZF252_Beispiele/3. EN16931/E01_1_Teilrechnung/E01_01_1_Teilrechnung.xml").toPath());
		String probe = "<ram:AdditionalReferencedDocument>"
			+ "<ram:IssuerAssignedID>DOC-1');alert('PROBE</ram:IssuerAssignedID>"
			+ "<ram:URIID>javascript:alert('PROBE-LINK')</ram:URIID>"
			+ "<ram:TypeCode>916</ram:TypeCode>"
			+ "<ram:Name>Anlage &lt;script&gt;alert('PROBE-NAME')&lt;/script&gt;</ram:Name>"
			+ "<ram:AttachmentBinaryObject mimeCode=\"" + mimeCode + "\" filename=\"" + attachmentFilename + "\">" + PROBE_ATTACHMENT + "</ram:AttachmentBinaryObject>"
			+ "</ram:AdditionalReferencedDocument>";
		assertTrue(xml.contains("</ram:ApplicableHeaderTradeAgreement>"));
		return xml.replace("</ram:ApplicableHeaderTradeAgreement>", probe + "</ram:ApplicableHeaderTradeAgreement>");
	}

	private String ublScriptInjectionProbe(String mimeCode, String attachmentFilename) throws IOException {
		String xml = Files.readString(getResourceAsFile("ubl/01.01a-INVOICE.ubl.xml").toPath());
		String probe = "<cac:AdditionalDocumentReference>"
			+ "<cbc:ID>DOC-1');alert('PROBE</cbc:ID>"
			+ "<cbc:DocumentDescription>Anlage &lt;script&gt;alert('PROBE-NAME')&lt;/script&gt;</cbc:DocumentDescription>"
			+ "<cac:Attachment>"
			+ "<cbc:EmbeddedDocumentBinaryObject mimeCode=\"" + mimeCode + "\" filename=\"" + attachmentFilename + "\">" + PROBE_ATTACHMENT + "</cbc:EmbeddedDocumentBinaryObject>"
			+ "<cac:ExternalReference><cbc:URI>javascript:alert('PROBE-LINK')</cbc:URI></cac:ExternalReference>"
			+ "</cac:Attachment>"
			+ "</cac:AdditionalDocumentReference>";
		assertTrue(xml.contains("<cac:AccountingSupplierParty>"));
		return xml.replaceFirst("<cac:AccountingSupplierParty>", Matcher.quoteReplacement(probe) + "<cac:AccountingSupplierParty>");
	}

	private String visualizeProbe(String xml, String outName) throws Exception {
		String html = new ZUGFeRDVisualizer().visualize(new java.io.ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), Language.DE);
		assertNotNull(html);
		Files.write(Paths.get("./target/testout-" + outName), html.getBytes(StandardCharsets.UTF_8));
		// BT-122 must not end up in JavaScript source
		assertFalse(html.contains("alert('PROBE')\""), "BT-122 injected into an event handler");
		// BT-124 must only become a link for http(s)/mailto
		assertFalse(html.toLowerCase().replace(" ", "").contains("href=\"javascript:"), "BT-124 rendered as javascript: link");
		assertTrue(html.contains("javascript:alert('PROBE-LINK')"), "BT-124 should still be shown as text");
		// an HTML attachment must never be offered as such
		assertFalse(html.contains("data:text/html"), "attachment offered as data:text/html");
		assertFalse(html.contains("mimetype=\"text/html\""), "attachment offered as text/html");
		return html;
	}

	/**
	 * @return the JavaScript of all link actions in the PDF; asserts which attachments are embedded
	 */
	private List<String> pdfProbe(String xml, String outName, String... expectedEmbeddedNames) throws Exception {
		byte[] pdf = new ZUGFeRDVisualizer().toPDF(xml, Language.DE);
		assertNotNull(pdf);
		Files.write(Paths.get("./target/testout-" + outName), pdf);
		List<String> scripts = new ArrayList<>();
		try (PDDocument doc = Loader.loadPDF(pdf)) {
			Set<String> embedded = new HashSet<>();
			PDDocumentNameDictionary names = doc.getDocumentCatalog().getNames();
			if (names != null && names.getEmbeddedFiles() != null && names.getEmbeddedFiles().getNames() != null) {
				embedded.addAll(names.getEmbeddedFiles().getNames().keySet());
			}
			assertEquals(new HashSet<>(Arrays.asList(expectedEmbeddedNames)), embedded, "unexpected embedded files");
			for (PDPage page : doc.getPages()) {
				for (PDAnnotation annotation : page.getAnnotations()) {
					if (annotation instanceof PDAnnotationLink) {
						PDAction action = ((PDAnnotationLink) annotation).getAction();
						if (action instanceof PDActionJavaScript) {
							scripts.add(((PDActionJavaScript) action).getAction());
						}
					}
				}
			}
		}
		return scripts;
	}

	@Test
	public void testCIIHTMLVisualizationDoesNotInjectScript() throws Exception {
		String html = visualizeProbe(ciiScriptInjectionProbe("text/html", PROBE_FILENAME_HTML), "script-injection-probe-cii.de.html");
		// an attachment of a type that is not permitted is not offered at all, only named
		assertFalse(html.contains("class=\"att\""), "attachment of a type that is not permitted offered for download");
		assertTrue(html.contains("1-" + PROBE_FILENAME_HTML_SAFE), "attachment name not shown/sanitized");
		assertTrue(html.contains(BLOCKED_DE));
	}

	@Test
	public void testCIIHTMLVisualizationEnforcesExtension() throws Exception {
		// an HTML file declared as PDF is offered as PDF and saved with .pdf, so it is not opened as HTML
		String html = visualizeProbe(ciiScriptInjectionProbe("application/pdf", "rechnung.html"), "script-injection-probe-cii-disguised.de.html");
		assertTrue(html.contains("download=\"rechnung.html.pdf\" href=\"data:application/pdf;base64,"), "extension not enforced");
	}

	/**
	 * attachment-and-link-probes.xml: PoC A of GHSA-5mj9-cgm5-f5x2 as reported (FeRD sample
	 * E01_01_1_Teilrechnung with the probing AdditionalReferencedDocument, attachment of type text/html).
	 * The extended HTML visualization contains no script of its own, so there must be no
	 * script element, no event handler and no link at all.
	 */
	@Test
	public void testAttachmentAndLinkProbesHTML() throws Exception {
		String xml = Files.readString(getResourceAsFile("attachment-and-link-probes.xml").toPath());
		String html = visualizeProbe(xml, "attachment-and-link-probes.de.html");

		assertFalse(Pattern.compile("<script", Pattern.CASE_INSENSITIVE).matcher(html).find(), "script element in output");
		assertFalse(Pattern.compile("\\son[a-z]+\\s*=", Pattern.CASE_INSENSITIVE).matcher(html).find(), "event handler in output");
		assertFalse(Pattern.compile("<(iframe|object|embed|svg|base|form)\\b", Pattern.CASE_INSENSITIVE).matcher(html).find(), "active element in output");
		assertFalse(Pattern.compile("\\b(?:href|src|action|formaction|download)\\s*=", Pattern.CASE_INSENSITIVE).matcher(html).find(), "unexpected link in output");
		assertFalse(html.contains(PROBE_ATTACHMENT), "attachment data written to the page");
		assertTrue(html.contains("1-" + PROBE_FILENAME_HTML_SAFE), "attachment name not shown/sanitized");
		assertTrue(html.contains(BLOCKED_DE), "attachment not marked as blocked");
		// the probes are still shown, as escaped text
		assertTrue(html.contains("DOC-1');alert('PROBE"));
		assertTrue(html.contains("Anlage &lt;script&gt;alert('PROBE-NAME')&lt;/script&gt;"));
	}

	@Test
	public void testAttachmentAndLinkProbesPDF() throws Exception {
		String xml = Files.readString(getResourceAsFile("attachment-and-link-probes.xml").toPath());
		// text/html is not permitted: nothing embedded, no script
		List<String> scripts = pdfProbe(xml, "attachment-and-link-probes.de.pdf");
		assertEquals(Arrays.asList(), scripts);
	}

	@Test
	public void testUBLHTMLVisualizationDoesNotInjectScript() throws Exception {
		String html = visualizeProbe(ublScriptInjectionProbe("text/html", PROBE_FILENAME_HTML), "script-injection-probe-ubl.de.html");
		// neither the "Öffnen" link nor the data for downloadData() are written
		assertFalse(html.contains("data-ref="), "attachment of a type that is not permitted offered");
		assertFalse(html.contains(PROBE_ATTACHMENT), "attachment data written to the page");
	}

	@Test
	public void testUBLHTMLVisualizationEnforcesExtension() throws Exception {
		String html = visualizeProbe(ublScriptInjectionProbe("application/pdf", "rechnung.html"), "script-injection-probe-ubl-disguised.de.html");
		assertTrue(html.contains("onClick=\"downloadData(this.getAttribute('data-ref'))\""));
		assertTrue(html.contains("mimetype=\"application/pdf\""));
		assertTrue(html.contains("filename=\"rechnung.html.pdf\""), "extension not enforced");
	}

	@Test
	public void testCIIPDFVisualizationDoesNotInjectScript() throws Exception {
		// the extended visualization embeds attachments but does not link them, so there must be no script at all
		List<String> scripts = pdfProbe(ciiScriptInjectionProbe("image/png", PROBE_FILENAME_PDF), "script-injection-probe-cii.de.pdf", "1-" + PROBE_FILENAME_SAFE);
		assertEquals(Arrays.asList(), scripts);
	}

	@Test
	public void testUBLPDFVisualizationDoesNotInjectScript() throws Exception {
		// the attachment is embedded under its sanitized name, but not linked: FOP would create a
		// JavaScript action for the link, which is not permitted in PDF/A
		List<String> scripts = pdfProbe(ublScriptInjectionProbe("image/png", PROBE_FILENAME_PDF), "script-injection-probe-ubl.de.pdf", PROBE_FILENAME_SAFE);
		assertEquals(Arrays.asList(), scripts);
	}

	@Test
	public void testUBLPDFVisualizationEmbedsWrappedBase64Attachment() throws Exception {
		byte[] original = new byte[400];
		for (int i = 0; i < original.length; i++) {
			original[i] = (byte) (i * 7 + 3);
		}
		String encoded = Base64.getMimeEncoder(76, "\n".getBytes(StandardCharsets.UTF_8)).encodeToString(original);
		assertTrue(encoded.contains("\n"));
		String xml = Files.readString(getResourceAsFile("ubl/01.01a-INVOICE.ubl.xml").toPath());
		String attachment = "<cac:AdditionalDocumentReference><cbc:ID>DOC-1</cbc:ID><cac:Attachment>"
			+ "<cbc:EmbeddedDocumentBinaryObject mimeCode=\"image/png\" filename=\"wrapped.png\">\n" + encoded + "\n</cbc:EmbeddedDocumentBinaryObject>"
			+ "</cac:Attachment></cac:AdditionalDocumentReference>";
		xml = xml.replaceFirst("<cac:AccountingSupplierParty>", Matcher.quoteReplacement(attachment) + "<cac:AccountingSupplierParty>");
		byte[] pdf = new ZUGFeRDVisualizer().toPDF(xml, Language.DE);
		try (PDDocument doc = Loader.loadPDF(pdf)) {
			PDComplexFileSpecification spec =
				doc.getDocumentCatalog().getNames().getEmbeddedFiles().getNames().get("wrapped.png");
			assertNotNull(spec, "attachment not embedded");
			assertTrue(Arrays.equals(original, spec.getEmbeddedFile().toByteArray()), "embedded attachment differs from original");
		}
	}

	@Test
	public void testUBLPDFVisualizationSkipsForbiddenType() throws Exception {
		// text/html is not permitted: nothing embedded, no link, no script
		List<String> scripts = pdfProbe(ublScriptInjectionProbe("text/html", PROBE_FILENAME_HTML), "script-injection-probe-ubl-html.de.pdf");
		assertEquals(Arrays.asList(), scripts);
	}

	@Test
	public void testCIIVisualizationExtended() {
		this.runZUGFeRDVisualization(new ZUGFeRDVisualizer(), "factur-x-extended.xml", "factur-x-vis-extended.de.html", Language.DE);
	}

	@Test
	public void testCIIVisualizationInvoicee() {
		File CIIinputFile = getResourceAsFile("migration/reference/ZUGFeRD2_EXTENDED_Warenrechnung.xml");
		String result = null;
		try {
			ZUGFeRDVisualizer zvi = new ZUGFeRDVisualizer();
			result = zvi.visualize(CIIinputFile.getAbsolutePath(), Language.DE);
		} catch (UnsupportedOperationException e) {
			fail("UnsupportedOperationException should not happen: " + e.getMessage());
		} catch (IllegalArgumentException e) {
			fail("IllegalArgumentException should not happen: " + e.getMessage());
		} catch (TransformerException e) {
			fail("TransformerException should not happen: " + e.getMessage());
		} catch (IOException e) {
			fail("IOException should not happen: " + e.getMessage());
		}

		assertNotNull(result);
		// regression for https://github.com/ZUGFeRD/mustangproject/issues/937:
		// the invoicee (InvoiceeTradeParty, BG-X-36) must be displayed with name and city
		assertTrue(result.contains("<div class=\"ph\">Rechnungsempf\u00e4nger<span class=\"bt\">BG-X-36</span></div>"));
		assertTrue(result.contains("<div class=\"pn\">MUSTER-KUNDE GMBH<span class=\"bt\">BT-X-226</span></div>"));
		assertTrue(result.contains("DUESSELDORF<span class=\"bt\">BT-X-238</span>"));
	}

	@Test
	public void testExtendedVisualization() {
		String result = visualizeCII("Extended_fremdwaehrung.xml", Language.DE);

		assertTrue(result.contains("<html lang=\"de\">"));
		assertTrue(result.contains("<title>Rechnung 47110815</title>"));
		assertTrue(result.contains("Nr. <strong>47110815</strong>"));
		assertTrue(result.contains("Rohstoff AG Salzgitter"));
		assertTrue(result.contains("Stahlcoil"));
		assertTrue(result.contains("Umsatzsteueraufschlüsselung"));
		assertTrue(result.contains("Zahlbetrag"));
		// German number format
		assertTrue(result.contains("850,00"));
		// German date format
		assertTrue(result.contains("15.11.2024"));
		// the tax total is given in the invoice currency (GBP, BT-110) and also in the tax currency (EUR, BT-111)
		assertTrue(result.contains("163,16&nbsp;GBP"));
		assertTrue(result.contains("Umsatzsteuer (EUR)<span class=\"bt\">BT-111</span>"));
		assertTrue(result.contains("183,14&nbsp;EUR"));
		// footer: name and Mustang version of the visualization and disclaimer
		assertTrue(result.contains(versionLine("Mustang-Visualisierung Version")));
		assertTrue(result.contains("Keine Haftung für Richtigkeit oder Vollständigkeit dieser Visualisierung."));
		assertTrue(result.contains("<meta name=\"generator\" content=\"Visualization by Mustang v" + Version.VERSION + "\">"));
	}

	@Test
	public void testPDFCreatorNamesMustangVersion() throws Exception {
		String xml = Files.readString(getResourceAsFile("factur-x.xml").toPath(), StandardCharsets.UTF_8);
		byte[] pdf = new ZUGFeRDVisualizer().toPDF(xml, Language.DE);
		assertNotNull(pdf);
		try (PDDocument doc = Loader.loadPDF(pdf)) {
			String expected = "Visualization by Mustang v" + Version.VERSION;
			assertEquals(expected, doc.getDocumentInformation().getCreator());
			String xmp = new String(doc.getDocumentCatalog().getMetadata().toByteArray(), StandardCharsets.UTF_8);
			assertTrue(xmp.contains("<xmp:CreatorTool>" + expected + "</xmp:CreatorTool>"), "XMP CreatorTool: " + xmp);
		}
	}

	/**
	 * @param label the localized "visualization version" label
	 * @return the footer text naming the Mustang version, which is kept together on one line
	 */
	private static String versionLine(String label) {
		return label + " <span style=\"white-space:nowrap\">" + Version.VERSION + "</span>";
	}

	@Test
	public void testExtendedVisualizationEnglish() {
		String result = visualizeCII("Extended_fremdwaehrung.xml", Language.EN);

		assertTrue(result.contains("<html lang=\"en\">"));
		assertTrue(result.contains("<title>Commercial invoice 47110815</title>"));
		assertTrue(result.contains("No. <strong>47110815</strong>"));
		assertTrue(result.contains("Seller"));
		assertTrue(result.contains("Invoice lines"));
		assertTrue(result.contains("VAT breakdown"));
		assertTrue(result.contains("Amount due for payment"));
		assertTrue(result.contains("850.00"));
		assertTrue(result.contains("2024-11-15"));
		// code lists are resolved with the English UN/CEFACT names
		assertTrue(result.contains("Regulatory information<span class=\"cd\"> (REG)</span>"));
		assertFalse(result.contains("Verkäufer"));
		assertFalse(result.contains("Umsatzsteuer"));
		assertTrue(result.contains(versionLine("Mustang visualization version")));
		assertTrue(result.contains("No liability is accepted for the correctness or completeness of this visualization."));
	}

	@Test
	public void testExtendedVisualizationFrench() {
		String result = visualizeCII("Extended_fremdwaehrung.xml", Language.FR);

		assertTrue(result.contains("<html lang=\"fr\">"));
		assertTrue(result.contains("<title>Facture 47110815</title>"));
		assertTrue(result.contains("N° <strong>47110815</strong>"));
		assertTrue(result.contains("Vendeur"));
		assertTrue(result.contains("Lignes de facture"));
		assertTrue(result.contains("Ventilation de la TVA"));
		assertTrue(result.contains("Montant à payer"));
		assertTrue(result.contains("850,00"));
		assertTrue(result.contains("15/11/2024"));
		assertTrue(result.contains(versionLine("Visualisation Mustang version")));
		assertTrue(result.contains("Aucune responsabilité n'est assumée quant à l'exactitude ou l'exhaustivité de cette visualisation."));
		assertFalse(result.contains("Verkäufer"));
	}

	private String visualizeCII(String inputFilename, Language lang) {
		File CIIinputFile = getResourceAsFile(inputFilename);
		String result = null;
		try {
			ZUGFeRDVisualizer zvi = new ZUGFeRDVisualizer();
			result = zvi.visualize(CIIinputFile.getAbsolutePath(), lang);
			Files.writeString(Paths.get("./target/testout-extended-" + lang.name().toLowerCase() + ".html"), result);
		} catch (UnsupportedOperationException e) {
			fail("UnsupportedOperationException should not happen: " + e.getMessage());
		} catch (IllegalArgumentException e) {
			fail("IllegalArgumentException should not happen: " + e.getMessage());
		} catch (TransformerException e) {
			fail("TransformerException should not happen: " + e.getMessage());
		} catch (IOException e) {
			fail("IOException should not happen: " + e.getMessage());
		}
		assertNotNull(result);
		return result;
	}

	@Test
	public void testCIIVisualizationMultiplePaymentMeansBIC() {
		File CIIinputFile = getResourceAsFile("multiple-payment-means.cii.xml");
		String result = null;
		try {
			ZUGFeRDVisualizer zvi = new ZUGFeRDVisualizer();
			result = zvi.visualize(CIIinputFile.getAbsolutePath(), Language.EN);
		} catch (UnsupportedOperationException e) {
			fail("UnsupportedOperationException should not happen: " + e.getMessage());
		} catch (IllegalArgumentException e) {
			fail("IllegalArgumentException should not happen: " + e.getMessage());
		} catch (TransformerException e) {
			fail("TransformerException should not happen: " + e.getMessage());
		} catch (IOException e) {
			fail("IOException should not happen: " + e.getMessage());
		}

		assertNotNull(result);
		// regression for https://github.com/ZUGFeRD/mustangproject/issues/987:
		// BICs from other payment means must not be concatenated onto this one
		assertFalse(result.contains("COBADEFF760;HYVEDEMM419"));
		assertFalse(result.contains("HYVEDEMM419;OBKLDEMXXXX"));
		assertFalse(result.contains("OBKLDEMXXXX;SOLADEST600"));
		// each BIC must still be present, paired with its own IBAN
		assertTrue(result.contains("COBADEFF760"));
		assertTrue(result.contains("HYVEDEMM419"));
		assertTrue(result.contains("OBKLDEMXXXX"));
		assertTrue(result.contains("SOLADEST600"));
	}

	@Test
	public void testCIIVisualizationEmptyTaxPointDate() {
		// regression for https://github.com/ZUGFeRD/mustangproject/issues/727:
		// an empty TaxPointDate DateString (BT-7) must not abort the visualization
		String result = visualizeCII("cii/empty-tax-point-date.cii.xml");

		assertNotNull(result);
		assertFalse(result.contains("ILLEGAL DATE FORMAT"));
		assertTrue(result.contains("<span class=\"bt\">BT-7</span>"));
	}

	@Test
	public void testCIIVisualizationTaxPointDate() {
		String result = visualizeCII("cii/02.03a-INVOICE_uncefact.xml");

		assertNotNull(result);
		assertTrue(result.contains("13.04.2018<span class=\"bt\">BT-7</span>"));
	}

	private String visualizeCII(String resourceName) {
		File CIIinputFile = getResourceAsFile(resourceName);
		String result = null;
		try {
			ZUGFeRDVisualizer zvi = new ZUGFeRDVisualizer();
			result = zvi.visualize(CIIinputFile.getAbsolutePath(), Language.DE);
		} catch (TransformerException e) {
			fail("TransformerException should not happen: " + e.getMessage());
		} catch (IOException e) {
			fail("IOException should not happen: " + e.getMessage());
		}
		return result;
	}

	@Test
	public void testUBLCreditNoteVisualizationBasic() {
		this.runZUGFeRDVisualization(new ZUGFeRDVisualizer(), "ubl-creditnote.xml", "factur-x-vis-ubl-creditnote.en.html", Language.EN);
	}

	@Test
	public void testUBLVisualizationBasic() {
		this.runZUGFeRDVisualization(new ZUGFeRDVisualizer(), "ubl/01.01a-INVOICE.ubl.xml", "factur-x-vis-ubl.en.html", Language.EN);
	}

	@Test
	public void testVisualizationSameInstance() {
		ZUGFeRDVisualizer zvi = new ZUGFeRDVisualizer();
		this.runZUGFeRDVisualization(zvi, "ubl-creditnote.xml", "factur-x-vis-ubl-creditnote.en.html", Language.EN);
		this.runZUGFeRDVisualization(zvi, "ubl/01.01a-INVOICE.ubl.xml", "factur-x-vis-ubl.en.html", Language.EN);
		this.runZUGFeRDVisualization(zvi, "factur-x.xml", "factur-x-vis.fr.html", Language.FR);
	}

	private void runZUGFeRDVisualization(ZUGFeRDVisualizer zvi, String inputFilename, String resultFileName, Language lang) {
		File inputFile = getResourceAsFile(inputFilename);

		String expected = null;
		String result = null;
		try {
			result = zvi.visualize(inputFile.getAbsolutePath(), lang);
			Files.write(Paths.get("./target/testout-" + resultFileName), result.getBytes(StandardCharsets.UTF_8));

			File expectedResult = getResourceAsFile(resultFileName);
			expected = Files.readString(expectedResult.toPath());

			/* remove file endings so that tests can also pass after checking
			   out from git with arbitrary options (which may include CSRF changes).
			   The expected files contain a placeholder for the Mustang version, which
			   the visualization writes into the footer and the generator meta tag.
			 */
			assertEquals(expected.replace("\r", "")
					.replace("\n", "")
					.replace("\t", "")
					.replace(" ", ""), result.replace(Version.VERSION, MUSTANG_VERSION_PLACEHOLDER)
					.replace("\r", "")
					.replace("\n", "")
					.replace("\t", "")
					.replace(" ", ""));
		} catch (UnsupportedOperationException e) {
			fail("UnsupportedOperationException should not happen: " + e.getMessage());
		} catch (IllegalArgumentException e) {
			fail("IllegalArgumentException should not happen: " + e.getMessage());
		} catch (TransformerException e) {
			fail("TransformerException should not happen: " + e.getMessage());
		} catch (IOException e) {
			fail("IOException should not happen: " + e.getMessage());
		}

		assertNotNull(result);
	}


	@Test
	public void testPDFVisualizationCII() {
		File CIIinputFile = getResourceAsFile("cii/01.01a-INVOICE.cii.xml");

		try {
			ZUGFeRDVisualizer zvi = new ZUGFeRDVisualizer();
			zvi.toPDF(CIIinputFile.getAbsolutePath(), TARGET_PDF_CII);
		} catch (UnsupportedOperationException e) {
			fail("UnsupportedOperationException should not happen: " + e.getMessage());
		} catch (IllegalArgumentException e) {
			fail("IllegalArgumentException should not happen: " + e.getMessage());
		}

		try {
			assertTrue(ByteArraySearcher.startsWith(Files.readAllBytes(Paths.get(TARGET_PDF_CII)), new byte[]{'%', 'P', 'D', 'F'}));
			assertTrue(ByteArraySearcher.contains(Files.readAllBytes(Paths.get(TARGET_PDF_CII)), "<rdf:li>de</rdf:li>".getBytes()));
		} catch (IOException e) {
			fail("IOException should not occur");
		}
	}

	@Test
	public void testPDFVisualizationCIIEnglish() {
		File CIIinputFile = getResourceAsFile("cii/01.01a-INVOICE.cii.xml");

		try {
			ZUGFeRDVisualizer zvi = new ZUGFeRDVisualizer();
			zvi.toPDF(CIIinputFile.getAbsolutePath(), TARGET_PDF_CII, Language.EN);
		} catch (UnsupportedOperationException e) {
			fail("UnsupportedOperationException should not happen: " + e.getMessage());
		} catch (IllegalArgumentException e) {
			fail("IllegalArgumentException should not happen: " + e.getMessage());
		}

		try {
			assertTrue(ByteArraySearcher.startsWith(Files.readAllBytes(Paths.get(TARGET_PDF_CII)), new byte[]{'%', 'P', 'D', 'F'}));
			assertTrue(ByteArraySearcher.contains(Files.readAllBytes(Paths.get(TARGET_PDF_CII)), "<rdf:li>en</rdf:li>".getBytes()));
		} catch (IOException e) {
			fail("IOException should not occur");
		}
	}

	@Test
	public void testPDFVisualizationCIIFromXMLString() throws IOException {
		// the XML content (not a filename) is passed, it must not be mistaken for a PDF filename
		File CIIinputFile = getResourceAsFile("cii/01.01a-INVOICE.cii.xml");
		String xml = Files.readString(CIIinputFile.toPath());

		byte[] pdf = new ZUGFeRDVisualizer().toPDF(xml, Language.EN);

		assertNotNull(pdf);
		assertTrue(ByteArraySearcher.startsWith(pdf, new byte[]{'%', 'P', 'D', 'F'}));
		assertTrue(ByteArraySearcher.contains(pdf, "<rdf:li>en</rdf:li>".getBytes()));
	}

	@Test
	public void testHTMLVisualizationShowBT() throws IOException, TransformerException {
		String source = getResourceAsFile("Extended_fremdwaehrung.xml").getAbsolutePath();

		String withoutBT = new ZUGFeRDVisualizer().visualize(source, Language.DE);
		String withBT = new ZUGFeRDVisualizer().setShowBTs(true).visualize(source, Language.DE);

		// the HTML always contains the BT/BG IDs (e.g. BT-1 next to the invoice number), showBT only
		// pre-selects the switch which makes them visible
		for (String html : new String[]{withoutBT, withBT}) {
			assertNotNull(html);
			assertTrue(html.contains("<strong>47110815</strong><span class=\"bt\">BT-1</span>"));
		}
		assertTrue(withBT.contains("id=\"zv-bt\" class=\"bt-cb\" checked"));
		assertFalse(withoutBT.contains("id=\"zv-bt\" class=\"bt-cb\" checked"));
		assertTrue(withoutBT.contains("<input type=\"checkbox\" id=\"zv-bt\" class=\"bt-cb\">"));
	}

	@Test
	public void testPDFVisualizationShowBT() throws IOException {
		String xml = Files.readString(getResourceAsFile("Extended_fremdwaehrung.xml").toPath());

		String withoutBT = pdfText(new ZUGFeRDVisualizer().toPDF(xml, Language.DE));
		String withBT = pdfText(new ZUGFeRDVisualizer().setShowBTs(true).toPDF(xml, Language.DE));

		// the invoice number is shown in both cases, the BT/BG IDs only with showBT
		assertTrue(withoutBT.contains("47110815"));
		assertTrue(withBT.contains("47110815"));
		assertFalse(withoutBT.contains("BT-1"));
		assertFalse(withoutBT.contains("BG-"));
		assertTrue(withBT.contains("BT-1"));
		assertTrue(withBT.contains("BG-4"));
	}

	private static String pdfText(byte[] pdf) throws IOException {
		assertNotNull(pdf);
		assertTrue(ByteArraySearcher.startsWith(pdf, new byte[]{'%', 'P', 'D', 'F'}));
		try (PDDocument doc = Loader.loadPDF(pdf)) {
			return new PDFTextStripper().getText(doc);
		}
	}

	@Test
	public void testPDFVisualizationCIIFrench() {
		File CIIinputFile = getResourceAsFile("cii/01.01a-INVOICE.cii.xml");

		try {
			ZUGFeRDVisualizer zvi = new ZUGFeRDVisualizer();
			zvi.toPDF(CIIinputFile.getAbsolutePath(), TARGET_PDF_CII, Language.FR);
		} catch (UnsupportedOperationException e) {
			fail("UnsupportedOperationException should not happen: " + e.getMessage());
		} catch (IllegalArgumentException e) {
			fail("IllegalArgumentException should not happen: " + e.getMessage());
		}

		try {
			assertTrue(ByteArraySearcher.startsWith(Files.readAllBytes(Paths.get(TARGET_PDF_CII)), new byte[]{'%', 'P', 'D', 'F'}));
			assertTrue(ByteArraySearcher.contains(Files.readAllBytes(Paths.get(TARGET_PDF_CII)), "<rdf:li>fr</rdf:li>".getBytes()));
		} catch (IOException e) {
			fail("IOException should not occur");
		}
	}

	@Test
	public void testPDFVisualizationUBL() {
		File UBLinputFile = getResourceAsFile("ubl/01.01a-INVOICE.ubl.xml");

		// the writing part
		try {
			ZUGFeRDVisualizer zvi = new ZUGFeRDVisualizer();
			zvi.toPDF(UBLinputFile.getAbsolutePath(), TARGET_PDF_UBL);
		} catch (UnsupportedOperationException e) {
			fail("UnsupportedOperationException should not happen: " + e.getMessage());
		} catch (IllegalArgumentException e) {
			fail("IllegalArgumentException should not happen: " + e.getMessage());
		}


		try {
			assertTrue(ByteArraySearcher.startsWith(Files.readAllBytes(Paths.get(TARGET_PDF_UBL)), new byte[]{'%', 'P', 'D', 'F'}));
		} catch (IOException e) {
			fail("IOException should not occur");
		}
	}

	@Test
	public void testPDFVisualizationUBLCreditNote() {

		File UBLcreditNoteinputFile = getResourceAsFile("ubl/UBL-CreditNote-2.1-Example.ubl.xml");

		// the writing part
		try {
			ZUGFeRDVisualizer zvi = new ZUGFeRDVisualizer();
			zvi.toPDF(UBLcreditNoteinputFile.getAbsolutePath(), TARGET_PDF_UBL_CREDIT_NOTE);
		} catch (UnsupportedOperationException e) {
			fail("UnsupportedOperationException should not happen: " + e.getMessage());
		} catch (IllegalArgumentException e) {
			fail("IllegalArgumentException should not happen: " + e.getMessage());
		}


		try {
			assertTrue(ByteArraySearcher.startsWith(Files.readAllBytes(Paths.get(TARGET_PDF_UBL_CREDIT_NOTE)), new byte[]{'%', 'P', 'D', 'F'}));
		} catch (IOException e) {
			fail("IOException should not occur");
		}
	}

	/**
	 * a UBL credit note is headed as such and shows the country names in the requested language,
	 * like the CII visualization
	 */
	@Test
	public void testPDFVisualizationUBLCreditNoteLocalized() throws IOException {
		String xml = Files.readString(getResourceAsFile("ubl/UBL-CreditNote-2.1-Example.ubl.xml").toPath());
		// BT-3, which the example lacks
		String creditNote = xml.replaceFirst("<cbc:Note ", "<cbc:CreditNoteTypeCode>381</cbc:CreditNoteTypeCode><cbc:Note ");
		assertFalse(creditNote.equals(xml), "BT-3 not added to the test credit note");

		// PDFBox may extract a gap in the text as several spaces
		String fr = pdfText(new ZUGFeRDVisualizer().toPDF(creditNote, Language.FR)).replaceAll("\\s+", " ");
		assertTrue(fr.contains("Données de l'avoir électronique"), "credit note heading");
		assertTrue(fr.contains("DK (Danemark)"), "French country name");
		assertTrue(fr.contains("BE (Belgique)"), "French country name");
		assertFalse(fr.contains("Données de la facture électronique"));
		assertFalse(fr.contains("Dänemark"));
		assertFalse(fr.contains("Belgien"));

		String en = pdfText(new ZUGFeRDVisualizer().toPDF(creditNote, Language.EN)).replaceAll("\\s+", " ");
		assertTrue(en.contains("DK (Denmark)"), "English country name");
		assertTrue(en.contains("BE (Belgium)"), "English country name");
		assertFalse(en.contains("Dänemark"));

		String de = pdfText(new ZUGFeRDVisualizer().toPDF(creditNote, Language.DE)).replaceAll("\\s+", " ");
		// the heading font draws "ft" as a ligature, which is not extracted as text
		assertTrue(de.contains("Daten der E-Gutschri"), "credit note heading");
		assertFalse(de.contains("Daten der E-Rechnung"));
		assertTrue(de.contains("DK (Dänemark)"), "German country name");
		assertTrue(de.contains("BE (Belgien)"), "German country name");
	}

	@Test
	public void testPDFVisualizationUBLInvoiceFrench() throws IOException {
		String xml = Files.readString(getResourceAsFile("ubl/01.01a-INVOICE.ubl.xml").toPath());

		String fr = pdfText(new ZUGFeRDVisualizer().toPDF(xml, Language.FR)).replaceAll("\\s+", " ");
		// an invoice (380) keeps the invoice heading
		assertTrue(fr.contains("Données de la facture électronique"));
		assertTrue(fr.contains("DE (Allemagne)"), "French country name");
		assertFalse(fr.contains("Deutschland"));
	}

	/**
	 * quantities and unit prices in the PDF of a UBL invoice use the number format of the language,
	 * quantities keep their decimals, unit prices have at least two (#875)
	 */
	@Test
	public void testPDFVisualizationUBLNumberFormat() throws IOException {
		String xml = Files.readString(getResourceAsFile("ubl/01.01a-INVOICE.ubl.xml").toPath())
			.replaceFirst(">1</cbc:InvoicedQuantity>", ">4.0000</cbc:InvoicedQuantity>")
			.replaceFirst(">1</cbc:InvoicedQuantity>", ">1234.5</cbc:InvoicedQuantity>")
			.replace(">288.79</cbc:PriceAmount>", ">550</cbc:PriceAmount><cbc:BaseQuantity unitCode=\"XPP\">2.5000</cbc:BaseQuantity>")
			.replace(">26.07</cbc:PriceAmount>", ">0.12345</cbc:PriceAmount>");

		String de = pdfText(new ZUGFeRDVisualizer().toPDF(xml, Language.DE)).replaceAll("\\s+", " ");
		assertTrue(de.contains("Menge 4,0000 Einheit"), de);
		assertTrue(de.contains("Menge 1.234,5 Einheit"), de);
		assertTrue(de.contains("Preis pro Einheit (netto) 550,00 "), de);
		assertTrue(de.contains("Preis pro Einheit (netto) 0,12345 "), de);
		assertTrue(de.contains("Basismenge zum Artikelpreis: 2,5000 "), de);

		String en = pdfText(new ZUGFeRDVisualizer().toPDF(xml, Language.EN)).replaceAll("\\s+", " ");
		assertTrue(en.contains("Quantity 4.0000 Unit"), en);
		assertTrue(en.contains("Quantity 1,234.5 Unit"), en);
		assertTrue(en.contains(" 550.00 "), en);
	}

	@Test
	public void testPDFVisualizationSameInstance() {
		File UBLcreditNoteinputFile = getResourceAsFile("ubl/UBL-CreditNote-2.1-Example.ubl.xml");
		File UBLinputFile = getResourceAsFile("ubl/01.01a-INVOICE.ubl.xml");
		File CIIinputFile = getResourceAsFile("cii/01.01a-INVOICE.cii.xml");

		// the writing part
		try {
			ZUGFeRDVisualizer zvi = new ZUGFeRDVisualizer();
			zvi.toPDF(UBLcreditNoteinputFile.getAbsolutePath(), TARGET_PDF_UBL_CREDIT_NOTE, Language.DE);
			zvi.toPDF(UBLinputFile.getAbsolutePath(), TARGET_PDF_UBL, Language.EN);
			zvi.toPDF(CIIinputFile.getAbsolutePath(), TARGET_PDF_CII, Language.FR);
		} catch (UnsupportedOperationException e) {
			fail("UnsupportedOperationException should not happen: " + e.getMessage());
		} catch (IllegalArgumentException e) {
			fail("IllegalArgumentException should not happen: " + e.getMessage());
		}


		try {
			assertTrue(ByteArraySearcher.startsWith(Files.readAllBytes(Paths.get(TARGET_PDF_UBL_CREDIT_NOTE)), new byte[]{'%', 'P', 'D', 'F'}));
			assertTrue(ByteArraySearcher.contains(Files.readAllBytes(Paths.get(TARGET_PDF_UBL_CREDIT_NOTE)), "<rdf:li>de</rdf:li>".getBytes()));

			assertTrue(ByteArraySearcher.startsWith(Files.readAllBytes(Paths.get(TARGET_PDF_UBL)), new byte[]{'%', 'P', 'D', 'F'}));
			assertTrue(ByteArraySearcher.contains(Files.readAllBytes(Paths.get(TARGET_PDF_UBL)), "<rdf:li>en</rdf:li>".getBytes()));

			assertTrue(ByteArraySearcher.startsWith(Files.readAllBytes(Paths.get(TARGET_PDF_CII)), new byte[]{'%', 'P', 'D', 'F'}));
			assertTrue(ByteArraySearcher.contains(Files.readAllBytes(Paths.get(TARGET_PDF_CII)), "<rdf:li>fr</rdf:li>".getBytes()));
		} catch (IOException e) {
			fail("IOException should not occur");
		}
	}

	@Test
	public void testPDFVisualizationCIIEmptyTaxPointDate() {
		// regression for https://github.com/ZUGFeRD/mustangproject/issues/727:
		// with an empty TaxPointDate DateString, toPDF must still write a complete PDF
		File CIIinputFile = getResourceAsFile("cii/empty-tax-point-date.cii.xml");

		ZUGFeRDVisualizer zvi = new ZUGFeRDVisualizer();
		zvi.toPDF(CIIinputFile.getAbsolutePath(), TARGET_PDF_CII_EMPTY_TAX_POINT_DATE);

		try {
			byte[] pdf = Files.readAllBytes(Paths.get(TARGET_PDF_CII_EMPTY_TAX_POINT_DATE));
			assertTrue(ByteArraySearcher.startsWith(pdf, new byte[]{'%', 'P', 'D', 'F'}));
			assertTrue(ByteArraySearcher.contains(pdf, "%%EOF".getBytes()));
		} catch (IOException e) {
			fail("IOException should not occur");
		}
	}

}
