package org.mustangproject.ZUGFeRD;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mustangproject.BankDetails;
import org.mustangproject.DirectDebit;
import org.mustangproject.Invoice;
import org.mustangproject.Item;
import org.mustangproject.PaymentCard;
import org.mustangproject.Product;
import org.mustangproject.TradeParty;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.xmlunit.assertj.XmlAssert.assertThat;

public class BG18PaymentCardTest {
	private static final String MEANS = "//*[local-name()='ApplicableHeaderTradeSettlement']/*[local-name()='SpecifiedTradeSettlementPaymentMeans']";
	private static final String CARD = MEANS + "/*[local-name()='ApplicableTradeSettlementFinancialCard']";
	private static final String UBL_MEANS = "<cac:PaymentMeans><cbc:PaymentMeansCode name=\"Credit card\">54</cbc:PaymentMeansCode>"
		+ "<cac:CardAccount><cbc:PrimaryAccountNumberID>1234</cbc:PrimaryAccountNumberID><cbc:NetworkID>NA</cbc:NetworkID>"
		+ "<cbc:HolderName>Erika Mustermann</cbc:HolderName></cac:CardAccount></cac:PaymentMeans>";

	private static Invoice createInvoice(PaymentCard card) {
		return new Invoice()
			.setNumber("RE-2026-0815")
			.setIssueDate(new Date())
			.setDeliveryDate(new Date())
			.setDueDate(new Date())
			.setSender(new TradeParty("Mustertechnik GmbH", "Industriestrasse 12", "30159", "Hannover", "DE").addVATID("DE123456789").addCardDetails(card))
			.setRecipient(new TradeParty("Kunde AG", "Beispielweg 5", "10115", "Berlin", "DE"))
			.addItem(new Item(new Product("Service", "", "C62", new BigDecimal("19")), new BigDecimal("100.00"), BigDecimal.ONE));
	}

	private static String generate(Invoice invoice, String profile) {
		ZUGFeRD2PullProvider provider = new ZUGFeRD2PullProvider();
		provider.setProfile(Profiles.getByName(profile));
		provider.generateXML(invoice);
		return new String(provider.getXML(), StandardCharsets.UTF_8);
	}

	private static Invoice readInvoice(String xml) throws Exception {
		ZUGFeRDInvoiceImporter importer = new ZUGFeRDInvoiceImporter();
		importer.doIgnoreCalculationErrors();
		importer.fromXML(xml);
		return importer.extractInvoice();
	}

	private static PaymentCard read(String xml) throws Exception {
		List<PaymentCard> cards = readInvoice(xml).getSender().getCardDetails();
		return cards.isEmpty() ? null : cards.get(0);
	}

	private static String readResource(String path) throws Exception {
		return Files.readString(ResourceCase.getResourceAsPath(path), StandardCharsets.UTF_8);
	}

	@Test
	public void testRoundTripInCII() throws Exception {
		for (String profile : new String[]{"EN16931", "XRechnung", "EXTENDED", "EXTENDED-CTC-FR"}) {
			String xml = generate(createInvoice(new PaymentCard("1234", "Erika & Max Mustermann")), profile);
			assertThat(xml).valueByXPath(MEANS + "/*[local-name()='TypeCode']").isEqualTo("48");
			assertThat(xml).valueByXPath(CARD + "/*[local-name()='ID']").isEqualTo("1234");
			assertThat(xml).valueByXPath(CARD + "/*[local-name()='CardholderName']").isEqualTo("Erika & Max Mustermann");
			PaymentCard card = read(xml);
			assertEquals("1234", card.getID());
			assertEquals("Erika & Max Mustermann", card.getCardholderName());
			assertNull(card.getPaymentMeansInformation());
		}
	}

	@Test
	public void testOptionalFields() throws Exception {
		String xml = generate(createInvoice(new PaymentCard("1234", " ").setPaymentMeansCode("55").setPaymentMeansInformation("Debit & prepaid card")), "EN16931");
		assertFalse(xml.contains("CardholderName"));
		PaymentCard card = read(xml);
		assertEquals("55", card.getPaymentMeansCode());
		assertEquals("Debit & prepaid card", card.getPaymentMeansInformation());

		card = read(xml.replace(">1234<", "> 1234 <").replace("Debit &amp; prepaid card", " "));
		assertEquals("1234", card.getID());
		assertNull(card.getPaymentMeansInformation());
		assertNull(read(xml.replace(">1234<", "> <")));
		assertEquals("48", read(xml.replace("<ram:TypeCode>55</ram:TypeCode>", "")).getPaymentMeansCode());
		String blank = generate(createInvoice(new PaymentCard(" ").setPaymentMeansInformation(" ")), "EN16931");
		assertFalse(blank.contains("ApplicableTradeSettlementFinancialCard"));
		assertFalse(blank.contains("<ram:Information>"));

		IZUGFeRDTradeSettlementCard custom = () -> "1234";
		assertEquals(new PaymentCard("1234").getSettlementXML(Profiles.getByName("EN16931")), custom.getSettlementXML(Profiles.getByName("EN16931")));
	}

	@Test
	public void testSharedWithBankAccount() throws Exception {
		String card = "<ram:ApplicableTradeSettlementFinancialCard><ram:ID>1234</ram:ID></ram:ApplicableTradeSettlementFinancialCard>";
		String ublCard = "<cac:CardAccount><cbc:PrimaryAccountNumberID>1234</cbc:PrimaryAccountNumberID><cbc:NetworkID>NA</cbc:NetworkID></cac:CardAccount>";
		String[] sources = {
			readResource("cii/01.01a-INVOICE.cii.xml").replace("<ram:PayeePartyCreditorFinancialAccount>", card + "<ram:PayeePartyCreditorFinancialAccount>"),
			readResource("cii/minimalDebit.xml").replace("<ram:PayerPartyDebtorFinancialAccount>", card + "<ram:PayerPartyDebtorFinancialAccount>"),
			readResource("ubl/01.01a-INVOICE.ubl.xml").replace("<cbc:PaymentMeansCode>58</cbc:PaymentMeansCode>", "<cbc:PaymentMeansCode>30</cbc:PaymentMeansCode>" + ublCard),
			readResource("ubl/not_validating_full_invoice_based_onTest_EeISI_300_CENfullmodel.ubl.xml")
		};
		for (String source : sources) {
			Invoice invoice = readInvoice(source);
			String xml = generate(invoice, "EN16931");
			assertThat(xml).valueByXPath("count(" + MEANS + ")").asInt().isEqualTo(1);
			assertThat(xml).valueByXPath(CARD + "[following-sibling::*[contains(local-name(), 'FinancialAccount')]]/*[local-name()='ID']").isEqualTo("1234");
			assertThat(generate(invoice, "BASIC")).valueByXPath("count(" + MEANS + ")").asInt().isEqualTo(1);
		}

		Invoice separate = createInvoice(new PaymentCard("1234"));
		separate.getSender().addBankDetails(new BankDetails("DE88200800000970375700"));
		assertThat(generate(separate, "EN16931")).valueByXPath("count(" + MEANS + ")").asInt().isEqualTo(2);
	}

	@Test
	public void testBasicProfilesKeepOnlyTheCode() {
		for (String profile : new String[]{"BASICWL", "BASIC"}) {
			String xml = generate(createInvoice(new PaymentCard("1234", "Erika Mustermann").setPaymentMeansInformation("Card")), profile);
			assertThat(xml).valueByXPath(MEANS + "/*[local-name()='TypeCode']").isEqualTo("48");
			assertFalse(xml.contains("ApplicableTradeSettlementFinancialCard"), profile);
			assertFalse(xml.contains("<ram:Information>"), profile);
		}
	}

	@Test
	public void testNoEmptyPaymentTerms() {
		Invoice invoice = createInvoice(new PaymentCard("1234")).setDueDate(null).setTotalPrepaidAmount(new BigDecimal("119.00"));
		assertFalse(generate(invoice, "XRechnung").contains("SpecifiedTradePaymentTerms"));
		OXPullProvider order = new OXPullProvider();
		order.generateXML(invoice);
		assertFalse(new String(order.getXML(), StandardCharsets.UTF_8).contains("SpecifiedTradePaymentTerms"));

		invoice.getSender().addDebitDetails(new DirectDebit("DE88200800000970375700", "MANDAT-1"));
		assertTrue(generate(invoice, "XRechnung").contains("<ram:DirectDebitMandateID>MANDAT-1</ram:DirectDebitMandateID>"));
	}

	@Test
	public void testReadFromUBL() throws Exception {
		String invoice = readResource("ubl/01.01a-INVOICE.ubl.xml");
		String creditNote = readResource("ubl/UBL-CreditNote-2.1-Example.ubl.xml").replaceFirst("<cac:TaxTotal>", UBL_MEANS + "<cac:TaxTotal>");
		for (String xml : new String[]{invoice.replaceFirst("(?s)<cac:PaymentMeans>.*?</cac:PaymentMeans>", UBL_MEANS), creditNote}) {
			PaymentCard card = read(xml);
			assertEquals("1234", card.getID());
			assertEquals("Erika Mustermann", card.getCardholderName());
			assertEquals("54", card.getPaymentMeansCode());
			assertEquals("Credit card", card.getPaymentMeansInformation());
		}
	}

	@Test
	public void testRoundTripInJSON() throws Exception {
		ObjectMapper mapper = new ObjectMapper();
		String json = mapper.writeValueAsString(createInvoice(new PaymentCard("1234", "Erika Mustermann").setPaymentMeansCode("54")));
		assertEquals("1234", mapper.readTree(json).at("/sender/cardDetails/0/id").asText());
		PaymentCard card = mapper.readValue(json, Invoice.class).getSender().getCardDetails().get(0);
		assertEquals("1234", card.getID());
		assertEquals("Erika Mustermann", card.getCardholderName());
		assertEquals("54", card.getPaymentMeansCode());
	}
}
