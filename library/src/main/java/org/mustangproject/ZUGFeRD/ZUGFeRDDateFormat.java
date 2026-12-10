package org.mustangproject.ZUGFeRD;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.function.Supplier;

import org.mustangproject.ZUGFeRD.model.DateTimeTypeConstants;

/**
 * date formats of the CII date/time strings
 */
public enum ZUGFeRDDateFormat {

	MONTH_OF_YEAR(DateTimeTypeConstants.MONTH, () -> new SimpleDateFormat("yyyyMM")),
	WEEK_OF_YEAR(DateTimeTypeConstants.WEEK, () -> new SimpleDateFormat("yyyyww")),
	DATE(DateTimeTypeConstants.DATE, () -> new SimpleDateFormat("yyyyMMdd"));

	private static final String QDT_FORMAT = "<qdt:DateTimeString format=\"%s\">%s</qdt:DateTimeString>";
	private static final String UDT_FORMAT = "<udt:DateTimeString format=\"%s\">%s</udt:DateTimeString>";

	private String dateTimeType;
	private ThreadLocal<SimpleDateFormat> formatter;

	ZUGFeRDDateFormat(String dateTimeType, Supplier<SimpleDateFormat> formatter) {
		this.dateTimeType = dateTimeType;
		this.formatter = ThreadLocal.withInitial(formatter);
	}

	public String getDateTimeType() {
		return dateTimeType;
	}

	public SimpleDateFormat getFormatter() {
		return formatter.get();
	}

	/**
	 * @param date the date
	 * @return the date formatted in this format
	 */
	public String simpleFormat(Date date) {
		return getFormatter().format(date);
	}
	/**
	 * @param date the date
	 * @return the date as qdt:DateTimeString element in this format
	 */
	public String qdtFormat(Date date) {
		return String.format(QDT_FORMAT, getDateTimeType(), getFormatter().format(date));
	}
	/**
	 * @param date the date
	 * @return the date as udt:DateTimeString element in this format
	 */
	public String udtFormat(Date date) {
		return String.format(UDT_FORMAT, getDateTimeType(), getFormatter().format(date));
	}
}
