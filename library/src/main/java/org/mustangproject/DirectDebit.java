package org.mustangproject;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.mustangproject.ZUGFeRD.IZUGFeRDTradeSettlementDebit;

/**
 * provides e.g. the IBAN to transfer money to :-)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class DirectDebit implements IZUGFeRDTradeSettlementDebit {
	/**
	 * Debited account identifier (BT-91)
	 */
	protected String IBAN;

	/**
	 * Mandate reference identifier (BT-89)
	 */
	protected String mandate;

	/**
	 * payment means code (BT-81 / UNTDID 4461)
	 */
	protected String paymentMeansCode = "59";

	/**
	 * Payment means description (BT-82)
	 */
	protected String paymentMeansInformation = "SEPA direct debit";

	/**
	 * bean constructor
	 */
	public DirectDebit() {
		this.IBAN = "";
		this.mandate = "";
	}

	/***
	 * constructor for normal use :-)
	 * @param IBAN the IBAN as string
	 * @param mandate the mandate as string
	 */
	public DirectDebit(String IBAN, String mandate) {
		this.IBAN = IBAN;
		this.mandate = mandate;
	}

	/**
	 * @param paymentMeansCode the payment means code (BT-81), e.g. 59 for SEPA direct debit
	 * @return fluent setter
	 */
	public DirectDebit setPaymentMeansCode(String paymentMeansCode) {
		this.paymentMeansCode = paymentMeansCode;
		return this;
	}

	/**
	 * @param paymentMeansInformation the payment means text (BT-82)
	 * @return fluent setter
	 */
	public DirectDebit setPaymentMeansInformation(String paymentMeansInformation) {
		this.paymentMeansInformation = paymentMeansInformation;
		return this;
	}

	/***
	 * getter for the IBAN
	 * @return IBAN
	 */
	@Override
	public String getIBAN() {
		return this.IBAN;
	}

	/***
	 * sets the IBAN id (not neccessarily the IBAN, can be anonymized) of the
	 * @param iBAN the IBAN id (not neccessarily the IBAN, can be anonymized) where the money is deducated
	 * @return fluent setter
	 */
	public DirectDebit setIBAN(String iBAN) {
		this.IBAN = iBAN;
		return this;
	}

	@Override
	public String getMandate() {
		return this.mandate;
	}

	@Override
	public String getPaymentMeansCode() {
		return this.paymentMeansCode;
	}

	@Override
	public String getPaymentMeansInformation() {
		return this.paymentMeansInformation;
	}

	/**
	 * @param mandate the mandate reference identifier (BT-89)
	 * @return fluent setter
	 */
	public DirectDebit setMandate(String mandate) {
		this.mandate = mandate;
		return this;
	}
}
