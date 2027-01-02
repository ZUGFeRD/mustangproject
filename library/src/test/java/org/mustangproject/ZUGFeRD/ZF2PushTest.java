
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.xmlunit.assertj.XmlAssert.assertThat;

import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import javax.xml.xpath.XPathExpressionException;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.mustangproject.Allowance;
import org.mustangproject.BankDetails;
import org.mustangproject.CalculatedInvoice;
import org.mustangproject.CashDiscount;
import org.mustangproject.Charge;
import org.mustangproject.ClassCode;
import org.mustangproject.Contact;
import org.mustangproject.DirectDebit;
import org.mustangproject.IncludedNote;
import org.mustangproject.Invoice;
import org.mustangproject.Item;
import org.mustangproject.LegalOrganisation;
import org.mustangproject.LogisticsServiceCharge;
import org.mustangproject.Product;
import org.mustangproject.Product.TradeProductInstanceType;
import org.mustangproject.ProductCharacteristicType;
import org.mustangproject.ReferencedDocument;
import org.mustangproject.SchemedID;
import org.mustangproject.SubjectCode;
import org.mustangproject.TradeParty;
import org.mustangproject.ZUGFeRD.model.DocumentCodeTypeConstants;
import org.mustangproject.ZUGFeRD.model.EventTimeCodeTypeConstants;
import org.mustangproject.ZUGFeRD.model.TaxCategoryCodeTypeConstants;

import com.fasterxml.jackson.databind.ObjectMapper;

@TestMethodOrder(MethodOrderer.MethodName.class)
public class ZF2PushTest extends ResourceCase {
	private static final String TARGET_PDF = "./target/testout-MustangGnuaccountingBeispielRE-20201121_508.pdf";
	private static final String TARGET_ALLOWANCESPDF = "./target/testout-ZF2PushAllowances.pdf";
	private static final String TARGET_CREDITNOTEPDF = "./target/testout-ZF2PushCreditNote.pdf";
	private static final String TARGET_CORRECTIONPDF = "./target/testout-ZF2PushCorrection.pdf";
	private static final String TARGET_ITEMGROSS = "./target/testout-ZF2PushGross.pdf";
	private static final String TARGET_ITEMCHARGESALLOWANCESPDF = "./target/testout-ZF2PushItemChargesAllowances.pdf";
	private static final String TARGET_ITEMCHARGESALLOWANCESPDF_FR = "./target/testout-ZF2PushItemChargesAllowances_FR.pdf";
	private static final String TARGET_CHARGESALLOWANCESPDF = "./target/testout-ZF2PushChargesAllowances.pdf";
	private static final String TARGET_RELATIVECHARGESALLOWANCESPDF = "./target/testout-ZF2PushRelativeChargesAllowances.pdf";
	private static final String TARGET_ATTACHMENTSPDF = "./target/testout-ZF2PushAttachments.pdf";
	private static final String TARGET_BANKPDF = "./target/testout-ZF2PushBank.pdf";
	private static final String TARGET_PUSHEDGE = "./target/testout-ZF2PushEdge.pdf";
	private static final String TARGET_PUSHEDGE_FR = "./target/testout-ZF2PushEdge_FR.pdf";
	private static final String TARGET_INTRACOMMUNITYSUPPLYMANUALPDF = "./target/testout-ZF2PushIntraCommunitySupplyManual.pdf";
	private static final String TARGET_INTRACOMMUNITYSUPPLYPDF = "./target/testout-ZF2PushIntraCommunitySupply.pdf";
	private static final String TARGET_REVERSECHARGEPDF = "./target/testout-ZF2PushReverseCharge.pdf";
	private static final String TARGET_ALLOWANCES_TAXES = "./target/testout-ZF2PushAllowancesTaxes.pdf";
	private static final String TARGET_EXTENDED_XML = "./target/testout-Extended_fremdwaehrung.xml";
	private static final String TARGET_LINETOTAL_4DECIMALS_XML = "./target/testout-line-total-4-decimals.xml";
	private static final String TARGET_TAX_EXEMPTION = "./target/testout-ZF2PushTaxExemption.pdf";
	private static final String TARGET_TAX_ROUNDING = "./target/testout-ZF2PushTaxRounding.pdf";

	@Test
	public void testPushExport() {
		/*
		  This writes to a filename like an official sample, please consider when changing (probably better not?)
		 */
		// the writing part
		String orgname = "Bei Spiel GmbH";
		String number = "RE-20201121/508";
		String priceStr = "160.00";
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

		BigDecimal price = new BigDecimal(priceStr);
		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20201121_508blanko.pdf");

			ze.ignorePDFAErrors();
			ze.load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2);
			ze.setTransaction(new Invoice().setDueDate(sdf.parse("2020-12-12")).setIssueDate(sdf.parse("2020-11-21")).setDeliveryDate(sdf.parse("2020-11-10")).setTaxPointDate(sdf.parse("2020-11-09"))
				.setSender(new TradeParty(orgname, "Ecke 12", "12345", "Stadthausen", "DE").addBankDetails(new BankDetails("DE88200800000970375700", "COBADEFFXXX").setAccountName("Max Mustermann")).addVATID("DE136695976")
					.setContact(new Contact("Franz Müller", "01779999999", "franz@mueller.de")))
				.setRecipient(new TradeParty("Theodor Est", "Bahnstr. 42", "88802", "Spielkreis", "DE")
					.setContact(new Contact("Ingmar N. Fo", "(555) 23 78-23", "info@localhost.local")).setID("2"))
				.setNumber(number)
				.setReferenceNumber("AB321")
				.addItem(new Item(new Product("Design (hours)", "Of a sample invoice", "HUR", new BigDecimal(7)), price, new BigDecimal("1.0")))
				.addItem(new Item(new Product("Ballons", "various colors, ~2000ml", "H87", new BigDecimal(19)), new BigDecimal("0.79"), new BigDecimal("400.0")))
				.addItem(new Item(new Product("Hot air „heiße Luft“ (litres)", "", "LTR", new BigDecimal(19)), new BigDecimal("0.025"), new BigDecimal("800.0")))
				.setRoundingAmount(new BigDecimal("1"))
			);

			ze.setEnablePDFCompression(true);
			ze.export(TARGET_PDF);
		} catch (IOException | ParseException e) {
			fail("Exception should not be raised");
		}

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(TARGET_PDF);
		Invoice i = new Invoice();
		try {
			zii.extractInto(i);
		} catch (ParseException | XPathExpressionException e) {
			throw new RuntimeException(e);
		}


		// now check the contents (like MustangReaderTest)
		ZUGFeRDImporter zi = new ZUGFeRDImporter(TARGET_PDF);
		assertTrue(zi.getUTF8().contains("DE88200800000970375700")); //the iban
		assertTrue(zi.getUTF8().contains("Max Mustermann")); //account holder
		assertTrue(zi.getUTF8().contains("DueDateDateTime"));
		assertTrue(zi.getUTF8().contains("20201212"));

		assertTrue(zi.getUTF8().contains("Franz Müller")); // seller contact

		assertTrue(zi.getUTF8().contains("<rsm:CrossIndustryInvoice"));

		assertEquals("EUR", zi.getInvoiceCurrencyCode());
		assertTrue(zi.getUTF8().contains("AB321"));

		assertThat(zi.getUTF8()).valueByXPath("count(//*[local-name()='TaxPointDate'])")
			.asInt()
			.isEqualTo(1);

		// Reading ZUGFeRD
		assertEquals("571.04", zi.getAmount());
		assertEquals("Max Mustermann", zi.getHolder());
		assertEquals(number, zi.getForeignReference());
		try {
			assertEquals(2, zi.getVersion());
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	@Test
	public void testAttachmentsExport() {

		String orgname = "Test company";
		String number = "123";
		String priceStr = "1.00";

		String senderDescription = "Kleinunternehmer";
		String taxID = "9990815";
		String theNote = "oh lala";
		BigDecimal price = new BigDecimal(priceStr);
		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors();
			ze.load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2);

			byte[] b = {12, 13};
			ze.attachFile("one.pdf", b, "application/pdf", "Alternative");
			ze.attachFile("two.pdf", b, "application/pdf", "Alternative");
			ze.setTransaction(new Invoice().setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID(taxID).addVATID("DE0815").setDescription(senderDescription))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addVATID("DE4711")
					.setContact(new Contact("Franz Müller", "01779999999", "franz@mueller.de", "teststr. 12", "55232", "Entenhausen", "DE")))
				.setNumber(number)
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(0)).setTaxExemptionReason("Kleinunternehmer gemäß §19 UStG").setTaxCategoryCode("E").setTaxExemptionReasonCode( "VATEX-EU-I" ), price, new BigDecimal("1.0")).addNote(theNote))
			);
			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));

			ze.setEnablePDFCompression(true);
			ze.setEnablePDFAttachmentCompression(true);
			ze.export(TARGET_ATTACHMENTSPDF);
		} catch (IOException e) {
			fail("IOException should not be raised");
		}
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(TARGET_ATTACHMENTSPDF);
		Invoice i;
		try {
			i = zii.extractInvoice();
		} catch (ParseException | XPathExpressionException e) {
			throw new RuntimeException(e);
		}

		assertEquals(theNote, i.getZFItems()[0].getNotesWithSubjectCode().get(0).getContent());
		assertNotNull(i.getZFItems()[0].getProduct().getTaxExemptionReason());
		assertEquals(senderDescription, i.getSender().getDescription());

		// now check the contents (like MustangReaderTest)
		ZUGFeRDImporter zi = new ZUGFeRDImporter(TARGET_ATTACHMENTSPDF);

		assertEquals("EUR", zi.getInvoiceCurrencyCode());
		assertTrue(zi.getUTF8().contains(taxID));
		assertThat(zi.getUTF8()).valueByXPath("//*[local-name()=\"ApplicableHeaderTradeSettlement\"]/*[local-name()=\"ExemptionReasonCode\"]");

		// Reading ZUGFeRD
		assertEquals("1.00", zi.getAmount());
		assertEquals(orgname, zi.getHolder());
		assertEquals(number, zi.getForeignReference());
		try {
			assertEquals(2, zi.getVersion());
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	@Test
	public void testBankTransferExport() {

		String orgname = "Test company";
		String number = "123";
		String priceStr = "1.00";
		String taxID = "9990815";
		BigDecimal price = new BigDecimal(priceStr);
		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2);

			String IBAN = "DE999888777";
			String BIC = "COBADEFXXX";
			BankDetails bd = new BankDetails(IBAN, BIC);
			ze.setTransaction(new Invoice().setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addBankDetails(bd).addTaxID(taxID).addVATID("DE0815"))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addVATID("DE4711")
					.setContact(new Contact("Franz Müller", "01779999999", "franz@mueller.de", "teststr. 12", "55232", "Entenhausen", "DE")))
				.setNumber(number)
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, new BigDecimal("1.0")))
			);
			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			Invoice read = new Invoice();
			ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(new ByteArrayInputStream(theXML.getBytes(StandardCharsets.UTF_8)));
			zii.extractInto(read);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));

			assertEquals(IBAN, read.getSender().getBankDetails().get(0).getIBAN());
			ze.export(TARGET_BANKPDF);
		} catch (IOException | ParseException | XPathExpressionException e) {
			fail("IOException should not be raised");
		}
	}

	@Test
	public void testGross() {

		String orgname = "Test company";
		String number = "123";
		String priceStr = "3.00";
		BigDecimal price = new BigDecimal(priceStr);
		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			ze.setProfile(Profiles.getByName("Extended"));
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2).setProfile("extended");
			//	ze.setTransaction(new Invoice().setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date()).setSender(new TradeParty(orgname,"teststr", "55232","teststadt","DE")).setOwnTaxID("4711").setOwnVATID("DE0815").setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE")).setNumber(number)
			//					.addItem(new Item(new Product("Testprodukt", "", "H84", new BigDecimal(19)), amount, new BigDecimal(1.0)).addAllowance(new Allowance().setPercent(new BigDecimal(50)))));

			BigDecimal qty = new BigDecimal("10.0");
			Invoice i = new Invoice().setDueDate(new Date()).setIssueDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID("4711").addVATID("DE0815"))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE")
					.setContact(new Contact("contact testname", "123456", "contact.testemail@example.org").setFax("0911623562")))
				.setNumber(number)
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)).addAllowance(new Allowance(new BigDecimal("0.1"))), price, qty));
			ze.setTransaction(i);


			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));
			ze.export(TARGET_ITEMGROSS);
		} catch (IOException e) {
			fail("IOException should not be raised");
		}

		try {
			// now check the contents (like MustangReaderTest)
			ZUGFeRDInvoiceImporter zi = new ZUGFeRDInvoiceImporter(TARGET_ITEMGROSS);
			CalculatedInvoice ci = new CalculatedInvoice();
			zi.extractInto(ci);
			assertThat(zi.getUTF8()).valueByXPath("//*[local-name()=\"GrossPriceProductTradePrice\"]/*[local-name()=\"ChargeAmount\"]")
				.asString()
				.isEqualTo("3.0000");
			assertThat(zi.getUTF8()).valueByXPath("//*[local-name()=\"NetPriceProductTradePrice\"]/*[local-name()=\"ChargeAmount\"]")
				.asString()
				.isEqualTo("2.9000");

			assertEquals("EUR", ci.getCurrency());
			assertTrue(zi.getUTF8().contains("0911623562")); // fax number

			ObjectMapper mapper = new ObjectMapper();

			mapper.writeValueAsString(ci);

			// Reading ZUGFeRD
			assertEquals(new BigDecimal("34.51"), ci.getDuePayable());


		} catch (Exception e) {
			fail("Exception should not be raised");
		}
	}

	@Test
	public void testItemChargesAllowancesExport() {

		String orgname = "Test company";
		String number = "123";
		String priceStr = "3.00";
		BigDecimal price = new BigDecimal(priceStr);
		Charge charge = new Charge(new BigDecimal(1)).setReasonCode("ABK").setReason("AReason");
		charge.setTaxRateApplicablePercent(new BigDecimal(19));

		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			SOURCE_PDF.close();
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2).setProfile("extended");
			//	ze.setTransaction(new Invoice().setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date()).setSender(new TradeParty(orgname,"teststr", "55232","teststadt","DE")).setOwnTaxID("4711").setOwnVATID("DE0815").setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE")).setNumber(number)
			//					.addItem(new Item(new Product("Testprodukt", "", "H84", new BigDecimal(19)), amount, new BigDecimal(1.0)).addAllowance(new Allowance().setPercent(new BigDecimal(50)))));

			Invoice i = new Invoice().setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID("4711").addVATID("DE0815"))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE")
					.setContact(new Contact("contact testname", "123456", "contact.testemail@example.org").setFax("0911623562")))
				.setNumber(number)
				.addCharge(charge)
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, new BigDecimal("1.0")).addAllowance(new Allowance(new BigDecimal("0.1")).setReasonCode("95")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, new BigDecimal("1.0")).addAllowance(new Allowance().setPercent(new BigDecimal(50)).setReason("In love with salesperson")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, new BigDecimal("2.0")).addCharge(new Charge(new BigDecimal(1)).setReasonCode("ABK").setReason("AnotherReason")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, new BigDecimal("1.0")).addCharge(new Charge(new BigDecimal(1)).setReasonCode("ABK").setReason("Yet another reason")).addAllowance(new Allowance(new BigDecimal("1")).setReason("Something completely strange")));
			ze.setTransaction(i);

			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));
			ze.export(TARGET_ITEMCHARGESALLOWANCESPDF);

			SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			SOURCE_PDF.close();
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2);
			ze.setProfile(Profiles.getByName("EXTENDED-CTC-FR"));
			i.setBusinessProcessId("B1");
			i.getSender().setCountry("FR").setLegalOrganisation(new LegalOrganisation("123456789", "0002")).addUriUniversalCommunicationID(new SchemedID("EM", "testemail@example.org"));
			i.getRecipient().setCountry("FR").addUriUniversalCommunicationID(new SchemedID("EM", "testemail@example.org"));
			i.setNotesWithSubjectCode(new ArrayList<>());
			i.getNotesWithSubjectCode().add(new IncludedNote("Text 1", SubjectCode.PMT));
			i.getNotesWithSubjectCode().add(IncludedNote.paymentDetailRemittanceInformationNote("Text 2"));
			i.getNotesWithSubjectCode().add(IncludedNote.paymentTermNote("Text 3"));
			if (i.getZFAllowances() != null) {
				for (IZUGFeRDAllowanceCharge izac : i.getZFAllowances()) {
					((Allowance) izac).setTaxRateApplicablePercent(new BigDecimal(20));
				}
			}
			if (i.getZFCharges() != null) {
				for (IZUGFeRDAllowanceCharge izac : i.getZFCharges()) {
					((Charge) izac).setTaxRateApplicablePercent(new BigDecimal(20));
				}
			}
			for (IZUGFeRDExportableItem izei : i.getZFItems()) {
				Item item = (Item) izei;
				item.getProduct().setVATPercent(new BigDecimal(20));
				if (item.getItemAllowances() != null) {
					for (IZUGFeRDAllowanceCharge izac : item.getItemAllowances()) {
						((Allowance) izac).setTaxRateApplicablePercent(new BigDecimal(20));
					}
				}
				if (item.getItemCharges() != null) {
					for (IZUGFeRDAllowanceCharge izac : item.getItemCharges()) {
						((Charge) izac).setTaxRateApplicablePercent(new BigDecimal(20));
					}
				}
			}
			ze.setTransaction(i);
			ze.export(TARGET_ITEMCHARGESALLOWANCESPDF_FR);
		} catch (IOException e) {
			e.printStackTrace();
			fail("IOException should not be raised");
		}

		try {
			// now check the contents (like MustangReaderTest)
			ZUGFeRDImporter zi = new ZUGFeRDImporter(TARGET_ITEMCHARGESALLOWANCESPDF);
			assertEquals("EUR", zi.getInvoiceCurrencyCode());
			assertTrue(zi.getUTF8().contains("0911623562")); // fax number
			assertTrue(zi.getUTF8().contains("ABK"));

			// Reading ZUGFeRD
			assertEquals("18.33", zi.getAmount());
			assertEquals(orgname, zi.getHolder());
			assertEquals(number, zi.getForeignReference());
			assertEquals(2, zi.getVersion());
		} catch (Exception e) {
			fail("Exception should not be raised");
		}
	}


	/***
	 * BT-137 (BasisAmount) and BT-138 (CalculationPercent) must be serialized at line level
	 * for the EN16931 and XRechnung profiles, using the caller-supplied values, and must appear
	 * before ActualAmount.
	 */
	@Test
	public void testItemAllowanceChargePercentBasisExport() {
		Invoice invoice = new Invoice().setNumber("1").setIssueDate(new Date()).setDueDate(new Date())
			.setSender(new TradeParty("Seller", "Street", "12345", "City", "DE").addVATID("DE123456789"))
			.setRecipient(new TradeParty("Buyer", "Street", "12345", "City", "DE").setVATID("DE123456789"))
			.addItem(new Item(new Product("Item", "", "C62", new BigDecimal("19")), new BigDecimal("80.00"), new BigDecimal("5"))
				.addAllowance(new Allowance(new BigDecimal("40.00"))
					.setPercent(new BigDecimal("10.00"))
					.setBasisAmount(new BigDecimal("400.00"))
					.setReasonCode("95").setReason("Volume discount"))
				.addCharge(new Charge(new BigDecimal("20.00"))
					.setPercent(new BigDecimal("5.00"))
					.setBasisAmount(new BigDecimal("400.00"))
					.setReasonCode("ABK").setReason("Handling")));

		for (String profileName : new String[]{"EN16931", "XRechnung"}) {
			ZUGFeRD2PullProvider pp = new ZUGFeRD2PullProvider();
			pp.setProfile(Profiles.getByName(profileName));
			pp.generateXML(invoice);
			String theXML = new String(pp.getXML(), StandardCharsets.UTF_8);

			assertTrue(theXML.contains("<ram:CalculationPercent>10.00</ram:CalculationPercent>"),
				profileName + ": missing line-level allowance CalculationPercent");
			assertTrue(theXML.contains("<ram:CalculationPercent>5.00</ram:CalculationPercent>"),
				profileName + ": missing line-level charge CalculationPercent");
			assertTrue(theXML.contains("<ram:BasisAmount>400.00</ram:BasisAmount>"),
				profileName + ": BasisAmount must use the caller-supplied value, not a derivation");

			int percentIdx = theXML.indexOf("<ram:CalculationPercent>10.00");
			int basisIdx = theXML.indexOf("<ram:BasisAmount>400.00", percentIdx);
			int actualIdx = theXML.indexOf("<ram:ActualAmount>40.00", percentIdx);
			assertTrue(percentIdx >= 0 && basisIdx > percentIdx && actualIdx > basisIdx,
				profileName + ": CalculationPercent/BasisAmount must precede ActualAmount");
		}
	}

	@Test
	public void testBasisAmount() {
		Invoice invoice = new Invoice().setNumber("1").setIssueDate(new Date()).setDueDate(new Date())
			.setSender(new TradeParty("Seller", "Street", "12345", "City", "DE").addVATID("DE123456789"))
			.setRecipient(new TradeParty("Buyer", "Street", "12345", "City", "DE").setVATID("DE123456789"))
			.addItem(new Item(new Product("Item", "", "C62", new BigDecimal("19")), new BigDecimal("80.00"), new BigDecimal("5"))
				.addAllowance(new Allowance(new BigDecimal("40.00"))
					.setPercent(new BigDecimal("10.00"))
					.setBasisAmount(new BigDecimal("400.00"))
					.setReasonCode("95").setReason("Volume discount"))
				.addCharge(new Charge(new BigDecimal("20.00"))
					.setPercent(new BigDecimal("5.00"))
					.setBasisAmount(new BigDecimal("400.00"))
					.setReasonCode("ABK").setReason("Handling")));

		for (String profileName : new String[]{"EN16931", "XRechnung"}) {
			ZUGFeRD2PullProvider pp = new ZUGFeRD2PullProvider();
			pp.setProfile(Profiles.getByName(profileName));
			pp.generateXML(invoice);
			String theXML = new String(pp.getXML(), StandardCharsets.UTF_8);

			assertTrue(theXML.contains("<ram:CalculationPercent>10.00</ram:CalculationPercent>"),
				profileName + ": missing line-level allowance CalculationPercent");
			assertTrue(theXML.contains("<ram:CalculationPercent>5.00</ram:CalculationPercent>"),
				profileName + ": missing line-level charge CalculationPercent");
			assertTrue(theXML.contains("<ram:BasisAmount>400.00</ram:BasisAmount>"),
				profileName + ": BasisAmount must use the caller-supplied value, not a derivation");

			int percentIdx = theXML.indexOf("<ram:CalculationPercent>10.00");
			int basisIdx = theXML.indexOf("<ram:BasisAmount>400.00", percentIdx);
			int actualIdx = theXML.indexOf("<ram:ActualAmount>40.00", percentIdx);
			assertTrue(percentIdx >= 0 && basisIdx > percentIdx && actualIdx > basisIdx,
				profileName + ": CalculationPercent/BasisAmount must precede ActualAmount");
		}
	}


	/***
	 * A line-level allowance without percent/basis must not emit empty CalculationPercent/BasisAmount.
	 */
	@Test
	public void testItemAllowanceWithoutPercentBasisExport() {
		Invoice invoice = new Invoice().setNumber("1").setIssueDate(new Date()).setDueDate(new Date())
			.setSender(new TradeParty("Seller", "Street", "12345", "City", "DE").addVATID("DE123456789"))
			.setRecipient(new TradeParty("Buyer", "Street", "12345", "City", "DE"))
			.addItem(new Item(new Product("Item", "", "C62", new BigDecimal("19")), new BigDecimal("80.00"), new BigDecimal("5"))
				.addAllowance(new Allowance(new BigDecimal("40.00")).setReasonCode("95").setReason("Volume discount")));

		ZUGFeRD2PullProvider pp = new ZUGFeRD2PullProvider();
		pp.setProfile(Profiles.getByName("EN16931"));
		pp.generateXML(invoice);
		String theXML = new String(pp.getXML(), StandardCharsets.UTF_8);

		int start = theXML.indexOf("<ram:SpecifiedTradeAllowanceCharge>");
		int end = theXML.indexOf("</ram:SpecifiedTradeAllowanceCharge>", start);
		String allowanceCharge = theXML.substring(start, end);
		assertTrue(allowanceCharge.contains("<ram:ActualAmount>40.00</ram:ActualAmount>"));
		assertFalse(allowanceCharge.contains("<ram:CalculationPercent>"),
			"no CalculationPercent expected when percent is unset");
		assertFalse(allowanceCharge.contains("<ram:BasisAmount>"),
			"no BasisAmount expected in the item allowance when basis is unset");
	}


	/***
	 * When a line-level allowance has a percent but no explicit basis, BasisAmount (BT-137) is
	 * derived from the line subtotal (price/basisQuantity * quantity) for the EN16931 profile.
	 */
	@Test
	public void testItemAllowancePercentOnlyDerivesBasisExport() {
		Invoice invoice = new Invoice().setNumber("1").setIssueDate(new Date()).setDueDate(new Date())
			.setSender(new TradeParty("Seller", "Street", "12345", "City", "DE").addVATID("DE123456789"))
			.setRecipient(new TradeParty("Buyer", "Street", "12345", "City", "DE"))
			.addItem(new Item(new Product("Item", "", "C62", new BigDecimal("19")), new BigDecimal("80.00"), new BigDecimal("5"))
				.addAllowance(new Allowance(new BigDecimal("40.00"))
					.setPercent(new BigDecimal("10.00"))
					.setReasonCode("95").setReason("Volume discount")));

		ZUGFeRD2PullProvider pp = new ZUGFeRD2PullProvider();
		pp.setProfile(Profiles.getByName("EN16931"));
		pp.generateXML(invoice);
		String theXML = new String(pp.getXML(), StandardCharsets.UTF_8);

		int start = theXML.indexOf("<ram:SpecifiedTradeAllowanceCharge>");
		int end = theXML.indexOf("</ram:SpecifiedTradeAllowanceCharge>", start);
		String allowanceCharge = theXML.substring(start, end);
		assertTrue(allowanceCharge.contains("<ram:CalculationPercent>10.00</ram:CalculationPercent>"));
		// basis not supplied by the caller -> derived from 80.00 * 5
		assertTrue(allowanceCharge.contains("<ram:BasisAmount>400.00</ram:BasisAmount>"));
	}


	/***
	 * you can activate intra community supply on item level
	 */
	@Test
	public void testIntraCommunitySupplyItemExport() {

		String orgname = "Test company";
		String number = "123";
		String priceStr = "3.00";
		BigDecimal price = new BigDecimal(priceStr);
		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2).setProfile("extended");
			//	ze.setTransaction(new Invoice().setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date()).setSender(new TradeParty(orgname,"teststr", "55232","teststadt","DE")).setOwnTaxID("4711").setOwnVATID("DE0815").setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE")).setNumber(number)
			//					.addItem(new Item(new Product("Testprodukt", "", "H84", new BigDecimal(19)), amount, new BigDecimal(1.0)).addAllowance(new Allowance().setPercent(new BigDecimal(50)))));

			ze.setTransaction(new Invoice().setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addVATID("DE0815").addTaxID("4711"))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addVATID("DE0816")
					.setContact(new Contact("contact testname", "123456", "contact.testemail@example.org").setFax("0911623562")))
				.setDeliveryAddress(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addVATID("DE0816"))
				.setNumber(number)
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)).setIntraCommunitySupply(), price, new BigDecimal("1.0")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)).setIntraCommunitySupply(), price, new BigDecimal("1.0")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)).setIntraCommunitySupply(), price, new BigDecimal("2.0")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)).setIntraCommunitySupply(), price, new BigDecimal("1.0")))
			);

			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));
			ze.export(TARGET_INTRACOMMUNITYSUPPLYPDF);
		} catch (IOException e) {
			fail("IOException should not be raised");
		}

		// now check the contents (like MustangReaderTest)
		ZUGFeRDImporter zi = new ZUGFeRDImporter(TARGET_INTRACOMMUNITYSUPPLYPDF);

		assertEquals("EUR", zi.getInvoiceCurrencyCode());
		assertTrue(zi.getUTF8().contains("0911623562")); // fax number

		// Reading ZUGFeRD
		assertEquals("15.00", zi.getAmount());
		assertEquals(orgname, zi.getHolder());
		assertEquals(number, zi.getForeignReference());
		try {
			assertEquals(2, zi.getVersion());
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * or manually, in which case the transaction needs a delivery address outside DE, and the items a 0 tax with reason K and reason code
	 */

	@Test
	public void testIntraCommunitySupplyManualExport() {

		String orgname = "Test company";
		String number = "123";
		String priceStr = "1.00";

		String taxID = "9990815";
		BigDecimal price = new BigDecimal(priceStr);
		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors();
			ze.load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2);

			ze.setTransaction(new Invoice().setDeliveryAddress(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "FR")).setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID(taxID).addVATID("DE0815"))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "FR").addVATID("DE4711")

					.setContact(new Contact("Franz Müller", "01779999999", "franz@mueller.de", "teststr. 12", "55232", "Entenhausen", "DE")))
				.setNumber(number)
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(0)).setTaxExemptionReason("Kein Ausweis der Umsatzsteuer bei innergemeinschaftlichen Lieferungen").setTaxCategoryCode("K"), price, new BigDecimal("1.0")))
			);
			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));
			ze.export(TARGET_INTRACOMMUNITYSUPPLYMANUALPDF);
		} catch (IOException e) {
			fail("IOException should not be raised");
		}
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(TARGET_INTRACOMMUNITYSUPPLYMANUALPDF);
		try {
			zii.extractInvoice();
		} catch (ParseException | XPathExpressionException e) {
			throw new RuntimeException(e);
		}

		// now check the contents (like MustangReaderTest)
		ZUGFeRDImporter zi = new ZUGFeRDImporter(TARGET_INTRACOMMUNITYSUPPLYMANUALPDF);

		assertEquals("EUR", zi.getInvoiceCurrencyCode());
		assertTrue(zi.getUTF8().contains(taxID));

		// Reading ZUGFeRD
		assertEquals("1.00", zi.getAmount());
		assertEquals(orgname, zi.getHolder());
		assertEquals(number, zi.getForeignReference());
		try {
			assertEquals(2, zi.getVersion());
		} catch (Exception e) {
			e.printStackTrace();
		}
	}


	@Test
	public void testReverseChargeExport() {

		String orgname = "Test company";
		String number = "123";
		String priceStr = "3.00";
		BigDecimal price = new BigDecimal(priceStr);
		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2).setProfile("extended");

			//	ze.setTransaction(new Invoice().setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date()).setSender(new TradeParty(orgname,"teststr", "55232","teststadt","DE")).setOwnTaxID("4711").setOwnVATID("DE0815").setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE")).setNumber(number)
			//					.addItem(new Item(new Product("Testprodukt", "", "H84", new BigDecimal(19)), amount, new BigDecimal(1.0)).addAllowance(new Allowance().setPercent(new BigDecimal(50)))));

			ze.setTransaction(new Invoice().setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addVATID("DE0815").addTaxID("4711"))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addVATID("DE0816")
					.setContact(new Contact("contact testname", "123456", "contact.testemail@example.org").setFax("0911623562")))
				.setNumber(number)
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)).setReverseCharge(), price, new BigDecimal("1.0")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)).setReverseCharge(), price, new BigDecimal("1.0")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)).setReverseCharge(), price, new BigDecimal("2.0")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)).setReverseCharge(), price, new BigDecimal("1.0")))
			);

			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));
			ze.export(TARGET_REVERSECHARGEPDF);
		} catch (IOException e) {
			fail("IOException should not be raised");
		}

		// now check the contents (like MustangReaderTest)
		ZUGFeRDImporter zi = new ZUGFeRDImporter(TARGET_REVERSECHARGEPDF);

		assertEquals("EUR", zi.getInvoiceCurrencyCode());
		assertTrue(zi.getUTF8().contains("0911623562")); // fax number

		// Reading ZUGFeRD
		assertEquals("15.00", zi.getAmount());
		assertEquals(orgname, zi.getHolder());
		assertEquals(number, zi.getForeignReference());
		try {
			assertEquals(2, zi.getVersion());
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	@Test
	public void testChargesAllowancesExport() {

		String orgname = "Test company";
		String number = "123";
		String priceStr = "3.00";
		BigDecimal price = new BigDecimal(priceStr);

		Charge charge = new Charge(new BigDecimal("0.5")).setReasonCode("ABK");
		charge.setTaxRateApplicablePercent(new BigDecimal(19));

		Charge allowance = new Allowance(new BigDecimal("0.2")).setReasonCode("95");
		allowance.setTaxRateApplicablePercent(new BigDecimal(19));

		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2).setProfile(Profiles.getByName("en16931"));
			ze.setTransaction(new Invoice().setCurrency("CHF").setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID("4711").addVATID("DE0815"))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addVATID("DE08154711"))
				.setNumber(number)
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, new BigDecimal("1.0")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, new BigDecimal("1.0")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, new BigDecimal("1.0")))
				.addCharge(charge)
				.addAllowance(allowance)
			);
			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));
			ze.export(TARGET_CHARGESALLOWANCESPDF);
		} catch (IOException e) {
			fail("IOException should not be raised");
		}

		// now check the contents (like MustangReaderTest)
		ZUGFeRDImporter zi = new ZUGFeRDImporter(TARGET_CHARGESALLOWANCESPDF);

		assertEquals("CHF", zi.getInvoiceCurrencyCode());

		// Reading ZUGFeRD
		assertEquals("11.07", zi.getAmount());
		assertEquals(orgname, zi.getHolder());
		assertEquals(number, zi.getForeignReference());
		try {
			assertEquals(2, zi.getVersion());
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/***
	 * test the edge cases of the invoice class
	 */
	@Test
	public void testPushEdge() {
		String occurrenceFrom = "20201001";
		String occurrenceTo = "20201005";
		String contractID = "376zreurzu0983";

		String orgID = "0009845";
		String orgname = "Test company";
		String number = "123";
		String priceStr = "1.00";
		String taxID = "9990815";
		BigDecimal price = new BigDecimal(priceStr);

		Charge charge = new Charge(new BigDecimal("0.5")).setReason("quick delivery charge");
		charge.setTaxRateApplicablePercent(new BigDecimal(16));

		Charge allowance = new Allowance(new BigDecimal("0.2")).setReason("discount");
		allowance.setTaxRateApplicablePercent(new BigDecimal(16));

		Charge itemAllowance = new Allowance(new BigDecimal("0.02")).setReason("item discount");
		itemAllowance.setTaxRateApplicablePercent(new BigDecimal(16));

		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			SOURCE_PDF.close();
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2).setProfile(Profiles.getByName("extended"));

			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

			Calendar dueDate = Calendar.getInstance();
			dueDate.setTime(new Date());
			dueDate.add(Calendar.DAY_OF_MONTH, 30);

			Calendar cashDiscountDate = Calendar.getInstance();
			cashDiscountDate.setTime(dueDate.getTime());
			cashDiscountDate.add(Calendar.DAY_OF_MONTH, -14);

			SchemedID gtin = new SchemedID("0160", "2001015001325");
			SchemedID gln = new SchemedID("0088", "4304171000002");
			ReferencedDocument dr1 = new ReferencedDocument("90-kl-98798-C", sdf.parse("2025-10-12"));
			ReferencedDocument dr2 = new ReferencedDocument("90-kl-98798-C1", sdf.parse("2025-10-13")).setReferenceTypeCode("AAG");
			ReferencedDocument dr3 = new ReferencedDocument("orderId").setLineID("xxx");
			ReferencedDocument dr4 = new ReferencedDocument("deliverynote123", new SimpleDateFormat("dd.MM.yyyy").parse("14.01.2026")).setLineID("deliverypos456");

			Invoice i = new Invoice().setTestIndicator().setCurrency("EUR").addNote("document level 1/2").addNote("document level 2/2").setDueDate(dueDate.getTime()).setIssueDate(new Date()).setDeliveryDate(new Date()).setPaymentReference("Verwendungszweck").setDocumentName("Rechnung")
				.setSellerOrderReferencedDocument(new ReferencedDocument("9384")).setBuyerOrderReferencedDocument(new ReferencedDocument("28934"))
				.setDetailedDeliveryPeriod(new SimpleDateFormat("yyyyMMdd").parse(occurrenceFrom), new SimpleDateFormat("yyyyMMdd").parse(occurrenceTo))
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID(taxID).setEmail("sender@test.org").setID(orgID).addVATID("DE0815"))
				.setDeliveryAddress(new TradeParty("just the other side of the street", "teststr.12a", "55232", "Entenhausen", "DE").addVATID("DE47110"))
				.setEndCustomerDeliveryAddress(new TradeParty("Max Mustermann", "Glückswinkel 42", "98765", "Musterhausen", "DE"))
				.setContractReferencedDocument(new ReferencedDocument(contractID))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addGlobalID(gln).setEmail("recipient@test.org").addVATID("DE4711")
					.setContact(new Contact("Franz Müller", "01779999999", "franz@mueller.de", "teststr. 12", "55232", "Entenhausen", "DE").setFax("++49555123456")).setAdditionalAddress("Hinterhaus 3"))
				.setInvoicer( new TradeParty("Abweichender Rechnungssteller", "Teststr.12", "04711", "Entenhausen", "DE") )
				.setInvoicee( new TradeParty("Abweichender Rechnungsempfänger", "Teststr.42", "00815", "Entenhausen", "DE") )
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(16)).addGlobalID(gtin).setSellerAssignedID("4711")
						.addIndividualTradeProductInstance(new TradeProductInstanceType().setBatchID(new SchemedID().setScheme("xxx").setId("Batch-4711")).setSupplierAssignedSerialID(new SchemedID().setId("4711-0815"))), price, new BigDecimal("1.0")).setId("a123")
					.addAdditionalReference(dr2)
					.setBuyerOrderReferencedDocument(dr3)
					.addNote("item level 1/1")
					.addAllowance(itemAllowance).setDetailedDeliveryPeriod(sdf.parse("2020-01-13"), sdf.parse("2020-01-15"))
					.setDeliveryNoteReferencedDocument(dr4)
					.setAccountingReference("#11111#2222#xxxx#")
				)
				.addCharge(charge)
				.addAllowance(allowance)
				.addCashDiscount(new CashDiscount(new BigDecimal(2), 14).setBasisDateTime(dueDate.getTime()).setDueDate(cashDiscountDate.getTime()).setBasisAmount(new BigDecimal("1.48")).setActualAmount(new BigDecimal("0.03")))
				.addCashDiscount(new CashDiscount(new BigDecimal(1), 7).setBasisDateTime(dueDate.getTime()).setDueDate(cashDiscountDate.getTime()).setBasisAmount(new BigDecimal("1.48")).setPercent(BigDecimal.ONE))
				.setTenderReferencedDocument(dr1)
				.setDeliveryDate(sdf.parse("2020-11-02")).setNumber(number).setVATDueDateTypeCode(EventTimeCodeTypeConstants.PAYMENT_DATE)
				.addInvoiceReferencedDocument(new ReferencedDocument("abc123"))
				.addInvoiceReferencedDocument(new ReferencedDocument("abcd1234"))
				.setDeliveryTypeCode("EXW")
				.setAccountingReference("20260825201500");

			ze.setTransaction(i);

			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));
			assertTrue(theXML.contains("<ram:TestIndicator"));
			ze.export(TARGET_PUSHEDGE);

			SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			SOURCE_PDF.close();
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2);
			ze.setProfile(Profiles.getByName("EXTENDED-CTC-FR"));
			i.setBusinessProcessId("B1");
			i.getSender().setCountry("FR").setLegalOrganisation(new LegalOrganisation("123456789", "0002")).addUriUniversalCommunicationID(new SchemedID("EM", "testemail@example.org"));
			i.getRecipient().setCountry("FR").addUriUniversalCommunicationID(new SchemedID("EM", "testemail@example.org"));
			i.setNotesWithSubjectCode(new ArrayList<>());
			i.getNotesWithSubjectCode().add(new IncludedNote("Text 1", SubjectCode.PMT));
			i.getNotesWithSubjectCode().add(IncludedNote.paymentDetailRemittanceInformationNote("Text 2"));
			i.getNotesWithSubjectCode().add(IncludedNote.paymentTermNote("Text 3"));
			if (i.getZFAllowances() != null) {
				for (IZUGFeRDAllowanceCharge izac : i.getZFAllowances()) {
					((Allowance) izac).setTaxRateApplicablePercent(new BigDecimal(20));
				}
			}
			if (i.getZFCharges() != null) {
				for (IZUGFeRDAllowanceCharge izac : i.getZFCharges()) {
					((Charge) izac).setTaxRateApplicablePercent(new BigDecimal(20));
				}
			}
			for (IZUGFeRDExportableItem izei : i.getZFItems()) {
				Item item = (Item) izei;
				item.getProduct().setVATPercent(new BigDecimal(20));
				if (item.getItemAllowances() != null) {
					for (IZUGFeRDAllowanceCharge izac : item.getItemAllowances()) {
						((Allowance) izac).setTaxRateApplicablePercent(new BigDecimal(20));
					}
				}
				if (item.getItemCharges() != null) {
					for (IZUGFeRDAllowanceCharge izac : item.getItemCharges()) {
						((Charge) izac).setTaxRateApplicablePercent(new BigDecimal(20));
					}
				}
			}
			ze.setTransaction(i);
			ze.export(TARGET_PUSHEDGE_FR);
		} catch (IOException e) {
			fail("IOException should not be raised");
		} catch (ParseException e) {
			fail("ParseException should not be raised");
		}

		// now check the contents (like MustangReaderTest)
		ZUGFeRDImporter zi = new ZUGFeRDImporter(TARGET_PUSHEDGE);

		assertFalse(zi.getUTF8().contains("<ram:IBANID>")); // maybe add a direct debit mandate to the class in the future then this would fail
		assertTrue(zi.getUTF8().contains("Hinterhaus"));
		assertThat(zi.getUTF8()).valueByXPath("//*[local-name()='BuyerTradeParty']/*[local-name()='GlobalID'][@schemeID=0088]").asString().isEqualTo("4304171000002");
		assertThat(zi.getUTF8()).valueByXPath("//*[local-name()='SpecifiedTradeProduct']/*[local-name()='GlobalID'][@schemeID=0160]").asString().isEqualTo("2001015001325");
		assertThat(zi.getUTF8()).valueByXPath("//*[local-name()='ApplicableHeaderTradeSettlement']/*[local-name()='ReceivableSpecifiedTradeAccountingAccount']/*[local-name()='ID']").asString().isEqualTo("20260825201500");
		assertTrue(zi.getUTF8().contains("2001015001325"));
		assertTrue(zi.getUTF8().contains("4304171000002"));
		assertTrue(zi.getUTF8().contains("0088"));
		assertTrue(zi.getUTF8().contains(orgID));
		assertTrue(zi.getUTF8().contains("ram:BuyerOrderReferencedDocument"));
		assertThat(zi.getUTF8()).valueByXPath("//*[local-name()='SpecifiedLineTradeAgreement']/*[local-name()='BuyerOrderReferencedDocument']/*[local-name()='IssuerAssignedID']").asString().isEqualTo("orderId");
		assertThat(zi.getUTF8()).valueByXPath("//*[local-name()='SpecifiedLineTradeSettlement']/*[local-name()='ReceivableSpecifiedTradeAccountingAccount']/*[local-name()='ID']").asString().isEqualTo("#11111#2222#xxxx#");
		assertTrue(zi.getUTF8().contains(occurrenceFrom));
		assertTrue(zi.getUTF8().contains(occurrenceTo));
		assertTrue(zi.getUTF8().contains(contractID));
		assertTrue(zi.getUTF8().contains("EXW"));
		assertEquals("a123", zi.importedInvoice.getZFItems()[0].getId());
		assertEquals("deliverynote123", zi.importedInvoice.getZFItems()[0].getDeliveryNoteReferencedDocument().getIssuerAssignedID());
		assertEquals("deliverypos456", zi.importedInvoice.getZFItems()[0].getDeliveryNoteReferencedDocument().getLineID());
		try {
			assertEquals(new SimpleDateFormat("dd.MM.yyyy").parse("14.01.2026"), zi.importedInvoice.getZFItems()[0].getDeliveryNoteReferencedDocument().getFormattedIssueDateTime());
		} catch (ParseException e) {
			e.printStackTrace();
		}
		assertTrue(zi.getUTF8().contains("20200113")); // to contain item delivery periods
		assertTrue(zi.getUTF8().contains("20200115")); // to contain item delivery periods

		assertTrue(zi.getUTF8().contains("item level 1/1"));
		assertTrue(zi.getUTF8().contains("DE4711")); // the VAT ID should be there...
		assertFalse(zi.getUTF8().contains("DE47110")); // but not the VAT ID of the shiptotradeparty
		assertTrue(zi.getUTF8().contains("document level 2/2"));
		assertTrue(zi.getUTF8().contains("++49555123456"));
		assertTrue(zi.getUTF8().contains("Cash Discount")); // default description for cash discounts
		assertThat(zi.getUTF8()).valueByXPath("//*[local-name()='ApplicableTradeTax']/*[local-name()='DueDateTypeCode']").asString().isEqualTo(EventTimeCodeTypeConstants.PAYMENT_DATE);
		assertTrue(zi.getUTF8().contains("<ram:Name>Rechnung</ram:Name>"));

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(TARGET_PUSHEDGE);
		try {
			Invoice i = zii.extractInvoice();

			assertEquals("EXW", i.getDeliveryTypeCode());
			assertEquals(2, i.getInvoiceReferencedDocuments().size());
			assertEquals("abc123", i.getInvoiceReferencedDocuments().get(0).getIssuerAssignedID());
			assertEquals("abcd1234", i.getInvoiceReferencedDocuments().get(1).getIssuerAssignedID());
			assertEquals("4304171000002", i.getRecipient().getGlobalID());
			SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd");
			assertEquals(occurrenceFrom, sdf.format(i.getDetailedDeliveryPeriodFrom()));
			assertEquals(occurrenceTo, sdf.format(i.getDetailedDeliveryPeriodTo()));
			assertEquals("2001015001325", i.getZFItems()[0].getProduct().getGlobalID());
			assertEquals("Batch-4711", i.getZFItems()[0].getProduct().getIndividualTradeProductInstances()[0].getBatchID().getID());
			assertEquals("4711-0815", i.getZFItems()[0].getProduct().getIndividualTradeProductInstances()[0].getSupplierAssignedSerialID().getID());
			assertEquals("20260825201500", i.getAccountingReference());
			assertEquals("#11111#2222#xxxx#", i.getZFItems()[0].getAccountingReference());
			assertEquals(orgID, i.getSender().getID());
			assertEquals("Verwendungszweck", i.getPaymentReference());
			assertEquals("Rechnung", i.getDocumentName());
			assertNotNull(i.getTenderReferencedDocument().getFormattedIssueDateTime());

			assertEquals("++49555123456", i.getRecipient().getContact().getFax());

			assertNotNull(i.getInvoicer());
			assertNotNull(i.getInvoicee());
			assertNotNull(i.getEndCustomerDeliveryAddress());
		} catch (XPathExpressionException e) {
			fail("XPathExpressionException should not be raised");
		} catch (ParseException e) {
			fail("ParseException should not be raised");
			/* a parseException would also be fired if the calculated grand total does not
			match the read grand total */
		}
	}

	@Test
	public void testAllowancesExport() {

		String orgname = "Test company";
		String number = "123";
		BigDecimal qty = new BigDecimal("20");

		Charge allowance = new Allowance(new BigDecimal(600));
		allowance.setTaxRateApplicablePercent(new BigDecimal(19));

		Item item = new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)).addAllowance(new Allowance(BigDecimal.ONE)), new BigDecimal("500.0"), qty);
		Charge itemAllowance = new Allowance(new BigDecimal(300));
		allowance.setTaxRateApplicablePercent(new BigDecimal(19));
		item.addAllowance(itemAllowance);

		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2).setProfile(Profiles.getByName("en16931"));
			ze.setTransaction(new Invoice().setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID("4711").addVATID("DE0815"))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE"))
				.setNumber(number)
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)).addAllowance(new Allowance(BigDecimal.ONE)), new BigDecimal("500.0"), qty).addAllowance(new Allowance(new BigDecimal(300))).setTax(new BigDecimal(19)))
				.addAllowance(allowance)
				.addLogisticServiceCharge(new LogisticsServiceCharge().setAppliedAmount(BigDecimal.valueOf(25)))
			);
			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));
			assertFalse(theXML.contains("<ram:SpecifiedLogisticsServiceCharge"));
			ze.export(TARGET_ALLOWANCESPDF);
		} catch (IOException e) {
			fail("IOException should not be raised");
		}

		// now check the contents (like MustangReaderTest)
		ZUGFeRDImporter zi = new ZUGFeRDImporter(TARGET_ALLOWANCESPDF);

		assertEquals("EUR", zi.getInvoiceCurrencyCode());

		// Reading ZUGFeRD
		assertEquals("10805.20", zi.getAmount());
		assertEquals(orgname, zi.getHolder());
		assertEquals(number, zi.getForeignReference());
		try {
			assertEquals(2, zi.getVersion());
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	@Test
	public void testRelativeChargesAllowancesExport() {

		String orgname = "Test company";
		String number = "123";
		String priceStr = "3.00";
		BigDecimal price = new BigDecimal(priceStr);

		Charge charge = new Charge()
			.setPercent(new BigDecimal(50))
			.setBasisAmount(price)
			.setReasonCode("ABK")
			.setReason("Verschiedenes")
			.setTaxRateApplicablePercent(new BigDecimal(19));

		Allowance allowance = new Allowance()
			.setPercent(new BigDecimal(50))
			.setReasonCode("95")
			.setReason("Mengenrabatt")
			.setTaxRateApplicablePercent(new BigDecimal(19));

		LogisticsServiceCharge logisticsServiceCharge = new LogisticsServiceCharge()
			.setDescription("Frachtkosten")
			.setAppliedAmount(BigDecimal.valueOf(25))
			.setTaxRateApplicablePercent(new BigDecimal(19));

		ProductCharacteristicType pc = new ProductCharacteristicType(new ClassCode("6313", "AAA")).setDescription("Nettogewicht").setValueMeasure(new BigDecimal("100.00")).setUnitCode("KGM");

		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2).setProfile(Profiles.getByName("extended"));
			ze.setTransaction(new Invoice().setCurrency("CHF").setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID("4711").addVATID("DE0815"))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE"))
				.setNumber(number)
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, new BigDecimal("1.0")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, new BigDecimal("1.0")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)).addCharacteristic(pc), price, new BigDecimal("1.0")))
						.addCharge(charge)
						.addAllowance(allowance)
						.addLogisticServiceCharge(logisticsServiceCharge)
			);
			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));
			ze.export(TARGET_RELATIVECHARGESALLOWANCESPDF);
		} catch (IOException e) {
			fail("IOException should not be raised");
		}

		// now check the contents (like MustangReaderTest)
		ZUGFeRDImporter zi = new ZUGFeRDImporter(TARGET_RELATIVECHARGESALLOWANCESPDF);

		assertEquals("CHF", zi.getInvoiceCurrencyCode());
		assertEquals("40.46", zi.getAmount());
		assertEquals(orgname, zi.getHolder());
		assertEquals(number, zi.getForeignReference());
		try {
			assertEquals(2, zi.getVersion());
		} catch (Exception e) {
			e.printStackTrace();
		}
	}


	/***
	 * German Stornorechnung/Rechnungskorrektur:
	 * quantities have to be negative!
	 * official example: zugferd_2p1_EXTENDED_Rechnungskorrektur.pdf
	 */
	@Test
	public void testCorrectionExport() {

		String orgname = "Test company";
		String number = "123";
		String priceStr = "1.00";
		BigDecimal price = new BigDecimal(priceStr);
		BigDecimal qty = new BigDecimal("-1.0");
		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2);
			// no due date, since we are not expecting money
			Invoice i = new Invoice().setIssueDate(new Date()).setDetailedDeliveryPeriod(new Date(), new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID("4711").addVATID("DE0815"))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addVATID("DE0815"))
				.setNumber(number)
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, qty))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, qty))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, qty)).setCorrection("0815");
			ze.setTransaction(i);
			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));
			ze.export(TARGET_CORRECTIONPDF);
		} catch (IOException e) {
			fail("IOException should not be raised");
		}

		// now check the contents (like MustangReaderTest)
		ZUGFeRDImporter zi = new ZUGFeRDImporter(TARGET_CORRECTIONPDF);

		assertEquals("EUR", zi.getInvoiceCurrencyCode());
		assertEquals(DocumentCodeTypeConstants.CORRECTEDINVOICE, zi.getDocumentCode());
		//totest: BuyerOrderReferencedDocument
		assertEquals("-3.57", zi.getAmount());
		assertEquals(orgname, zi.getHolder());
		assertEquals(number, zi.getForeignReference());
		try {
			assertEquals(2, zi.getVersion());
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/***
	 * UNTDID 1001 says 381 as typecode for credit notes and
	 * the Factur-X 1.0.50 has examples like Avoir_FR_type381_EN16931.pdf
	 * along with a documentation in chapter 7.1.6 (where they also tackle
	 * negative TypeCode 380 invoices)
	 */
	@Test
	public void testCreditNoteExport() {

		String orgname = "Test company";
		String number = "123";
		String despatchAdviceReferencedDocumentID = "DESADV-4711";
		String priceStr = "1.00";
		BigDecimal price = new BigDecimal(priceStr);
		BigDecimal qty = new BigDecimal("1.0");
		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2).setProfile("EXTENDED");
			Invoice i = new Invoice().setIssueDate(new Date()).setDueDate(new Date()).setDetailedDeliveryPeriod(new Date(), new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID("4711").addVATID("DE0815").addBankDetails(new BankDetails("DE88200800000970375700", "COBADEFFXXX")))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addVATID("DE0815"))
				.setNumber(number)
				.setDespatchAdviceReferencedDocument(new ReferencedDocument(despatchAdviceReferencedDocumentID))
				.setDeliveryNoteReferencedDocument(new ReferencedDocument("0815").setFormattedIssueDateTime(new SimpleDateFormat("dd.MM.yyyy").parse("01.04.2016")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, qty))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, qty))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, qty)).setCreditNote();
			ze.setTransaction(i);
			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));
			ze.export(TARGET_CREDITNOTEPDF);
		} catch (IOException e) {
			fail("IOException should not be raised");
		} catch (ParseException e) {
			fail("ParseException should not be raised");
		}

		// now check the contents (like MustangReaderTest)
		ZUGFeRDImporter zi = new ZUGFeRDImporter(TARGET_CREDITNOTEPDF);

		assertEquals("EUR", zi.getInvoiceCurrencyCode());
		assertEquals(DocumentCodeTypeConstants.CREDITNOTE, zi.getDocumentCode());
		//totest: BuyerOrderReferencedDocument
		assertEquals("3.57", zi.getAmount());
		assertEquals(orgname, zi.getHolder());
		assertEquals(number, zi.getForeignReference());
		try {
			assertEquals(2, zi.getVersion());
		} catch (Exception e) {
			e.printStackTrace();
		}

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(TARGET_CREDITNOTEPDF);
		try {
			Invoice i = zii.extractInvoice();

			assertEquals(despatchAdviceReferencedDocumentID, i.getDespatchAdviceReferencedDocument().getIssuerAssignedID());
			assertEquals("0815", i.getDeliveryNoteReferencedDocument().getIssuerAssignedID());
			assertEquals(new SimpleDateFormat("dd.MM.yyyy").parse("01.04.2016"), i.getDeliveryNoteReferencedDocument().getFormattedIssueDateTime());

		} catch (XPathExpressionException e) {
			fail("XPathExpressionException should not be raised");
		} catch (ParseException e) {
			fail("ParseException should not be raised");
			/* a parseException would also be fired if the calculated grand total does not
			match the read grand total */
		}
	}

	@Test
	public void testHeaderNoteSubjectCodeRoundTrip() {
		// Tests that header IncludedNotes with SubjectCode round-trip correctly through
		// CII export and re-import for both pre-existing codes and newly added ones.
		// Prior to the fix, the header-note importer used a hard-coded switch covering only
		// 8 codes; codes like PMT were silently dropped to null on import.
		String orgname = "Test company";
		String number = "123";
		BigDecimal price = new BigDecimal("1.00");
		BigDecimal qty = new BigDecimal("1.0");

		ZUGFeRD2PullProvider zf2p = new ZUGFeRD2PullProvider();
		zf2p.setProfile(Profiles.getByName("EN16931"));

		Invoice i = new Invoice()
			.setIssueDate(new Date()).setDueDate(new Date()).setDeliveryDate(new Date())
			.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID("4711").addVATID("DE0815"))
			.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addVATID("DE0815"))
			.setNumber(number)
			.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, qty))
			.addNotes(Arrays.asList(
				// PMT: was already in enum but missing from the switch (bug fix)
				new IncludedNote("Payment note", SubjectCode.PMT),
				// ZZZ: newly added code (enum expansion)
				new IncludedNote("Mutually defined note", SubjectCode.ZZZ),
				// AAI: pre-existing code that was handled by the old switch (regression check)
				new IncludedNote("General note", SubjectCode.AAI)
			));

		zf2p.generateXML(i);
		String theXML = new String(zf2p.getXML(), StandardCharsets.UTF_8);

		assertTrue(theXML.contains("<ram:SubjectCode>PMT</ram:SubjectCode>"));
		assertTrue(theXML.contains("<ram:SubjectCode>ZZZ</ram:SubjectCode>"));
		assertTrue(theXML.contains("<ram:SubjectCode>AAI</ram:SubjectCode>"));

		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(new ByteArrayInputStream(theXML.getBytes(StandardCharsets.UTF_8)));
		Invoice read = new Invoice();
		try {
			zii.extractInto(read);
		} catch (XPathExpressionException e) {
			fail("XPathExpressionException should not be raised");
		} catch (ParseException e) {
			fail("ParseException should not be raised");
		}

		List<IncludedNote> notes = read.getNotesWithSubjectCode();
		assertNotNull(notes, "Notes list should not be null");
		assertEquals(3, notes.size(), "Expected 3 header notes");

		assertEquals(SubjectCode.PMT, notes.get(0).getSubjectCode());
		assertEquals("Payment note", notes.get(0).getContent());

		assertEquals(SubjectCode.ZZZ, notes.get(1).getSubjectCode());
		assertEquals("Mutually defined note", notes.get(1).getContent());

		assertEquals(SubjectCode.AAI, notes.get(2).getSubjectCode());
		assertEquals("General note", notes.get(2).getContent());
	}

	@Test
	public void testEmptyDocumentReference() {
		String orgname = "Test company";
		String number = "123";
		BigDecimal price = new BigDecimal("1.0");
		BigDecimal qty = new BigDecimal("1.0");

		ZUGFeRD2PullProvider zf2p = new ZUGFeRD2PullProvider();
		zf2p.setProfile(Profiles.getByName("XRechnung"));

		Invoice i = new Invoice().setIssueDate(new Date()).setDueDate(new Date()).setDetailedDeliveryPeriod(new Date(), new Date()).setDeliveryDate(new Date())
			.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID("4711").addVATID("DE0815").addBankDetails(new BankDetails("DE88200800000970375700", "COBADEFFXXX")))
			.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addVATID("DE0815"))
			.setNumber(number)
			.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, qty));

		ArrayList<ReferencedDocument> invoiceReferencedDocuments = new ArrayList<>();
		invoiceReferencedDocuments.add(new ReferencedDocument(""));
		// empty strings for document id's
		i.setSellerOrderReferencedDocument(new ReferencedDocument(""))
			.setBuyerOrderReferencedDocument(new ReferencedDocument(""))
			.setContractReferencedDocument(new ReferencedDocument(""))
			.setDespatchAdviceReferencedDocument(new ReferencedDocument(""))
			.setDeliveryNoteReferencedDocument(new ReferencedDocument(""))
			.setInvoiceReferencedDocuments(invoiceReferencedDocuments);

		zf2p.generateXML(i);
		String theXML = new String(zf2p.getXML(), StandardCharsets.UTF_8);

		assertFalse(theXML.contains("<ram:SellerOrderReferencedDocument"));
		assertFalse(theXML.contains("<ram:BuyerOrderReferencedDocument"));
		assertFalse(theXML.contains("<ram:ContractReferencedDocument"));
		assertFalse(theXML.contains("<ram:DespatchAdviceReferencedDocument"));
		assertFalse(theXML.contains("<ram:InvoiceReferencedDocument"));

		invoiceReferencedDocuments.clear();
		invoiceReferencedDocuments.add(new ReferencedDocument("     "));
		// effective empty strings for document id's
		i.setSellerOrderReferencedDocument(new ReferencedDocument(" "))
			.setBuyerOrderReferencedDocument(new ReferencedDocument("  "))
			.setContractReferencedDocument(new ReferencedDocument("   "))
			.setDespatchAdviceReferencedDocument(new ReferencedDocument("    "))
			.setDeliveryNoteReferencedDocument(new ReferencedDocument("    "))
			.setInvoiceReferencedDocuments(invoiceReferencedDocuments);

		zf2p.generateXML(i);
		theXML = new String(zf2p.getXML(), StandardCharsets.UTF_8);

		assertFalse(theXML.contains("<ram:SellerOrderReferencedDocument"));
		assertFalse(theXML.contains("<ram:BuyerOrderReferencedDocument"));
		assertFalse(theXML.contains("<ram:ContractReferencedDocument"));
		assertFalse(theXML.contains("<ram:DespatchAdviceReferencedDocument"));
		assertFalse(theXML.contains("<ram:InvoiceReferencedDocument"));
	}

	/**
	 * Verify that BT-X-96 & BT-X-97 Line Item ApplicableTradeTax ExemptionReason& Exemption Reason Code is not written for EN16931-profile exports.
	 */
	@Test
	public void testExemptionReasonNotWrittenToLineLevelForEN16931Profile() {
		String orgname = "Test company";
		String number = "123";
		final String exemptionReason = "Kleinunternehmer gemäß §19 UStG";
		final String exemptionReasonCode = "VATEX-EU-I";
		InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");

		Invoice i = new Invoice().setIssueDate(new Date()).setDueDate(new Date()).setDetailedDeliveryPeriod(new Date(), new Date()).setDeliveryDate(new Date())
			.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID("4711").addVATID("DE0815").addBankDetails(new BankDetails("DE88200800000970375700", "COBADEFFXXX")))
			.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addVATID("DE0815"))
			.setNumber(number)
			.addItem(new Item(
				new Product("Insurance", "", "C62", BigDecimal.ZERO)
					.setTaxCategoryCode("E")
					.setTaxExemptionReason(exemptionReason)
					.setTaxExemptionReasonCode(exemptionReasonCode),
				new BigDecimal("100.00"),
				new BigDecimal("1")
			))
			.addCharge(new Charge(BigDecimal.valueOf(5.00))
					.setReason("Tip 1")
					.setTaxCategoryCode("E")
					.setTaxExemptionReason("Tip reason")
					.setTaxExemptionReasonCode(exemptionReasonCode)
					.setTaxRateApplicablePercent(BigDecimal.ZERO))
			.addAllowance(new Allowance(BigDecimal.valueOf(42.00))
					.setReason("Tip 2")
					.setTaxCategoryCode("E")
					.setTaxExemptionReason("Tip reason")
					.setTaxExemptionReasonCode(exemptionReasonCode)
					.setTaxRateApplicablePercent(BigDecimal.ZERO));

		ZUGFeRD2PullProvider zf2p = new ZUGFeRD2PullProvider();
		zf2p.setProfile(Profiles.getByName("EN16931"));

		// Try EN16931
		zf2p.generateXML(i);
		String theXML = new String(zf2p.getXML(), StandardCharsets.UTF_8);
		assertThat(theXML).doesNotHaveXPath("//*[local-name()='SpecifiedLineTradeSettlement']/*[local-name()='ApplicableTradeTax']/*[local-name()='ExemptionReason']");
		assertThat(theXML).doesNotHaveXPath("//*[local-name()='SpecifiedLineTradeSettlement']/*[local-name()='ApplicableTradeTax']/*[local-name()='ExemptionReasonCode']");

		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2).setProfile(Profiles.getByName("EN16931"));
			ze.setTransaction(i);
			ze.export(TARGET_TAX_EXEMPTION);
		} catch (IOException e) {
			e.printStackTrace();
			fail("IOException should not be raised");
		}

		// Try Extended
		zf2p.setProfile(Profiles.getByName("Extended"));
		zf2p.generateXML(i);
		theXML = new String(zf2p.getXML(), StandardCharsets.UTF_8);
		// BT-X-96
		assertThat(theXML).valueByXPath("//*[local-name()='SpecifiedLineTradeSettlement']/*[local-name()='ApplicableTradeTax']/*[local-name()='ExemptionReason']").asString().isEqualTo(exemptionReason);
		// BT-X-97
		assertThat(theXML).valueByXPath("//*[local-name()='SpecifiedLineTradeSettlement']/*[local-name()='ApplicableTradeTax']/*[local-name()='ExemptionReasonCode']").asString().isEqualTo(exemptionReasonCode);
	}

	@Test
	public void testDocumentLevelAllowanceVatRateByCategory() {
		TradeParty sender = new TradeParty("Test Seller", "Seller Street 1", "10000", "Test City", "DE").setID("SELLER-001").addTaxID("4711").addVATID("DE0815");
		TradeParty recipient = new TradeParty("Test Buyer", "Buyer Street 1", "10000", "Test City", "FR").addVATID("FR555444333222111");
		String number = "INV-BR-O-06";
		BigDecimal itemAmount = new BigDecimal("100.00");

		Invoice invoice = new Invoice()
			.setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date())
			.setSender(sender)
			.setRecipient(recipient)
			.setDeliveryAddress(recipient)
			.setNumber(number)
			.addItem(new org.mustangproject.Item(new org.mustangproject.Product("Test item", "", "C62", java.math.BigDecimal.ZERO).setIntraCommunitySupply(), itemAmount, new java.math.BigDecimal("1.0")));

		Allowance allowance1 = new Allowance(new BigDecimal("10.00"))
			.setReason("Discount")
			.setTaxCategoryCode(TaxCategoryCodeTypeConstants.INTRACOMMUNITY)
			.setTaxRateApplicablePercent(BigDecimal.ZERO)
			.setTaxExemptionReasonCode("VATEX-EU-IC")
			.setTaxExemptionReason(invoice.getZFItems()[0].getProduct().getTaxExemptionReason());
		invoice.addAllowance(allowance1);

		Allowance allowance2 = new Allowance(new BigDecimal("5.00"))
			.setReason("another discount")
			.setTaxCategoryCode(TaxCategoryCodeTypeConstants.INTRACOMMUNITY)
			.setTaxRateApplicablePercent(BigDecimal.ZERO)
			.setTaxExemptionReasonCode("VATEX-EU-IC")
			.setTaxExemptionReason(invoice.getZFItems()[0].getProduct().getTaxExemptionReason());
		invoice.addAllowance(allowance2);

		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2).setProfile(Profiles.getByName("extended"));
			ze.setTransaction(invoice);
			ze.export(TARGET_ALLOWANCES_TAXES);

			ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter(TARGET_ALLOWANCES_TAXES);
			try {
				zii.extractInvoice();
			} catch (XPathExpressionException e) {
				fail("XPathExpressionException should not be raised");
			} catch (ParseException e) {
				fail("ParseException should not be raised");
				/* a parseException would also be fired if the calculated grand total does not
				match the read grand total */
			}
		} catch (IOException e) {
			e.printStackTrace();
			fail("IOException should not be raised");
		}
	}

	@Test
	public void testDuplicateDirectDebit() {
		String orgname = "Test company";
		String number = "123";
		String despatchAdviceReferencedDocumentID = "DESADV-4711";
		String priceStr = "1.00";
		BigDecimal price = new BigDecimal(priceStr);
		BigDecimal qty = new BigDecimal("1.0");
		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2).setProfile("EXTENDED");
			Invoice i = new Invoice().setIssueDate(new Date()).setDueDate(new Date()).setDetailedDeliveryPeriod(new Date(), new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID("4711").addVATID("DE0815")
						.addBankDetails(new BankDetails("DE88200800000970375700", "COBADEFFXXX"))
						.addDebitDetails(new DirectDebit("DE947009010010001XXXXX", "XY1961-1"))
						.addDebitDetails(new DirectDebit("DE887115257006200XXXXX", "XY90012")))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addVATID("DE0815"))
				.setNumber(number)
				.setDespatchAdviceReferencedDocument(new ReferencedDocument(despatchAdviceReferencedDocumentID))
				.setDeliveryNoteReferencedDocument(new ReferencedDocument("0815").setFormattedIssueDateTime(new SimpleDateFormat("dd.MM.yyyy").parse("01.04.2016")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, qty))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, qty))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, qty)).setCreditNote();
			try {
				ze.setTransaction(i);
			} catch ( IllegalStateException e ) {
				i.getSender().getDebitDetails().remove(1);
				ze.setTransaction(i);
			}
			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));
		} catch (IOException e) {
			fail("IOException should not be raised");
		} catch (ParseException e) {
			fail("ParseException should not be raised");
		}
	}

	@Test
	public void testDifferentTaxCurrency() throws XPathExpressionException, ParseException, IOException {
		File inputFile = getResourceAsFile("Extended_fremdwaehrung.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.doIgnoreCalculationErrors();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		CalculatedInvoice invoice = new CalculatedInvoice();
		zii.extractInto(invoice);

		assertNotEquals(invoice.getCurrency(), invoice.getTaxCurrency());
		assertEquals("GBP", invoice.getCurrency());
		assertEquals("EUR", invoice.getTaxCurrency());
		assertEquals(BigDecimal.valueOf(163.16), invoice.getVATtotal());
		assertEquals(BigDecimal.valueOf(183.14), invoice.getVATTotalInTaxCurrency());

		ZUGFeRD2PullProvider zf2p = new ZUGFeRD2PullProvider();
		zf2p.setProfile(Profiles.getByName("EXTENDED"));
		zf2p.generateXML(invoice);

		String theXML = new String(zf2p.getXML(), StandardCharsets.UTF_8);
		assertTrue(theXML.contains("TaxCurrencyCode"));
		assertTrue(theXML.contains("SourceCurrencyCode"));
		assertTrue(theXML.contains("TargetCurrencyCode"));
		assertTrue(theXML.contains("ConversionRate"));

		try {
			BufferedWriter writer = Files.newBufferedWriter(Paths.get(TARGET_EXTENDED_XML));
			writer.write(theXML);
			writer.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	@Test
	public void testLineTotalAmount() throws XPathExpressionException, ParseException, IOException {
		File inputFile = getResourceAsFile("line-total-4-decimals.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.doIgnoreCalculationErrors();
		zii.setInputStream(Files.newInputStream(inputFile.toPath(), StandardOpenOption.READ));

		Invoice invoice = zii.extractInvoice();
		assertEquals(new BigDecimal("47.0504"), invoice.getZFItems()[0].getLineTotalAmount());

		ZUGFeRD2PullProvider zf2p = new ZUGFeRD2PullProvider();
		zf2p.setProfile(Profiles.getByName("EN16931"));
		zf2p.generateXML(invoice);

		String theXML = new String(zf2p.getXML(), StandardCharsets.UTF_8);
		assertTrue(theXML.contains(">47.05<"));

		try {
			BufferedWriter writer = Files.newBufferedWriter(Paths.get(TARGET_LINETOTAL_4DECIMALS_XML));
			writer.write(theXML);
			writer.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	@Test
	public void testTaxRounding() {
		String orgname = "Test company";
		String number = "123";
		String priceStr = "18.70";
		BigDecimal price = new BigDecimal(priceStr);
		BigDecimal qty = new BigDecimal("19.14");
		try (ZUGFeRDExporterFromA1 ze = new ZUGFeRDExporterFromA1()) {
			InputStream SOURCE_PDF = this.getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505blanko.pdf");
			ze.ignorePDFAErrors().load(SOURCE_PDF);
			ze.setProducer("My Application").setCreator(System.getProperty("user.name")).setZUGFeRDVersion(2).setProfile("EXTENDED");
			Invoice i = new Invoice().setIssueDate(new Date()).setDueDate(new Date()).setDetailedDeliveryPeriod(new Date(), new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty(orgname, "teststr", "55232", "teststadt", "DE").addTaxID("4711").addVATID("DE0815")
						.addDebitDetails(new DirectDebit("DE887115257006200XXXXX", "XY90012")))
				.setRecipient(new TradeParty("Franz Müller", "teststr.12", "55232", "Entenhausen", "DE").addVATID("DE0815"))
				.setNumber(number)
				.setDeliveryNoteReferencedDocument(new ReferencedDocument("0815").setFormattedIssueDateTime(new SimpleDateFormat("dd.MM.yyyy").parse("01.04.2016")))
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), price, qty));
			try {
				ze.setTransaction(i);
			} catch ( IllegalStateException e ) {
				i.getSender().getDebitDetails().remove(1);
				ze.setTransaction(i);
			}
			String theXML = new String(ze.getProvider().getXML(), StandardCharsets.UTF_8);
			assertTrue(theXML.contains("<rsm:CrossIndustryInvoice"));
			assertTrue(theXML.contains("<ram:CalculatedAmount>68.00</ram:CalculatedAmount>"));
			assertTrue(theXML.contains("<ram:TaxTotalAmount currencyID=\"EUR\">68.00</ram:TaxTotalAmount>"));

			try {
				BufferedWriter writer = Files.newBufferedWriter(Paths.get(TARGET_TAX_ROUNDING));
				writer.write(theXML);
				writer.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		} catch (IOException e) {
			fail("IOException should not be raised");
		} catch (ParseException e) {
			fail("ParseException should not be raised");
		}
	}
}
