package org.mustangproject.validator;

import org.junit.jupiter.api.Test;
import org.mustangproject.Invoice;
import org.mustangproject.Item;
import org.mustangproject.Product;
import org.mustangproject.ReferencedDocument;
import org.mustangproject.TradeParty;
import org.mustangproject.ZUGFeRD.Profiles;
import org.mustangproject.ZUGFeRD.ZUGFeRD2PullProvider;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertTrue;

class BT15ReceivingAdviceValidationTest {

	@Test
	void testReceivingAdviceValidates() {
		Invoice invoice = new Invoice()
			.setNumber("RE-2026-0815")
			.setIssueDate(new Date())
			.setDeliveryDate(new Date())
			.setDueDate(new Date())
			.setSender(new TradeParty("Mustertechnik GmbH", "Industriestrasse 12", "30159", "Hannover", "DE").addVATID("DE123456789"))
			.setRecipient(new TradeParty("Kunde AG", "Beispielweg 5", "10115", "Berlin", "DE"))
			.addItem(new Item(new Product("Service", "", "C62", new BigDecimal("19")), new BigDecimal("100.00"), BigDecimal.ONE))
			.setDespatchAdviceReferencedDocument(new ReferencedDocument("DESADV-4711"))
			.setDeliveryNoteReferencedDocument(new ReferencedDocument("0815"));

		for (String profile : new String[]{"EN16931", "EXTENDED"}) {
			Date date = "EXTENDED".equals(profile) ? new Date() : null;
			invoice.setReceivingAdviceReferencedDocument(new ReferencedDocument("RAR123456789", date));

			ZUGFeRD2PullProvider provider = new ZUGFeRD2PullProvider();
			provider.setProfile(Profiles.getByName(profile));
			provider.generateXML(invoice);

			byte[] xml = provider.getXML();
			assertTrue(new String(xml, StandardCharsets.UTF_8).contains("<ram:ReceivingAdviceReferencedDocument>"), profile);

			ZUGFeRDValidator validator = new ZUGFeRDValidator();
			String report = validator.validate(xml, "invoice.xml");
			assertTrue(validator.wasCompletelyValid(), profile + ":\n" + report);
		}
	}
}
