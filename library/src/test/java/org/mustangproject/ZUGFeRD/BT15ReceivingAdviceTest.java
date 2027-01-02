package org.mustangproject.ZUGFeRD;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mustangproject.Invoice;
import org.mustangproject.Item;
import org.mustangproject.Product;
import org.mustangproject.ReferencedDocument;
import org.mustangproject.TradeParty;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.xmlunit.assertj.XmlAssert.assertThat;

public class BT15ReceivingAdviceTest {

	private static final String REFERENCE = "RAR123456789";

	private static Invoice createInvoice(ReferencedDocument reference) {
		return new Invoice()
			.setNumber("RE-2026-0815")
			.setIssueDate(new Date())
			.setDeliveryDate(new Date())
			.setDueDate(new Date())
			.setSender(new TradeParty("Mustertechnik GmbH", "Industriestrasse 12", "30159", "Hannover", "DE").addVATID("DE123456789"))
			.setRecipient(new TradeParty("Kunde AG", "Beispielweg 5", "10115", "Berlin", "DE"))
			.addItem(new Item(new Product("Service", "", "C62", new BigDecimal("19")), new BigDecimal("100.00"), BigDecimal.ONE))
			.setReceivingAdviceReferencedDocument(reference);
	}

	private static String generate(Invoice invoice, String profile) {
		ZUGFeRD2PullProvider provider = new ZUGFeRD2PullProvider();
		provider.setProfile(Profiles.getByName(profile));
		provider.generateXML(invoice);
		return new String(provider.getXML(), StandardCharsets.UTF_8);
	}

	private static ReferencedDocument read(String xml) throws Exception {
		ZUGFeRDInvoiceImporter importer = new ZUGFeRDInvoiceImporter();
		importer.doIgnoreCalculationErrors();
		importer.fromXML(xml);
		return importer.extractInvoice().getReceivingAdviceReferencedDocument();
	}

	private static String readResource(String path) throws Exception {
		return Files.readString(ResourceCase.getResourceAsPath(path), StandardCharsets.UTF_8);
	}

	@Test
	public void testRoundTripInCII() throws Exception {
		for (String profile : new String[]{"EN16931", "XRechnung", "EXTENDED", "EXTENDED-CTC-FR"}) {
			String xml = generate(createInvoice(new ReferencedDocument(REFERENCE)), profile);
			assertThat(xml).valueByXPath("//*[local-name()='ApplicableHeaderTradeDelivery']/*[local-name()='ReceivingAdviceReferencedDocument']/*[local-name()='IssuerAssignedID']").isEqualTo(REFERENCE);
			assertEquals(REFERENCE, read(xml).getIssuerAssignedID());
		}
	}

	@Test
	public void testDateInExtended() throws Exception {
		Date date = new SimpleDateFormat("yyyyMMdd").parse("20261115");
		String xml = generate(createInvoice(new ReferencedDocument(REFERENCE, date)), "EXTENDED");
		assertEquals(date, read(xml).getFormattedIssueDateTime());
	}

	@Test
	public void testNotWritten() {
		for (String profile : new String[]{"MINIMUM", "BASICWL", "BASIC"}) {
			String xml = generate(createInvoice(new ReferencedDocument(REFERENCE)), profile);
			assertFalse(xml.contains("ReceivingAdviceReferencedDocument"), profile);
		}
		assertFalse(generate(createInvoice(new ReferencedDocument(" ")), "EN16931").contains("ReceivingAdviceReferencedDocument"));
	}

	@Test
	public void testReadFromUBL() throws Exception {
		assertEquals("ghi", read(readResource("ubl/BT-128.ubl.xml")).getIssuerAssignedID());

		String creditNote = readResource("ubl/UBL-CreditNote-2.1-Example.ubl.xml");
		assertNull(read(creditNote));
		creditNote = creditNote.replace("<cac:ContractDocumentReference>",
			"<cac:ReceiptDocumentReference><cbc:ID>" + REFERENCE + "</cbc:ID></cac:ReceiptDocumentReference><cac:ContractDocumentReference>");
		assertEquals(REFERENCE, read(creditNote).getIssuerAssignedID());
	}

	@Test
	public void testRoundTripInJSON() throws Exception {
		ObjectMapper mapper = new ObjectMapper();
		String json = mapper.writeValueAsString(createInvoice(new ReferencedDocument(REFERENCE)));
		assertTrue(json.contains("\"receivingAdviceReferencedDocument\":{\"issuerAssignedID\":\"" + REFERENCE + "\"}"));
		assertEquals(REFERENCE, mapper.readValue(json, Invoice.class).getReceivingAdviceReferencedDocument().getIssuerAssignedID());
	}
}
