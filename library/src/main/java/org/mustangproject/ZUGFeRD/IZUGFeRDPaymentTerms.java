package org.mustangproject.ZUGFeRD;

import java.util.Date;

/**
 * payment terms of an invoice
 */
public interface IZUGFeRDPaymentTerms {

	/**
	 * @return the payment terms text
	 */
	String getDescription();

	/**
	 * @return the due date
	 */
	Date getDueDate();

	/**
	 * @return the discount terms, e.g. a skonto, null if there are none
	 */
	IZUGFeRDPaymentDiscountTerms getDiscountTerms();
}
