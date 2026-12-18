package org.mustangproject.ZUGFeRD;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.mustangproject.util.DateConversion;
import java.time.LocalDate;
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
	 * LocalDate variant of {@link #getDueDate()}, converted in the default zone, see {@link DateConversion}
	 *
	 * @return the calendar day, or null
	 */
	@JsonIgnore
	default LocalDate getDueDateAsLocalDate() {
		return DateConversion.toLocalDate(getDueDate());
	}

	/**
	 * @return the discount terms, e.g. a skonto, null if there are none
	 */
	IZUGFeRDPaymentDiscountTerms getDiscountTerms();
}
