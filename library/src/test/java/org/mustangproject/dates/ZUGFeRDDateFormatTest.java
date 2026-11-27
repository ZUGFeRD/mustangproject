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
 * Characterization of ZUGFeRDDateFormat as it behaves today, including edge cases around the
 * year change, leap days and calendar weeks. The week format is locale dependent.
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
	void weekFormatWithIsoWeeksInGermany(ZoneId zone) throws Exception {
		// ISO weeks (Monday start, first week has 4 days): 2020 and 2026 have 53 weeks
		inZoneAndLocale(zone, Locale.GERMANY, () -> {
			assertEquals("202053", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2020, 12, 31)));
			assertEquals("202153", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2021, 1, 3)));
			assertEquals("202652", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2026, 12, 21)));
			assertEquals("202653", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2026, 12, 28)));
			assertEquals("202401", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2024, 1, 1)));
			assertEquals("<udt:DateTimeString format=\"616\">202401</udt:DateTimeString>", ZUGFeRDDateFormat.WEEK_OF_YEAR.udtFormat(date(2024, 1, 1)));
			return null;
		});
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("zones")
	void weekFormatWithUsWeeks(ZoneId zone) throws Exception {
		// CURRENT BEHAVIOUR: "yyyyww" is locale dependent and pairs the calendar year with the
		// week of the year. In the US (Sunday start, week 1 contains 1 January) the last days of
		// December are week 1 of the NEXT year, but the year stays the old one: 2020-12-31
		// becomes "202001", i.e. looks like the first week of 2020.
		inZoneAndLocale(zone, Locale.US, () -> {
			assertEquals("202001", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2020, 12, 31)));
			assertEquals("202102", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2021, 1, 3)));
			assertEquals("202601", ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(date(2026, 12, 28)));
			return null;
		});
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
