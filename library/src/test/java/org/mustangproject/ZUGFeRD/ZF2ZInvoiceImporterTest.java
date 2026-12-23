/**
 * *********************************************************************
 * <p>
 * Copyright 2019 Jochen Staerk
 * <p>
 * Use is subject to license terms.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy
 * of the License at http://www.apache.org/licenses/LICENSE-2.0.
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * <p>
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * <p>
 * **********************************************************************
 */
package org.mustangproject.ZUGFeRD;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.xmlunit.assertj.XmlAssert.assertThat;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import javax.xml.xpath.XPathExpressionException;

import org.junit.jupiter.api.Test;
import org.mustangproject.BankDetails;
import org.mustangproject.CalculatedInvoice;
import org.mustangproject.FileAttachment;
import org.mustangproject.IncludedNote;
import org.mustangproject.Invoice;
import org.mustangproject.Item;
import org.mustangproject.SubjectCode;
import org.skyscreamer.jsonassert.JSONAssert;

import com.fasterxml.jackson.databind.ObjectMapper;


/***
 * Classname ZF2ZInvoiceImporterTest is alphabetical behind the tests which will create the file
 * used for this import, testout-ZF2New.pdf
 */
public class ZF2ZInvoiceImporterTest extends ResourceCase {
	private final SimpleDateFormat sdfISO = new SimpleDateFormat("yyyy-MM-dd");
	private final SimpleDateFormat sdfGerman = new SimpleDateFormat("dd.MM.yyyy");

	@Test
	public void testInvoiceImport() {

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter("./target/testout-ZF2new.pdf");

		boolean hasExceptions = false;
		Invoice invoice = null;
		try {
			invoice = zii.extractInvoice();
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		// Reading ZUGFeRD
		assertEquals("Bei Spiel GmbH", invoice.getSender().getName());
		assertEquals(3, invoice.getZFItems().length);
		assertEquals("400.0000", invoice.getZFItems()[1].getQuantity().toString());

		assertEquals("AB321", invoice.getReferenceNumber());
		assertEquals("160.0000", invoice.getZFItems()[0].getPrice().toString());
		assertEquals("Heiße Luft pro Liter", invoice.getZFItems()[2].getProduct().getName());
		assertEquals("LTR", invoice.getZFItems()[2].getProduct().getUnit());
		assertEquals("7.00", invoice.getZFItems()[0].getProduct().getVATPercent().toString());
		assertEquals("RE-20170509/505", invoice.getNumber());
		assertEquals("Zahlbar ohne Abzug bis zum 30.05.2017", invoice.getPaymentTermDescription());

		assertEquals("2017-05-09", sdfISO.format(invoice.getIssueDate()));
		assertEquals("2017-05-07", sdfISO.format(invoice.getDeliveryDate()));
		assertEquals("2017-05-30", sdfISO.format(invoice.getDueDate()));

		assertEquals("Bahnstr. 42", invoice.getRecipient().getStreet());
		assertEquals("Hinterhaus", invoice.getRecipient().getAdditionalAddress());
		assertEquals("Zweiter Stock", invoice.getRecipient().getAdditionalAddressExtension());
		assertEquals("88802", invoice.getRecipient().getZIP());
		assertEquals("DE", invoice.getRecipient().getCountry());
		assertEquals("Spielkreis", invoice.getRecipient().getLocation());

		assertEquals("Ecke 12", invoice.getSender().getStreet());
		assertEquals("12345", invoice.getSender().getZIP());
		assertEquals("DE", invoice.getSender().getCountry());
		assertEquals("Stadthausen", invoice.getSender().getLocation());

		TransactionCalculator tc = new TransactionCalculator(invoice);
		assertEquals(new BigDecimal("571.04"), tc.getGrandTotal());


		// name street location zip country, contact name phone email, total amount

	}


	@Test
	public void testInvoiceImportUBL() {

		boolean hasExceptions = false;

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		File expectedResult = getResourceAsFile("testout-ZF2new.ubl.xml");

		Invoice invoice = null;
		try {
			String xml = Files.readString(expectedResult.toPath()).replace("\r", "").replace("\n", "");

			zii.fromXML(xml);

			invoice = zii.extractInvoice();
		} catch (XPathExpressionException | ParseException | IOException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		// Reading ZUGFeRD
		assertEquals("Bei Spiel GmbH", invoice.getSender().getName());
		assertEquals(3, invoice.getZFItems().length);
		assertEquals("Something", invoice.getZFItems()[0].getNotes()[0]);
		assertEquals(1, invoice.getZFItems()[0].getNotes().length);
		assertEquals("400", invoice.getZFItems()[1].getQuantity().toString());
		assertEquals("Zahlbar ohne Abzug bis zum 30.05.2017", invoice.getPaymentTermDescription());
		assertEquals("AB321", invoice.getReferenceNumber());
		assertEquals("160", invoice.getZFItems()[0].getPrice().toString());
		assertEquals("Heiße Luft pro Liter", invoice.getZFItems()[2].getProduct().getName());
		assertEquals("LTR", invoice.getZFItems()[2].getProduct().getUnit());
		assertEquals("7", invoice.getZFItems()[0].getProduct().getVATPercent().toString());
		assertEquals("RE-20170509/505", invoice.getNumber());

		assertEquals("2017-05-09", sdfISO.format(invoice.getIssueDate()));
		assertEquals("2017-05-07", sdfISO.format(invoice.getDeliveryDate()));
		assertEquals("2017-05-30", sdfISO.format(invoice.getDueDate()));

		assertEquals("Bahnstr. 42", invoice.getRecipient().getStreet());
		assertEquals("Hinterhaus", invoice.getRecipient().getAdditionalAddress());
		assertEquals("Zweiter Stock", invoice.getRecipient().getAdditionalAddressExtension());
		assertEquals("88802", invoice.getRecipient().getZIP());
		assertEquals("DE", invoice.getRecipient().getCountry());
		assertEquals("Spielkreis", invoice.getRecipient().getLocation());

		assertEquals("Ecke 12", invoice.getSender().getStreet());
		assertEquals("12345", invoice.getSender().getZIP());
		assertEquals("DE", invoice.getSender().getCountry());
		assertEquals("Stadthausen", invoice.getSender().getLocation());

		assertNotNull(invoice.getPayee());
		assertEquals("VR Factoring GmbH", invoice.getPayee().getName());

		TransactionCalculator tc = new TransactionCalculator(invoice);
		assertEquals(new BigDecimal("571.04"), tc.getGrandTotal());


		// name street location zip country, contact name phone email, total amount

	}

	@Test
	public void testEdgeInvoiceImport() {

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter("./target/testout-ZF2PushEdge.pdf");

		boolean hasExceptions = false;
		Invoice invoice = null;
		try {
			invoice = zii.extractInvoice();
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		// Reading ZUGFeRD
		assertEquals("4711", invoice.getZFItems()[0].getProduct().getSellerAssignedID());
		assertEquals("9384", invoice.getSellerOrderReferencedDocument().getIssuerAssignedID());
		assertEquals("90-kl-98798-C", invoice.getTenderReferencedDocument().getIssuerAssignedID());

		IReferencedDocument[] rd = invoice.getZFItems()[0].getAdditionalReferences();
		assertEquals("90-kl-98798-C1", rd[0].getIssuerAssignedID());
		assertEquals("AAG", rd[0].getReferenceTypeCode());

		assertEquals("90-kl-98798-C", invoice.getTenderReferencedDocument().getIssuerAssignedID());
		assertEquals("2025-10-12", sdfISO.format(invoice.getTenderReferencedDocument().getFormattedIssueDateTime()));
		assertEquals("sender@test.org", invoice.getSender().getEmail());
		assertEquals("recipient@test.org", invoice.getRecipient().getEmail());
		assertEquals("28934", invoice.getBuyerOrderReferencedDocument().getIssuerAssignedID());

		assertEquals(2, invoice.getCashDiscounts().length);
		assertNotNull(invoice.getCashDiscounts()[0].getDueDate());
		assertNotNull(invoice.getCashDiscounts()[0].getBasisDateTime());
		assertNotNull(invoice.getCashDiscounts()[0].getDays());
		assertNotNull(invoice.getCashDiscounts()[0].getBasisAmount());
		assertNotNull(invoice.getCashDiscounts()[0].getPercent());
		assertNotNull(invoice.getCashDiscounts()[0].getActualAmount());

		assertEquals(new BigDecimal("1.48"), invoice.getCashDiscounts()[1].getBasisAmount()); // this has been set
		assertEquals(false, invoice.getCashDiscounts()[1].hasSetActualAmount());
		assertEquals(new BigDecimal("0.01"), invoice.getCashDiscounts()[1].getActualAmount()); // this is calculated (issue #1341)

	}


	@Test
	public void testPDFA4Import() throws IOException {
		File PDFA4inputFile = getResourceAsFile("EXTENDED_Fremdwaehrung_wdis_fx-pdfa4.pdf");

		boolean hasExceptions = false;
		CalculatedInvoice invoice = new CalculatedInvoice();
		try {
			InputStream is = Files.newInputStream(PDFA4inputFile.toPath(), StandardOpenOption.READ);
			ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(is);
			zii.extractInto(invoice);
			assertEquals("2025-12-14", sdfISO.format(invoice.getDueDate()));
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		// Reading ZUGFeRD
		assertEquals("CO-123/V2A", invoice.getZFItems()[0].getProduct().getSellerAssignedID());
		assertEquals("2025-12-01", sdfISO.format(invoice.getIssueDate()));
		assertEquals(new BigDecimal("521.91"), invoice.getDuePayable());
	}


	@Test
	public void testDecimalImport() throws IOException {
		File XMLinputFile = getResourceAsFile("factur-x-invalid-decimal.xml");

		boolean hasExceptions = false;
		CalculatedInvoice invoice = new CalculatedInvoice();
		try {
			InputStream is = Files.newInputStream(XMLinputFile.toPath(), StandardOpenOption.READ);
			ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
			zii.doIgnoreCalculationErrors();
			zii.setInputStream(is);
			zii.extractInto(invoice);
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		// we know this particular file is invalid, but we still need imported what we can get
		// Reading ZUGFeRD
	}


	@Test
	public void testBT17InvoiceImport() throws IOException {
		boolean hasExceptions = false;
		Invoice invoice = null;

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter("./target/testout-ZF2PushEdge.pdf");

		try {
			invoice = zii.extractInvoice();
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		// Reading ZUGFeRD
		assertEquals("90-kl-98798-C", invoice.getTenderReferencedDocument().getIssuerAssignedID());
		assertNotNull(invoice.getTenderReferencedDocument().getFormattedIssueDateTime());
		assertEquals("2025-10-12", sdfISO.format(invoice.getTenderReferencedDocument().getFormattedIssueDateTime()));
		try {
			zii.setInputStream(Files.newInputStream(getResourceAsFile("cii/bt17-response_1760553749128.cii.xml").toPath(), StandardOpenOption.READ));
			invoice = zii.extractInvoice();
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		// Reading ZUGFeRD
		assertEquals("Testing1", invoice.getTenderReferencedDocument().getIssuerAssignedID());

	}

	@Test
	public void testBT128InvoiceImport() throws IOException {
		boolean hasExceptions = false;
		Invoice invoice = null;

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		try {
			zii.setInputStream(Files.newInputStream(getResourceAsFile("ubl/BT-128.ubl.xml").toPath(), StandardOpenOption.READ));
			invoice = zii.extractInvoice();
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		// Reading ZUGFeRD
		assertEquals("90-kl-98798-C1", invoice.getZFItems()[0].getAdditionalReferences()[0].getIssuerAssignedID());
		assertEquals("AAG", invoice.getZFItems()[0].getAdditionalReferences()[0].getReferenceTypeCode());

		assertNotNull(invoice.getInvoiceReferencedDocuments());
		assertEquals(1, invoice.getInvoiceReferencedDocuments().size());
		assertEquals("abc123", invoice.getInvoiceReferencedDocuments().get(0).getIssuerAssignedID());
		assertEquals("2018-10-04", sdfISO.format(invoice.getInvoiceReferencedDocuments().get(0).getFormattedIssueDateTime()));
	}

	@Test
	public void testZF1Import() {

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter("./target/testout-MustangGnuaccountingBeispielRE-20171118_506zf1.pdf");

		boolean hasExceptions = false;
		Invoice invoice = null;
		try {
			invoice = zii.extractInvoice();
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		// Reading ZUGFeRD
		assertEquals("Bei Spiel GmbH", invoice.getSender().getName());
		assertEquals(3, invoice.getZFItems().length);
		assertEquals("400.0000", invoice.getZFItems()[1].getQuantity().toString());

		assertEquals("160.0000", invoice.getZFItems()[0].getPrice().toString());
		assertEquals("Hot air „heiße Luft“ (litres)", invoice.getZFItems()[2].getProduct().getName());
		assertEquals("LTR", invoice.getZFItems()[2].getProduct().getUnit());
		assertEquals("7.00", invoice.getZFItems()[0].getProduct().getVATPercent().toString());
		assertEquals("RE-20190610/507", invoice.getNumber());

		assertEquals("2019-06-10", sdfISO.format(invoice.getIssueDate()));
		assertEquals("2019-07-01", sdfISO.format(invoice.getDueDate()));

		assertEquals("street", invoice.getRecipient().getStreet());
		assertEquals("zip", invoice.getRecipient().getZIP());
		assertEquals("DE", invoice.getRecipient().getCountry());
		assertEquals("city", invoice.getRecipient().getLocation());

		assertEquals("street", invoice.getSender().getStreet());
		assertEquals("zip", invoice.getSender().getZIP());
		assertEquals("DE", invoice.getSender().getCountry());
		assertEquals("city", invoice.getSender().getLocation());

		TransactionCalculator tc = new TransactionCalculator(invoice);
		assertEquals(new BigDecimal("571.04"), tc.getGrandTotal());

		// name street location zip country, contact name phone email, total amount
	}

	@Test
	public void testSpecifiedLogisticsChargeCashDiscountImport() throws IOException {
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		File expectedResult = getResourceAsFile("cii/extended_warenrechnung_based_doublecashdiscount.xml");

		boolean hasExceptions = false;
		CalculatedInvoice invoice = new CalculatedInvoice();
		try {
			zii.setInputStream(Files.newInputStream(expectedResult.toPath(), StandardOpenOption.READ));
			zii.extractInto(invoice);
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		assertEquals(2, invoice.getExtendedPaymentTerms().length);
		assertEquals(2, invoice.getCashDiscounts().length);
		assertEquals("2018-09-05", sdfISO.format(invoice.getDueDate()));
		assertEquals(new BigDecimal("100.00"), invoice.getZFItems()[0].getLineTotalAmount());

		TransactionCalculator tc = new TransactionCalculator(invoice);
		assertEquals(new BigDecimal("518.99"), tc.getGrandTotal());
	}

	@Test
	public void testSpecifiedLogisticsChargeCashDiscount2Import() throws IOException {
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		File expectedResult = getResourceAsFile("cii/extended_warenrechnung_based_doublecashdiscount2.xml");

		boolean hasExceptions = false;
		CalculatedInvoice invoice = new CalculatedInvoice();
		try {
			zii.setInputStream(Files.newInputStream(expectedResult.toPath(), StandardOpenOption.READ));
			zii.extractInto(invoice);
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		assertEquals(3, invoice.getExtendedPaymentTerms().length);
		assertEquals(2, invoice.getCashDiscounts().length);
		assertEquals("2018-09-05", sdfISO.format(invoice.getDueDate()));
		assertEquals(new BigDecimal("100.00"), invoice.getZFItems()[0].getLineTotalAmount());

		TransactionCalculator tc = new TransactionCalculator(invoice);
		assertEquals(new BigDecimal("518.99"), tc.getGrandTotal());
	}

	@Test
	public void testItemAllowancesChargesImport() {

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter("./target/testout-ZF2PushItemChargesAllowances.pdf");

		boolean hasExceptions = false;
		Invoice invoice = null;
		try {
			invoice = zii.extractInvoice();
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		TransactionCalculator tc = new TransactionCalculator(invoice);
		assertEquals(new BigDecimal("18.33"), tc.getGrandTotal());
	}

	@Test
	public void testIBANImport() throws IOException {
		File CIIinputFile = getResourceAsFile("cii/lastschrift_iban_bug.xml");
		try {
			ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(Files.newInputStream(CIIinputFile.toPath(), StandardOpenOption.READ));

			CalculatedInvoice invoice = new CalculatedInvoice();
			zii.extractInto(invoice);
			assertEquals("DE11111111111111111111", invoice.getCreditorReferenceID());
			assertEquals("DE22222222222222222222", invoice.getSender().getBankDetails().stream().map(BankDetails::getIBAN).collect(Collectors.joining(",")));
		} catch (ParseException | XPathExpressionException e) {
			throw new RuntimeException(e);
		}
	}

	@Test
	public void testBasisQuantityImport() {

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter("./target/testout-ZF2newEdge.pdf");

		boolean hasExceptions = false;
		Invoice invoice = null;
		try {
			invoice = zii.extractInvoice();
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		TransactionCalculator tc = new TransactionCalculator(invoice);
		assertEquals(new BigDecimal("337.60"), tc.getGrandTotal());
	}


	@Test
	public void testAllowancesChargesImport() {

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter("./target/testout-ZF2PushChargesAllowances.pdf");

		boolean hasExceptions = false;
		Invoice invoice = null;
		try {
			invoice = zii.extractInvoice();
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);
		TransactionCalculator tc = new TransactionCalculator(invoice);
		assertEquals(new BigDecimal("11.07"), tc.getGrandTotal());

	}

	@Test
	public void testXRImport() {
		boolean hasExceptions = false;

		ZUGFeRDImporter zii = new ZUGFeRDImporter();

		int version = -1;
		try {
			zii.fromXML(Files.readString(Paths.get("./target/testout-XR-Edge.xml")));
			version = zii.getVersion();
		} catch (IOException e) {
			hasExceptions = true;
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}

		Invoice invoice = null;
		try {
			invoice = zii.extractInvoice();
		} catch (XPathExpressionException | ParseException e) {
			hasExceptions = true;
		}
		assertFalse(hasExceptions);


		TransactionCalculator tc = new TransactionCalculator(invoice);
		assertEquals(new BigDecimal("1.00"), tc.getGrandTotal());
		assertEquals(2, invoice.getCashDiscounts().length);
		assertEquals(2, version);
		assertEquals(0, new BigDecimal("1").compareTo(invoice.getZFItems()[0].getQuantity()));
		LineCalculator lc = invoice.getZFItems()[0].getCalculation();
		assertEquals(0, new BigDecimal("1").compareTo(lc.getItemTotalNetAmount()));

		assertEquals("Z", invoice.getZFItems()[0].getProduct().getTaxCategoryCode());
		assertEquals("Kleinunternehmer", invoice.getZFItems()[0].getProduct().getTaxExemptionReason());

		assertEquals(1, invoice.getTradeSettlement().length);
		assertInstanceOf(IZUGFeRDTradeSettlementPayment.class, invoice.getTradeSettlement()[0]);
		IZUGFeRDTradeSettlementPayment paym = (IZUGFeRDTradeSettlementPayment) invoice.getTradeSettlement()[0];
		assertEquals("DE12500105170648489890", paym.getOwnIBAN());
		assertEquals("COBADEFXXX", paym.getOwnBIC());
		assertEquals("kontoInhaber", paym.getAccountName());

		assertNotNull(invoice.getPayee());
		assertEquals("VR Factoring GmbH", invoice.getPayee().getName());
	}

	/**
	 * testing if other files embedded in pdf additionally to the invoice can be read correctly
	 */
	@Test
	public void testDetach() {
		byte[] fileA = null;
		byte[] fileB = null;
		boolean facturXFound = false;

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter("./target/testout-ZF2PushAttachments.pdf");
		for (FileAttachment fa : zii.getFileAttachmentsPDF()) {
			if (fa.getFilename().equals("one.pdf")) {
				fileA = fa.getData();
			} else if (fa.getFilename().equals("two.pdf")) {
				fileB = fa.getData();
			} else if (fa.getFilename().equals("factur-x.xml")) {
				facturXFound = true;
			}
		}
		byte[] b = {12, 13}; // the sample data that was used to write the files

		assertTrue(facturXFound);
		assertArrayEquals(b, fileA);
		assertEquals(2, fileA.length);
		assertArrayEquals(b, fileB);
		assertEquals(2, fileB.length);
	}

	@Test
	public void testImportDebit() {
		File CIIinputFile = getResourceAsFile("cii/minimalDebit.xml");
		try {
			ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(Files.newInputStream(CIIinputFile.toPath(), StandardOpenOption.READ));
			Invoice i = zii.extractInvoice();

			assertEquals("DE21860000000086001055", i.getRecipient().getBankDetails().get(0).getIBAN());
			ObjectMapper mapper = new ObjectMapper();

			String jsonArray = mapper.writeValueAsString(i);
			JSONAssert.assertEquals("{\"documentCode\":\"380\",\"number\":\"471102\",\"currency\":\"EUR\",\"paymentTermDescription\":\"Der Betrag in Höhe von EUR 529,87 wird am 20.03.2018 von Ihrem Konto per SEPA-Lastschrift eingezogen."
					+ "\",\"issueDate\":1520121600000,\"deliveryDate\":1520121600000,\"sender\":{\"name\":\"Lieferant GmbH\",\"zip\":\"80333\",\"street\":\"Lieferantenstraße 20\",\"location\":\"München\",\"country\":\"DE\",\"taxID\":\"201/113/40209"
					+ "\",\"vatID\":\"DE123456789\",\"vatid\":\"DE123456789\"},"
					+ "\"recipient\":{\"name\":\"Kunden AG Mitte\",\"zip\":\"69876\",\"street\":\"Kundenstraße 15\",\"location\":\"Frankfurt\",\"country\":\"DE\","
					+ "},\"totalPrepaidAmount\":0.00,\"creditorReferenceID\":\"DE98ZZZ09999999999\","
					+ "\"zfitems\":[{\"price\":9.9000,\"quantity\":20.0000,\"basisQuantity\":1.0000,\"id\":\"1\",\"product\":{\"unit\":\"H87\",\"name\":\"Trennblätter A4\",\"taxCategoryCode\":\"S\",\"vatpercent\":19.00},\"value\":9.9000},"
					+ "{\"price\":5.5000,\"quantity\":50.0000,\"basisQuantity\":1.0000,\"id\":\"2\",\"product\":{\"unit\":\"H87\",\"name\":\"Joghurt Banane\",\"taxCategoryCode\":\"S\",\"vatpercent\":7.00},\"value\":5.5000}],\"tradeSettlement\":[{\"mandate\":\"REF A-123\","
					+ "\"paymentMeansCode\":\"59\",\"paymentMeansInformation\":\"SEPA direct debit\",\"iban\":\"DE21860000000086001055\"}]}",
					jsonArray, false);

		} catch (IOException e) {
			fail("IOException not expected");
		} catch (ParseException | XPathExpressionException e) {
			throw new RuntimeException(e);
		}
	}

	public static Date atStartOfDay(Date date) {
		ZoneId tz = ZoneId.ofOffset("UTC", ZoneOffset.ofHours(0));
		LocalDateTime localDateTime = LocalDateTime.ofInstant(date.toInstant(), tz);
		LocalDateTime startOfDay = localDateTime.with(LocalTime.MIN);
		return Date.from(startOfDay.atZone(tz).toInstant());
	}

	@Test
	public void testImportAllowances() {
		try {
			ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter("./target/testout-ZF2PushItemChargesAllowances.pdf");
			Invoice i = zii.extractInvoice();
			ObjectMapper mapper = new ObjectMapper();

			String jsonArray = mapper.writeValueAsString(i);
			Date now = new Date();
			Date morning = atStartOfDay(now);

			String expectedDueDate = String.valueOf(morning.toInstant().getEpochSecond() * 1000);
			String expectedIssueDate = String.valueOf(morning.toInstant().getEpochSecond() * 1000);
			String expectedPaymentTermDesciption = "Please remit until " + sdfGerman.format(now);

			JSONAssert.assertEquals("{\n" +
				"  \"documentCode\" : \"380\",\n" +
				"  \"number\" : \"123\",\n" +
				"  \"currency\" : \"EUR\",\n" +
				"  \"paymentTermDescription\" : \"" + expectedPaymentTermDesciption + "\",\n" +
				"  \"issueDate\" : " + expectedIssueDate + ",\n" +
				"  \"dueDate\" : " + expectedDueDate + ",\n" +
				"  \"deliveryDate\" : " + expectedIssueDate + ",\n" +
				"  \"sender\" : {\n" +
				"    \"name\" : \"Test company\",\n" +
				"    \"zip\" : \"55232\",\n" +
				"    \"street\" : \"teststr\",\n" +
				"    \"location\" : \"teststadt\",\n" +
				"    \"country\" : \"DE\",\n" +
				"    \"taxID\" : \"4711\",\n" +
				"    \"vatID\" : \"DE0815\",\n" +
				"    \"vatid\" : \"DE0815\"\n" +
				"  },\n" +
				"  \"recipient\" : {\n" +
				"    \"name\" : \"Franz Müller\",\n" +
				"    \"zip\" : \"55232\",\n" +
				"    \"street\" : \"teststr.12\",\n" +
				"    \"location\" : \"Entenhausen\",\n" +
				"    \"country\" : \"DE\",\n" +
				"    \"contact\" : {\n" +
				"      \"name\" : \"contact testname\",\n" +
				"      \"phone\" : \"123456\",\n" +
				"      \"email\" : \"contact.testemail@example.org\",\n" +
				"      \"fax\" : \"0911623562\"\n" +
				"    }\n" +
				"  },\n" +
				"  \"totalPrepaidAmount\" : 0.0,\n" +
				"  \"zfitems\" : [ {\n" +
				"    \"price\" : 3.0,\n" +
				"    \"quantity\" : 1.0,\n" +
				"    \"lineTotalAmount\" : 2.9,\n" +
				"    \"basisQuantity\" : 1.0,\n" +
				"    \"id\" : \"1\",\n" +
				"    \"product\" : {\n" +
				"      \"unit\" : \"H87\",\n" +
				"      \"name\" : \"Testprodukt\",\n" +
				"      \"taxCategoryCode\" : \"S\",\n" +
				"      \"vatpercent\" : 19.0\n" +
				"    },\n" +
				"    \"itemAllowances\" : [ {\n" +
				"      \"totalAmount\" : 0.1,\n" +
				"      \"taxRateApplicablePercent\" : 0,\n" +
				"      \"taxCategoryCode\" : \"S\",\n" +
				"      \"reasonCode\" : \"95\"\n" +
				"    } ],\n" +
				"    \"value\" : 3.0,\n" +
				"    \"calculation\" : {\n" +
				"      \"price\" : 3.0,\n" +
				"      \"priceGross\" : 3.0,\n" +
				"      \"itemTotalNetAmount\" : 2.9,\n" +
				"      \"itemTotalVATAmount\" : 0.551,\n" +
				"      \"itemTotalGrossAmount\" : 2.9\n" +
				"    }\n" +
				"  }, {\n" +
				"    \"price\" : 3.0,\n" +
				"    \"quantity\" : 1.0,\n" +
				"    \"lineTotalAmount\" : 1.5,\n" +
				"    \"basisQuantity\" : 1.0,\n" +
				"    \"id\" : \"2\",\n" +
				"    \"product\" : {\n" +
				"      \"unit\" : \"H87\",\n" +
				"      \"name\" : \"Testprodukt\",\n" +
				"      \"taxCategoryCode\" : \"S\",\n" +
				"      \"vatpercent\" : 19.0\n" +
				"    },\n" +
				"    \"itemAllowances\" : [ {\n" +
				"      \"percent\" : 50.0,\n" +
				"      \"totalAmount\" : 1.5,\n" +
				"      \"basisAmount\" : 3.0,\n" +
				"      \"taxRateApplicablePercent\" : 0,\n" +
				"      \"reason\" : \"In love with salesperson\",\n" +
				"      \"taxCategoryCode\" : \"S\"\n" +
				"    } ],\n" +
				"    \"value\" : 3.0,\n" +
				"    \"calculation\" : {\n" +
				"      \"price\" : 3.0,\n" +
				"      \"priceGross\" : 3.0,\n" +
				"      \"itemTotalNetAmount\" : 1.5,\n" +
				"      \"itemTotalVATAmount\" : 0.285,\n" +
				"      \"itemTotalGrossAmount\" : 1.5\n" +
				"    }\n" +
				"  }, {\n" +
				"    \"price\" : 3.0,\n" +
				"    \"quantity\" : 2.0,\n" +
				"    \"lineTotalAmount\" : 7.0,\n" +
				"    \"basisQuantity\" : 1.0,\n" +
				"    \"id\" : \"3\",\n" +
				"    \"product\" : {\n" +
				"      \"unit\" : \"H87\",\n" +
				"      \"name\" : \"Testprodukt\",\n" +
				"      \"taxCategoryCode\" : \"S\",\n" +
				"      \"vatpercent\" : 19.0\n" +
				"    },\n" +
				"    \"itemCharges\" : [ {\n" +
				"      \"totalAmount\" : 1.0,\n" +
				"      \"taxRateApplicablePercent\" : 0,\n" +
				"      \"reason\" : \"AnotherReason\",\n" +
				"      \"taxCategoryCode\" : \"S\",\n" +
				"      \"reasonCode\" : \"ABK\"\n" +
				"    } ],\n" +
				"    \"value\" : 3.0,\n" +
				"    \"calculation\" : {\n" +
				"      \"price\" : 3.0,\n" +
				"      \"priceGross\" : 3.0,\n" +
				"      \"itemTotalNetAmount\" : 7.0,\n" +
				"      \"itemTotalVATAmount\" : 1.33,\n" +
				"      \"itemTotalGrossAmount\" : 7.0\n" +
				"    }\n" +
				"  }, {\n" +
				"    \"price\" : 3.0,\n" +
				"    \"quantity\" : 1.0,\n" +
				"    \"lineTotalAmount\" : 3.0,\n" +
				"    \"basisQuantity\" : 1.0,\n" +
				"    \"id\" : \"4\",\n" +
				"    \"product\" : {\n" +
				"      \"unit\" : \"H87\",\n" +
				"      \"name\" : \"Testprodukt\",\n" +
				"      \"taxCategoryCode\" : \"S\",\n" +
				"      \"vatpercent\" : 19.0\n" +
				"    },\n" +
				"    \"itemAllowances\" : [ {\n" +
				"      \"totalAmount\" : 1.0,\n" +
				"      \"taxRateApplicablePercent\" : 0,\n" +
				"      \"reason\" : \"Something completely strange\",\n" +
				"      \"taxCategoryCode\" : \"S\"\n" +
				"    } ],\n" +
				"    \"itemCharges\" : [ {\n" +
				"      \"totalAmount\" : 1.0,\n" +
				"      \"taxRateApplicablePercent\" : 0,\n" +
				"      \"reason\" : \"Yet another reason\",\n" +
				"      \"taxCategoryCode\" : \"S\",\n" +
				"      \"reasonCode\" : \"ABK\"\n" +
				"    } ],\n" +
				"    \"value\" : 3.0,\n" +
				"    \"calculation\" : {\n" +
				"      \"price\" : 3.0,\n" +
				"      \"priceGross\" : 3.0,\n" +
				"      \"itemTotalNetAmount\" : 3.0,\n" +
				"      \"itemTotalVATAmount\" : 0.57,\n" +
				"      \"itemTotalGrossAmount\" : 3.0\n" +
				"    }\n" +
				"  } ],\n" +
				"  \"zfcharges\" : [ {\n" +
				"    \"totalAmount\" : 1.0,\n" +
				"    \"taxRateApplicablePercent\" : 19.0,\n" +
				"    \"reason\" : \"AReason\",\n" +
				"    \"reasonCode\" : \"ABK\",\n" +
				"    \"taxCategoryCode\" : \"S\"\n" +
				"  } ]\n" +
				"}", jsonArray, true);
		} catch (IOException e) {
			fail("IOException not expected");
		} catch (ParseException | XPathExpressionException e) {
			throw new RuntimeException(e);
		}
	}

	@Test
	public void testImportMinimum() {
		File CIIinputFile = getResourceAsFile("cii/facturFrMinimum.xml");
		try {
			ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(Files.newInputStream(CIIinputFile.toPath(), StandardOpenOption.READ));

			CalculatedInvoice i = new CalculatedInvoice();
			zii.extractInto(i);
			assertEquals("671.15", i.getGrandTotal().toString());

		} catch (IOException e) {
			fail("IOException not expected");
		} catch (ParseException | XPathExpressionException e) {
			throw new RuntimeException(e);
		}
	}

	@Test
	public void testImportUBLCreditnote() { // Confirm some basics also work with UBL credit notes
		File CIIinputFile = getResourceAsFile("ubl/UBL-CreditNote-2.1-Example.ubl.xml");
		try {
			ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(Files.newInputStream(CIIinputFile.toPath(), StandardOpenOption.READ));

			CalculatedInvoice i = new CalculatedInvoice();
			zii.extractInto(i);
			assertEquals("TOSL108", i.getNumber());
			assertEquals("1729", i.getGrandTotal().toString());
			assertEquals("729", i.getDuePayable().toString());

		} catch (IOException e) {
			fail("IOException not expected");
		} catch (ParseException | XPathExpressionException e) {
			throw new RuntimeException(e);
		}
	}

	@Test
	public void testImportUBLPeriods() { // Confirm some basics also work with UBL credit notes
		File ublinputFile = getResourceAsFile("ubl/periods.ubl.xml");
		try {
			ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
			zii.doIgnoreCalculationErrors();
			zii.setInputStream(Files.newInputStream(ublinputFile.toPath(), StandardOpenOption.READ));

			CalculatedInvoice i = new CalculatedInvoice();
			zii.extractInto(i);
			assertEquals("123", i.getNumber());
			assertEquals("1.48", i.getGrandTotal().toString());
			assertEquals("0.20", i.getVATtotal().toString());

			assertEquals("2020-10-01", sdfISO.format(i.getDetailedDeliveryPeriodFrom()));
			assertEquals("2020-10-05", sdfISO.format(i.getDetailedDeliveryPeriodTo()));

		} catch (IOException e) {
			fail("IOException not expected");
		} catch (ParseException | XPathExpressionException e) {
			throw new RuntimeException(e);
		}
	}


	@Test
	public void testImportPrepaid() throws XPathExpressionException, ParseException {
		InputStream inputStream = this.getClass().getResourceAsStream("/EN16931_1_Teilrechnung.pdf");
		ZUGFeRDInvoiceImporter importer = new ZUGFeRDInvoiceImporter();
		importer.doIgnoreCalculationErrors();
		importer.setInputStream(inputStream);

		CalculatedInvoice invoice = new CalculatedInvoice();
		importer.extractInto(invoice);

		boolean isBD = invoice.getTotalPrepaidAmount() != null;
		assertTrue(isBD);
		BigDecimal expectedPrepaid = new BigDecimal(50);
		BigDecimal expectedLineTotal = new BigDecimal("180.76");
		BigDecimal expectedDue = new BigDecimal("147.65");
		BigDecimal expectedTax = new BigDecimal("20.16");
		BigDecimal amread = invoice.getTotalPrepaidAmount();
		BigDecimal importedLineTotal = invoice.getLineTotalAmount();
		BigDecimal importedDuePayable = invoice.getDuePayable();
		BigDecimal importedTaxAmount = invoice.getVATtotal();
		assertEquals(0, amread.compareTo(expectedPrepaid));
		assertEquals(0, importedLineTotal.compareTo(expectedLineTotal));
		assertEquals(0, importedDuePayable.compareTo(expectedDue));
		assertEquals(0, importedTaxAmount.compareTo(expectedTax));
	}


	@Test
	public void testImportPrepaidUBL() throws XPathExpressionException, ParseException {
		InputStream inputStream = this.getClass().getResourceAsStream("/ubl/XRECHNUNG_teilrechnung.ubl.xml");
		ZUGFeRDInvoiceImporter importer = new ZUGFeRDInvoiceImporter();
		importer.doIgnoreCalculationErrors();
		importer.setInputStream(inputStream);

		CalculatedInvoice invoice = new CalculatedInvoice();
		importer.extractInto(invoice);

		assertEquals(0, invoice.getGrandTotal().compareTo(new BigDecimal("529.87")));
		assertEquals(0, invoice.getLineTotalAmount().compareTo(new BigDecimal("473")));
		assertEquals(0, invoice.getTotalPrepaidAmount().compareTo(new BigDecimal("500")));
		assertEquals(0, invoice.getDuePayable().compareTo(new BigDecimal("29.87")));
	}


	@Test
	public void testImportIncludedNotes() throws XPathExpressionException, ParseException {
		InputStream inputStream = this.getClass().getResourceAsStream("/EN16931_Einfach.pdf");
		ZUGFeRDInvoiceImporter importer = new ZUGFeRDInvoiceImporter(inputStream);
		Invoice invoice = importer.extractInvoice();
		List<IncludedNote> notesWithSubjectCode = invoice.getNotesWithSubjectCode();
		assertThat(notesWithSubjectCode).hasSize(2);
		assertThat(notesWithSubjectCode.get(0).getSubjectCode()).isNull();
		assertThat(notesWithSubjectCode.get(0).getContent()).isEqualTo("Rechnung gemäß Bestellung vom 01.11.2024.");
		assertThat(notesWithSubjectCode.get(1).getSubjectCode()).isEqualTo(SubjectCode.REG);
		assertThat(notesWithSubjectCode.get(1).getContent()).isEqualTo("Lieferant GmbH\t\t\t\t\n"
			+ "Lieferantenstraße 20\t\t\t\t\n"
			+ "80333 München\t\t\t\t\n"
			+ "Deutschland\t\t\t\t\n"
			+ "Geschäftsführer: Hans Muster\n"
			+ "Handelsregisternummer: H A 123");
	}


	@Test
	public void testIBANparsing() throws XPathExpressionException, ParseException, IOException {

		File inputFile = getResourceAsFile("cii/minimalDebit.xml");

		ZUGFeRDInvoiceImporter importer = new ZUGFeRDInvoiceImporter(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));
		Invoice invoice = importer.extractInvoice();
		assertEquals(1, invoice.getRecipient().getBankDetails().size());
		// IBAN belongs to recipient in invoice with sepa debit
		assertEquals("DE21860000000086001055", invoice.getRecipient().getBankDetails().get(0).getIBAN());
		assertEquals(0, invoice.getSender().getBankDetails().size());

		inputFile = getResourceAsFile("factur-x.xml");

		importer = new ZUGFeRDInvoiceImporter(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));
		invoice = importer.extractInvoice();
		assertEquals(1, invoice.getSender().getBankDetails().size());
		// IBAN belongs to sender in normal invoice
		assertEquals("DE88200800000970375700", invoice.getSender().getBankDetails().get(0).getIBAN());
		assertEquals(0, invoice.getRecipient().getBankDetails().size());
	}

	@Test
	public void testItemsBillingSpecifiedPeriod() throws XPathExpressionException, ParseException, IOException {
		File inputFile = getResourceAsFile("factur-x_invoicingPeriod.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		CalculatedInvoice invoice = new CalculatedInvoice();
		zii.extractInto(invoice);
		assertEquals(3, invoice.getZFItems().length);
		assertEquals(new Date(2022 - 1900, Calendar.AUGUST, 29), invoice.getZFItems()[0].getDetailedDeliveryPeriodFrom());
		assertEquals(new Date(2022 - 1900, Calendar.AUGUST, 31), invoice.getZFItems()[0].getDetailedDeliveryPeriodTo());
	}

	@Test
	public void testImportPositionIncludedNotes() throws XPathExpressionException, ParseException, IOException {
		File inputFile = getResourceAsFile("ZTESTZUGFERD_1_INVDSS_012015738820PDF-1.pdf");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();
		assertEquals(1, invoice.getZFItems().length);
		assertEquals(8, invoice.getZFItems()[0].getNotesWithSubjectCode().size());
		assertEquals("FB-LE 9999", invoice.getZFItems()[0].getNotesWithSubjectCode().stream().filter(note -> note.getSubjectCode().equals(SubjectCode.ABZ)).findFirst().get().getContent());
	}

	@Test
	public void testImportXRechnungPositionNote() throws XPathExpressionException, ParseException, IOException {
		File inputFile = getResourceAsFile("TESTXRECHNUNG_INVDSS_012015776085.XML");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();
		assertEquals(1, invoice.getZFItems().length);
		assertNotNull(invoice.getZFItems()[0].getNotes());
		assertEquals(1, invoice.getZFItems()[0].getNotes().length);
	}

	@Test
	public void testImportXRechnungWithoutCalculationErrors() throws IOException {
		File inputFile = getResourceAsFile("cii/02.03a-INVOICE_uncefact.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		assertEquals("0", zii.importedInvoice.getDuePayable().toPlainString());
	}

	@Test
	public void test() throws XPathExpressionException, ParseException, IOException {
		File inputFile = getResourceAsFile("ORDER-X_EX01_ORDER_FULL_DATA-COMFORTorder-x.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.doIgnoreCalculationErrors();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();
		assertEquals(3, invoice.getZFItems().length);
		assertEquals("BUYER_ACCOUNTING_REF", invoice.getZFItems()[0].getAccountingReference());
	}

	@Test
	public void testImportExport() throws XPathExpressionException, ParseException, IOException {
		File inputFile = getResourceAsFile("cii/Factur-X_basic.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();
		assertTrue(invoice.isValid());

		assertNull(invoice.getDeliveryAddress());
		assertNull(invoice.getPayee());

		assertNull(invoice.getBuyerOrderReferencedDocument());
		assertNull(invoice.getSellerOrderReferencedDocument());
		assertNull(invoice.getDespatchAdviceReferencedDocument());
		assertNull(invoice.getInvoiceReferencedDocuments());
		assertNull(invoice.getDeliveryNoteReferencedDocument());
		assertNull(invoice.getDeliveryNoteReferencedDocument());
	}

	@Test
	public void testSubInvoiceLinesImport() throws XPathExpressionException, ParseException, IOException {
		// test import of sub invoice lines with GROUP and DETAIL lines
		File inputFile = getResourceAsFile("subinvoicelines/Extended_SubInvoiceLines_Hardware_Bsp2.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();
		assertEquals(6, invoice.getZFItems().length);

		// find GROUP and DETAIL lines and verify LineStatusReasonCode and ParentLineID
		Item group01 = findItemById(invoice, "01");
		assertNotNull(group01);
		assertEquals("GROUP", group01.getLineStatusReasonCode());
		assertNull(group01.getParentLineID());
		assertFalse(group01.isCalculationRelevant());

		Item detail0101 = findItemById(invoice, "0101");
		assertNotNull(detail0101);
		assertEquals("DETAIL", detail0101.getLineStatusReasonCode());
		assertEquals("01", detail0101.getParentLineID());
		assertTrue(detail0101.isCalculationRelevant());

		Item detail0102 = findItemById(invoice, "0102");
		assertNotNull(detail0102);
		assertEquals("DETAIL", detail0102.getLineStatusReasonCode());
		assertEquals("01", detail0102.getParentLineID());
		assertTrue(detail0102.isCalculationRelevant());

		// verify that only DETAIL lines are summed (not GROUP lines)
		// DETAIL lines: 0101=600, 0102=450, 0201=360, 0202=90 = 1500
		// GROUP lines should NOT be added: 01=1050, 02=450
		TransactionCalculator tc = new TransactionCalculator(invoice);
		assertEquals(new BigDecimal("1500.00"), tc.getTotal().setScale(2));
		assertEquals(new BigDecimal("1785.00"), tc.getGrandTotal().setScale(2));
	}

	@Test
	public void testIssue275GroupLineTotalsWithOnlyDueDateTypeCode() throws XPathExpressionException, ParseException, IOException {
		// Regression for Factur-X issue 275: these GROUP lines have no price or
		// quantity, so their imported LineTotalAmount must drive the calculation.
		// Before the fix, getCalculation() assigned null and threw an NPE.
		File inputFile = getResourceAsFile("cii/UC11_F202600022_EXTENDED_FX_CII_BT-X-589Only_on_GROUP_Line.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();

		Item firstGroup = findItemById(invoice, "1");
		assertNotNull(firstGroup);
		assertEquals("GROUP", firstGroup.getLineStatusReasonCode());
		LineCalculator firstCalculation = firstGroup.getCalculation();
		assertEquals(new BigDecimal("90.95"), firstGroup.getLineTotalAmount());
		assertEquals(new BigDecimal("90.95"), firstCalculation.getItemTotalNetAmount());

		Item secondGroup = findItemById(invoice, "5");
		assertNotNull(secondGroup);
		assertEquals("GROUP", secondGroup.getLineStatusReasonCode());
		LineCalculator secondCalculation = secondGroup.getCalculation();
		assertEquals(new BigDecimal("121.95"), secondGroup.getLineTotalAmount());
		assertEquals(new BigDecimal("121.95"), secondCalculation.getItemTotalNetAmount());
	}

	@Test
	public void testSubInvoiceLinesNestedImport() throws XPathExpressionException, ParseException, IOException {
		// test import of nested sub invoice lines (GROUP containing GROUP containing DETAIL)
		File inputFile = getResourceAsFile("subinvoicelines/Extended___SubInvoiceLines_Kaffee_Bundle_Set_Bsp4__.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();

		// find nested structure: 1 (GROUP) -> 1.3 (GROUP) -> 1.3.1 (DETAIL)
		Item group1 = findItemById(invoice, "1");
		assertNotNull(group1);
		assertEquals("GROUP", group1.getLineStatusReasonCode());

		Item group13 = findItemById(invoice, "1.3");
		assertNotNull(group13);
		assertEquals("GROUP", group13.getLineStatusReasonCode());
		assertEquals("1", group13.getParentLineID());

		Item detail131 = findItemById(invoice, "1.3.1");
		assertNotNull(detail131);
		assertEquals("DETAIL", detail131.getLineStatusReasonCode());
		assertEquals("1.3", detail131.getParentLineID());

		// verify calculation only includes DETAIL lines
		// DETAIL: 1.1=30, 1.2=60, 1.3.1=90, 1.3.2=36 = 216
		TransactionCalculator tc = new TransactionCalculator(invoice);
		assertEquals(new BigDecimal("216.00"), tc.getTotal().setScale(2));
	}

	@Test
	public void testSubInvoiceLinesWithDiscounts() throws XPathExpressionException, ParseException, IOException {
		// test sub invoice lines with negative amounts (discounts)
		File inputFile = getResourceAsFile("subinvoicelines/Extended___SubInvoiceLines_Buero_Material_Bsp3__.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();

		// verify calculation handles negative DETAIL lines correctly
		// GROUP 01: 600 + 450 - 50 = 1000
		// GROUP 02: 360 + 90 - 45 = 405
		// Total DETAIL: 1405
		TransactionCalculator tc = new TransactionCalculator(invoice);
		assertEquals(new BigDecimal("1405.00"), tc.getTotal().setScale(2));
	}

	@Test
	public void testSubInvoiceLinesInformation() throws XPathExpressionException, ParseException, IOException {
		// test INFORMATION lines (should have price 0 and not affect calculation)
		File inputFile = getResourceAsFile("subinvoicelines/Extended_Fallschutz-Set_SubInvoiceLine_Bsp5.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();

		// find INFORMATION lines
		Item info0101 = findItemById(invoice, "01.01");
		assertNotNull(info0101);
		assertEquals("INFORMATION", info0101.getLineStatusReasonCode());
		assertFalse(info0101.isCalculationRelevant());

		// DETAIL line 01 = 45000
		TransactionCalculator tc = new TransactionCalculator(invoice);
		assertEquals(new BigDecimal("45000.00"), tc.getTotal().setScale(2));
	}

	private Item findItemById(Invoice invoice, String id) {
		for (IZUGFeRDExportableItem item : invoice.getZFItems()) {
			if (item instanceof Item && id.equals(item.getId())) {
				return (Item) item;
			}
		}
		return null;
	}

	@Test
	public void testRecalc() throws XPathExpressionException, ParseException, IOException {
		File inputFile = getResourceAsFile("XRechnung_internalRecalcBug.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.doRecalculateItemPricesFromLineTotals();
		// zii.doIgnoreCalculationErrors();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		CalculatedInvoice invoice = new CalculatedInvoice();
		zii.extractInto(invoice);

		assertEquals(new BigDecimal("0.012148"), invoice.getZFItems()[0].getPrice());
		assertEquals(new BigDecimal("12.44"), invoice.getLineTotalAmount().setScale(2));
		assertEquals(new BigDecimal("12.44"), invoice.getGrandTotal().setScale(2));
	}

	@Test
	public void testRecalcWithPriceAllowance() throws XPathExpressionException, ParseException, IOException {
		Item item = importLineWithRecalc(
			"<ram:GrossPriceProductTradePrice><ram:ChargeAmount>19.86</ram:ChargeAmount>"
				+ "<ram:AppliedTradeAllowanceCharge><ram:ChargeIndicator><udt:Indicator>false</udt:Indicator></ram:ChargeIndicator>"
				+ "<ram:ActualAmount>5.26</ram:ActualAmount></ram:AppliedTradeAllowanceCharge></ram:GrossPriceProductTradePrice>"
				+ "<ram:NetPriceProductTradePrice><ram:ChargeAmount>14.60</ram:ChargeAmount></ram:NetPriceProductTradePrice>",
			"6", "", "87.60");

		assertEquals(new BigDecimal("19.86"), item.getPrice().setScale(2));
		assertEquals(new BigDecimal("87.60"), new LineCalculator(item).getItemTotalNetAmount());
	}

	@Test
	public void testRecalcWithLineAllowanceAndCharge() throws XPathExpressionException, ParseException, IOException {
		Item item = importLineWithRecalc(
			"<ram:NetPriceProductTradePrice><ram:ChargeAmount>10.00</ram:ChargeAmount></ram:NetPriceProductTradePrice>",
			"3",
			"<ram:SpecifiedTradeAllowanceCharge><ram:ChargeIndicator><udt:Indicator>false</udt:Indicator></ram:ChargeIndicator>"
				+ "<ram:ActualAmount>2.00</ram:ActualAmount><ram:Reason>Discount</ram:Reason></ram:SpecifiedTradeAllowanceCharge>"
				+ "<ram:SpecifiedTradeAllowanceCharge><ram:ChargeIndicator><udt:Indicator>true</udt:Indicator></ram:ChargeIndicator>"
				+ "<ram:ActualAmount>1.00</ram:ActualAmount><ram:Reason>Packaging</ram:Reason></ram:SpecifiedTradeAllowanceCharge>",
			"29.00");

		assertEquals(new BigDecimal("10.00"), item.getPrice().setScale(2));
		assertEquals(new BigDecimal("29.00"), new LineCalculator(item).getItemTotalNetAmount());
	}

	@Test
	public void testRecalcWithBasisQuantity() throws XPathExpressionException, ParseException, IOException {
		Item item = importLineWithRecalc(
			"<ram:NetPriceProductTradePrice><ram:ChargeAmount>2.50</ram:ChargeAmount>"
				+ "<ram:BasisQuantity unitCode=\"H87\">100</ram:BasisQuantity></ram:NetPriceProductTradePrice>",
			"500", "", "12.50");

		assertEquals(new BigDecimal("2.50"), item.getPrice().setScale(2));
		assertEquals(new BigDecimal("12.50"), new LineCalculator(item).getItemTotalNetAmount());
	}

	/***
	 * imports an invoice with a single 0% VAT line from the given parts using doRecalculateItemPricesFromLineTotals()
	 * and without ignoring calculation errors
	 */
	private Item importLineWithRecalc(String lineTradeAgreement, String quantity, String lineAllowanceCharges, String lineTotal)
		throws XPathExpressionException, ParseException, IOException {
		String xml = String.join("\n",
			"<rsm:CrossIndustryInvoice",
			" xmlns:rsm=\"urn:un:unece:uncefact:data:standard:CrossIndustryInvoice:100\"",
			" xmlns:ram=\"urn:un:unece:uncefact:data:standard:ReusableAggregateBusinessInformationEntity:100\"",
			" xmlns:udt=\"urn:un:unece:uncefact:data:standard:UnqualifiedDataType:100\">",
			"<rsm:ExchangedDocument><ram:ID>RECALC</ram:ID><ram:TypeCode>380</ram:TypeCode>",
			"<ram:IssueDateTime><udt:DateTimeString format=\"102\">20261008</udt:DateTimeString></ram:IssueDateTime>",
			"</rsm:ExchangedDocument><rsm:SupplyChainTradeTransaction>",
			"<ram:IncludedSupplyChainTradeLineItem>",
			"<ram:AssociatedDocumentLineDocument><ram:LineID>1</ram:LineID></ram:AssociatedDocumentLineDocument>",
			"<ram:SpecifiedTradeProduct><ram:Name>Product</ram:Name></ram:SpecifiedTradeProduct>",
			"<ram:SpecifiedLineTradeAgreement>" + lineTradeAgreement + "</ram:SpecifiedLineTradeAgreement>",
			"<ram:SpecifiedLineTradeDelivery><ram:BilledQuantity unitCode=\"H87\">" + quantity + "</ram:BilledQuantity></ram:SpecifiedLineTradeDelivery>",
			"<ram:SpecifiedLineTradeSettlement>",
			"<ram:ApplicableTradeTax><ram:TypeCode>VAT</ram:TypeCode><ram:CategoryCode>Z</ram:CategoryCode><ram:RateApplicablePercent>0</ram:RateApplicablePercent></ram:ApplicableTradeTax>",
			lineAllowanceCharges,
			"<ram:SpecifiedTradeSettlementLineMonetarySummation><ram:LineTotalAmount>" + lineTotal + "</ram:LineTotalAmount></ram:SpecifiedTradeSettlementLineMonetarySummation>",
			"</ram:SpecifiedLineTradeSettlement></ram:IncludedSupplyChainTradeLineItem>",
			"<ram:ApplicableHeaderTradeSettlement><ram:InvoiceCurrencyCode>EUR</ram:InvoiceCurrencyCode>",
			"<ram:SpecifiedTradeSettlementHeaderMonetarySummation><ram:DuePayableAmount>" + lineTotal + "</ram:DuePayableAmount></ram:SpecifiedTradeSettlementHeaderMonetarySummation>",
			"</ram:ApplicableHeaderTradeSettlement></rsm:SupplyChainTradeTransaction></rsm:CrossIndustryInvoice>");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.doRecalculateItemPricesFromLineTotals();
		zii.setRawXML(xml.getBytes(StandardCharsets.UTF_8), false);
		return (Item) zii.extractInvoice().getZFItems()[0];
	}

	@Test
	public void testInvoiceNotes() throws XPathExpressionException, ParseException, IOException {
		File inputFile = getResourceAsFile("test_invoice_note.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.doIgnoreCalculationErrors();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();
		assertNotNull(invoice.getNotesWithSubjectCode());
		assertEquals(1, invoice.getNotesWithSubjectCode().size());
		assertNotNull(invoice.getZFItems()[0].getNotesWithSubjectCode());

		ZUGFeRD2PullProvider zf2p = new ZUGFeRD2PullProvider();
		zf2p.setProfile(Profiles.getByName("XRechnung"));
		zf2p.generateXML(invoice);
		String theXML = new String(zf2p.getXML(), StandardCharsets.UTF_8);
		assertTrue(theXML.contains("Associated document note for test"));
	}

	@Test
	public void testContractReferencedDocument() throws XPathExpressionException, ParseException, IOException {
		File inputFile = getResourceAsFile("testContractReferencedDocument.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.doIgnoreCalculationErrors();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();
		assertNotNull(invoice.getZFItems()[0].getSellerOrderReferencedDocument());
		assertNotNull(invoice.getZFItems()[0].getBuyerOrderReferencedDocument());
		assertNotNull(invoice.getZFItems()[0].getContractReferencedDocument());

		ZUGFeRD2PullProvider zf2p = new ZUGFeRD2PullProvider();
		zf2p.setProfile(Profiles.getByName("EN16931"));
		zf2p.generateXML(invoice);
		String theXML = new String(zf2p.getXML(), StandardCharsets.UTF_8);

		assertTrue(theXML.contains("issuer-assigned-id_PPg9iTcig5UG0978"));
		assertTrue(theXML.contains("Verkäufer"));
		assertTrue(theXML.contains("Käufer"));
		assertTrue(theXML.contains("Vertrag"));
	}

	@Test
	public void testInvoiceContract() throws XPathExpressionException, ParseException, IOException {
		File inputFile = getResourceAsFile("test_invoice_contract.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.doIgnoreCalculationErrors();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();

		ZUGFeRD2PullProvider zf2p = new ZUGFeRD2PullProvider();
		zf2p.setProfile(Profiles.getByName("XRechnung"));
		zf2p.generateXML(invoice);
		String theXML = new String(zf2p.getXML(), StandardCharsets.UTF_8);

		assertTrue(theXML.contains("GB98354"));
	}

	@Test
	public void testApplicableProductCharacteristic() throws XPathExpressionException, ParseException, FileNotFoundException {
		File inputFile = getResourceAsFile("migration/reference/ZUGFeRD2_EXTENDED_Warenrechnung.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.doIgnoreCalculationErrors();
		zii.setInputStream(new FileInputStream(inputFile));

		Invoice invoice = zii.extractInvoice();
		assertEquals("PACKAGING_TYPE", invoice.getZFItems()[1].getProduct().getCharacteristics()[0].getTypeCode().getCode());
		assertEquals("Verpackungsart", invoice.getZFItems()[1].getProduct().getCharacteristics()[0].getDescription());
		assertEquals("BO", invoice.getZFItems()[1].getProduct().getCharacteristics()[0].getValue());

		{
			ZUGFeRD2PullProvider zf2p = new ZUGFeRD2PullProvider();
			zf2p.setProfile(Profiles.getByName("EN16931"));
			zf2p.generateXML(invoice);
			String theXML = new String(zf2p.getXML(), StandardCharsets.UTF_8);

			assertFalse(theXML.contains("<ram:TypeCode>PACKAGING_TYPE</ram:TypeCode>"));
			assertTrue(theXML.contains("<ram:Description>Verpackungsart</ram:Description>"));
			assertTrue(theXML.contains("<ram:Value>BO</ram:Value>"));
		}
		{
			ZUGFeRD2PullProvider zf2p = new ZUGFeRD2PullProvider();
			zf2p.setProfile(Profiles.getByName("Extended"));
			zf2p.generateXML(invoice);
			String theXML = new String(zf2p.getXML(), StandardCharsets.UTF_8);

			assertTrue(theXML.contains("<ram:TypeCode>PACKAGING_TYPE</ram:TypeCode>"));
			assertTrue(theXML.contains("<ram:Description>Verpackungsart</ram:Description>"));
			assertTrue(theXML.contains("<ram:Value>BO</ram:Value>"));
		}
	}

	@Test
	public void testAppliedTradeAllowanceCharge() throws XPathExpressionException, ParseException, IOException {
		File inputFile = getResourceAsFile("cii/X19_01_Warenrechnung_fx.pdf");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.doIgnoreCalculationErrors();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();

		assertEquals(2, invoice.getZFItems()[1].getProduct().getAllowances().length );
	}

	@Test
	public void BT7ImporterReproducer() throws IOException, ParseException, XPathExpressionException {
		String xml = String.join("\n",
				"<rsm:CrossIndustryInvoice",
				" xmlns:rsm=\"urn:un:unece:uncefact:data:standard:CrossIndustryInvoice:100\"",
				" xmlns:ram=\"urn:un:unece:uncefact:data:standard:ReusableAggregateBusinessInformationEntity:100\"",
				" xmlns:udt=\"urn:un:unece:uncefact:data:standard:UnqualifiedDataType:100\">",
				"<rsm:ExchangedDocument><ram:ID>BT7-DEMO</ram:ID>",
				"<ram:IssueDateTime><udt:DateTimeString format=\"102\">20260618</udt:DateTimeString></ram:IssueDateTime>",
				"</rsm:ExchangedDocument><rsm:SupplyChainTradeTransaction>",
				"<ram:ApplicableHeaderTradeDelivery><ram:ActualDeliverySupplyChainEvent>",
				"<ram:OccurrenceDateTime><udt:DateTimeString format=\"102\">20260230</udt:DateTimeString></ram:OccurrenceDateTime>",
				"</ram:ActualDeliverySupplyChainEvent></ram:ApplicableHeaderTradeDelivery>",
				"<ram:ApplicableHeaderTradeSettlement><ram:ApplicableTradeTax>",
				"<ram:TaxPointDate><udt:DateString format=\"102\">20260616</udt:DateString></ram:TaxPointDate>",
				"</ram:ApplicableTradeTax></ram:ApplicableHeaderTradeSettlement>",
				"</rsm:SupplyChainTradeTransaction></rsm:CrossIndustryInvoice>");
		ZUGFeRDImporter importer = new ZUGFeRDImporter();
		importer.setRawXML(xml.getBytes(StandardCharsets.UTF_8), false);
		Invoice invoice = importer.extractInvoice();

		assertEquals("2026-06-16", sdfISO.format(invoice.getTaxPointDate()));
		assertEquals("20260230", importer.getTaxPointDate());
		assertNotNull(invoice.getDeliveryDate());
		assertEquals("2026-03-02", sdfISO.format(invoice.getDeliveryDate()));
	}

	@Test
	public void testBeispiele_ZF252() {
		try {
			Files.list(Paths.get("../library/src/test/resources/ZF252_Beispiele")).forEach(profileDir -> {
					try {
						Files.list(profileDir).forEachOrdered(profileSubDir -> {
							try {
								Files.list(profileSubDir).forEachOrdered(file -> {
									if (file.getFileName().toFile().getName().endsWith(".pdf")) {
										ZUGFeRDImporter importer = new ZUGFeRDImporter();
										importer.doIgnoreCalculationErrors(); // required for example file "3. EN16931\E23_Sachversicherung_berechneter_Steuersatz\E23_01_Sachversicherung_berechneter_Steuersatz_fx.pdf"
										importer.setPDFFilename(file.toFile().getAbsolutePath());
										try {
											Invoice invoice = importer.extractInvoice();
											assertNotNull(invoice.getIssueDate());
										} catch (XPathExpressionException | ParseException e) {
											fail(e);
										}
									}
								});
							} catch (IOException e) {
								fail(e);
							}
						});
					} catch (IOException e) {
						fail(e);
					}
				}
			);
		} catch (IOException e) {
			fail(e);
		}
	}

	@Test
	public void testBeispiele_ZF260() {
		try {
			Files.list(Paths.get("../library/src/test/resources/ZF260_Beispiele")).forEach(profileDir -> {
					try {
						Files.list(profileDir).forEachOrdered(profileSubDir -> {
							try {
								Files.list(profileSubDir).forEachOrdered(file -> {
									if (file.getFileName().toFile().getName().endsWith(".pdf")) {
										ZUGFeRDImporter importer = new ZUGFeRDImporter();
										importer.setPDFFilename(file.toFile().getAbsolutePath());
										try {
											Invoice invoice = importer.extractInvoice();
											assertNotNull(invoice.getIssueDate());
										} catch (XPathExpressionException | ParseException e) {
											fail(e);
										}
									}
								});
							} catch (IOException e) {
								fail(e);
							}
						});
					} catch (IOException e) {
						fail(e);
					}
				}
			);
		} catch (IOException e) {
			fail(e);
		}
	}
}
