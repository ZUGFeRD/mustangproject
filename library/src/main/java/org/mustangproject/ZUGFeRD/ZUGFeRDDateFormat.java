package org.mustangproject.ZUGFeRD;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.IsoFields;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.function.Supplier;

import org.mustangproject.ZUGFeRD.model.DateTimeTypeConstants;

/**
 * date formats of the CII date/time strings
 */
public enum ZUGFeRDDateFormat {

	MONTH_OF_YEAR(DateTimeTypeConstants.MONTH, () -> new SimpleDateFormat("yyyyMM"), DateTimeFormatter.ofPattern("uuuuMM")),
	/** ISO 8601 week date as CCYYWW (week based year and week, Monday is the first day, week 1 has at least 4 days), independent of the default locale */
	WEEK_OF_YEAR(DateTimeTypeConstants.WEEK, ZUGFeRDDateFormat::isoWeekFormat, new DateTimeFormatterBuilder()
		.appendValue(IsoFields.WEEK_BASED_YEAR, 4).appendValue(IsoFields.WEEK_OF_WEEK_BASED_YEAR, 2).toFormatter()),
	DATE(DateTimeTypeConstants.DATE, () -> new SimpleDateFormat("yyyyMMdd"), DateTimeFormatter.ofPattern("uuuuMMdd"));

	private static final String QDT_FORMAT = "<qdt:DateTimeString format=\"%s\">%s</qdt:DateTimeString>";
	private static final String UDT_FORMAT = "<udt:DateTimeString format=\"%s\">%s</udt:DateTimeString>";

	private String dateTimeType;
	private DateTimeFormatter localDateFormatter;
	private ThreadLocal<SimpleDateFormat> formatter;

	ZUGFeRDDateFormat(String dateTimeType, Supplier<SimpleDateFormat> formatter, DateTimeFormatter localDateFormatter) {
		this.dateTimeType = dateTimeType;
		this.localDateFormatter = localDateFormatter;
		this.formatter = ThreadLocal.withInitial(formatter);
	}

	/**
	 * week year and week of year according to ISO 8601: "YYYY" is the week based year, which differs
	 * from the calendar year in the last and first days of a year (2021-01-03 is in week 53 of 2020)
	 */
	private static SimpleDateFormat isoWeekFormat() {
		GregorianCalendar calendar = new GregorianCalendar();
		calendar.setFirstDayOfWeek(Calendar.MONDAY);
		calendar.setMinimalDaysInFirstWeek(4);
		SimpleDateFormat format = new SimpleDateFormat("YYYYww");
		format.setCalendar(calendar);
		return format;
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

	/**
	 * Formats a day like {@link #simpleFormat(Date)}, with identical output for midnight of that day.
	 *
	 * @param date the day
	 * @return the formatted day
	 */
	public String simpleFormat(LocalDate date) {
		return localDateFormatter.format(date);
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
