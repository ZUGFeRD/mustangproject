package org.mustangproject.ZUGFeRD;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.mustangproject.util.DateConversion;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Date;

/**
 * discount terms (skonto) of payment terms
 */
public interface IZUGFeRDPaymentDiscountTerms {

	/**
	 * @return the discount in percent
	 */
	BigDecimal getCalculationPercentage();

	/**
	 * @return the date the discount period starts
	 */
	Date getBaseDate();

	/**
	 * LocalDate variant of {@link #getBaseDate()}, converted in the default zone, see {@link DateConversion}
	 *
	 * @return the calendar day, or null
	 */
	@JsonIgnore
	default LocalDate getBaseDateAsLocalDate() {
		return DateConversion.toLocalDate(getBaseDate());
	}

	/**
	 * @return the length of the discount period, in units of {@link #getBasePeriodUnitCode()}
	 */
	int getBasePeriodMeasure();

	/**
	 * @return the unit code of the discount period, e.g. DAY
	 */
	String getBasePeriodUnitCode();

}
