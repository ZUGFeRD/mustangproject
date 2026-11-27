package org.mustangproject.ZUGFeRD;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.mustangproject.util.DateConversion;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Date;

public interface IZUGFeRDPaymentDiscountTerms {

	BigDecimal getCalculationPercentage();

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

	int getBasePeriodMeasure();

	String getBasePeriodUnitCode();

}
