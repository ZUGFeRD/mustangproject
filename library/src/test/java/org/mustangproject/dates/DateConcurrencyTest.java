package org.mustangproject.dates;

import org.junit.jupiter.api.Test;
import org.mustangproject.Invoice;
import org.mustangproject.ZUGFeRD.ZUGFeRDDateFormat;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mustangproject.dates.Days.date;
import static org.mustangproject.dates.Days.issueDate;
import static org.mustangproject.dates.TestInvoices.allDatesInvoice;
import static org.mustangproject.dates.XmlDates.exportAsString;
import static org.mustangproject.dates.XmlDates.importInvoice;
import static org.mustangproject.dates.XmlDates.zf2;

/**
 * Date formatting and parsing must be thread safe: ZUGFeRDDateFormat hands out a
 * SimpleDateFormat per thread, a shared one would produce wrong days or exceptions.
 */
class DateConcurrencyTest {

	private static final int THREADS = 16;
	private static final int DATES = 10_000;
	private static final int INVOICES_PER_THREAD = 10;
	private static final Duration TIMEOUT = Duration.ofSeconds(60);

	/**
	 * Starts all workers at once, collects what they report and fails on any exception.
	 * Every worker returns a list of problems it found.
	 */
	private static List<String> runConcurrently(Callable<List<String>> worker) throws Exception {
		List<String> problems = Collections.synchronizedList(new ArrayList<>());
		ExecutorService pool = Executors.newFixedThreadPool(THREADS);
		try {
			CountDownLatch ready = new CountDownLatch(THREADS);
			CountDownLatch start = new CountDownLatch(1);
			List<Future<List<String>>> futures = new ArrayList<>();
			for (int i = 0; i < THREADS; i++) {
				futures.add(pool.submit(() -> {
					ready.countDown();
					start.await();
					try {
						return worker.call();
					} catch (Exception e) {
						return List.of("exception: " + e);
					}
				}));
			}
			ready.await();
			start.countDown();
			for (Future<List<String>> future : futures) {
				problems.addAll(future.get());
			}
		} finally {
			pool.shutdownNow();
		}
		return problems;
	}

	@Test
	void formatAndParseAreThreadSafe() {
		// expected values come from java.time, independent of the code under test
		ZoneId zone = ZoneId.systemDefault();
		LocalDate first = LocalDate.of(1990, 1, 1);
		Date[] dates = new Date[DATES];
		String[] expected = new String[DATES];
		for (int i = 0; i < DATES; i++) {
			LocalDate day = first.plusDays(i * 3L);
			dates[i] = Date.from(day.atStartOfDay(zone).toInstant());
			expected[i] = day.format(DateTimeFormatter.BASIC_ISO_DATE);
		}
		List<String> problems = assertTimeoutPreemptively(TIMEOUT, () -> runConcurrently(() -> {
			List<String> found = new ArrayList<>();
			for (int i = 0; i < DATES && found.size() < 10; i++) {
				String text = expected[i];
				if (!text.equals(ZUGFeRDDateFormat.DATE.simpleFormat(dates[i]))) {
					found.add("simpleFormat " + text);
				}
				if (!("<udt:DateTimeString format=\"102\">" + text + "</udt:DateTimeString>").equals(ZUGFeRDDateFormat.DATE.udtFormat(dates[i]))) {
					found.add("udtFormat " + text);
				}
				if (!("<qdt:DateTimeString format=\"102\">" + text + "</qdt:DateTimeString>").equals(ZUGFeRDDateFormat.DATE.qdtFormat(dates[i]))) {
					found.add("qdtFormat " + text);
				}
				if (!dates[i].equals(ZUGFeRDDateFormat.DATE.getFormatter().parse(text))) {
					found.add("parse " + text);
				}
			}
			return found;
		}));
		assertTrue(problems.isEmpty(), "problems: " + problems);
	}

	@Test
	void exportAndImportOfCompleteInvoicesAreThreadSafe() {
		List<String> problems = assertTimeoutPreemptively(TIMEOUT, () -> runConcurrently(() -> {
			List<String> found = new ArrayList<>();
			for (int i = 0; i < INVOICES_PER_THREAD && found.size() < 10; i++) {
				Invoice copy = importInvoice(exportAsString(zf2("EXTENDED"), allDatesInvoice()));
				if (!date(2024, 1, 1).equals(copy.getIssueDate())) {
					found.add("issue date " + copy.getIssueDate());
				}
				if (!date(2024, 1, 3).equals(copy.getDeliveryDate())) {
					found.add("delivery date " + copy.getDeliveryDate());
				}
				if (!date(2024, 1, 6).equals(copy.getDetailedDeliveryPeriodFrom())
					|| !date(2024, 1, 7).equals(copy.getDetailedDeliveryPeriodTo())) {
					found.add("delivery period " + copy.getDetailedDeliveryPeriodFrom() + " - " + copy.getDetailedDeliveryPeriodTo());
				}
				if (!date(2024, 1, 12).equals(issueDate(copy.getBuyerOrderReferencedDocument()))) {
					found.add("buyer order " + issueDate(copy.getBuyerOrderReferencedDocument()));
				}
			}
			return found;
		}));
		assertEquals(List.of(), problems);
	}
}
