package org.mustangproject.ZUGFeRD;

import org.junit.jupiter.api.Test;
import org.mustangproject.BankDetails;
import org.mustangproject.CashDiscount;
import org.mustangproject.EStandard;
import org.mustangproject.FileAttachment;
import org.mustangproject.Invoice;
import org.mustangproject.SchemedID;
import org.mustangproject.TradeParty;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.List;

import javax.xml.xpath.XPathExpressionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.xmlunit.assertj.XmlAssert.assertThat;

/**
 * Regression tests for defects in ZUGFeRDInvoiceImporter and the item parsing.
 */
public class ImportFixesTest {

	private static String readResource(String path) throws IOException {
		return Files.readString(ResourceCase.getResourceAsFile(path).toPath(), StandardCharsets.UTF_8);
	}

	private static String replaceOnce(String text, String search, String replacement) {
		int index = text.indexOf(search);
		assertNotEquals(-1, index, "test resource does not contain " + search);
		return text.substring(0, index) + replacement + text.substring(index + search.length());
	}

	private static ZUGFeRDInvoiceImporter importer(String xml) {
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.doIgnoreCalculationErrors();
		zii.fromXML(xml);
		return zii;
	}

	private static String generate(Invoice invoice) {
		ZUGFeRD2PullProvider zf2p = new ZUGFeRD2PullProvider();
		zf2p.setProfile(Profiles.getByName("XRechnung"));
		zf2p.generateXML(invoice);
		return new String(zf2p.getXML(), StandardCharsets.UTF_8);
	}

	private static String withUBLLegalOrganisationID(String companyID) throws IOException {
		String name = "<cbc:RegistrationName>Lieferant GmbH</cbc:RegistrationName>";
		return replaceOnce(readResource("ubl/XRECHNUNG_Einfach.ubl.xml"), name, name + companyID);
	}

	/**
	 * The billing period (BG-14) of UBL credit notes was ignored, only the Invoice root was considered.
	 */
	@Test
	public void testUBLCreditNoteInvoicePeriod() throws Exception {
		Invoice invoice = importer(readResource("ubl/UBL-CreditNote-2.1-Example.ubl.xml")).extractInvoice();

		SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd");
		assertNotNull(invoice.getDetailedDeliveryPeriodFrom());
		assertNotNull(invoice.getDetailedDeliveryPeriodTo());
		assertEquals("2009-11-01", iso.format(invoice.getDetailedDeliveryPeriodFrom()));
		assertEquals("2009-11-30", iso.format(invoice.getDetailedDeliveryPeriodTo()));
	}

	/**
	 * In UBL, BT-90 is only the party identification with schemeID SEPA. Any other seller identifier,
	 * e.g. the GLN of XRECHNUNG_Einfach, was taken as creditor reference.
	 */
	@Test
	public void testUBLCreditorReferenceRequiresSEPAScheme() throws Exception {
		String xml = readResource("ubl/XRECHNUNG_Einfach.ubl.xml");
		assertNull(importer(xml).extractInvoice().getCreditorReferenceID());

		String withSEPA = replaceOnce(xml, "</cac:PartyIdentification>",
			"</cac:PartyIdentification><cac:PartyIdentification><cbc:ID schemeID=\"SEPA\">DE98ZZZ09999999999</cbc:ID></cac:PartyIdentification>");
		assertEquals("DE98ZZZ09999999999", importer(withSEPA).extractInvoice().getCreditorReferenceID());
	}

	/**
	 * In UBL, the party identification with schemeID SEPA (BT-90) was also taken as global ID of the seller (BT-29)
	 * and replaced e.g. the GLN before it.
	 */
	@Test
	public void testUBLCreditorReferenceIsNotSellerGlobalID() throws Exception {
		String xml = readResource("ubl/XRECHNUNG_Einfach.ubl.xml");
		String gln = "<cac:PartyIdentification><cbc:ID schemeID=\"0088\">4000001123452</cbc:ID></cac:PartyIdentification>";
		String sepa = "<cac:PartyIdentification><cbc:ID schemeID=\"SEPA\">DE98ZZZ09999999999</cbc:ID></cac:PartyIdentification>";
		String seller = xml.substring(xml.indexOf("<cac:PartyIdentification>"), xml.indexOf("</cac:PartyIdentification>") + "</cac:PartyIdentification>".length());

		for (String identifications : new String[]{gln + sepa, sepa + gln}) {
			Invoice invoice = importer(replaceOnce(xml, seller, identifications)).extractInvoice();
			assertEquals("4000001123452", invoice.getSender().getGlobalID());
			assertEquals("0088", invoice.getSender().getGlobalIDScheme());
			assertEquals("DE98ZZZ09999999999", invoice.getCreditorReferenceID());
		}

		Invoice onlySEPA = importer(replaceOnce(xml, seller, sepa)).extractInvoice();
		assertNull(onlySEPA.getSender().getGlobalID());
		assertEquals("DE98ZZZ09999999999", onlySEPA.getCreditorReferenceID());
		assertThat(generate(onlySEPA)).valueByXPath("count(//*[local-name()='SellerTradeParty']/*[local-name()='GlobalID'])").asInt().isEqualTo(0);
	}

	@Test
	public void testUBLAccountingReference() throws Exception {
		String xml = readResource("ubl/BT-128.ubl.xml");
		Invoice invoice = importer(xml).extractInvoice();
		assertEquals("uvz", invoice.getAccountingReference());
		assertEquals("6789", invoice.getZFItems()[0].getAccountingReference());

		Invoice lineOnly = importer(replaceOnce(xml, "<cbc:AccountingCost>uvz</cbc:AccountingCost>", "")).extractInvoice();
		assertNull(lineOnly.getAccountingReference());
		assertEquals("6789", lineOnly.getZFItems()[0].getAccountingReference());
	}

	@Test
	public void testUBLCreditNoteAccountingReference() throws Exception {
		Invoice invoice = importer(readResource("ubl/UBL-CreditNote-2.1-Example.ubl.xml")).extractInvoice();
		assertEquals("Project cost code 123", invoice.getAccountingReference());
		assertEquals("BookingCode001", invoice.getZFItems()[0].getAccountingReference());
	}

	/**
	 * UBL: the VAT category of a line (BT-151) was not read. An exempt line (E) became zero rated (Z) and
	 * lost the exemption reason of its VAT breakdown (BT-120, BT-121).
	 */
	@Test
	public void testUBLLineVATCategory() throws Exception {
		Invoice invoice = importer(readResource("ubl/BT-128.ubl.xml")).extractInvoice();

		IZUGFeRDExportableProduct standardRated = invoice.getZFItems()[0].getProduct();
		assertEquals("S", standardRated.getTaxCategoryCode());
		assertNull(standardRated.getTaxExemptionReason());

		IZUGFeRDExportableProduct exempt = invoice.getZFItems()[1].getProduct();
		assertEquals("E", exempt.getTaxCategoryCode());
		assertEquals("Exemtion reason text", exempt.getTaxExemptionReason());
		assertEquals("VATEX-EU-O", exempt.getTaxExemptionReasonCode());

		String breakdown = "//*[local-name()='ApplicableHeaderTradeSettlement']/*[local-name()='ApplicableTradeTax']";
		String generated = generate(invoice);
		assertThat(generated).valueByXPath("count(" + breakdown + "[*[local-name()='CategoryCode']='Z'])").asInt().isEqualTo(0);
		assertThat(generated).valueByXPath(breakdown + "[*[local-name()='CategoryCode']='E']/*[local-name()='ExemptionReason']")
			.isEqualTo("Exemtion reason text");
	}

	/**
	 * Order-X was only recognized with the namespace prefix "rsm".
	 */
	@Test
	public void testOrderXDetectionDoesNotDependOnPrefix() throws Exception {
		String xml = readResource("ORDER-X_EX01_ORDER_FULL_DATA-COMFORTorder-x.xml")
			.replace("rsm:", "ord:").replace("xmlns:rsm=", "xmlns:ord=");

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.doIgnoreCalculationErrors();
		zii.setRawXML(xml.getBytes(StandardCharsets.UTF_8), false);
		assertEquals(EStandard.ORDER_X, zii.getStandard());
	}

	/**
	 * CII: the account name was not reset between payment means, and the payment means information was dropped.
	 */
	@Test
	public void testCIIPaymentMeansDoNotLeak() throws Exception {
		String xml = replaceOnce(readResource("multiple-payment-means.cii.xml"),
			"<ram:IBANID>DE8576040061XXXXXXXXXX</ram:IBANID>",
			"<ram:IBANID>DE8576040061XXXXXXXXXX</ram:IBANID><ram:AccountName>Acct One</ram:AccountName>");

		List<BankDetails> bankDetails = importer(xml).extractInvoice().getSender().getBankDetails();

		assertEquals(4, bankDetails.size());
		assertEquals("Acct One", bankDetails.get(0).getAccountName());
		assertNull(bankDetails.get(1).getAccountName());
		assertEquals("Zahlung durch Überweisung", bankDetails.get(1).getPaymentMeansInformation());
	}

	/**
	 * CII: the payment means text (BT-82) is optional, without it the default text of the class was returned and exported.
	 */
	@Test
	public void testCIIBankDetailsWithoutPaymentMeansInformation() throws Exception {
		Invoice invoice = importer(readResource("test_invoice_note.xml")).extractInvoice();

		BankDetails bankDetails = invoice.getSender().getBankDetails().get(0);
		assertEquals("58", bankDetails.getPaymentMeansCode());
		assertNull(bankDetails.getPaymentMeansInformation());
		assertThat(generate(invoice))
			.valueByXPath("count(//*[local-name()='SpecifiedTradeSettlementPaymentMeans']/*[local-name()='Information'])")
			.asInt().isEqualTo(0);
	}

	@Test
	public void testCIIDirectDebitWithoutPaymentMeansInformation() throws Exception {
		Invoice invoice = importer(readResource("cii/minimalDebit.xml")).extractInvoice();

		assertEquals("59", invoice.getSender().getDebitDetails().get(0).getPaymentMeansCode());
		assertNull(invoice.getSender().getDebitDetails().get(0).getPaymentMeansInformation());
		assertThat(generate(invoice))
			.valueByXPath("count(//*[local-name()='SpecifiedTradeSettlementPaymentMeans']/*[local-name()='Information'])")
			.asInt().isEqualTo(0);
	}

	/**
	 * CII: the account of the payee (BT-84) was returned as the debited account (BT-91), and as an account of the buyer.
	 */
	@Test
	public void testCIIDirectDebitDoesNotUsePayeeAccount() throws Exception {
		Invoice invoice = importer(readResource("ZF260_Beispiele/4. EXTENDED/X01_Dauermietrechnung_u_Nebenkostenabrechnung/"
			+ "X01_01_600700800900_Dauermietrechnung_unbefristet_.xml")).extractInvoice();

		assertEquals(1, invoice.getSender().getDebitDetails().size());
		assertEquals("DE75512108001245126199", invoice.getSender().getDebitDetails().get(0).getIBAN());
		assertEquals("59", invoice.getSender().getDebitDetails().get(0).getPaymentMeansCode());

		assertEquals(1, invoice.getRecipient().getBankDetails().size());
		assertEquals("DE75512108001245126199", invoice.getRecipient().getBankDetails().get(0).getIBAN());
		assertNull(invoice.getRecipient().getBankDetails().get(0).getBIC());

		assertEquals(1, invoice.getSender().getBankDetails().size());
		assertEquals("DE89370400440532013000", invoice.getSender().getBankDetails().get(0).getIBAN());
		assertEquals("COBADEFFXXX", invoice.getSender().getBankDetails().get(0).getBIC());

		String generated = generate(invoice);
		assertThat(generated).valueByXPath("//*[local-name()='PayerPartyDebtorFinancialAccount']/*[local-name()='IBANID']")
			.isEqualTo("DE75512108001245126199");
		assertThat(generated).valueByXPath("//*[local-name()='PayeePartyCreditorFinancialAccount']/*[local-name()='IBANID']")
			.isEqualTo("DE89370400440532013000");
	}

	/**
	 * CII: with several payment means, the direct debit has the account and code of the one with the debited account.
	 */
	@Test
	public void testCIIDirectDebitNextToCreditTransfer() throws Exception {
		String end = "</ram:SpecifiedTradeSettlementPaymentMeans>";
		String xml = replaceOnce(readResource("cii/minimalDebit.xml"), end, end
			+ "<ram:SpecifiedTradeSettlementPaymentMeans><ram:TypeCode>58</ram:TypeCode><ram:PayeePartyCreditorFinancialAccount>"
			+ "<ram:IBANID>DE02120300000000202051</ram:IBANID></ram:PayeePartyCreditorFinancialAccount>" + end);

		Invoice invoice = importer(xml).extractInvoice();

		assertEquals("DE21860000000086001055", invoice.getSender().getDebitDetails().get(0).getIBAN());
		assertEquals("59", invoice.getSender().getDebitDetails().get(0).getPaymentMeansCode());
		assertEquals("DE02120300000000202051", invoice.getSender().getBankDetails().get(0).getIBAN());
	}

	/**
	 * The payment means text is not read from UBL, there the defaults are kept.
	 */
	@Test
	public void testUBLPaymentMeansInformationKeepsDefault() throws Exception {
		String xml = replaceOnce(readResource("ubl/XRECHNUNG_Einfach.ubl.xml"), "</cac:PaymentMeans>",
			"<cac:PaymentMandate><cbc:ID>REF A-123</cbc:ID></cac:PaymentMandate></cac:PaymentMeans>");

		Invoice invoice = importer(xml).extractInvoice();

		assertEquals("SEPA direct debit", invoice.getSender().getDebitDetails().get(0).getPaymentMeansInformation());
		assertEquals("SEPA credit transfer", invoice.getRecipient().getBankDetails().get(0).getPaymentMeansInformation());
	}

	@Test
	public void testCIIProprietaryAccountRoundTrips() throws Exception {
		String xml = replaceOnce(readResource("test_invoice_note.xml"),
			"<ram:TypeCode>58</ram:TypeCode>", "<ram:TypeCode>30</ram:TypeCode>");
		xml = replaceOnce(xml, "<ram:IBANID>DE89370400440532013000</ram:IBANID>",
			"<ram:ProprietaryID>EXAMPLE-ACCOUNT</ram:ProprietaryID>");

		Invoice invoice = importer(xml).extractInvoice();
		BankDetails bankDetails = invoice.getSender().getBankDetails().get(0);
		assertNull(bankDetails.getIBAN());
		assertEquals("EXAMPLE-ACCOUNT", bankDetails.getProprietaryID());
		assertEquals("30", bankDetails.getPaymentMeansCode());

		String generated = generate(invoice);
		assertThat(generated)
			.valueByXPath("//*[local-name()='PayeePartyCreditorFinancialAccount']/*[local-name()='ProprietaryID']")
			.isEqualTo("EXAMPLE-ACCOUNT");
		assertThat(generated)
			.valueByXPath("count(//*[local-name()='PayeePartyCreditorFinancialAccount']/*[local-name()='IBANID'])")
			.asInt().isEqualTo(0);
		assertTrue(bankDetails.getSettlementXML(Profiles.getByName("Basic", 2))
			.contains("<ram:ProprietaryID>EXAMPLE-ACCOUNT</ram:ProprietaryID>"));

		BankDetails roundTripped = importer(generated).extractInvoice().getSender().getBankDetails().get(0);
		assertEquals("EXAMPLE-ACCOUNT", roundTripped.getProprietaryID());
		assertEquals("30", roundTripped.getPaymentMeansCode());
	}

	@Test
	public void testCIIIBANTakesPrecedenceOverProprietaryID() {
		String xml = new BankDetails("DE89370400440532013000")
			.setProprietaryID("EXAMPLE-ACCOUNT")
			.getSettlementXML(Profiles.getByName("EN16931"));

		assertTrue(xml.contains("<ram:IBANID>DE89370400440532013000</ram:IBANID>"));
		assertFalse(xml.contains("<ram:ProprietaryID>"));
	}

	@Test
	public void testCIIPayerProprietaryAccountIsNotImportedAsBankDetails() throws Exception {
		String xml = replaceOnce(readResource("cii/minimalDebit.xml"),
			"<ram:IBANID>DE21860000000086001055</ram:IBANID>",
			"<ram:ProprietaryID>EXAMPLE-PAYER-ACCOUNT</ram:ProprietaryID>");

		Invoice invoice = importer(xml).extractInvoice();

		assertTrue(xml.contains("<ram:DirectDebitMandateID>REF A-123</ram:DirectDebitMandateID>"));
		assertTrue(invoice.getSender().getBankDetails().isEmpty());
		assertTrue(invoice.getRecipient().getBankDetails().isEmpty());
	}

	@Test
	public void testCIIIBANAndBICStillRoundTrip() throws Exception {
		String xml = replaceOnce(readResource("test_invoice_note.xml"), "</ram:SpecifiedTradeSettlementPaymentMeans>",
			"<ram:PayeeSpecifiedCreditorFinancialInstitution><ram:BICID>GENODEF1S04</ram:BICID></ram:PayeeSpecifiedCreditorFinancialInstitution>"
				+ "</ram:SpecifiedTradeSettlementPaymentMeans>");
		Invoice invoice = importer(xml).extractInvoice();

		BankDetails bankDetails = invoice.getSender().getBankDetails().get(0);
		assertEquals("DE89370400440532013000", bankDetails.getIBAN());
		assertEquals("GENODEF1S04", bankDetails.getBIC());

		String generated = generate(invoice);
		assertThat(generated)
			.valueByXPath("//*[local-name()='PayeePartyCreditorFinancialAccount']/*[local-name()='IBANID']")
			.isEqualTo("DE89370400440532013000");
		assertThat(generated)
			.valueByXPath("//*[local-name()='PayeeSpecifiedCreditorFinancialInstitution']/*[local-name()='BICID']")
			.isEqualTo("GENODEF1S04");
	}

	/**
	 * UBL: IBAN, BIC and account name of one PaymentMeans leaked into the following ones.
	 */
	@Test
	public void testUBLPaymentMeansDoNotLeak() throws Exception {
		String xml = replaceOnce(readResource("ubl/XRECHNUNG_Einfach.ubl.xml"), "</cac:PaymentMeans>",
			"</cac:PaymentMeans>"
				+ "<cac:PaymentMeans><cbc:PaymentMeansCode>58</cbc:PaymentMeansCode>"
				+ "<cac:PayeeFinancialAccount><cbc:ID>DE75512108001245126199</cbc:ID></cac:PayeeFinancialAccount></cac:PaymentMeans>"
				+ "<cac:PaymentMeans><cbc:PaymentMeansCode>10</cbc:PaymentMeansCode></cac:PaymentMeans>");

		List<BankDetails> bankDetails = importer(xml).extractInvoice().getSender().getBankDetails();

		assertEquals(2, bankDetails.size());
		assertEquals("DE02120300000000202051", bankDetails.get(0).getIBAN());
		assertEquals("BYLADEM1001", bankDetails.get(0).getBIC());
		assertEquals("DE75512108001245126199", bankDetails.get(1).getIBAN());
		assertNull(bankDetails.get(1).getBIC());
		assertNull(bankDetails.get(1).getAccountName());
	}

	@Test
	public void testUBLRepeatedPaymentReferenceRoundTrips() throws Exception {
		String xml = replaceOnce(readResource("ubl/XRECHNUNG_Elektron.ubl.xml"), "<cac:PaymentMeans>",
			"<cac:PaymentMeans><cbc:PaymentMeansCode>10</cbc:PaymentMeansCode>"
				+ "<cbc:PaymentID>Rechnung 181301674</cbc:PaymentID></cac:PaymentMeans><cac:PaymentMeans>");

		Invoice invoice = importer(xml).extractInvoice();
		assertEquals("Rechnung 181301674", invoice.getPaymentReference());

		String generated = generate(invoice);
		String reference = "//*[local-name()='ApplicableHeaderTradeSettlement']/*[local-name()='PaymentReference']";
		assertThat(generated).valueByXPath("count(" + reference + ")").asInt().isEqualTo(1);
		assertThat(generated).valueByXPath(reference).isEqualTo("Rechnung 181301674");
	}

	@Test
	public void testUBLPaymentReferenceInSecondPaymentMeans() throws Exception {
		String xml = readResource("ubl/XRECHNUNG_Einfach.ubl.xml");
		assertNull(importer(xml).extractInvoice().getPaymentReference());

		xml = replaceOnce(xml, "</cac:PaymentMeans>",
			"</cac:PaymentMeans><cac:PaymentMeans><cbc:PaymentMeansCode>10</cbc:PaymentMeansCode>"
				+ "<cbc:PaymentID>Deb. 12345 / Fact. 9876543</cbc:PaymentID></cac:PaymentMeans>");
		assertEquals("Deb. 12345 / Fact. 9876543", importer(xml).extractInvoice().getPaymentReference());
	}

	@Test
	public void testUBLCreditNotePaymentReference() throws Exception {
		String xml = replaceOnce(readResource("ubl/UBL-CreditNote-2.1-Example.ubl.xml"), "<cac:AllowanceCharge>",
			"<cac:PaymentMeans><cbc:PaymentMeansCode>10</cbc:PaymentMeansCode>"
				+ "<cbc:PaymentID>Credit 9876543</cbc:PaymentID></cac:PaymentMeans><cac:AllowanceCharge>");

		assertEquals("Credit 9876543", importer(xml).extractInvoice().getPaymentReference());
	}

	/**
	 * unitCode is optional for BasisPeriodMeasure, the import used to fail with a NullPointerException.
	 * A discount whose period has no unit cannot be converted to days and is skipped.
	 */
	@Test
	public void testBasisPeriodMeasureWithoutUnitCode() throws Exception {
		String xml = replaceOnce(readResource("cii/extended_warenrechnung_based_doublecashdiscount.xml"),
			"<ram:BasisPeriodMeasure unitCode=\"DAY\">14</ram:BasisPeriodMeasure>",
			"<ram:BasisPeriodMeasure>14</ram:BasisPeriodMeasure>");

		CashDiscount[] cashDiscounts = importer(xml).extractInvoice().getCashDiscounts();

		assertEquals(2, cashDiscounts.length);
		assertEquals(7, cashDiscounts[1].getDays());
	}

	/**
	 * A zero quantity with scale (as written by Mustang, e.g. 0.0000) is not equal to BigDecimal.ZERO, so recalculating
	 * the price from the line total divided by zero.
	 */
	@Test
	public void testRecalculatePricesWithZeroQuantity() throws ParseException, XPathExpressionException, IOException {
		String xml = replaceOnce(readResource("cii/extended_warenrechnung_based_doublecashdiscount.xml"),
			"<ram:BilledQuantity unitCode=\"H87\">100.0000</ram:BilledQuantity>",
			"<ram:BilledQuantity unitCode=\"H87\">0.0000</ram:BilledQuantity>");

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.doIgnoreCalculationErrors();
		zii.doRecalculateItemPricesFromLineTotals();
		zii.fromXML(xml);

		assertEquals(0, zii.extractInvoice().getZFItems()[0].getQuantity().signum());
	}

	/**
	 * CII: the scheme of a legal organisation ID is optional, an ID without schemeID was dropped.
	 */
	@Test
	public void testCIILegalOrganisationIDWithoutScheme() throws Exception {
		Invoice invoice = importer(readResource("test_invoice_note.xml")).extractInvoice();

		SchemedID id = invoice.getSender().getLegalOrganisation().getSchemedID();
		assertEquals("VR 98765 Nx", id.getID());
		assertNull(id.getScheme());

		String sellerID = "//*[local-name()='SellerTradeParty']/*[local-name()='SpecifiedLegalOrganization']/*[local-name()='ID']";
		String xml = generate(invoice);
		assertThat(xml).valueByXPath("string(" + sellerID + ")").isEqualTo("VR 98765 Nx");
		assertThat(xml).valueByXPath("count(" + sellerID + "/@schemeID)").asInt().isEqualTo(0);
	}

	@Test
	public void testCIILegalOrganisationIDWithScheme() throws Exception {
		String xml = replaceOnce(readResource("test_invoice_note.xml"),
			"<ram:ID>VR 98765 Nx</ram:ID>", "<ram:ID schemeID=\"0002\">VR 98765 Nx</ram:ID>");

		SchemedID id = importer(xml).extractInvoice().getSender().getLegalOrganisation().getSchemedID();

		assertEquals("VR 98765 Nx", id.getID());
		assertEquals("0002", id.getScheme());
	}

	/**
	 * A blank ID without schemeID stays unset, so no empty ID is generated.
	 */
	@Test
	public void testCIIBlankLegalOrganisationIDWithoutScheme() throws Exception {
		for (String blank : new String[]{"<ram:ID/>", "<ram:ID>  </ram:ID>"}) {
			String xml = replaceOnce(readResource("test_invoice_note.xml"), "<ram:ID>VR 98765 Nx</ram:ID>", blank);

			Invoice invoice = importer(xml).extractInvoice();

			IZUGFeRDLegalOrganisation legalOrganisation = invoice.getSender().getLegalOrganisation();
			assertNull(legalOrganisation.getSchemedID());
			assertEquals("Seller Ltd.", legalOrganisation.getTradingBusinessName());
			assertThat(generate(invoice))
				.valueByXPath("count(//*[local-name()='SellerTradeParty']/*[local-name()='SpecifiedLegalOrganization']/*[local-name()='ID'])")
				.asInt().isEqualTo(0);
		}
	}

	/**
	 * UBL: the same for the CompanyID of a PartyLegalEntity.
	 */
	@Test
	public void testUBLLegalOrganisationIDWithoutScheme() throws Exception {
		Invoice invoice = importer(withUBLLegalOrganisationID("<cbc:CompanyID>HRB 1234</cbc:CompanyID>")).extractInvoice();

		SchemedID id = invoice.getSender().getLegalOrganisation().getSchemedID();
		assertEquals("HRB 1234", id.getID());
		assertNull(id.getScheme());
	}

	@Test
	public void testUBLLegalOrganisationIDWithScheme() throws Exception {
		Invoice invoice = importer(withUBLLegalOrganisationID("<cbc:CompanyID schemeID=\"0002\">HRB 1234</cbc:CompanyID>")).extractInvoice();

		SchemedID id = invoice.getSender().getLegalOrganisation().getSchemedID();
		assertEquals("HRB 1234", id.getID());
		assertEquals("0002", id.getScheme());
	}

	@Test
	public void testUBLBlankLegalOrganisationIDWithoutScheme() throws Exception {
		for (String blank : new String[]{"<cbc:CompanyID/>", "<cbc:CompanyID>  </cbc:CompanyID>"}) {
			Invoice invoice = importer(withUBLLegalOrganisationID(blank)).extractInvoice();

			assertNull(invoice.getSender().getLegalOrganisation().getSchemedID());
		}
	}

	/**
	 * UBL: RegistrationName is the name (BT-27/BT-44), PartyName the trading name (BT-28/BT-45), it was the other way round.
	 */
	@Test
	public void testUBLPartyNames() throws Exception {
		Invoice ubl = importer(readResource("ubl/01.01a-INVOICE.ubl.xml")).extractInvoice();
		Invoice cii = importer(readResource("cii/01.01a-INVOICE.cii.xml")).extractInvoice();

		for (Invoice invoice : new Invoice[]{cii, ubl}) {
			assertEquals("[Seller name]", invoice.getSender().getName());
			assertEquals("[Seller trading name]", invoice.getSender().getLegalOrganisation().getTradingBusinessName());
			assertEquals("[HRA-Eintrag]", invoice.getSender().getLegalOrganisation().getSchemedID().getID());
			// the buyer has no trading name
			assertEquals("[Buyer name]", invoice.getRecipient().getName());
			assertNull(invoice.getRecipient().getLegalOrganisation());
		}

		String seller = "//*[local-name()='SellerTradeParty']";
		String xml = generate(ubl);
		assertThat(xml).valueByXPath("string(" + seller + "/*[local-name()='Name'])").isEqualTo("[Seller name]");
		assertThat(xml).valueByXPath("string(" + seller + "//*[local-name()='TradingBusinessName'])").isEqualTo("[Seller trading name]");
		assertThat(xml).valueByXPath("string(//*[local-name()='BuyerTradeParty']/*[local-name()='Name'])").isEqualTo("[Buyer name]");
	}

	@Test
	public void testUBLPartyNamesInAnyOrder() throws Exception {
		String partyName = "<cac:PartyName><cbc:Name>Trading name</cbc:Name></cac:PartyName>";
		String legalEntity = "</cac:PartyLegalEntity>";
		String xml = replaceOnce(withUBLLegalOrganisationID("<cbc:CompanyID>HRB 1234</cbc:CompanyID>"), legalEntity, legalEntity + partyName);

		Invoice invoice = importer(xml).extractInvoice();

		assertEquals("Lieferant GmbH", invoice.getSender().getName());
		assertEquals("Trading name", invoice.getSender().getLegalOrganisation().getTradingBusinessName());
		assertEquals("HRB 1234", invoice.getSender().getLegalOrganisation().getSchemedID().getID());
	}

	/**
	 * A party without (or with a blank) RegistrationName is still named by its PartyName.
	 */
	@Test
	public void testUBLPartyNameWithoutRegistrationName() throws Exception {
		for (String registrationName : new String[]{"", "<cbc:RegistrationName> </cbc:RegistrationName>"}) {
			String xml = replaceOnce(readResource("ubl/01.01a-INVOICE.ubl.xml"),
				"<cbc:RegistrationName>[Seller name]</cbc:RegistrationName>", registrationName);

			Invoice invoice = importer(xml).extractInvoice();

			assertEquals("[Seller trading name]", invoice.getSender().getName());
			assertNull(invoice.getSender().getLegalOrganisation().getTradingBusinessName());
			assertEquals("[HRA-Eintrag]", invoice.getSender().getLegalOrganisation().getSchemedID().getID());
		}
	}

	/**
	 * The payee (BT-59) and the delivery party (BT-70) only have a PartyName, which is their name.
	 */
	@Test
	public void testUBLPayeeAndDeliveryPartyName() throws Exception {
		String xml = replaceOnce(readResource("ubl/01.01a-INVOICE.ubl.xml"), "</cac:AccountingCustomerParty>",
			"</cac:AccountingCustomerParty>"
				+ "<cac:PayeeParty><cac:PartyName><cbc:Name>Payee</cbc:Name></cac:PartyName></cac:PayeeParty>"
				+ "<cac:Delivery><cac:DeliveryParty><cac:PartyName><cbc:Name>Recipient</cbc:Name></cac:PartyName></cac:DeliveryParty></cac:Delivery>");

		Invoice invoice = importer(xml).extractInvoice();

		assertEquals("Payee", invoice.getPayee().getName());
		assertEquals("Recipient", invoice.getDeliveryAddress().getName());
	}

	@Test
	public void testCIIHeaderShipToIgnoresLineShipTo() throws Exception {
		Invoice invoice = importer(readResource("cii/header-ship-to-with-line-ship-to.xml")).extractInvoice();

		assertNotNull(invoice.getDeliveryAddress());
		assertNull(invoice.getDeliveryAddress().getID());
		assertEquals("Test header delivery recipient", invoice.getDeliveryAddress().getName());
		assertEquals("Example Street 3", invoice.getDeliveryAddress().getStreet());
		assertEquals("Example City", invoice.getDeliveryAddress().getLocation());
	}

	private static String withGrossPriceAllowanceCharge(String allowanceCharge) throws IOException {
		return replaceOnce(readResource("cii/minimalDebit.xml"),
			"<ram:NetPriceProductTradePrice>",
			"<ram:GrossPriceProductTradePrice><ram:ChargeAmount>9.9000</ram:ChargeAmount>"
				+ "<ram:AppliedTradeAllowanceCharge>" + allowanceCharge + "</ram:AppliedTradeAllowanceCharge>"
				+ "</ram:GrossPriceProductTradePrice><ram:NetPriceProductTradePrice>");
	}

	@Test
	public void testEmptyGrossPriceAllowanceIsIgnored() throws Exception {
		String xml = withGrossPriceAllowanceCharge(
			"<ram:ChargeIndicator><udt:Indicator>false</udt:Indicator></ram:ChargeIndicator>");

		Invoice invoice = importer(xml).extractInvoice();

		assertEquals(0, new BigDecimal("9.9").compareTo(invoice.getZFItems()[0].getPrice()));
	}

	@Test
	public void testPercentualGrossPriceAllowanceDoesNotThrow() throws Exception {
		String xml = withGrossPriceAllowanceCharge(
			"<ram:ChargeIndicator><udt:Indicator>false</udt:Indicator></ram:ChargeIndicator>"
				+ "<ram:CalculationPercent>10</ram:CalculationPercent>");

		Invoice invoice = importer(xml).extractInvoice();

		assertNotNull(invoice.getZFItems()[0].getPrice());
	}

	@Test
	public void testCIILineShipToImportedPerLineAndHeaderKept() throws Exception {
		Invoice invoice = importer(readResource("cii/header-ship-to-with-line-ship-to.xml")).extractInvoice();

		IZUGFeRDExportableItem[] items = invoice.getZFItems();
		assertEquals(2, items.length);
		assertEquals("SHIP-001", items[0].getLineShipTo().getID());
		assertEquals("Test delivery site 1", items[0].getLineShipTo().getName());
		assertEquals("SHIP-002", items[1].getLineShipTo().getID());
		assertEquals("Test delivery site 2", items[1].getLineShipTo().getName());
		assertNull(invoice.getDeliveryAddress().getID());
		assertEquals("Test header delivery recipient", invoice.getDeliveryAddress().getName());
	}

	private static String withUBLAttachments(String references) throws IOException {
		return replaceOnce(readResource("ubl/XRECHNUNG_Einfach.ubl.xml"), "<cac:AccountingSupplierParty>",
			references + "<cac:AccountingSupplierParty>");
	}

	private static String ublAttachment(String filename) {
		return "<cac:Attachment><cbc:EmbeddedDocumentBinaryObject mimeCode=\"text/plain\" filename=\"" + filename + "\">"
			+ "dGVzdA==</cbc:EmbeddedDocumentBinaryObject></cac:Attachment>";
	}

	/**
	 * The description (BT-123) of UBL attachments is a sibling of cac:Attachment and was ignored.
	 */
	@Test
	public void testUBLAttachmentDescription() throws Exception {
		Invoice invoice = importer(readResource("XRECHNUNG_Elektron.ubl.xml")).extractInvoice();

		FileAttachment[] attachments = invoice.getAdditionalReferencedDocuments();
		assertEquals(2, attachments.length);
		assertEquals("Aufmass.png", attachments[0].getDescription());
		assertEquals("ElektronRapport", attachments[1].getDescription());
		assertThat(generate(invoice))
			.valueByXPath("//*[local-name()='AdditionalReferencedDocument'][*[local-name()='IssuerAssignedID']='ElektronRapport.pdf']/*[local-name()='Name']")
			.isEqualTo("ElektronRapport");
	}

	@Test
	public void testUBLAttachmentDescriptionAfterAttachment() throws Exception {
		Invoice invoice = importer(withUBLAttachments(
			"<cac:AdditionalDocumentReference><cbc:ID>1</cbc:ID>" + ublAttachment("a.txt")
				+ "<cbc:DocumentDescription>Timesheet</cbc:DocumentDescription></cac:AdditionalDocumentReference>"
				+ "<cac:AdditionalDocumentReference><cbc:ID>2</cbc:ID><cbc:DocumentDescription>Delivery note</cbc:DocumentDescription>"
				+ ublAttachment("b.txt") + "</cac:AdditionalDocumentReference>")).extractInvoice();

		FileAttachment[] attachments = invoice.getAdditionalReferencedDocuments();
		assertEquals(2, attachments.length);
		assertEquals("Timesheet", attachments[0].getDescription());
		assertEquals("Delivery note", attachments[1].getDescription());
	}

	@Test
	public void testUBLAttachmentWithoutDescriptionKeepsDefault() throws Exception {
		String defaultDescription = new FileAttachment().getDescription();
		for (String description : new String[]{"", "<cbc:DocumentDescription/>", "<cbc:DocumentDescription>  </cbc:DocumentDescription>"}) {
			Invoice invoice = importer(withUBLAttachments(
				"<cac:AdditionalDocumentReference><cbc:ID>1</cbc:ID>" + description + ublAttachment("a.txt") + "</cac:AdditionalDocumentReference>"
					+ "<cac:AdditionalDocumentReference><cbc:ID>2</cbc:ID><cbc:DocumentDescription>Delivery note</cbc:DocumentDescription>"
					+ ublAttachment("b.txt") + "</cac:AdditionalDocumentReference>")).extractInvoice();

			FileAttachment[] attachments = invoice.getAdditionalReferencedDocuments();
			assertEquals(2, attachments.length);
			assertEquals(defaultDescription, attachments[0].getDescription());
			assertEquals("Delivery note", attachments[1].getDescription());
		}
	}

	private static void assertIdentifier(String scheme, String id, SchemedID actual) {
		assertEquals(scheme, actual.getScheme());
		assertEquals(id, actual.getID());
	}

	/**
	 * Of several seller identifiers (BT-29) only the last one without and the last one with scheme were kept.
	 * A GlobalID without schemeID is not read.
	 */
	@Test
	public void testCIIKeepsAllSellerIdentifiers() throws Exception {
		String xml = replaceOnce(readResource("factur-x-extended.xml"),
			"<ram:GlobalID schemeID=\"0088\">4333741000005</ram:GlobalID>",
			"<ram:ID>ID-2</ram:ID><ram:GlobalID schemeID=\"0088\">4333741000005</ram:GlobalID>"
				+ "<ram:GlobalID>without-scheme</ram:GlobalID>"
				+ "<ram:GlobalID schemeID=\"0060\">123456789</ram:GlobalID>");

		TradeParty seller = importer(xml).extractInvoice().getSender();

		List<SchemedID> identifiers = seller.getIdentifiers();
		assertEquals(4, identifiers.size());
		assertIdentifier(null, "549910", identifiers.get(0));
		assertIdentifier(null, "ID-2", identifiers.get(1));
		assertIdentifier("0088", "4333741000005", identifiers.get(2));
		assertIdentifier("0060", "123456789", identifiers.get(3));

		assertEquals("ID-2", seller.getID());
		assertEquals("0060", seller.getGlobalIDScheme());
		assertEquals("123456789", seller.getGlobalID());

		seller.setGlobalID("987654321");
		assertIdentifier("0060", "123456789", identifiers.get(3));
	}

	/**
	 * The identifier with schemeID SEPA is the creditor identifier (BT-90), not a seller identifier (BT-29).
	 */
	@Test
	public void testUBLKeepsAllSellerIdentifiersExceptSEPA() throws Exception {
		String xml = replaceOnce(readResource("ubl/XRECHNUNG_Einfach.ubl.xml"), "</cac:PartyIdentification>",
			"</cac:PartyIdentification>"
				+ "<cac:PartyIdentification><cbc:ID>ID-1</cbc:ID></cac:PartyIdentification>"
				+ "<cac:PartyIdentification><cbc:ID>ID-2</cbc:ID></cac:PartyIdentification>"
				+ "<cac:PartyIdentification><cbc:ID schemeID=\"SEPA\">DE98ZZZ09999999999</cbc:ID></cac:PartyIdentification>"
				+ "<cac:PartyIdentification><cbc:ID schemeID=\"0060\">123456789</cbc:ID></cac:PartyIdentification>");

		List<SchemedID> identifiers = importer(xml).extractInvoice().getSender().getIdentifiers();

		assertEquals(4, identifiers.size());
		assertIdentifier("0088", "4000001123452", identifiers.get(0));
		assertIdentifier(null, "ID-1", identifiers.get(1));
		assertIdentifier(null, "ID-2", identifiers.get(2));
		assertIdentifier("0060", "123456789", identifiers.get(3));
	}

	@Test
	public void testPartyIdentifiersSurviveJSON() throws Exception {
		TradeParty party = new TradeParty().addIdentifier(new SchemedID(null, "ID-1")).addIdentifier(new SchemedID("0088", "4000001123452"));

		ObjectMapper mapper = new ObjectMapper();
		List<SchemedID> identifiers = mapper.readValue(mapper.writeValueAsString(party), TradeParty.class).getIdentifiers();

		assertEquals(2, identifiers.size());
		assertIdentifier(null, "ID-1", identifiers.get(0));
		assertIdentifier("0088", "4000001123452", identifiers.get(1));
	}

	/**
	 * The electronic address (BT-34, BT-49) was only read with the schemes EM and 0225.
	 */
	@Test
	public void testCIIElectronicAddressOfAnyScheme() throws Exception {
		Invoice invoice = importer(readResource("ZF260_Beispiele/3. EN16931/E09_ElektronischeAdresse/E09_01_ElektronischeAdresse.xml")).extractInvoice();

		assertEquals("0088", invoice.getSender().getUriUniversalCommunicationIDScheme());
		assertEquals("1234567890128", invoice.getSender().getUriUniversalCommunicationID());
		assertEquals("9930", invoice.getRecipient().getUriUniversalCommunicationIDScheme());
		assertEquals("de813473551", invoice.getRecipient().getUriUniversalCommunicationID());
		assertNull(invoice.getRecipient().getEmail());
		assertThat(generate(invoice))
			.valueByXPath("//*[local-name()='BuyerTradeParty']/*[local-name()='URIUniversalCommunication']/*[local-name()='URIID'][@schemeID='9930']")
			.isEqualTo("de813473551");
	}

	@Test
	public void testUBLElectronicAddressOfAnyScheme() throws Exception {
		Invoice invoice = importer(replaceOnce(readResource("ubl/XRECHNUNG_Einfach.ubl.xml"),
			"<cbc:EndpointID schemeID=\"EM\">info@Mustermann.de</cbc:EndpointID>",
			"<cbc:EndpointID schemeID=\"0204\">04011000-1234512345-06</cbc:EndpointID>")).extractInvoice();

		assertEquals("0204", invoice.getSender().getUriUniversalCommunicationIDScheme());
		assertEquals("04011000-1234512345-06", invoice.getSender().getUriUniversalCommunicationID());
		assertEquals("info@kunde.de", invoice.getRecipient().getEmail());
	}
}
