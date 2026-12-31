package org.mustangproject.util;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

/**
 * Central conversion between the legacy {@link java.util.Date} and {@link java.time.LocalDate}.
 * <p>
 * The zone is always the JVM default zone ({@link ZoneId#systemDefault()}), evaluated at the time of
 * the call. This is deliberate: the existing date formatting and parsing (SimpleDateFormat) also
 * works in the default zone, and users create their dates as midnight in their own zone. Converting
 * in the same zone makes {@code setIssueDate(localDate)} write exactly the same calendar day to the XML
 * as {@code setIssueDate(Date)} would for midnight of that day, and a day read from XML comes back as
 * the same day in both representations.
 * <p>
 * A Date that is not at midnight is truncated to the calendar day it falls on in the default zone.
 */
public final class DateConversion {

	private DateConversion() {
	}

	/**
	 * @param date the legacy date, may be null
	 * @return the calendar day of the date in the default zone, or null
	 */
	public static LocalDate toLocalDate(Date date) {
		if (date == null) {
			return null;
		}
		// java.sql.Date does not support toInstant(), so go via the millis
		return java.time.Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
	}

	/**
	 * @param localDate the day, may be null
	 * @return midnight at the start of the day in the default zone, or null
	 */
	public static Date toDate(LocalDate localDate) {
		if (localDate == null) {
			return null;
		}
		return Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
	}
}
