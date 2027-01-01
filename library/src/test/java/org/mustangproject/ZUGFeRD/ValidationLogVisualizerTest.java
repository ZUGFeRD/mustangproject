package org.mustangproject.ZUGFeRD;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.mustangproject.ZUGFeRD.ValidationLogVisualizer.Language;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** the PDF rendering of the validation report in all languages */
public class ValidationLogVisualizerTest {

	@Test
	public void testGermanIsDefault() throws Exception {
		String report = resource("/validation-report.xml");
		String text = text(new ValidationLogVisualizer().toPDF(report));
		assertEquals(text(new ValidationLogVisualizer().toPDF(report, Language.DE)), text);
		assertContains(text, "Prüfbericht", "Angaben zur Prüfanwendung", "Das ZUGFeRD-PDF ist nicht valide.", "Das XML ist valide.",
			"Es wird empfohlen, das Dokument zurückzuweisen.", "Ausgeführte Regeln: 42", "Fehler", "Warnung", "Hinweis",
			"(und 2 weitere fehlerhafte Stellen)", "(und 1 weitere fehlerhafte Stelle)");
	}

	@Test
	public void testEnglish() throws Exception {
		String text = text(new ValidationLogVisualizer().toPDF(resource("/validation-report.xml"), Language.EN));
		assertContains(text, "Validation report", "Validation software", "The ZUGFeRD PDF is not valid.", "The XML is valid.",
			"It is recommended to reject the document.", "Rules executed: 42", "Error", "Warning", "Notice",
			"(and 2 more locations with errors)", "(and 1 more location with an error)");
		assertFalse(text.contains("Prüf"));
		assertFalse(text.contains("Fehler"));
	}

	@Test
	public void testFrench() throws Exception {
		Path pdf = Paths.get("target/testout-validation-report.fr.pdf");
		new ValidationLogVisualizer().toPDF(resource("/validation-report.xml"), pdf.toString(), Language.FR);
		String text = text(Files.readAllBytes(pdf));
		assertContains(text, "Rapport de validation", "Logiciel de validation", "Le PDF ZUGFeRD n'est pas valide.", "Le XML est valide.",
			"Il est recommandé de rejeter le document.", "Règles exécutées : 42", "Erreur", "Alerte", "Remarque",
			"(et 2 autres emplacements en erreur)", "(et 1 autre emplacement en erreur)");
		assertFalse(text.contains("Prüf"));
		assertFalse(text.contains("Fehler"));
	}

	/** the rule IDs are listed in the column "Code" */
	@Test
	public void testRuleIDs() throws Exception {
		String fo = new ValidationLogVisualizer().toFOP(resource("/validation-report.xml")).replace("\u200b", "");
		assertTrue(Pattern.compile(">\\s*BR-02\\s*</fo:block>").matcher(fo).find());
		assertTrue(Pattern.compile(">\\s*PEPPOL-EN16931-R008\\s*</fo:block>").matcher(fo).find());
	}

	/** messages wrap between words, only a word that is too long for a line may be broken */
	@Test
	public void testMessageWraps() throws Exception {
		String words = "The recommended electronic address of the seller should be provided either as an identifier or together with the country code";
		String longWord = "urn:cen.eu:en16931:2017#conformant#urn:factur-x.eu:1p0:extended:and:some:more:characters:to:exceed:the:line";
		String report = resource("/validation-report.xml").replace("Just a hint", words + " " + longWord);

		String fo = new ValidationLogVisualizer().toFOP(report);
		assertTrue(fo.contains(words));
		assertTrue(fo.contains("u\u200br\u200bn\u200b:"));

		try (PDDocument doc = Loader.loadPDF(new ValidationLogVisualizer().toPDF(report))) {
			Set<String> printed = new HashSet<>(Arrays.asList(new PDFTextStripper().getText(doc).split("\\s+")));
			for (String word : words.split(" ")) {
				assertTrue(printed.contains(word), "\"" + word + "\" is broken");
			}
			assertFalse(printed.contains(longWord));
		}
	}

	/** FOP only logs a missing or broken image, so check that the logo is really drawn in the upper right corner */
	@Test
	public void testLogo() throws Exception {
		try (PDDocument doc = Loader.loadPDF(new ValidationLogVisualizer().toPDF(resource("/validation-report.xml")))) {
			// 1 pixel per point, A4 is 595 pixels wide
			BufferedImage page = new PDFRenderer(doc).renderImage(0);
			int drawn = 0;
			for (int x = 480; x < 575; x++) {
				for (int y = 50; y < 100; y++) {
					if ((page.getRGB(x, y) & 0xffffff) != 0xffffff) {
						drawn++;
					}
				}
			}
			assertTrue(drawn > 500, "only " + drawn + " pixels drawn");
		}
	}

	/** every text used has to exist in every language, a missing one would silently be empty */
	@Test
	public void testAllTextsTranslated() throws Exception {
		String xsl = resource("/stylesheets/result-pdf.xsl");
		DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
		dbf.setNamespaceAware(true);
		NodeList texts = dbf.newDocumentBuilder().parse(new ByteArrayInputStream(xsl.getBytes(StandardCharsets.UTF_8)))
			.getElementsByTagNameNS("*", "text");

		Set<String> keys = new HashSet<>();
		for (int i = 0; i < texts.getLength(); i++) {
			Element text = (Element) texts.item(i);
			if (text.getNamespaceURI() != null) {
				continue; // xsl:text
			}
			String key = text.getAttribute("key");
			assertTrue(keys.add(key), "duplicate " + key);
			for (Language lang : Language.values()) {
				assertFalse(text.getAttribute(lang.name().toLowerCase(Locale.ROOT)).isBlank(), key + " " + lang);
			}
		}

		Matcher used = Pattern.compile("report:text\\('([^']+)'\\)").matcher(xsl);
		int count = 0;
		while (used.find()) {
			count++;
			assertTrue(keys.contains(used.group(1)), "undefined text " + used.group(1));
		}
		assertTrue(count > 25, "only " + count + " texts used");
	}

	private String resource(String name) throws IOException {
		try (InputStream is = getClass().getResourceAsStream(name)) {
			return new String(is.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	/** @return the text of the PDF with normalized white space, U+E000 is the ligature ft of the embedded font */
	private static String text(byte[] pdf) throws IOException {
		try (PDDocument doc = Loader.loadPDF(pdf)) {
			return new PDFTextStripper().getText(doc).replace("\u200b", "").replace("\ue000", "ft").replaceAll("[\\s\\u00a0]+", " ");
		}
	}

	private static void assertContains(String text, String... expected) {
		for (String s : expected) {
			assertTrue(text.contains(s), "\"" + s + "\" missing in: " + text);
		}
	}
}
