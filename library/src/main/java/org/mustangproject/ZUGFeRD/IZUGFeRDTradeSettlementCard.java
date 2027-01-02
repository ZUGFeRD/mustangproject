package org.mustangproject.ZUGFeRD;

import java.util.Arrays;
import java.util.List;

import org.mustangproject.XMLTools;
import org.mustangproject.util.StringUtils;

/**
 * payment by card (BG-18)
 */
public interface IZUGFeRDTradeSettlementCard extends IZUGFeRDTradeSettlement {

	@Override
	default String getSettlementXML(Profile profile) {
		List<Profile> cardProfiles = Arrays.asList(Profiles.getByName("EN16931", 2), Profiles.getByName("XRechnung", 2),
			Profiles.getByName("EXTENDED", 2), Profiles.getByName("EXTENDED-CTC-FR", 2));

		String xml = "<ram:SpecifiedTradeSettlementPaymentMeans>"
				+ "<ram:TypeCode>" + XMLTools.encodeXML(getPaymentMeansCode()) + "</ram:TypeCode>";
		if (cardProfiles.contains(profile)) {
			if (StringUtils.isNotBlank(getPaymentMeansInformation())) {
				xml += "<ram:Information>" + XMLTools.encodeXML(getPaymentMeansInformation()) + "</ram:Information>";
			}
			if (StringUtils.isNotBlank(getID())) {
				xml += "<ram:ApplicableTradeSettlementFinancialCard>"
						+ "<ram:ID>" + XMLTools.encodeXML(getID()) + "</ram:ID>"
						+ (StringUtils.isNotBlank(getCardholderName()) ? "<ram:CardholderName>" + XMLTools.encodeXML(getCardholderName()) + "</ram:CardholderName>" : "")
						+ "</ram:ApplicableTradeSettlementFinancialCard>";
			}
		}
		xml += "</ram:SpecifiedTradeSettlementPaymentMeans>";
		return xml;
	}

	/**
	 * @return part of the card number (BT-87), at most 10 characters (BR-51)
	 */
	String getID();

	/**
	 * @return name of the cardholder (BT-88) (optional)
	 */
	default String getCardholderName() {
		return null;
	}

	/**
	 * @return payment means code (BT-81 / UNTDID 4461)
	 */
	default String getPaymentMeansCode() {
		return "48";
	}

	/**
	 * @return payment means description (BT-82) (optional)
	 */
	default String getPaymentMeansInformation() {
		return null;
	}
}
