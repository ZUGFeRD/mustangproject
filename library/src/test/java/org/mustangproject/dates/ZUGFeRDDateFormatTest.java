package org.mustangproject.dates;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mustangproject.ZUGFeRD.ZUGFeRDDateFormat;

import java.time.ZoneId;
import java.util.Locale;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mustangproject.dates.Days.date;
import static org.mustangproject.dates.TimeZones.UTC;
import static org.mustangproject.dates.TimeZones.inZoneAndLocale;

/**
 * Tests for ZUGFeRDDateFormat, including edge cases around the year change, leap days and
 * calendar weeks. The week format is an ISO week date and independent of the locale.
 */
class ZUGFeRDDateFormatTest {

	static Stream<ZoneId> zones() {
		return DateCharacterizationTest.zones();
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("zones")
	void dateFormatEdgeCases(ZoneId zone) throws Exception {
		inZoneAndLocale(zone, Locale.GERMANY, () -> {
			assertEquals("20201231", ZUGFeRDDateFormat.DATE.simpleFormat(date(2020, 12, 31)));
			assertEquals("20210101", ZUGFeRDDateFormat.DATE.simpleFormat(date(2021, 1, 1)));
			assertEquals("20200229", ZUGFeRDDateFormat.DATE.simpleFormat(date(2020, 2, 29)));
			assertEquals("20240229", ZUGFeRDDateFormat.DATE.simpleFormat(date(2024, 2, 29)));
			assertEquals("20230301", ZUGFeRDDateFormat.DATE.simpleFormat(date(2023, 3, 1)));
			assertEquals("<udt:DateTimeString format=\"102\">20201231</udt:DateTimeString>", ZUGFeRDDateFormat.DATE.udtFormat(date(2020, 12, 31)));
			assertEquals("<qdt:DateTimeString format=\"102\">20240229</qdt:DateTimeString>", ZUGFeRDDateFormat.DATE.qdtFormat(date(2024, 2, 29)));
			return null;
		});
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("zones")
	void monthFormatEdgeCases(ZoneId zone) throws Exception {
		inZoneAndLocale(zone, Locale.GERMANY, () -> {
			assertEquals("202012", ZUGFeRDDateFormat.MONTH_OF_YEAR.simpleFormat(date(2020, 12, 31)));
			assertEquals("202101", ZUGFeRDDateFormat.MONTH_OF_YEAR.simpleFormat(date(2021, 1, 3)));
			assertEquals("202402", ZUGFeRDDateFormat.MONTH_OF_YEAR.simpleFormat(date(2024, 2, 29)));
			assertEquals("<udt:DateTimeString format=\"610\">202402</udt:DateTimeString>", ZUGFeRDDateFormat.MONTH_OF_YEAR.udtFormat(date(2024, 2, 29)));
			assertEquals("<qdt:DateTimeString format=\"610\">202402</qdt:DateTimeString>", ZUGFeRDDateFormat.MONTH_OF_YEAR.qdtFormat(date(2024, 2, 29)));
			return null;
		});
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("zones")
	void weekFormatIsIsoWeekDateInEveryLocale(ZoneId zone) throws Exception {
		// ISO 8601: Monday is the first day, week 1 has at least 4 days in the new year, and the
		// year is the week based year (2020 and 2026 have 53 weeks). The locale must not matter.
		for (Locale locale : new Locale[] {Locale.GERMANY, Locale.US, Locale.FRANCE, Locale.UK}) {
			inZoneAndLocale(zone, locale, () -> {
				assertEquals("202053", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2020, 12, 31)), locale.toString());
				assertEquals("202053", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2021, 1, 3)), locale.toString());
				assertEquals("202101", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2021, 1, 4)), locale.toString());
				assertEquals("202652", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2026, 12, 21)), locale.toString());
				assertEquals("202653", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2026, 12, 28)), locale.toString());
				assertEquals("202653", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2027, 1, 3)), locale.toString());
				assertEquals("202401", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2024, 1, 1)), locale.toString());
				assertEquals("202501", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2024, 12, 30)), locale.toString());
				assertEquals("<udt:DateTimeString format=\"616\">202401</udt:DateTimeString>", ZUGFeRDDateFormat.WEEK_OF_YEAR.udtFormat(date(2024, 1, 1)));
				return null;
			});
		}
	}

	@Test
	void dayAndMonthFormatsAreNotAffectedByTheLocale() throws Exception {
		for (Locale locale : new Locale[] {Locale.US, Locale.GERMANY, Locale.FRANCE, Locale.UK}) {
			inZoneAndLocale(UTC, locale, () -> {
				assertEquals("20240229", ZUGFeRDDateFormat.DATE.simpleFormat(date(2024, 2, 29)), locale.toString());
				assertEquals("202402", ZUGFeRDDateFormat.MONTH_OF_YEAR.simpleFormat(date(2024, 2, 29)), locale.toString());
				return null;
			});
		}
	}
}
