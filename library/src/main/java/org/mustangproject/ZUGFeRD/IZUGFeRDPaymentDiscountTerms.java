package org.mustangproject.ZUGFeRD;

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
	 * @return the length of the discount period, in units of {@link #getBasePeriodUnitCode()}
	 */
	int getBasePeriodMeasure();

	/**
	 * @return the unit code of the discount period, e.g. DAY
	 */
	String getBasePeriodUnitCode();

}
