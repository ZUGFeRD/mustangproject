package org.mustangproject.ZUGFeRD;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.mustangproject.util.DateConversion;
import java.time.LocalDate;
import java.util.Date;

public interface IZUGFeRDPaymentTerms {

	String getDescription();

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

	IZUGFeRDPaymentDiscountTerms getDiscountTerms();
}
