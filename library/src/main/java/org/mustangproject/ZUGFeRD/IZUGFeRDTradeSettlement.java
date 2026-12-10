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

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * a way of payment, e.g. a bank transfer or a direct debit
 */
public interface IZUGFeRDTradeSettlement {

	/***
	 * gets the applicableHeaderTradeSettlement
	 * @param profile the profile to generate the XML for
	 * @return zf2 xml
	 */
	@JsonIgnore
	String getSettlementXML(Profile profile);


	/***
	 * 	gets the applicableHeaderTradePayment
	 * @return zf2 xml
	 */
	@JsonIgnore
	default String getPaymentXML() {
		 return null;
	}
}
