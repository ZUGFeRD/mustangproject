package org.mustangproject.validator;

import org.junit.jupiter.api.Test;
import org.mustangproject.BankDetails;
import org.mustangproject.Contact;
import org.mustangproject.Invoice;
import org.mustangproject.Item;
import org.mustangproject.PaymentCard;
import org.mustangproject.Product;
import org.mustangproject.TradeParty;
import org.mustangproject.ZUGFeRD.Profiles;
import org.mustangproject.ZUGFeRD.ZUGFeRD2PullProvider;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertTrue;

class BG18PaymentCardValidationTest {

	private static Invoice createInvoice() {
		return new Invoice()
			.setNumber("RE-2026-0815")
			.setReferenceNumber("04011000-12345-03")
			.setIssueDate(new Date())
			.setDeliveryDate(new Date())
			.setTotalPrepaidAmount(new BigDecimal("119.00"))
			.setSender(new TradeParty("Mustertechnik GmbH", "Industriestrasse 12", "30159", "Hannover", "DE").addVATID("DE123456789").setEmail("seller@example.org")
				.setContact(new Contact("Max Mustermann", "+495111234567", "seller@example.org"))
				.addCardDetails(new PaymentCard("1234", "Erika Mustermann").setPaymentMeansInformation("Card payment")))
			.setRecipient(new TradeParty("Kunde AG", "Beispielweg 5", "10115", "Berlin", "DE").setEmail("buyer@example.org"))
			.addItem(new Item(new Product("Service", "", "C62", new BigDecimal("19")), new BigDecimal("100.00"), BigDecimal.ONE));
	}

	@Test
	void testPaymentCardValidates() {
		assertValid(createInvoice(), "48", "EN16931", "XRechnung", "EXTENDED", "BASIC");
	}

	@Test
	void testPaymentCardSharedWithBankAccountValidates() {
		Invoice invoice = createInvoice();
		invoice.getSender().addBankDetails(new BankDetails("DE88200800000970375700").setPaymentMeansCode("30").setPaymentMeansInformation("Virement"));
		invoice.getSender().getCardDetails().get(0).setPaymentMeansCode("30").setPaymentMeansInformation("Virement");
		assertValid(invoice, "30", "EN16931", "EXTENDED", "BASIC");
	}

	private static void assertValid(Invoice invoice, String code, String... profiles) {
		for (String profile : profiles) {
			ZUGFeRD2PullProvider provider = new ZUGFeRD2PullProvider();
			provider.setProfile(Profiles.getByName(profile));
			provider.generateXML(invoice);

			byte[] xml = provider.getXML();
			assertTrue(new String(xml, StandardCharsets.UTF_8).contains("<ram:TypeCode>" + code + "</ram:TypeCode>"), profile);

			ZUGFeRDValidator validator = new ZUGFeRDValidator();
			String report = validator.validate(xml, "invoice.xml");
			assertTrue(validator.wasCompletelyValid(), profile + ":\n" + report);
		}
	}
}
