package org.mustangproject.ZUGFeRD;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Locale;

import org.mustangproject.ZUGFeRD.model.DateTimeTypeConstants;

public enum ZUGFeRDDateFormat {

	MONTH_OF_YEAR(DateTimeTypeConstants.MONTH, "yyyyMM"),
	WEEK_OF_YEAR(DateTimeTypeConstants.WEEK, "yyyyww"),
	DATE(DateTimeTypeConstants.DATE, "yyyyMMdd");

	private static final String QDT_FORMAT = "<qdt:DateTimeString format=\"%s\">%s</qdt:DateTimeString>";
	private static final String UDT_FORMAT = "<udt:DateTimeString format=\"%s\">%s</udt:DateTimeString>";

	private String dateTimeType;
	private String pattern;
	private ThreadLocal<SimpleDateFormat> formatter;

	ZUGFeRDDateFormat(String dateTimeType, String pattern) {
		this.dateTimeType = dateTimeType;
		this.pattern = pattern;
		this.formatter = ThreadLocal.withInitial(() -> new SimpleDateFormat(pattern));
	}

	public String getDateTimeType() {
		return dateTimeType;
	}

	public SimpleDateFormat getFormatter() {
		return formatter.get();
	}

	public String simpleFormat(Date date) {
		return getFormatter().format(date);
	}
	public String qdtFormat(Date date) {
		return String.format(QDT_FORMAT, getDateTimeType(), getFormatter().format(date));
	}
	public String udtFormat(Date date) {
		return String.format(UDT_FORMAT, getDateTimeType(), getFormatter().format(date));
	}

	/**
	 * Formats a day like {@link #simpleFormat(Date)}, with identical output for midnight of that day.
	 * The week format depends on the default format locale in the same way as the Date based one
	 * (the calendar year is combined with the locale's week of year).
	 *
	 * @param date the day
	 * @return the formatted day
	 */
	public String simpleFormat(LocalDate date) {
		return DateTimeFormatter.ofPattern(pattern, Locale.getDefault(Locale.Category.FORMAT)).format(date);
	}

	/**
	 * @param date the day
	 * @return the day as qdt:DateTimeString element
	 */
	public String qdtFormat(LocalDate date) {
		return String.format(QDT_FORMAT, getDateTimeType(), simpleFormat(date));
	}

	/**
	 * @param date the day
	 * @return the day as udt:DateTimeString element
	 */
	public String udtFormat(LocalDate date) {
		return String.format(UDT_FORMAT, getDateTimeType(), simpleFormat(date));
	}
}
