package org.mustangproject.ZUGFeRD;

import org.junit.jupiter.api.Test;
import org.mustangproject.Invoice;
import org.mustangproject.Item;
import org.mustangproject.Product;
import org.mustangproject.TradeParty;

import java.math.BigDecimal;
import java.util.Date;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

public class LineShipToImportTest {

	@Test
	public void eachLineGetsItsOwnShipToAndHeaderKeepsItsOwn() throws Exception {
		File file = new File("src/test/resources/cii/header-ship-to-with-line-ship-to.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.fromXML(new String(java.nio.file.Files.readAllBytes(file.toPath()), java.nio.charset.StandardCharsets.UTF_8));
		Invoice invoice = zii.extractInvoice();
		IZUGFeRDExportableItem[] items = invoice.getZFItems();
		assertEquals(2, items.length);
		assertEquals("SHIP-001", items[0].getLineShipTo().getID());
		assertEquals("Test delivery site 1", items[0].getLineShipTo().getName());
		assertEquals("SHIP-002", items[1].getLineShipTo().getID());
		assertEquals("Test delivery site 2", items[1].getLineShipTo().getName());
		assertNotNull(invoice.getDeliveryAddress());
		assertNull(invoice.getDeliveryAddress().getID());
		assertEquals("Test header delivery recipient", invoice.getDeliveryAddress().getName());
	}

	@Test
	public void lineShipToSurvivesExtendedRoundTrip() throws Exception {
		Invoice invoice = new Invoice().setNumber("RT-1").setIssueDate(new Date()).setDeliveryDate(new Date()).setDueDate(new Date()).setCurrency("EUR")
			.setSender(new TradeParty("Seller", "1 Street", "10115", "Berlin", "DE").addVATID("DE123456789"))
			.setRecipient(new TradeParty("Buyer", "2 Street", "10115", "Berlin", "DE"));
		TradeParty shipTo = new TradeParty("Site A", "3 Street", "10115", "Berlin", "DE");
		shipTo.setID("SITE-A");
		invoice.addItem(new Item(new Product("P", "d", "C62", new BigDecimal("19")), BigDecimal.TEN, BigDecimal.ONE).setLineShipTo(shipTo));
		ZUGFeRD2PullProvider provider = new ZUGFeRD2PullProvider();
		provider.setProfile(Profiles.getByName("EXTENDED"));
		provider.generateXML(invoice);
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.fromXML(new String(provider.getXML(), java.nio.charset.StandardCharsets.UTF_8));
		Invoice back = zii.extractInvoice();
		assertEquals("SITE-A", back.getZFItems()[0].getLineShipTo().getID());
		assertEquals("Site A", back.getZFItems()[0].getLineShipTo().getName());
	}
}
