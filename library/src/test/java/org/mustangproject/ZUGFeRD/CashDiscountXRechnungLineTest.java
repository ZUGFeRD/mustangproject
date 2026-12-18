package org.mustangproject.ZUGFeRD;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mustangproject.BankDetails;
import org.mustangproject.CII.CIIToUBL;
import org.mustangproject.CashDiscount;
import org.mustangproject.Contact;
import org.mustangproject.Invoice;
import org.mustangproject.Item;
import org.mustangproject.Product;
import org.mustangproject.TradeParty;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPathFactory;
import java.io.File;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BR-DE-18: in the payment terms (BT-20) of an XRechnung every #SKONTO# entry starts with a # and ends with a line
 * break. A free text that comes before the cash discounts must not end up on the same line as the first one.
 */
public class CashDiscountXRechnungLineTest {

	/**
	 * XR-SKONTO-REGEX of BR-DE-18, see XRechnung-CII-validation.xsl in the validator
	 */
	private static final String XR_SKONTO_REGEX =
		"(^|\\r?\\n)#(SKONTO)#TAGE=([0-9]+#PROZENT=[0-9]+\\.[0-9]{2})(#BASISBETRAG=-?[0-9]+\\.[0-9]{2})?#$";

	private static final String DESCRIPTION_XPATH = "string(//*[local-name()='SpecifiedTradePaymentTerms']/*[local-name()='Description'])";

	private static final String FREE_TEXT = "Zahlbar innerhalb von 30 Tagen";

	private static final Date DATE = new Date(1770000000000L); // 2026-02-02

	@TempDir
	Path tempDir;

	/** 1000.00 net + 19% VAT = 1190.00 due */
	private static Invoice createInvoice() {
		return new Invoice().setNumber("SKONTO-2").setReferenceNumber("991-01484-64")
			.setIssueDate(DATE).setDueDate(DATE).setDeliveryDate(DATE)
			.setSender(new TradeParty("Seller", "Street 1", "55232", "Town", "DE").setEmail("seller@example.com")
				.addTaxID("4711").addVATID("DE123456789").setContact(new Contact("Jane Doe", "+49 123", "jane@example.com"))
				.addBankDetails(new BankDetails("DE12500105170648489890", "COBADEFXXX")))
			.setRecipient(new TradeParty("Buyer", "Street 2", "55232", "Town", "DE").setEmail("buyer@example.com"))
			.addItem(new Item(new Product("Goods", "", "C62", new BigDecimal(19)), new BigDecimal("1000"), BigDecimal.ONE));
	}

	private static String generateXRechnung(Invoice invoice) {
		ZUGFeRD2PullProvider zf2p = new ZUGFeRD2PullProvider();
		zf2p.setProfile(Profiles.getByName("XRechnung"));
		zf2p.generateXML(invoice);
		return new String(zf2p.getXML(), StandardCharsets.UTF_8);
	}

	private static Invoice parse(String xml) throws Exception {
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.fromXML(xml);
		return zii.extractInvoice();
	}

	private static String description(String xml) throws Exception {
		DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
		factory.setNamespaceAware(true);
		Document document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
		return XPathFactory.newInstance().newXPath().evaluate(DESCRIPTION_XPATH, document);
	}

	/**
	 * every #SKONTO# entry starts a line, and every line starting with # matches the BR-DE-18 pattern
	 */
	private static void assertSkontoLines(String description) {
		int index = description.indexOf("#SKONTO#");
		while (index >= 0) {
			assertTrue(index == 0 || description.charAt(index - 1) == '\n', "#SKONTO# does not start a line: " + description);
			index = description.indexOf("#SKONTO#", index + 1);
		}
		for (String line : description.split("\\r?\\n")) {
			if (line.trim().startsWith("#")) {
				assertTrue(line.trim().matches(XR_SKONTO_REGEX), line);
			}
		}
	}

	private static void assertDiscount(CashDiscount actual, int days, String percent) {
		assertEquals(Integer.valueOf(days), actual.getDays());
		assertEquals(new BigDecimal(percent), actual.getPercent());
	}

	@Test
	public void testFreeTextIsFollowedByLineBreak() throws Exception {
		String xml = generateXRechnung(createInvoice().setPaymentTermDescription(FREE_TEXT)
			.addCashDiscount(new CashDiscount(new BigDecimal("2"), 14)));

		assertEquals("Zahlbar innerhalb von 30 Tagen\n#SKONTO#TAGE=14#PROZENT=2.00#\n", description(xml));
		assertSkontoLines(description(xml));

		CashDiscount[] imported = parse(xml).getCashDiscounts();
		assertEquals(1, imported.length);
		assertDiscount(imported[0], 14, "2.00");
	}

	@Test
	public void testBasisAmountAfterFreeText() throws Exception {
		String xml = generateXRechnung(createInvoice().setPaymentTermDescription(FREE_TEXT)
			.addCashDiscount(new CashDiscount(new BigDecimal("2"), 14).setBasisAmount(new BigDecimal("595.00"))));

		assertEquals("Zahlbar innerhalb von 30 Tagen\n#SKONTO#TAGE=14#PROZENT=2.00#BASISBETRAG=595.00#\n", description(xml));

		CashDiscount[] imported = parse(xml).getCashDiscounts();
		assertEquals(1, imported.length);
		// 2% of 595.00, not of the 1190.00 due
		assertEquals(new BigDecimal("11.90"), imported[0].getActualAmount());
	}

	@Test
	public void testTwoCashDiscountsAfterFreeText() throws Exception {
		String xml = generateXRechnung(createInvoice().setPaymentTermDescription(FREE_TEXT)
			.addCashDiscount(new CashDiscount(new BigDecimal("3"), 7))
			.addCashDiscount(new CashDiscount(new BigDecimal("2"), 14)));

		assertEquals("Zahlbar innerhalb von 30 Tagen\n#SKONTO#TAGE=7#PROZENT=3.00#\n#SKONTO#TAGE=14#PROZENT=2.00#\n", description(xml));
		assertSkontoLines(description(xml));

		CashDiscount[] imported = parse(xml).getCashDiscounts();
		assertEquals(2, imported.length);
		assertDiscount(imported[0], 7, "3.00");
		assertDiscount(imported[1], 14, "2.00");
	}

	/**
	 * no empty line if the free text already ends with a line break
	 */
	@Test
	public void testFreeTextEndingWithLineBreak() throws Exception {
		String xml = generateXRechnung(createInvoice().setPaymentTermDescription(FREE_TEXT + "\n")
			.addCashDiscount(new CashDiscount(new BigDecimal("2"), 14)));

		assertEquals("Zahlbar innerhalb von 30 Tagen\n#SKONTO#TAGE=14#PROZENT=2.00#\n", description(xml));
	}

	/**
	 * without a free text the Skonto line still comes first, with no line break before it
	 */
	@Test
	public void testWithoutFreeText() throws Exception {
		String withoutText = generateXRechnung(createInvoice().addCashDiscount(new CashDiscount(new BigDecimal("2"), 14)));
		assertEquals("#SKONTO#TAGE=14#PROZENT=2.00#\n", description(withoutText));

		String emptyText = generateXRechnung(createInvoice().setPaymentTermDescription("")
			.addCashDiscount(new CashDiscount(new BigDecimal("2"), 14)));
		assertEquals("#SKONTO#TAGE=14#PROZENT=2.00#\n", description(emptyText));
	}

	/**
	 * a #SKONTO# text inside the free text is not a cash discount line, so the cash discount is still written on its own line
	 */
	@Test
	public void testSkontoInsideFreeTextIsWrittenOnItsOwnLine() throws Exception {
		String xml = generateXRechnung(createInvoice().setPaymentTermDescription("Zahlbar innerhalb von 30 Tagen#SKONTO#TAGE=14#PROZENT=2.00#")
			.addCashDiscount(new CashDiscount(new BigDecimal("2"), 14)));

		assertEquals("Zahlbar innerhalb von 30 Tagen#SKONTO#TAGE=14#PROZENT=2.00#\n#SKONTO#TAGE=14#PROZENT=2.00#\n", description(xml));
		assertEquals(1, parse(xml).getCashDiscounts().length);
	}

	/**
	 * control: the text as it was written before, without the line break, is not read as a cash discount
	 */
	@Test
	public void testSkontoOnTheLineOfTheFreeTextIsNotRead() throws Exception {
		String xml = generateXRechnung(createInvoice().setPaymentTermDescription("Zahlbar innerhalb von 30 Tagen#SKONTO#TAGE=14#PROZENT=2.00#\n"));

		assertEquals("Zahlbar innerhalb von 30 Tagen#SKONTO#TAGE=14#PROZENT=2.00#\n", description(xml));
		assertEquals(0, parse(xml).getCashDiscounts().length);
	}

	/**
	 * two equal cash discounts on a new invoice are written as they were before, one line each
	 */
	@Test
	public void testEqualCashDiscountsAreAllWritten() throws Exception {
		String xml = generateXRechnung(createInvoice()
			.addCashDiscount(new CashDiscount(new BigDecimal("2"), 14))
			.addCashDiscount(new CashDiscount(new BigDecimal("2"), 14)));

		assertEquals("#SKONTO#TAGE=14#PROZENT=2.00#\n#SKONTO#TAGE=14#PROZENT=2.00#\n", description(xml));
	}

	/**
	 * An invoice imported from CII has its payment terms text as it was, so writing it again gives the same text.
	 */
	@Test
	public void testCIIRoundTrip() throws Exception {
		String expected = "Zahlbar innerhalb von 30 Tagen\n#SKONTO#TAGE=14#PROZENT=2.00#BASISBETRAG=595.00#\n";
		String xml = generateXRechnung(createInvoice().setPaymentTermDescription(FREE_TEXT)
			.addCashDiscount(new CashDiscount(new BigDecimal("2"), 14).setBasisAmount(new BigDecimal("595.00"))));

		for (int round = 1; round <= 2; round++) {
			Invoice imported = parse(xml);
			assertEquals(1, imported.getCashDiscounts().length, "round " + round);
			assertEquals(new BigDecimal("11.90"), imported.getCashDiscounts()[0].getActualAmount(), "round " + round);
			xml = generateXRechnung(imported);
			assertEquals(expected, description(xml), "round " + round);
		}
	}

	/**
	 * An invoice imported from UBL keeps the #SKONTO# lines in its payment terms text and has them as cash discounts.
	 * Writing it as XRechnung again must not write each line twice, or every further round trip adds a discount.
	 * The text with a line break at its end was already read correctly before, so it shows the repeated line alone.
	 */
	@ParameterizedTest
	@ValueSource(strings = {FREE_TEXT, FREE_TEXT + "\n"})
	public void testUBLRoundTripDoesNotRepeatSkontoLine(String freeText) throws Exception {
		String expected = "Zahlbar innerhalb von 30 Tagen\n#SKONTO#TAGE=14#PROZENT=2.00#BASISBETRAG=595.00#\n";
		String xml = generateXRechnung(createInvoice().setPaymentTermDescription(freeText)
			.addCashDiscount(new CashDiscount(new BigDecimal("2"), 14).setBasisAmount(new BigDecimal("595.00"))));
		assertEquals(expected, description(xml));

		for (int round = 1; round <= 2; round++) {
			File cii = tempDir.resolve("round" + round + ".cii.xml").toFile();
			File ubl = tempDir.resolve("round" + round + ".ubl.xml").toFile();
			Files.write(cii.toPath(), xml.getBytes(StandardCharsets.UTF_8));
			new CIIToUBL().convert(cii, ubl);

			Invoice fromUBL = parse(new String(Files.readAllBytes(ubl.toPath()), StandardCharsets.UTF_8));
			assertEquals(1, fromUBL.getCashDiscounts().length, "round " + round);

			xml = generateXRechnung(fromUBL);
			assertEquals(expected, description(xml), "round " + round);
			CashDiscount[] imported = parse(xml).getCashDiscounts();
			assertEquals(1, imported.length, "round " + round);
			assertEquals(new BigDecimal("11.90"), imported[0].getActualAmount(), "round " + round);
		}
	}
}
