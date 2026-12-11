/** **********************************************************************
 *
 * Copyright 2018 Jochen Staerk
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

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Mustangproject's ZUGFeRD implementation
 * ZUGFeRD exporter helper class
 * Licensed under the APLv2
 *
 * @author jstaerk
 * @version 1.2.0
 * dated 2015-10-29
 */
public class VATAmount {


	protected BigDecimal basis, calculated, applicablePercent;

	protected String categoryCode;

	protected String vatExemptionReasonText;

	protected String vatExemptionReasonCode;

	protected String dueDateTypeCode;


	/**
	 * @param basis the VAT category taxable amount
	 * @param calculated the VAT category tax amount
	 * @param categoryCode the VAT category code, e.g. S
	 */
	public VATAmount(BigDecimal basis, BigDecimal calculated, String categoryCode) {
		super();
		this.basis = basis;
		this.calculated = calculated;
		this.categoryCode = categoryCode;
		this.dueDateTypeCode = null;
	}

	/**
	 * @param basis the VAT category taxable amount
	 * @param calculated the VAT category tax amount
	 * @param categoryCode the VAT category code, e.g. S
	 * @param dueDateTypeCode the code of the event the VAT becomes due
	 */
	public VATAmount(BigDecimal basis, BigDecimal calculated, String categoryCode, String dueDateTypeCode) {
		super();
		this.basis = basis;
		this.calculated = calculated;
		this.categoryCode = categoryCode;
		this.dueDateTypeCode = dueDateTypeCode;
	}

	/**
	 * @param basis the VAT category taxable amount
	 * @param calculated the VAT category tax amount
	 * @param categoryCode the VAT category code, e.g. S
	 * @param dueDateTypeCode the code of the event the VAT becomes due
	 * @param applicablePercent the VAT rate
	 */
	public VATAmount(BigDecimal basis, BigDecimal calculated, String categoryCode, String dueDateTypeCode, BigDecimal applicablePercent) {
		super();
		this.basis = basis;
		this.calculated = calculated;
		this.categoryCode = categoryCode;
		this.dueDateTypeCode = dueDateTypeCode;
		this.applicablePercent = applicablePercent;
	}

	public BigDecimal getApplicablePercent() {
		return applicablePercent;
	}

	/**
	 * @param applicablePercent the VAT rate
	 * @return fluent setter
	 */
	public VATAmount setApplicablePercent(BigDecimal applicablePercent) {

		this.applicablePercent = applicablePercent;
		return this;
	}

	public BigDecimal getBasis() {
		return basis;
	}

	/**
	 * @param basis the VAT category taxable amount, rounded to 2 decimals
	 * @return fluent setter
	 */
	public VATAmount setBasis(BigDecimal basis) {
		this.basis = basis.setScale(2, RoundingMode.HALF_UP);
		return this;
	}

	public BigDecimal getCalculated() {
		return calculated;
	}

	/**
	 * @param calculated the VAT category tax amount
	 * @return fluent setter
	 */
	public VATAmount setCalculated(BigDecimal calculated) {
		this.calculated = calculated;
		return this;
	}

	public String getVatExemptionReasonText() {
		return vatExemptionReasonText;
	}

	/**
	 * @param theText the VAT exemption reason text
	 * @return fluent setter
	 */
	public VATAmount setVatExemptionReasonText(String theText) {
		this.vatExemptionReasonText = theText;
		return this;
	}

	public String getVatExemptionReasonCode() {
		return vatExemptionReasonCode;
	}

	/**
	 * @param taxExemptionReasonCode the VAT exemption reason code
	 * @return fluent setter
	 */
	public VATAmount setVatExemptionReasonCode(String taxExemptionReasonCode) {
		this.vatExemptionReasonCode = taxExemptionReasonCode;
		return this;
	}

	public String getCategoryCode() {
		return categoryCode;
	}

	/**
	 * @param categoryCode the VAT category code, e.g. S
	 * @return fluent setter
	 */
	public VATAmount setCategoryCode(String categoryCode) {
		this.categoryCode = categoryCode;
		return this;
	}

	public String getDueDateTypeCode() {
		return dueDateTypeCode;
	}

	/**
	 * @param dueDateTypeCode the code of the event the VAT becomes due
	 * @return fluent setter
	 */
	public VATAmount setDueDateTypeCode(String dueDateTypeCode) {
		this.dueDateTypeCode = dueDateTypeCode;
		return this;
	}

	/**
	 * @param v the VAT amount to add
	 * @return a new VAT amount with the sums of basis and tax amount
	 */
	public VATAmount add(VATAmount v) {
		return new VATAmount(basis.add(v.getBasis()), calculated.add(v.getCalculated()), this.categoryCode, this.dueDateTypeCode)
			.setVatExemptionReasonCode(v.getVatExemptionReasonCode() != null ? v.getVatExemptionReasonCode() : this.vatExemptionReasonCode);

	}

	/**
	 * @param v the VAT amount to subtract
	 * @return a new VAT amount with the differences of basis and tax amount
	 */
	public VATAmount subtract(VATAmount v) {
		return new VATAmount(basis.subtract(v.getBasis()), calculated.subtract(v.getCalculated()), this.categoryCode, this.dueDateTypeCode)
			.setVatExemptionReasonText(v.getVatExemptionReasonText())
			.setVatExemptionReasonCode(v.getVatExemptionReasonCode());
	}

}
