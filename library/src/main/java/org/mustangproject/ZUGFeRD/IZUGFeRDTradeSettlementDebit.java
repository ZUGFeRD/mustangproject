/** **********************************************************************
 *
 * Copyright 2019 by ak on 12.04.19.
 *
 * Use is subject to license terms.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy
 * of the License at http://www.apache.org/licenses/LICENSE-2.0.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 *********************************************************************** */
package org.mustangproject.ZUGFeRD;

import java.util.Arrays;
import java.util.List;

import org.mustangproject.XMLTools;

/**
 * payment by SEPA direct debit
 */
public interface IZUGFeRDTradeSettlementDebit extends IZUGFeRDTradeSettlement {

	@Override
	default String getSettlementXML(Profile profile) {
		List<Profile> basicProfiles = Arrays.asList(Profiles.getByName("Basic", 1), Profiles.getByName("BasicWL", 2), Profiles.getByName("Basic", 2));

		String xml = "<ram:SpecifiedTradeSettlementPaymentMeans>"
				+ "<ram:TypeCode>" + XMLTools.encodeXML(getPaymentMeansCode()) + "</ram:TypeCode>";
		if (!basicProfiles.contains(profile) && getPaymentMeansInformation() != null) {
			xml += "<ram:Information>" + XMLTools.encodeXML(getPaymentMeansInformation()) + "</ram:Information>";
		}
		if (getIBAN() != null) {
			xml += "<ram:PayerPartyDebtorFinancialAccount>"
					+ "<ram:IBANID>" + XMLTools.encodeXML(getIBAN()) + "</ram:IBANID>"
					+ "</ram:PayerPartyDebtorFinancialAccount>";
		}
		xml += "</ram:SpecifiedTradeSettlementPaymentMeans>";
		return xml;
	}

	@Override
	default String getPaymentXML() {
		return "<ram:DirectDebitMandateID>" + XMLTools.encodeXML(getMandate()) + "</ram:DirectDebitMandateID>";
	}


	/***
	 * @return IBAN of the debtor (optional)
	 */
	String getIBAN();

	/***
	 * @return sepa direct debit mandate reference
	 */
	String getMandate();

	/***
	 * @return payment means code (BT-81 / UNTDID 4461)
	 */
	String getPaymentMeansCode();

	/***
	 * @return payment means description (BT-82) (optional)
	 */
	String getPaymentMeansInformation();

}
