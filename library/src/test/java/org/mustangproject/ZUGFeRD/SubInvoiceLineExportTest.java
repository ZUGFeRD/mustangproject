package org.mustangproject.ZUGFeRD;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import org.junit.jupiter.api.Test;
import org.mustangproject.Contact;
import org.mustangproject.Invoice;
import org.mustangproject.Item;
import org.mustangproject.Product;
import org.mustangproject.TradeParty;


public class SubInvoiceLineExportTest {

	private static final String TARGET_PDF = "./target/testout-SubInvoiceLines.pdf";
	private static final String TARGET_VATLESS_PDF = "./target/testout-SubInvoiceLines_Vatless_Parent.pdf";

	@Test
	public void testSubInvoiceLineExportRoundTrip() throws Exception {

		// -- Build invoice with hierarchical positions --
		TradeParty sender = new TradeParty("Test Seller", "Test Street 1", "12345", "Test City", "DE")
			.addTaxID("DE123456789")
			.addVATID("DE123456789");
		Contact senderContact = new Contact("Max Mustermann", "012345", "max@test.de");
		sender.setContact(senderContact);

		TradeParty recipient = new TradeParty("Test Buyer", "Buyer Street 1", "54321", "Buyer City", "DE")
			.addVATID("DE987654321");

		// DETAIL line 0101: child of group 01
		Item detail0101 = new Item(
			new Product("Laser printer", "", "H87", new BigDecimal("19")),
			new BigDecimal("300.00"),
			new BigDecimal("2.0000")
		);
		detail0101.setId("0101");
		detail0101.setParentLineID("01");
		detail0101.setLineStatusReasonCode("DETAIL");

		// DETAIL line 0102: child of group 01
		Item detail0102 = new Item(
			new Product("Ink printer", "", "H87", new BigDecimal("19")),
			new BigDecimal("150.00"),
			new BigDecimal("3.0000")
		);
		detail0102.setId("0102");
		detail0102.setParentLineID("01");
		detail0102.setLineStatusReasonCode("DETAIL");

		// INFORMATION line 0103: child of group 01, non-calculation-relevant
		Item info0103 = new Item(
			new Product("Setup instructions", "", "H87", new BigDecimal("19")),
			new BigDecimal("0.00"),
			new BigDecimal("1.0000")
		);
		info0103.setId("0103");
		info0103.setParentLineID("01");
		info0103.setLineStatusReasonCode("INFORMATION");

		// GROUP line 01: parent, LineTotalAmount = sum of DETAIL children = 1050
		Item group01 = new Item(
			new Product("Hardware bundle", "", "H87", new BigDecimal("19")),
			new BigDecimal("1050.00"),
			new BigDecimal("1.0000")
		);
		group01.setId("01");
		group01.setLineStatusReasonCode("GROUP");

		Invoice invoice = new Invoice()
			.setNumber("SUB-INV-001")
			.setIssueDate(new Date())
			.setDeliveryDate(new Date())
			.setDueDate(new Date())
			.setSender(sender)
			.setRecipient(recipient)
			.setCurrency("EUR")
			.setPaymentTermDescription("Net 30")
			.addItem(detail0101)
			.addItem(detail0102)
			.addItem(info0103)
			.addItem(group01);

		// -- Export to PDF with EXTENDED profile --
		try (InputStream sourcePDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505PDFA3.pdf");
			 ZUGFeRDExporterFromA3 exporter = new ZUGFeRDExporterFromA3() ) {

			exporter.setProducer("Mustang SubInvoiceLine Test")
				 .setCreator("Test")
				 .setZUGFeRDVersion(2)
				 .setProfile("EXTENDED")
				 .load(sourcePDF);

			exporter.setTransaction(invoice);

			// Verify XML contains the hierarchical elements
			String xml = new String(exporter.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(xml.contains("<ram:ParentLineID>01</ram:ParentLineID>"),
				"XML must contain ParentLineID element");
			assertTrue(xml.contains("<ram:LineStatusReasonCode>DETAIL</ram:LineStatusReasonCode>"),
				"XML must contain DETAIL LineStatusReasonCode");
			assertTrue(xml.contains("<ram:LineStatusReasonCode>GROUP</ram:LineStatusReasonCode>"),
				"XML must contain GROUP LineStatusReasonCode");
			assertTrue(xml.contains("<ram:LineStatusReasonCode>INFORMATION</ram:LineStatusReasonCode>"),
				"XML must contain INFORMATION LineStatusReasonCode");

			exporter.export(TARGET_PDF);
		}

		// -- Re-import and verify round-trip --
		ZUGFeRDImporter importer = new ZUGFeRDImporter(TARGET_PDF);
		Invoice reimported = new Invoice();
		importer.extractInto(reimported);

		// Find items by ID
		Item rDetail0101 = findItemById(reimported, "0101");
		assertNotNull(rDetail0101, "DETAIL item 0101 must be reimported");
		assertEquals("01", rDetail0101.getParentLineID());
		assertEquals("DETAIL", rDetail0101.getLineStatusReasonCode());
		assertTrue(rDetail0101.isCalculationRelevant());

		Item rDetail0102 = findItemById(reimported, "0102");
		assertNotNull(rDetail0102, "DETAIL item 0102 must be reimported");
		assertEquals("01", rDetail0102.getParentLineID());
		assertEquals("DETAIL", rDetail0102.getLineStatusReasonCode());
		assertTrue(rDetail0102.isCalculationRelevant());

		Item rInfo0103 = findItemById(reimported, "0103");
		assertNotNull(rInfo0103, "INFORMATION item 0103 must be reimported");
		assertEquals("01", rInfo0103.getParentLineID());
		assertEquals("INFORMATION", rInfo0103.getLineStatusReasonCode());
		assertFalse(rInfo0103.isCalculationRelevant());

		Item rGroup01 = findItemById(reimported, "01");
		assertNotNull(rGroup01, "GROUP item 01 must be reimported");
		assertNull(rGroup01.getParentLineID());
		assertEquals("GROUP", rGroup01.getLineStatusReasonCode());
		assertFalse(rGroup01.isCalculationRelevant());

		// Verify only DETAIL lines contribute to totals
		// DETAIL: 0101=600, 0102=450 = 1050
		TransactionCalculator tc = new TransactionCalculator(reimported);
		assertEquals(new BigDecimal("1050.00"), tc.getTotal().setScale(2));
	}



	@Test
	public void testParentLinesWithoutVAT() throws Exception {

		// -- Build invoice with hierarchical positions --
		TradeParty sender = new TradeParty("Test Seller", "Test Street 1", "12345", "Test City", "DE")
			.addTaxID("DE123456789")
			.addVATID("DE123456789");
		Contact senderContact = new Contact("Max Mustermann", "012345", "max@test.de");
		sender.setContact(senderContact);

		TradeParty recipient = new TradeParty("Test Buyer", "Buyer Street 1", "54321", "Buyer City", "DE")
			.addVATID("DE987654321");

		// DETAIL line 0101: child of group 01
		Item detail0101 = new Item(
			new Product("Laser printer", "", "H87", new BigDecimal("19")),
			new BigDecimal("100.00"),
			new BigDecimal("1.0000")
		);
		detail0101.setId("0101");
		detail0101.setParentLineID("01");
		detail0101.setLineStatusReasonCode("DETAIL");

		// DETAIL line 0102: child of group 01
		Item detail0102 = new Item(
			new Product("Ink printer", "", "H87", new BigDecimal("7")),
			new BigDecimal("100.00"),
			new BigDecimal("1.0000")
		);
		detail0102.setId("0102");
		detail0102.setParentLineID("01");
		detail0102.setLineStatusReasonCode("DETAIL");


		// GROUP line 01: parent, LineTotalAmount = sum of DETAIL children = 1050
		Item group01 = new Item(
			new Product("Hardware bundle", "", "H87"),
			new BigDecimal("200.00"),
			new BigDecimal("1.0000")
		);
		group01.setId("01");
		group01.setLineStatusReasonCode("GROUP");

		Invoice invoice = new Invoice()
			.setNumber("SUB-INV-002")
			.setIssueDate(new Date())
			.setDeliveryDate(new Date())
			.setDueDate(new Date())
			.setSender(sender)
			.setRecipient(recipient)
			.setCurrency("EUR")
			.setPaymentTermDescription("Net 30")
			.addItem(detail0101)
			.addItem(detail0102)
			.addItem(group01);

		// -- Export to PDF with EXTENDED profile --
		try (InputStream sourcePDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505PDFA3.pdf");
		     ZUGFeRDExporterFromA3 exporter = new ZUGFeRDExporterFromA3() ) {

			exporter.setProducer("Mustang SubInvoiceLine Test")
				.setCreator("Test")
				.setZUGFeRDVersion(2)
				.setProfile("EXTENDED")
				.load(sourcePDF);

			exporter.setTransaction(invoice);

			// Verify XML contains the hierarchical elements
			String xml = new String(exporter.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(xml.contains("<ram:ParentLineID>01</ram:ParentLineID>"),
				"XML must contain ParentLineID element");
			assertTrue(xml.contains("<ram:LineStatusReasonCode>DETAIL</ram:LineStatusReasonCode>"),
				"XML must contain DETAIL LineStatusReasonCode");
			assertTrue(xml.contains("<ram:LineStatusReasonCode>GROUP</ram:LineStatusReasonCode>"),
				"XML must contain GROUP LineStatusReasonCode");
			assertFalse(lineXML(xml, "01").contains("ApplicableTradeTax"), "the parent item must not state any VAT");
			assertTrue(lineXML(xml, "0101").contains("<ram:RateApplicablePercent>19.00</ram:RateApplicablePercent>"));
			assertTrue(lineXML(xml, "0102").contains("<ram:RateApplicablePercent>7.00</ram:RateApplicablePercent>"));

			exporter.export(TARGET_VATLESS_PDF);
		}

		// -- Re-import and verify round-trip --
		ZUGFeRDImporter importer = new ZUGFeRDImporter(TARGET_VATLESS_PDF);
		Invoice reimported = new Invoice();
		importer.extractInto(reimported);

		// Find items by ID
		Item rDetail0101 = findItemById(reimported, "0101");
		assertNotNull(rDetail0101, "DETAIL item 0101 must be reimported");
		assertEquals("01", rDetail0101.getParentLineID());
		assertEquals("DETAIL", rDetail0101.getLineStatusReasonCode());
		assertTrue(rDetail0101.isCalculationRelevant());

		Item rDetail0102 = findItemById(reimported, "0102");
		assertNotNull(rDetail0102, "DETAIL item 0102 must be reimported");
		assertEquals("01", rDetail0102.getParentLineID());
		assertEquals("DETAIL", rDetail0102.getLineStatusReasonCode());
		assertTrue(rDetail0102.isCalculationRelevant());

		Item rGroup01 = findItemById(reimported, "01");
		assertNotNull(rGroup01, "GROUP item 01 must be reimported");
		assertNull(rGroup01.getParentLineID());
		assertEquals("GROUP", rGroup01.getLineStatusReasonCode());
		assertFalse(rGroup01.isCalculationRelevant());

		// Verify only DETAIL lines contribute to totals
		// DETAIL: 0101=600, 0102=450 = 1050
		TransactionCalculator tc = new TransactionCalculator(reimported);
		assertEquals(new BigDecimal("200.00"), tc.getTotal().setScale(2));

		// the missing VAT must survive the import, and also exporting the imported invoice again
		assertNull(rGroup01.getProduct().getVATPercent());
		assertEquals(0, new BigDecimal("19").compareTo(rDetail0101.getProduct().getVATPercent()));
		assertEquals(0, new BigDecimal("7").compareTo(rDetail0102.getProduct().getVATPercent()));
		assertFalse(lineXML(toXML(reimported, "EXTENDED"), "01").contains("ApplicableTradeTax"));

		// other profiles do not know parent items, there every item needs its VAT category
		assertTrue(lineXML(toXML(reimported, "EN16931"), "01").contains("<ram:CategoryCode>Z</ram:CategoryCode>"));
	}

	/** an ordinary item without VAT rate is zero rated, only parent items may omit the VAT */
	@Test
	public void testOrdinaryLineWithoutVATIsZeroRated() {
		Item item = new Item(new Product("Zero rated", "", "H87"), new BigDecimal("10.00"), new BigDecimal("1.0000"));
		item.setId("1");
		Invoice invoice = new Invoice().setNumber("SUB-INV-003").setIssueDate(new Date()).setDeliveryDate(new Date()).setDueDate(new Date())
			.setSender(new TradeParty("Test Seller", "Test Street 1", "12345", "Test City", "DE").addVATID("DE123456789"))
			.setRecipient(new TradeParty("Test Buyer", "Buyer Street 1", "54321", "Buyer City", "DE"))
			.addItem(item);

		String line = lineXML(toXML(invoice, "EXTENDED"), "1");
		assertTrue(line.contains("<ram:CategoryCode>Z</ram:CategoryCode>"));
		assertTrue(line.contains("<ram:RateApplicablePercent>0.00</ram:RateApplicablePercent>"));
	}

	private static String toXML(Invoice invoice, String profile) {
		ZUGFeRD2PullProvider provider = new ZUGFeRD2PullProvider();
		provider.setProfile(Profiles.getByName(profile));
		provider.generateXML(invoice);
		return new String(provider.getXML(), StandardCharsets.UTF_8);
	}

	/** @return the XML of the item with the given line ID */
	private static String lineXML(String xml, String lineID) {
		for (String line : xml.split("<ram:IncludedSupplyChainTradeLineItem>")) {
			if (line.contains("<ram:LineID>" + lineID + "</ram:LineID>")) {
				return line.substring(0, line.indexOf("</ram:IncludedSupplyChainTradeLineItem>"));
			}
		}
		throw new AssertionError("no item " + lineID);
	}

	private Item findItemById(Invoice invoice, String id) {
		for (IZUGFeRDExportableItem item : invoice.getZFItems()) {
			if (item instanceof Item && id.equals(item.getId())) {
				return (Item) item;
			}
		}
		return null;
	}
}
