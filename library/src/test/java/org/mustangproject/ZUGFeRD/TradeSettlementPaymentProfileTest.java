package org.mustangproject.ZUGFeRD;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.mustangproject.BankDetails;

/**
 * Checks which optional payment means elements are written per profile
 */
class TradeSettlementPaymentProfileTest {

	private String settlementXML(Profile profile) {
		BankDetails bankDetails = new BankDetails("DE88200800000970375700", "COBADEFFXXX")
			.setAccountName("Seller bank account")
			.setPaymentMeansInformation("Bank transfer");
		return bankDetails.getSettlementXML(profile);
	}

	@Test
	void zf2BasicAndBasicWLOmitAccountNameBicAndInformation() {
		for (Profile profile : new Profile[]{Profiles.getByName("Basic", 2), Profiles.getByName("BasicWL", 2)}) {
			String xml = settlementXML(profile);
			assertTrue(xml.contains("<ram:IBANID>DE88200800000970375700</ram:IBANID>"), profile.getName());
			assertFalse(xml.contains("<ram:AccountName>"), profile.getName());
			assertFalse(xml.contains("<ram:BICID>"), profile.getName());
			assertFalse(xml.contains("<ram:Information>"), profile.getName());
		}
	}

	@Test
	void zf1BasicKeepsAccountNameAndBicButOmitsInformation() {
		String xml = settlementXML(Profiles.getByName("Basic", 1));
		assertTrue(xml.contains("<ram:AccountName>Seller bank account</ram:AccountName>"));
		assertTrue(xml.contains("<ram:BICID>COBADEFFXXX</ram:BICID>"));
		assertFalse(xml.contains("<ram:Information>"));
	}

	@Test
	void en16931KeepsAllElements() {
		String xml = settlementXML(Profiles.getByName("EN16931", 2));
		assertTrue(xml.contains("<ram:AccountName>Seller bank account</ram:AccountName>"));
		assertTrue(xml.contains("<ram:BICID>COBADEFFXXX</ram:BICID>"));
		assertTrue(xml.contains("<ram:Information>Bank transfer</ram:Information>"));
	}
}
