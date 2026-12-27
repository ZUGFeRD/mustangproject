package org.mustangproject.validator;

import org.junit.jupiter.api.Test;
import org.mustangproject.Contact;
import org.mustangproject.Invoice;
import org.mustangproject.Item;
import org.mustangproject.Product;
import org.mustangproject.TradeParty;
import org.mustangproject.ZUGFeRD.Profiles;
import org.mustangproject.ZUGFeRD.ZUGFeRD2PullProvider;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BasicProfileTradePartyValidationTest {

	private Invoice buildInvoiceWithSenderContactAndDescription() {
		TradeParty sender = new TradeParty("Mustertechnik GmbH", "Industriestrasse 12", "30159", "Hannover", "DE")
			.addVATID("DE123456789")
			.setDescription("Registered at Amtsgericht Hannover")
			.setContact(new Contact("Max Mustermann", "+495111234567", "max.mustermann@example.de"));

		TradeParty buyer = new TradeParty("Kunde AG", "Beispielweg 5", "10115", "Berlin", "DE")
			.setContact(new Contact("Erika Musterfrau", "+4930123456", "erika@example.de"));

		return new Invoice()
			.setNumber("RE-2026-BASIC-1")
			.setIssueDate(new Date())
			.setDeliveryDate(new Date())
			.setDueDate(new Date())
			.setCurrency("EUR")
			.setSender(sender)
			.setRecipient(buyer)
			.addItem(new Item(new Product("Service", "", "C62", new BigDecimal("19")), new BigDecimal("100.00"), BigDecimal.ONE));
	}

	@Test
	void testBasicProfileOmitsDefinedTradeContactAndDescriptionAndValidates() {
		ZUGFeRD2PullProvider provider = new ZUGFeRD2PullProvider();
		provider.setProfile(Profiles.getByName("BASIC"));
		provider.generateXML(buildInvoiceWithSenderContactAndDescription());

		byte[] xmlData = provider.getXML();
		assertNotNull(xmlData);
		String xml = new String(xmlData, StandardCharsets.UTF_8);

		assertFalse(xml.contains("<ram:DefinedTradeContact>"), "BASIC TradePartyType does not allow DefinedTradeContact");
		assertFalse(xml.contains("<ram:Description>Registered at Amtsgericht Hannover</ram:Description>"), "BASIC TradePartyType does not allow seller Description");

		ZUGFeRDValidator validator = new ZUGFeRDValidator();
		String report = validator.validate(xmlData, "invoice.xml");
		assertTrue(validator.wasCompletelyValid(), "Generated BASIC XML must pass full schema validation:\n" + report);
	}

	@Test
	void testBasicWLAndMinimumOmitDefinedTradeContactAndDescription() {
		for (String profileName : new String[]{"BASICWL", "MINIMUM"}) {
			ZUGFeRD2PullProvider provider = new ZUGFeRD2PullProvider();
			provider.setProfile(Profiles.getByName(profileName));
			provider.generateXML(buildInvoiceWithSenderContactAndDescription());

			String xml = new String(provider.getXML(), StandardCharsets.UTF_8);
			assertFalse(xml.contains("<ram:DefinedTradeContact>"), profileName + " must omit DefinedTradeContact");
			assertFalse(xml.contains("<ram:Description>Registered at Amtsgericht Hannover</ram:Description>"), profileName + " must omit seller Description");
		}
	}

	@Test
	void testEN16931RetainsDefinedTradeContactAndDescriptionAndValidates() {
		ZUGFeRD2PullProvider provider = new ZUGFeRD2PullProvider();
		provider.setProfile(Profiles.getByName("EN16931"));
		provider.generateXML(buildInvoiceWithSenderContactAndDescription());

		byte[] xmlData = provider.getXML();
		String xml = new String(xmlData, StandardCharsets.UTF_8);

		assertTrue(xml.contains("<ram:DefinedTradeContact>"), "EN16931 should retain DefinedTradeContact");
		assertTrue(xml.contains("<ram:Description>Registered at Amtsgericht Hannover</ram:Description>"), "EN16931 should retain seller Description");

		ZUGFeRDValidator validator = new ZUGFeRDValidator();
		String report = validator.validate(xmlData, "invoice.xml");
		assertTrue(validator.wasCompletelyValid(), "Generated EN16931 XML must pass full schema validation:\n" + report);
	}
}
