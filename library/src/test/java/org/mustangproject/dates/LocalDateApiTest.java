package org.mustangproject.dates;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mustangproject.Invoice;
import org.mustangproject.Item;
import org.mustangproject.PaymentTerms;
import org.mustangproject.ReferencedDocument;
import org.mustangproject.ZUGFeRD.ZUGFeRDDateFormat;
import org.mustangproject.util.DateConversion;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Locale;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mustangproject.dates.Days.date;
import static org.mustangproject.dates.TestInvoices.allDatesInvoice;
import static org.mustangproject.dates.TestInvoices.basicDatesInvoice;
import static org.mustangproject.dates.TimeZones.BERLIN;
import static org.mustangproject.dates.TimeZones.KIRITIMATI;
import static org.mustangproject.dates.TimeZones.UTC;
import static org.mustangproject.dates.TimeZones.inZone;
import static org.mustangproject.dates.TimeZones.inZoneAndLocale;
import static org.mustangproject.dates.TimeZones.runInZone;
import static org.mustangproject.dates.XmlDates.dates;
import static org.mustangproject.dates.XmlDates.export;
import static org.mustangproject.dates.XmlDates.exportAsString;
import static org.mustangproject.dates.XmlDates.importInvoice;
import static org.mustangproject.dates.XmlDates.zf2;

/**
 * The LocalDate variants must behave exactly like the Date ones given midnight of the same day.
 */
class LocalDateApiTest {

	static Stream<ZoneId> zones() {
		return DateCharacterizationTest.zones();
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("zones")
	void conversionRoundTripsTrickyDays(ZoneId zone) throws Exception {
		runInZone(zone, () -> {
			LocalDate[] days = {LocalDate.of(2024, 2, 29), LocalDate.of(2026, 3, 29), LocalDate.of(2026, 10, 25),
				LocalDate.of(2026, 3, 8), LocalDate.of(2026, 11, 1), LocalDate.of(2020, 12, 31)};
			for (LocalDate day : days) {
				assertEquals(date(day.getYear(), day.getMonthValue(), day.getDayOfMonth()), DateConversion.toDate(day));
				assertEquals(day, DateConversion.toLocalDate(DateConversion.toDate(day)));
			}
			assertNull(DateConversion.toDate(null));
			assertNull(DateConversion.toLocalDate(null));
		});
	}

	@Test
	void conversionTruncatesTimeOfDayInTheDefaultZone() throws Exception {
		// 23:30 in Berlin is the same calendar day there, but already the next one in Kiritimati
		Date lateEvening = Date.from(LocalDate.of(2024, 3, 4).atTime(23, 30).atZone(BERLIN).toInstant());
		assertEquals(LocalDate.of(2024, 3, 4), inZone(BERLIN, () -> DateConversion.toLocalDate(lateEvening)));
		assertEquals(LocalDate.of(2024, 3, 5), inZone(KIRITIMATI, () -> DateConversion.toLocalDate(lateEvening)));
		// java.sql.Date is accepted as well
		java.sql.Date sqlDate = new java.sql.Date(Instant.parse("2024-03-04T12:00:00Z").toEpochMilli());
		assertEquals(LocalDate.of(2024, 3, 4), inZone(UTC, () -> DateConversion.toLocalDate(sqlDate)));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("zones")
	void localDateSettersWriteTheSameXmlAsDateSetters(ZoneId zone) throws Exception {
		runInZone(zone, () -> {
			Invoice viaDate = basicDatesInvoice();
			Invoice viaLocalDate = new Invoice()
				.setIssueDateAsLocalDate(LocalDate.of(2024, 1, 1))
				.setDueDateAsLocalDate(LocalDate.of(2024, 1, 2))
				.setDeliveryDateAsLocalDate(LocalDate.of(2024, 1, 3))
				.setDetailedDeliveryPeriodAsLocalDate(LocalDate.of(2024, 1, 6), LocalDate.of(2024, 1, 7))
				.setBuyerOrderReferencedDocument(new ReferencedDocument("BO-H").setFormattedIssueDateTimeAsLocalDate(LocalDate.of(2024, 1, 12)))
				.setSender(TestInvoices.sender())
				.setRecipient(TestInvoices.recipient())
				.setNumber("INV-2")
				.addItem(TestInvoices.item()
					.setDetailedDeliveryPeriodAsLocalDate(LocalDate.of(2024, 1, 8), LocalDate.of(2024, 1, 9))
					.setBuyerOrderReferencedDocument(new ReferencedDocument("BO-H").setLineID("1")));
			assertEquals(dates(export(zf2("EXTENDED"), viaDate)), dates(export(zf2("EXTENDED"), viaLocalDate)));
		});
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("zones")
	void exportImportRoundTripWithLocalDates(ZoneId zone) throws Exception {
		runInZone(zone, () -> {
			Invoice invoice = allDatesInvoice()
				.setIssueDateAsLocalDate(LocalDate.of(2026, 3, 29))
				.setDeliveryDateAsLocalDate(LocalDate.of(2026, 10, 25))
				.setTaxPointDateAsLocalDate(LocalDate.of(2024, 2, 29))
				.setTaxConversionRateDateTimeAsLocalDate(LocalDate.of(2026, 11, 1));
			Invoice copy = importInvoice(exportAsString(zf2("EXTENDED"), invoice));
			assertEquals(LocalDate.of(2026, 3, 29), copy.getIssueDateAsLocalDate());
			assertEquals(LocalDate.of(2026, 10, 25), copy.getDeliveryDateAsLocalDate());
			assertEquals(LocalDate.of(2024, 2, 29), copy.getTaxPointDateAsLocalDate());
			assertEquals(LocalDate.of(2026, 11, 1), copy.getTaxConversionRateDateTimeAsLocalDate());
			assertEquals(LocalDate.of(2024, 1, 6), copy.getDetailedDeliveryPeriodFromAsLocalDate());
			assertEquals(LocalDate.of(2024, 1, 7), copy.getDetailedDeliveryPeriodToAsLocalDate());
			assertEquals(LocalDate.of(2024, 1, 12), copy.getBuyerOrderReferencedDocument().getFormattedIssueDateTimeAsLocalDate());
			assertEquals(LocalDate.of(2024, 1, 8), copy.getZFItems()[0].getDetailedDeliveryPeriodFromAsLocalDate());
			assertEquals(LocalDate.of(2024, 1, 9), copy.getZFItems()[0].getDetailedDeliveryPeriodToAsLocalDate());
			assertEquals(LocalDate.of(2024, 1, 10), copy.getZFItems()[0].getDeliveryNoteReferencedDocument().getFormattedIssueDateTimeAsLocalDate());
		});
	}

	@Test
	void settersOnItemAndPaymentTermsAndNullsWork() throws Exception {
		runInZone(UTC, () -> {
			Item item = new Item().setDetailedDeliveryPeriodAsLocalDate(LocalDate.of(2024, 1, 8), null);
			assertEquals(LocalDate.of(2024, 1, 8), item.getDetailedDeliveryPeriodFromAsLocalDate());
			assertNull(item.getDetailedDeliveryPeriodToAsLocalDate());
			PaymentTerms terms = new PaymentTerms().setDueDateAsLocalDate(LocalDate.of(2024, 1, 17));
			assertEquals(date(2024, 1, 17), terms.getDueDate());
			assertEquals(LocalDate.of(2024, 1, 17), terms.getDueDateAsLocalDate());
			assertNull(new Invoice().getIssueDateAsLocalDate());
		});
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("zones")
	void formatOverloadsMatchTheDateBasedFormat(ZoneId zone) throws Exception {
		for (Locale locale : new Locale[] {Locale.GERMANY, Locale.US, Locale.FRANCE, Locale.UK}) {
			inZoneAndLocale(zone, locale, () -> {
				// every day of two years: year changes, leap days and the weeks around them
				for (LocalDate day = LocalDate.of(2020, 1, 1); day.isBefore(LocalDate.of(2021, 12, 31)); day = day.plusDays(1)) {
					Date asDate = DateConversion.toDate(day);
					for (ZUGFeRDDateFormat format : ZUGFeRDDateFormat.values()) {
						String message = format + " " + day + " " + locale;
						assertEquals(format.simpleFormat(asDate), format.simpleFormat(day), message);
						assertEquals(format.udtFormat(asDate), format.udtFormat(day), message);
						assertEquals(format.qdtFormat(asDate), format.qdtFormat(day), message);
					}
				}
				return null;
			});
		}
	}

	@Test
	void weekFormatWithLocalDateIsLocaleDependentLikeTheDateBasedOne() throws Exception {
		assertEquals("202053", inZoneAndLocale(UTC, Locale.GERMANY, () -> ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(LocalDate.of(2020, 12, 31))));
		// CURRENT BEHAVIOUR (same as with Date): in the US the old year is combined with week 1 of the new one
		assertEquals("202001", inZoneAndLocale(UTC, Locale.US, () -> ZUGFeRDDateFormat.WEEK_OF_YEAR.simpleFormat(LocalDate.of(2020, 12, 31))));
	}

	@Test
	void newMethodsAreNotPartOfTheJson() throws Exception {
		String json = inZone(UTC, () -> new ObjectMapper().writeValueAsString(basicDatesInvoice()));
		assertFalse(json.contains("LocalDate"), json);
		Invoice copy = inZone(UTC, () -> new ObjectMapper().readValue(json, Invoice.class));
		assertEquals(LocalDate.of(2024, 1, 1), copy.getIssueDateAsLocalDate());
	}
}
