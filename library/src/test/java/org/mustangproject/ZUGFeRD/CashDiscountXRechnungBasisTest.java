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

import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.xmlunit.assertj.XmlAssert.assertThat;

/**
 * The optional basis amount (#BASISBETRAG=) of the XRechnung #SKONTO# payment terms.
 */
public class CashDiscountXRechnungBasisTest {

	/**
	 * XR-SKONTO-REGEX of BR-DE-18, see XRechnung-CII-validation.xsl and XRechnung-UBL-validation.xsl in the validator
	 */
	private static final String XR_SKONTO_REGEX =
		"(^|\\r?\\n)#(SKONTO)#TAGE=([0-9]+#PROZENT=[0-9]+\\.[0-9]{2})(#BASISBETRAG=-?[0-9]+\\.[0-9]{2})?#$";

	private static final Date DATE = new Date(1770000000000L); // 2026-02-02

	/** 1000.00 net + 19% VAT = 1190.00 */
	private static Invoice createInvoice() {
		return new Invoice().setNumber("SKONTO-1").setReferenceNumber("991-01484-64")
			.setIssueDate(DATE).setDueDate(DATE).setDeliveryDate(DATE)
			.setSender(new TradeParty("Seller", "Street 1", "55232", "Town", "DE").setEmail("seller@example.com")
				.addTaxID("4711").addVATID("DE123456789").setContact(new Contact("Jane Doe", "+49 123", "jane@example.com"))
				.addBankDetails(new BankDetails("DE12500105170648489890", "COBADEFXXX")))
			.setRecipient(new TradeParty("Buyer", "Street 2", "55232", "Town", "DE").setEmail("buyer@example.com"))
			.addItem(new Item(new Product("Goods", "", "C62", new BigDecimal(19)), new BigDecimal("1000"), BigDecimal.ONE));
	}

	private static CashDiscount twoPercentOn(String basis) {
		return new CashDiscount(new BigDecimal("2"), 14).setBasisAmount(new BigDecimal(basis));
	}

	private static String generate(Invoice invoice, String profile) {
		ZUGFeRD2PullProvider zf2p = new ZUGFeRD2PullProvider();
		zf2p.setProfile(Profiles.getByName(profile));
		zf2p.generateXML(invoice);
		return new String(zf2p.getXML(), StandardCharsets.UTF_8);
	}

	private static Invoice parse(String xml) throws Exception {
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.fromXML(xml);
		return zii.extractInvoice();
	}

	private static CashDiscount[] importTerms(String description) throws Exception {
		Invoice imported = parse(generate(createInvoice().setPaymentTermDescription(description), "XRechnung"));
		assertEquals("SKONTO-1", imported.getNumber());
		return imported.getCashDiscounts();
	}

	private static void assertDiscount(CashDiscount actual, int days, String percent, String basis, String amount) {
		assertEquals(Integer.valueOf(days), actual.getDays());
		assertEquals(new BigDecimal(percent), actual.getPercent());
		assertEquals(new BigDecimal(basis), actual.getBasisAmount());
		assertEquals(new BigDecimal(amount), actual.getActualAmount());
	}

	private static void assertMatchesRule(String skonto) {
		assertTrue(skonto.endsWith("#\n"), skonto);
		assertTrue(skonto.trim().matches(XR_SKONTO_REGEX), skonto);
	}

	@Test
	public void testBasisIsExported() {
		String xml = generate(createInvoice().addCashDiscount(twoPercentOn("595.00")), "XRechnung");

		assertThat(xml).valueByXPath("string(//*[local-name()='DuePayableAmount'])").isEqualTo("1190.00");
		assertThat(xml).valueByXPath("string(//*[local-name()='SpecifiedTradePaymentTerms']/*[local-name()='Description'])")
			.isEqualTo("#SKONTO#TAGE=14#PROZENT=2.00#BASISBETRAG=595.00#\n");
	}

	/** always exactly two decimals, as the rule demands; credit notes may have a negative basis */
	@Test
	public void testExportedBasisMatchesRule() {
		String[][] basisAndExpected = {
			{"595", "595.00"}, {"595.5", "595.50"}, {"357.925", "357.93"}, {"1E+3", "1000.00"},
			{"1234567.89", "1234567.89"}, {"0", "0.00"}, {"-595", "-595.00"}
		};
		for (String[] pair : basisAndExpected) {
			String skonto = twoPercentOn(pair[0]).getAsXRechnung();
			assertEquals("#SKONTO#TAGE=14#PROZENT=2.00#BASISBETRAG=" + pair[1] + "#\n", skonto);
			assertMatchesRule(skonto);
		}
	}

	/** makes sure the copied rule is able to fail */
	@ParameterizedTest
	@ValueSource(strings = {
		"#SKONTO#TAGE=14#PROZENT=2.00#BASISBETRAG=595#",
		"#SKONTO#TAGE=14#PROZENT=2.00#BASISBETRAG=595.0#",
		"#SKONTO#TAGE=14#PROZENT=2.00#BASISBETRAG=595,00#",
		"#SKONTO#TAGE=14#PROZENT=2.00#BASISBETRAG=595.00",
		"#SKONTO#TAGE=14#BASISBETRAG=595.00#PROZENT=2.00#"
	})
	public void testRuleRejectsOtherFormats(String skonto) {
		assertFalse(skonto.matches(XR_SKONTO_REGEX), skonto);
	}

	@Test
	public void testWithoutBasisIsUnchanged() throws Exception {
		CashDiscount discount = new CashDiscount(new BigDecimal("2"), 14);
		assertEquals("#SKONTO#TAGE=14#PROZENT=2.00#\n", discount.getAsXRechnung());
		assertMatchesRule(discount.getAsXRechnung());

		CashDiscount[] imported = parse(generate(createInvoice().addCashDiscount(discount), "XRechnung")).getCashDiscounts();
		assertEquals(1, imported.length);
		assertEquals(Integer.valueOf(14), imported[0].getDays());
		assertEquals(new BigDecimal("2.00"), imported[0].getPercent());
		assertNull(imported[0].getBasisAmount());
		assertNull(imported[0].getActualAmount());
	}

	/** the example from https://github.com/ZUGFeRD/mustangproject/issues/284, 2.25% of 357.93 = 8.053425 */
	@Test
	public void testBasisIsImported() throws Exception {
		CashDiscount[] imported = importTerms("#SKONTO#TAGE=14#PROZENT=2.25#BASISBETRAG=357.93#\n");

		assertEquals(1, imported.length);
		assertDiscount(imported[0], 14, "2.25", "357.93", "8.05");
	}

	/** 2% of 595.00 = 11.90 (not 2% of 1190.00 = 23.80), 1% of 300.00 = 3.00, each line keeps its own basis */
	@Test
	public void testRoundTrip() throws Exception {
		Invoice invoice = createInvoice()
			.addCashDiscount(twoPercentOn("595"))
			.addCashDiscount(new CashDiscount(new BigDecimal("1.5"), 21))
			.addCashDiscount(new CashDiscount(new BigDecimal("1"), 30).setBasisAmount(new BigDecimal("300")));

		CashDiscount[] imported = parse(generate(invoice, "XRechnung")).getCashDiscounts();

		assertEquals(3, imported.length);
		assertDiscount(imported[0], 14, "2.00", "595.00", "11.90");
		assertEquals(new BigDecimal("1.50"), imported[1].getPercent());
		assertNull(imported[1].getBasisAmount());
		assertDiscount(imported[2], 30, "1.00", "300.00", "3.00");
	}

	/**
	 * Like unreadable days or percent: the line is skipped, the rest is still imported.
	 * Dropping only the basis would apply the percentage to the whole amount.
	 */
	@ParameterizedTest
	@ValueSource(strings = {"", "abc", "357,93", "1.357,93", "357.93 EUR"})
	public void testLineWithMalformedBasisIsSkipped(String basis) throws Exception {
		CashDiscount[] imported = importTerms("#SKONTO#TAGE=14#PROZENT=2.25#BASISBETRAG=" + basis + "#\n#SKONTO#TAGE=30#PROZENT=1.00#\n");

		assertEquals(1, imported.length);
		assertEquals(Integer.valueOf(30), imported[0].getDays());
	}

	/** the amount is readable although the closing # is missing, so it must not get lost */
	@Test
	public void testBasisWithoutClosingHashIsImported() throws Exception {
		CashDiscount[] imported = importTerms("#SKONTO#TAGE=14#PROZENT=2.25#BASISBETRAG=357.93\n");

		assertEquals(1, imported.length);
		assertDiscount(imported[0], 14, "2.25", "357.93", "8.05");
	}

	@Test
	public void testBasisSurvivesUBL(@TempDir Path dir) throws Exception {
		File cii = dir.resolve("skonto.cii.xml").toFile();
		File ubl = dir.resolve("skonto.ubl.xml").toFile();
		Files.write(cii.toPath(), generate(createInvoice().addCashDiscount(twoPercentOn("595.00")), "XRechnung").getBytes(StandardCharsets.UTF_8));
		new CIIToUBL().convert(cii, ubl);
		String xml = new String(Files.readAllBytes(ubl.toPath()), StandardCharsets.UTF_8);

		assertThat(xml).valueByXPath("normalize-space(//*[local-name()='PaymentTerms']/*[local-name()='Note'])")
			.isEqualTo("#SKONTO#TAGE=14#PROZENT=2.00#BASISBETRAG=595.00#");
		CashDiscount[] imported = parse(xml).getCashDiscounts();
		assertEquals(1, imported.length);
		assertDiscount(imported[0], 14, "2.00", "595.00", "11.90");
	}

	/** EXTENDED has its own element for the basis, the other profiles do not export cash discounts at all */
	@Test
	public void testOtherProfilesDoNotUseTheXRechnungFormat() throws Exception {
		Invoice invoice = createInvoice().addCashDiscount(twoPercentOn("595.00"));

		String extended = generate(invoice, "EXTENDED");
		assertFalse(extended.contains("#SKONTO#"), extended);
		assertThat(extended).valueByXPath("string(//*[local-name()='ApplicableTradePaymentDiscountTerms']/*[local-name()='BasisAmount'])").isEqualTo("595.00");
		CashDiscount[] imported = parse(extended).getCashDiscounts();
		assertEquals(1, imported.length);
		assertEquals(new BigDecimal("595.00"), imported[0].getBasisAmount());

		assertFalse(generate(invoice, "EN16931").contains("#SKONTO#"));
	}
}
