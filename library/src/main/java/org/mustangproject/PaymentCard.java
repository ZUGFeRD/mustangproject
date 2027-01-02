package org.mustangproject;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.mustangproject.ZUGFeRD.IZUGFeRDTradeSettlementCard;

/**
 * payment card information (BG-18).
 * The ID is only a part of the card number, at most 10 characters (BR-51), e.g. the last 4 digits.
 * It is written as given. If it is blank, the card element is omitted.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class PaymentCard implements IZUGFeRDTradeSettlementCard {
	/**
	 * Part of the card number (BT-87)
	 */
	protected String id;
	/**
	 * Name of the cardholder (BT-88)
	 */
	protected String cardholderName;
	/**
	 * payment means code (BT-81 / UNTDID 4461)
	 */
	protected String paymentMeansCode = "48";
	/**
	 * Payment means description (BT-82)
	 */
	protected String paymentMeansInformation;

	/**
	 * bean constructor
	 */
	public PaymentCard() {
	}

	/**
	 * @param id part of the card number (BT-87)
	 */
	public PaymentCard(String id) {
		this.id = id;
	}

	/**
	 * @param id part of the card number (BT-87)
	 * @param cardholderName name of the cardholder (BT-88)
	 */
	public PaymentCard(String id, String cardholderName) {
		this.id = id;
		this.cardholderName = cardholderName;
	}

	@Override
	public String getID() {
		return id;
	}

	/**
	 * @param id part of the card number (BT-87)
	 * @return fluent setter
	 */
	public PaymentCard setID(String id) {
		this.id = id;
		return this;
	}

	@Override
	public String getCardholderName() {
		return cardholderName;
	}

	/**
	 * @param cardholderName name of the cardholder (BT-88)
	 * @return fluent setter
	 */
	public PaymentCard setCardholderName(String cardholderName) {
		this.cardholderName = cardholderName;
		return this;
	}

	@Override
	public String getPaymentMeansCode() {
		return paymentMeansCode;
	}

	/**
	 * @param paymentMeansCode the payment means code (BT-81), default 48 (bank card), or 54 (credit card), 55 (debit card)
	 * @return fluent setter
	 */
	public PaymentCard setPaymentMeansCode(String paymentMeansCode) {
		this.paymentMeansCode = paymentMeansCode;
		return this;
	}

	@Override
	public String getPaymentMeansInformation() {
		return paymentMeansInformation;
	}

	/**
	 * @param paymentMeansInformation the payment means text (BT-82)
	 * @return fluent setter
	 */
	public PaymentCard setPaymentMeansInformation(String paymentMeansInformation) {
		this.paymentMeansInformation = paymentMeansInformation;
		return this;
	}
}
