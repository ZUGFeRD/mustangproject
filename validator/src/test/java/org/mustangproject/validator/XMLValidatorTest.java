package org.mustangproject.validator;

import java.io.File;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import javax.xml.XMLConstants;
import javax.xml.transform.Source;
import javax.xml.validation.SchemaFactory;

import org.junit.jupiter.api.Test;
import org.mustangproject.ZUGFeRD.Version;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xmlunit.builder.Input;
import org.xmlunit.xpath.JAXPXPathEngine;
import org.xmlunit.xpath.XPathEngine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.xmlunit.assertj.XmlAssert.assertThat;

public class XMLValidatorTest extends ResourceCase {

	@Test
	public void testZF2XMLValidation() {
		// ignored for the
		// time being

		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		final XPathEngine xpath = new JAXPXPathEngine();
		File tempFile = getResourceAsFile("invalidV2.xml");
		Source source;
		String content;
		boolean noException = true;

		try {
			xv.setFilename(tempFile.getAbsolutePath());

			xv.validate();

			/*
			 * assertEquals(true, xv.getXMLResult().
			 * contains("<error location=\"/*[local-name()='CrossIndustryInvoice']/*[local-name()='SupplyChainTradeTransaction']/*[local-name()='ApplicableHeaderTradeSettlement']/*[local-name()='SpecifiedTradeSettlementHeaderMonetarySummation']\" criterion=\"(ram:LineTotalAmount)\">\n"
			 * +
			 * "Eine Rechnung (INVOICE) muss die Summe der Rechnungspositionen-Nettobeträge „Sum of Invoice line net amount“ (BT-106) enthalten.</error>\n"
			 * +
			 * "<error location=\"/*[local-name()='CrossIndustryInvoice']/*[local-name()='SupplyChainTradeTransaction']/*[local-name()='ApplicableHeaderTradeSettlement']/*[local-name()='SpecifiedTradeSettlementHeaderMonetarySummation']\" criterion=\"(ram:TaxBasisTotalAmount = ram:LineTotalAmount - ram:AllowanceTotalAmount + ram:ChargeTotalAmount) or ((ram:TaxBasisTotalAmount = ram:LineTotalAmount - ram:AllowanceTotalAmount) and not (ram:ChargeTotalAmount)) or ((ram:TaxBasisTotalAmount = ram:LineTotalAmount + ram:ChargeTotalAmount) and not (ram:AllowanceTotalAmount)) or ((ram:TaxBasisTotalAmount = ram:LineTotalAmount) and not (ram:ChargeTotalAmount) and not (ram:AllowanceTotalAmount))\">\n"
			 * +
			 * "Der Inhalt des Elementes „Invoice total amount without VAT“ (BT-109) entspricht der Summe aller Inhalte der Elemente „Invoice line net amount“ (BT-131) abzüglich der Summe aller in der Rechnung enthaltenen Nachlässe der Dokumentenebene „Sum of allowances on document level“ (BT-107) zuzüglich der Summe aller in der Rechnung enthaltenen Abgaben der Dokumentenebene „Sum of charges on document level“ (BT-108).</error>\n"
			 * +
			 * "<error location=\"/*[local-name()='CrossIndustryInvoice']/*[local-name()='SupplyChainTradeTransaction']/*[local-name()='ApplicableHeaderTradeSettlement']/*[local-name()='SpecifiedTradeSettlementHeaderMonetarySummation']\" criterion=\"(ram:GrandTotalAmount = round(ram:TaxBasisTotalAmount*100 + ram:TaxTotalAmount[@currencyID=/rsm:CrossIndustryInvoice/rsm:SupplyChainTradeTransaction/ram:ApplicableHeaderTradeSettlement/ram:InvoiceCurrencyCode]*100 +0) div 100) or ((ram:GrandTotalAmount = ram:TaxBasisTotalAmount) and not (ram:TaxTotalAmount[@currencyID=/rsm:CrossIndustryInvoice/rsm:SupplyChainTradeTransaction/ram:ApplicableHeaderTradeSettlement/ram:InvoiceCurrencyCode]))\">\n"
			 * +
			 * "Der Inhalt des Elementes „Invoice total amount with VAT“ (BT-112) entspricht der Summe des Inhalts des Elementes „Invoice total amount without VAT“ (BT-109) und des Elementes „Invoice total VAT amount“ (BT-110).</error>\n"
			 * +
			 * "<error location=\"/*[local-name()='CrossIndustryInvoice']/*[local-name()='SupplyChainTradeTransaction']/*[local-name()='ApplicableHeaderTradeSettlement']/*[local-name()='SpecifiedTradeSettlementHeaderMonetarySummation']\" criterion=\"ram:LineTotalAmount = (round(sum(../../ram:IncludedSupplyChainTradeLineItem/ram:SpecifiedLineTradeSettlement/ram:SpecifiedTradeSettlementLineMonetarySummation/ram:LineTotalAmount) * 10 * 10)div 100)\">\n"
			 * +
			 * "Der Inhalt des Elementes „Sum of Invoice line net amount“ (BT-106) entspricht der Summe aller Inhalte der Elemente „Invoice line net amount“ (BT-131).</error>\n"
			 * +
			 * "<error location=\"/*[local-name()='CrossIndustryInvoice']\" criterion=\"(rsm:SupplyChainTradeTransaction/ram:ApplicableHeaderTradeAgreement/ram:BuyerTradeParty/ram:Name!='')\">\n"
			 * +
			 * "Eine Rechnung (INVOICE) muss den Erwerbernamen „Buyer name“ (BT-44) enthalten.</error>\n"
			 * +
			 * "<error location=\"/*[local-name()='CrossIndustryInvoice']/*[local-name()='SupplyChainTradeTransaction']/*[local-name()='ApplicableHeaderTradeAgreement']/*[local-name()='BuyerTradeParty']\" criterion=\"count(ram:Name)=1\">\n"
			 * + "Das Element 'ram:Name' muss genau 1 mal auftreten.</error>\n" +
			 * "<error location=\"/*[local-name()='CrossIndustryInvoice']/*[local-name()='SupplyChainTradeTransaction']/*[local-name()='ApplicableHeaderTradeSettlement']/*[local-name()='SpecifiedTradeSettlementHeaderMonetarySummation']\" criterion=\"count(ram:LineTotalAmount)=1\">\n"
			 * + "Das Element 'ram:LineTotalAmount' muss genau 1 mal auftreten.</error>\n"
			 * +
			 * "<error location=\"/*[local-name()='CrossIndustryInvoice']/*[local-name()='SupplyChainTradeTransaction']/*[local-name()='IncludedSupplyChainTradeLineItem'][2]/*[local-name()='SpecifiedLineTradeDelivery']/*[local-name()='BilledQuantity']\" criterion=\"document('zugferd2p0_extended_codedb.xml')//cl[@id=7]/enumeration[@value=$codeValue7]\">\n"
			 * + "Wert von '@unitCode' ist unzulässig.</error>\n" +
			 * "</messages><summary status='invalid'/>"));
			 *
			 */

			tempFile = getResourceAsFile("invalidV2Profile.xml");

			xv.setFilename(tempFile.getAbsolutePath());

			xv.validate();
		} catch (final IrrecoverableValidationError e) {
			noException = false; //after corrected dependencies no longer expecting a exception here
		}
		assertTrue(noException);
		assertTrue(xv.getXMLResult().contains("<error type=\"25\""));
		ctx.clear();

		try {

			tempFile = getResourceAsFile("FAIL_zugferd_2p1_MINIMUM_Rechnung_380.xml");

			xv.setFilename(tempFile.getAbsolutePath());

			xv.validate();
		} catch (final IrrecoverableValidationError e) {
			noException = false;
		}
		assertTrue(noException);

		/*final String res = xv.getXMLResult();
		OutputStream os = null;
		try {
			os = new FileOutputStream(new File("return.xml"));
			os.write(res.getBytes(), 0, res.length());
		} catch (IOException e) {
			e.printStackTrace();
		} finally {
			try {
				os.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}

		content = "<validation>" + res + "</validation>";

		assertThat(content).valueByXPath("count(//error)")
				.asInt()
				.isGreaterThan(0); //1 error has to be there, 2 are OK because there is a known bug in FX/ZF


		assertThat(content).valueByXPath("//error[@type=\"4\"]")
				.asString()
				.contains(
						"In Deutschland sind die Profile MINIMUM und BASIC WL nur als Buchungshilfe (TypeCode: 751) zugelassen.");

*/
		ctx.clear();
		tempFile = getResourceAsFile("validV2Basic.xml");
		try {

			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();
			assertTrue(xv.getXMLResult().contains("valid") && !xv.getXMLResult().contains("invalid"));

			assertTrue(xv.getXMLResult().contains("<validator version=\"" + Version.VERSION + "\">"));

			ctx.clear();
			tempFile = getResourceAsFile("ZUGFeRD-invoice_rabatte_3_abschlag_duepayableamount.xml");
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();
			assertTrue(xv.getXMLResult().contains("valid") && !xv.getXMLResult().contains("invalid"));

			ctx.clear();
			tempFile = getResourceAsFile("valid_Avoir_FR_type380_minimum_factur-x.xml");
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			source = Input.fromString("<validation>" + xv.getXMLResult() + "</validation>").build();
			content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("invalid", content);

			// assertEquals(true, xv.getXMLResult().contains("valid") &&
			// !xv.getXMLResult().contains("invalid"));

			/*
			 * this test failure might have to be upstreamed ctx.clear(); tempFile =
			 * getResourceAsFile(
			 * "ZUGFeRD-invoice_rabatte_4_abschlag_taxbasistotalamount.xml");
			 * xv.setFilename(tempFile.getAbsolutePath()); xv.validate(); assertEquals(true,
			 * xv.getXMLResult().contains("valid") &&
			 * !xv.getXMLResult().contains("invalid"));
			 */
			ctx.clear();
			tempFile = getResourceAsFile("attributeBasedXMP_zugferd_2p0_EN16931_Einfach_corrected.xml");
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();
			assertTrue(xv.getXMLResult().contains("valid") && !xv.getXMLResult().contains("invalid"));

			ctx.clear();
			tempFile = getResourceAsFile("validZREtestZugferd.xml");
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			source = Input.fromString("<validation>" + xv.getXMLResult() + "</validation>").build();
			content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("invalid", content);
		} catch (final IrrecoverableValidationError e) {
			// ignore, will be in XML output anyway
			noException = false;
		}
		assertTrue(noException);

		try {
			ctx.clear();
			tempFile = getResourceAsFile("invalidV2Root.xml");
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

		} catch (final IrrecoverableValidationError e) {
			// do expect this!
			noException = false;
		}
		assertFalse(noException);
	}

	@Test
	public void testZF1XMLValidation() {
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		File tempFile = getResourceAsFile("validV1.xml");
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();
			assertTrue(xv.getXMLResult().contains("valid") && !xv.getXMLResult().contains("invalid"));

			tempFile = getResourceAsFile("invalidV1ExtraTags.xml");
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();
			assertTrue(xv.getXMLResult().contains("invalid"));

			tempFile = getResourceAsFile("invalidV1TooMinimal.xml");
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();
			assertTrue(xv.getXMLResult().contains("<error type=\"26\""));

		} catch (final IrrecoverableValidationError e) {
			// ignore, will be in XML output anyway
		}

	}

	@Test
	public void testXRCIIPeppolFailureValidation() {
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		final XPathEngine xpath = new JAXPXPathEngine();

		// GIVEN XRechnung CII with Peppol rule violation
		File file = getResourceAsFile("CII_XRechnung_with_Peppol_violation.xml");

		boolean noExceptions = true;
		try {
			xv.setFilename(file.getAbsolutePath());

			// WHEN validated
			xv.validate();

			Source source = Input.fromString("<validation>" + xv.getXMLResult() + "</validation>").build();

			// THEN validation returns only warning message
			boolean onlyWarnings = Boolean.parseBoolean(xpath.evaluate("not(//messages/*[not(self::warning)])", source));
			assertTrue(onlyWarnings);

			// THEN validation returns summary status valid
			String status = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("valid", status);
		} catch (IrrecoverableValidationError e) {
			noExceptions = false;
		}
		assertTrue(noExceptions);
	}

	@Test
	public void testXRValidation() {
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		final XPathEngine xpath = new JAXPXPathEngine();

		File tempFile = getResourceAsFile("validXRv2.xml");
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			Source source = Input.fromString("<validation>" + xv.getXMLResult() + "</validation>").build();
			String content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("valid", content);

			tempFile = getResourceAsFile("invalidXRv2.xml");
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			source = Input.fromString("<validation>" + xv.getXMLResult() + "</validation>").build();
			content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("invalid", content);

		} catch (final IrrecoverableValidationError e) {
			// ignore, will be in XML output anyway
		}

	}

	@Test
	public void testStringContentWithBOM() throws Exception {
		// #190 removed the BOM for files, the same XML passed as a string must validate as well
		final byte[] xml = getResourceAsByteArray("validXRv2.xml");
		final byte[] withBOM = new byte[xml.length + 3];
		withBOM[0] = (byte) 0xEF;
		withBOM[1] = (byte) 0xBB;
		withBOM[2] = (byte) 0xBF;
		System.arraycopy(xml, 0, withBOM, 3, xml.length);

		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		xv.setStringContent(new String(withBOM, StandardCharsets.UTF_8));
		xv.validate();

		final Source source = Input.fromString("<validation>" + xv.getXMLResult() + "</validation>").build();
		assertEquals("valid", new JAXPXPathEngine().evaluate("/validation/summary/@status", source));
	}

	@Test
	public void testFilenameFromValidationContext() throws Exception {
		// #967 a filename set only in the ValidationContext must be read as well
		final ValidationContext ctx = new ValidationContext(null);
		ctx.setFilename(getResourceAsFile("validXRv2.xml").getAbsolutePath());
		final XMLValidator xv = new XMLValidator(ctx);
		xv.validate();

		final Source source = Input.fromString("<validation>" + xv.getXMLResult() + "</validation>").build();
		assertEquals("valid", new JAXPXPathEngine().evaluate("/validation/summary/@status", source));
	}

	@Test
	public void testStringContentWinsOverContextFilename() {
		// #967 content given explicitly, even empty (a PDF without XML), is not replaced by the context's file
		final ValidationContext ctx = new ValidationContext(null);
		ctx.setFilename(getResourceAsFile("validXRv2.xml").getAbsolutePath());
		final XMLValidator xv = new XMLValidator(ctx);
		xv.setStringContent("");
		final IrrecoverableValidationError e = assertThrows(IrrecoverableValidationError.class, xv::validate);
		assertTrue(e.getMessage().startsWith("XML data not found"));
	}

	@Test
	public void testXRSchemaValidation() {
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		final XPathEngine xpath = new JAXPXPathEngine();

		File tempFile = getResourceAsFile("invalidXRSchemav2.xml");
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			Source source = Input.fromString("<validation>" + xv.getXMLResult() + "</validation>").build();
			String content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("invalid", content);

		} catch (final IrrecoverableValidationError e) {
			// ignore, will be in XML output anyway
		}

	}

	@Test
	public void testArithmetics() {
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		final XPathEngine xpath = new JAXPXPathEngine();

		File tempFile = getResourceAsFile("invalidArithmetics.xml");
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			String s = "<validation>" + xv.getXMLResult() + "</validation>";
			Source source = Input.fromString(s).build();
			String content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("valid", content);
			assertThat(s).valueByXPath("count(//warning)")
				.asInt()
				.isEqualTo(4);

		} catch (final IrrecoverableValidationError e) {
			// ignore, will be in XML output anyway
		}

	}

	@Test
	public void testDisableArithmeticCheck() {
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		xv.disableArithmeticCheck();
		final XPathEngine xpath = new JAXPXPathEngine();

		File tempFile = getResourceAsFile("invalidArithmetics.xml");
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			String s = "<validation>" + xv.getXMLResult() + "</validation>";
			Source source = Input.fromString(s).build();
			String content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("valid", content);
			assertThat(s).valueByXPath("count(//warning)")
				.asInt()
				.isLessThan(4);
			assertThat(s).valueByXPath("count(//warning[contains(text(),\"Arithmetical issue\")])")
				.asInt()
				.isEqualTo(0);

		} catch (final IrrecoverableValidationError e) {
			// ignore, will be in XML output anyway
		}

	}

	@Test
	public void testXRValidationUBL() {
		ValidationContext ctx = new ValidationContext(null);
		XMLValidator xv = new XMLValidator(ctx);
		XPathEngine xpath = new JAXPXPathEngine();

		boolean noExceptions = true;
		File tempFile = getResourceAsFile("01.01a-INVOICE_ubl.xml");
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			Source source = Input.fromString("<validation>" + xv.getXMLResult() + "</validation>").build();
			String content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("valid", content);

		} catch (IrrecoverableValidationError e) {
			noExceptions = false;
		}
		assertTrue(noExceptions);
	}

	@Test
	public void testXRValidationUNCEFACT() {
		XPathEngine xpath = new JAXPXPathEngine();

		boolean noExceptions = true;
		File tempFile = getResourceAsFile("01.01a-INVOICE_uncefact.xml");
		try {
			{
				ValidationContext ctx = new ValidationContext(null);
				XMLValidator xv = new XMLValidator(ctx);
				xv.setFilename(tempFile.getAbsolutePath());
				xv.disableXRechnungXSDValidation = false;
				xv.validate();

				String s = xv.getXMLResult();
				Source source = Input.fromString("<validation>" + s + "</validation>").build();
				String content = xpath.evaluate("/validation/summary/@status", source);
				assertEquals("invalid", content);
			}
			{
				ValidationContext ctx = new ValidationContext(null);
				XMLValidator xv = new XMLValidator(ctx);
				xv.setFilename(tempFile.getAbsolutePath());
				xv.disableXRechnungXSDValidation = true;
				xv.validate();

				String s = xv.getXMLResult();
				Source source = Input.fromString("<validation>" + s + "</validation>").build();
				String content = xpath.evaluate("/validation/summary/@status", source);
				assertEquals("valid", content);
			}
		} catch (IrrecoverableValidationError e) {
			noExceptions = false;
		}
		assertTrue(noExceptions);
	}

	@Test
	public void testFrenchSchematronValidation() {
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);

		File tempFile = getResourceAsFile("validV2FR.xml");
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			String s = "<validation>" + xv.getXMLResult() + "</validation>";

			assertThat(s).valueByXPath("count(//error)")
				.asInt()
				.isEqualTo(0);
			assertThat(s).valueByXPath("count(//warning)")
				.asInt()
				.isEqualTo(0);
			assertThat(s).valueByXPath("count(//warning[contains(text(),'XP_Z12_014')])")
				.asInt()
				.isEqualTo(0);
			assertThat(s).valueByXPath("/validation/summary/@status")
				.asString()
				.isEqualTo("valid");
		} catch (final IrrecoverableValidationError e) {
			fail(e.getMessage());
		}
	}


	@Test
	public void testUBLValidation() {
		ValidationContext ctx = new ValidationContext(null);
		XMLValidator xv = new XMLValidator(ctx);
		XPathEngine xpath = new JAXPXPathEngine();

		boolean noExceptions = true;
		File tempFile = getResourceAsFile("EN16931_Einfach.ubl.xml");
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			Source source = Input.fromString("<validation>" + xv.getXMLResult() + "</validation>").build();
			String content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("valid", content);


		} catch (IrrecoverableValidationError e) {

			noExceptions = false;
		}
		assertTrue(noExceptions);
		tempFile = getResourceAsFile("ubl-tc434-creditnote1.xml");
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			Source source = Input.fromString("<validation>" + xv.getXMLResult() + "</validation>").build();
			String content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("valid", content);


		} catch (IrrecoverableValidationError e) {

			noExceptions = false;
		}
		assertTrue(noExceptions);


	}

	@Test
	public void testBRDEC23Regression() {
		// Regression test: BR-DEC-23 must fire for XRechnung CII invoices whose
		// LineTotalAmount (BT-131) has more than 2 decimal places.
		// The bug existed in CEN Schematron <=1.3.12 due to a wrong XPath context
		// (SpecifiedTradeSettlement instead of SpecifiedLineTradeSettlement).
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		final XPathEngine xpath = new JAXPXPathEngine();

		File tempFile = getResourceAsFile("invalidXRV30_BR-DEC-23.xml");
		boolean noExceptions = true;
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			String s = "<validation>" + xv.getXMLResult() + "</validation>";
			Source source = Input.fromString(s).build();

			// must be invalid overall
			String status = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("invalid", status);

			// must contain the BR-DEC-23 rule ID in at least one error
			assertThat(s).valueByXPath("count(//error[contains(text(),'BR-DEC-23')])")
				.asInt()
				.isGreaterThanOrEqualTo(1);
		} catch (IrrecoverableValidationError e) {
			noExceptions = false;
		}
		assertTrue(noExceptions);
	}

	@Test
	public void testSubInvoiceLineHierarchy() {
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);

		// test invalid hierarchy: GROUP sum does not match DETAIL children sum
		// GROUP 01 has LineTotalAmount=999, but children sum to 1050 (600+450)
		File tempFile = getResourceAsFile("invalidSubInvoiceLineHierarchy.xml");
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			String s = "<validation>" + xv.getXMLResult() + "</validation>";
			// hierarchy mismatch should produce at least one warning
			assertThat(s).valueByXPath("count(//warning)")
				.asInt()
				.isGreaterThanOrEqualTo(1);

		} catch (final IrrecoverableValidationError e) {
			// ignore, will be in XML output anyway
		}

		xv.context.clear();
		tempFile = getResourceAsFile("X03_01_Abschlagsrechnung_SubInvoiceLine_u_LV_Nr.xml");
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			String s = "<validation>" + xv.getXMLResult() + "</validation>";
			assertThat(s).valueByXPath("count(//warning)")
				.asInt()
				.isEqualTo(0);

		} catch (final IrrecoverableValidationError e) {
			// ignore, will be in XML output anyway
		}
	}

	@Test
	public void testRoundingDifferenceIsInTolerance() {
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		final XPathEngine xpath = new JAXPXPathEngine();

		File tempFile = getResourceAsFile("roundingDifferenceIsInTolerance.xml");
		boolean noExceptions = true;
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			String s = "<validation>" + xv.getXMLResult() + "</validation>";
			Source source = Input.fromString(s).build();

			// must be valid overall
			String status = xpath.evaluate("/validation/summary/@status", source);

			assertThat(s).valueByXPath("count(//warning)")
			.asInt()
			.isEqualTo(1);

			assertEquals("valid", status);
		} catch (IrrecoverableValidationError e) {
			noExceptions = false;
		}
		assertTrue(noExceptions);
  }

	@Test
	public void testRecalc() {
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		final XPathEngine xpath = new JAXPXPathEngine();

		File tempFile = getResourceAsFile("XRechnung_internalRecalcBug.xml");
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			String s = "<validation>" + xv.getXMLResult() + "</validation>";
			Source source = Input.fromString(s).build();
			String content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("valid", content);
			// the arithmetic check, and PEPPOL-EN16931-R120 of the XRechnung 3 schematron for the same line
			assertThat(s).valueByXPath("count(//warning)").asInt().isEqualTo(2);
		} catch (final IrrecoverableValidationError e) {
			// ignore, will be in XML output anyway
		}
	}

	@Test
	public void testVAT_O() {
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		final XPathEngine xpath = new JAXPXPathEngine();

		File tempFile = getResourceAsFile("valid_with_VAT_O.xml");
		try {
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			String s = "<validation>" + xv.getXMLResult() + "</validation>";
			Source source = Input.fromString(s).build();
			String content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("valid", content);
			assertThat(s).valueByXPath("count(//warning)").asInt().isEqualTo(1);
		} catch (final IrrecoverableValidationError e) {
			e.printStackTrace();
			fail(e.getMessage());
		}
	}

	@Test
	public void testEnhancedFremdwaehrung() {
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		final XPathEngine xpath = new JAXPXPathEngine();

		File tempFile = new File("../library/target/testout-Extended_fremdwaehrung.xml");
		try {
			xv.disableNotices = true;
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			String s = "<validation>" + xv.getXMLResult() + "</validation>";
			Source source = Input.fromString(s).build();
			String content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("valid", content);
			assertThat(s).valueByXPath("count(//warning)").asInt().isEqualTo(0);
		} catch (final IrrecoverableValidationError e) {
			e.printStackTrace();
			fail(e.getMessage());
		}
	}

	@Test
	public void testZFSchemas() {

		SchemaFactory sf = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
		sf.setErrorHandler(new ErrorHandler() {
			@Override
			public void warning(SAXParseException e) {
				fail(e.getMessage());
			}

			@Override
			public void fatalError(SAXParseException e) {
				fail(e.getMessage());
			}

			@Override
			public void error(SAXParseException e) {
				fail(e.getMessage());
			}
		});
		try {
			for ( String schema : Arrays.asList("/BASIC/Factur-X_BASIC.xsd", "/BASIC-WL/Factur-X_BASICWL.xsd", "/MINIMUM/Factur-X_MINIMUM.xsd", "/EN16931/Factur-X_EN16931.xsd", "/EXTENDED/Factur-X_EXTENDED.xsd") ) {
				URL schemaFile = Thread.currentThread().getContextClassLoader().getResource("schema/" + XMLValidator.CURRENT_ZF_VERSION_DIR + schema);
				sf.newSchema(schemaFile);
			}
		} catch (SAXException e1) {
			fail(e1.getMessage());
		}
	}

	@Test
	public void testSuccessfulReportsUseTheirSvrlFlag() throws IrrecoverableValidationError {
		ValidationContext ctx = new ValidationContext(null);
		new XMLValidator(ctx).validateSchematron("<invoice><unused/><legacy/></invoice>",
			"/svrl-findings.xslt", 24, ESeverity.error);
		assertTrue(ctx.isValid(), "A warning report must not invalidate the document");
		assertEquals(1, ctx.getResults().size(), "An unflagged legacy report is no finding");
		ValidationResultItem warning = ctx.getResults().get(0);
		assertEquals(ESeverity.warning, warning.getSeverity());
		assertEquals("FX-SCH-R-000001", warning.getID());
		assertEquals("/invoice/unused", warning.getLocation());
		assertTrue(warning.getMessage().contains("marked as not used"));

		ctx = new ValidationContext(null);
		new XMLValidator(ctx).validateSchematron("<invoice><forbidden/></invoice>",
			"/svrl-findings.xslt", 24, ESeverity.error);
		assertFalse(ctx.isValid(), "A fatal report must invalidate the document");
		assertEquals(ESeverity.error, ctx.getResults().get(0).getSeverity());
		assertEquals("FX-SCH-R-000002", ctx.getResults().get(0).getID());
	}

	@Test
	public void testFindingWithoutIdDoesNotInheritThePreviousId() throws IrrecoverableValidationError {
		ValidationContext ctx = new ValidationContext(null);
		new XMLValidator(ctx).validateSchematron("<invoice><mixed/></invoice>",
			"/svrl-findings.xslt", 24, ESeverity.error);
		assertEquals(2, ctx.getResults().size());
		assertEquals("BR-01", ctx.getResults().get(0).getID());
		assertEquals(ESeverity.error, ctx.getResults().get(0).getSeverity(),
			"An unflagged failed assertion remains an error");
		assertEquals("", ctx.getResults().get(1).getID());
		assertFalse(ctx.getResults().get(1).getMessage().contains("[ID BR-01]"));
		assertEquals(ESeverity.warning, ctx.getResults().get(1).getSeverity());
	}

	@Test
	public void testLineTotalAmount() {
		final ValidationContext ctx = new ValidationContext(null);
		final XMLValidator xv = new XMLValidator(ctx);
		final XPathEngine xpath = new JAXPXPathEngine();

		File tempFile = new File("../library/target/testout-line-total-4-decimals.xml");
		try {
			xv.disableNotices = true;
			xv.setFilename(tempFile.getAbsolutePath());
			xv.validate();

			String s = "<validation>" + xv.getXMLResult() + "</validation>";
			Source source = Input.fromString(s).build();
			String content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("valid", content);
			assertThat(s).valueByXPath("count(//warning)").asInt().isEqualTo(2);
		} catch (final IrrecoverableValidationError e) {
			e.printStackTrace();
			fail(e.getMessage());
		}
	}

	@Test
	public void testPDFTaxExcemption() {
		final ValidationContext vc = new ValidationContext(null);
		final PDFValidator pv = new PDFValidator(vc);
		final XMLValidator xv = new XMLValidator(vc);
		final XPathEngine xpath = new JAXPXPathEngine();

		try {
			File tempFile = new File("../library/target/testout-ZF2PushTaxExemption.pdf");
			assertTrue(tempFile.exists());

			pv.setFilename(tempFile.getAbsolutePath());
			pv.validate();

			vc.clear();
			xv.setStringContent(pv.getRawXML());
			xv.validate();
			String actual = vc.getXMLResult();

			String s = "<validation>" + actual + "</validation>";
			Source source = Input.fromString(s).build();
			String content = xpath.evaluate("/validation/summary/@status", source);
			assertEquals("valid", content);
			assertThat(s).valueByXPath("count(//warning)").asInt().isEqualTo(0);
		} catch (final IrrecoverableValidationError e) {
			// ignore, will be in XML output anyway
			fail(e);
		}
	}

	/***
	 * a CII file validated after a UBL file with the same context, cleared in between,
	 * gets the same errors as with a new context (#968)
	 */
	@Test
	public void testCIIAfterUBLWithClearedContext() throws IrrecoverableValidationError {
		final String ciiFile = getResourceAsFile("invalidXRV30.xml").getAbsolutePath();

		ValidationContext ctx = new ValidationContext(null);
		XMLValidator xv = new XMLValidator(ctx);
		xv.setFilename(ciiFile);
		xv.validate();
		final String expected = "<validation>" + xv.getXMLResult() + "</validation>";

		ctx = new ValidationContext(null);
		xv = new XMLValidator(ctx);
		xv.setFilename(getResourceAsFile("xrechnung-ubl.xml").getAbsolutePath());
		xv.validate();
		ctx.clear();
		xv.setFilename(ciiFile);
		xv.validate();
		final String actual = "<validation>" + xv.getXMLResult() + "</validation>";

		assertThat(expected).valueByXPath("count(//error)").asInt().isEqualTo(4);
		assertThat(actual).valueByXPath("count(//error)").asInt().isEqualTo(4);
		assertThat(actual).valueByXPath("/validation/summary/@status").isEqualTo("invalid");
	}

	/***
	 * the CEN rules are not only applied to XRechnung but also to BASIC and EN 16931 (#1285).
	 * They are not applied to EXTENDED, which allows elements the CEN rules reject.
	 */
	@Test
	public void testCENRulesAppliedToBasicAndEN16931() throws Exception {
		final String basic = "urn:cen.eu:en16931:2017#compliant#urn:factur-x.eu:1p0:basic";
		final String xml = new String(getResourceAsByteArray("validV2Basic.xml"), StandardCharsets.UTF_8);
		// CII-DT-031 is a rule of the CEN Schematron only
		final String withCurrency = xml.replace("<ram:TaxBasisTotalAmount>", "<ram:TaxBasisTotalAmount currencyID=\"EUR\">");
		assertFalse(xml.equals(withCurrency));

		assertFalse(validateString(xml).contains("CII-DT-031"));
		for (final String guideline : new String[]{basic, "urn:cen.eu:en16931:2017"}) {
			final String result = validateString(withCurrency.replace(basic, guideline));
			assertTrue(result.contains("[CII-DT-031]"), guideline);
			assertThat("<validation>" + result + "</validation>").valueByXPath("/validation/summary/@status").isEqualTo("invalid");
		}
		assertFalse(validateString(withCurrency.replace(basic, "urn:cen.eu:en16931:2017#conformant#urn:factur-x.eu:1p0:extended")).contains("CII-DT-031"));
	}

	@Test
	public void testUnknownXRechnungGuidelineIdIsRejected() throws Exception {
		final String validCiiId = "urn:cen.eu:en16931:2017#compliant#urn:xeinkauf.de:kosit:xrechnung_3.0";
		final String validCiiXml = new String(getResourceAsByteArray("validXRV30.xml"), StandardCharsets.UTF_8);
		assertTrue(validCiiXml.contains(validCiiId));

		// Valid XRechnung 3.0 CIUS and Extension IDs remain valid
		assertThat("<validation>" + validateString(validCiiXml) + "</validation>")
			.valueByXPath("/validation/summary/@status").isEqualTo("valid");
		final String extensionId = validCiiId + "#conformant#urn:xeinkauf.de:kosit:extension:xrechnung_3.0";
		final String extensionResult = validateString(validCiiXml.replace(validCiiId, extensionId));
		assertThat("<validation>" + extensionResult + "</validation>")
			.valueByXPath("/validation/summary/@status").isEqualTo("valid");
		assertFalse(extensionResult.contains("type=\"25\""));

		// Unknown XRechnung CII guideline IDs must fail with error 25 instead of falling back to XR 3.0 (#1343)
		for (final String unknownId : new String[]{
			"urn:cen.eu:en16931:2017#compliant#urn:xoev-de:kosit:standard:xrechnung_3.0",
			"urn:xoev-de:kosit:standard:xrechnung_3.0",
			"urn:cen.eu:en16931:2017#compliant#urn:xeinkauf.de:kosit:xrechnung_3.1",
			"urn:cen.eu:en16931:2017#compliant#urn:xeinkauf.de:kosit:xrechnung_3.0#extra"
		}) {
			final String invalidXml = validCiiXml.replace(validCiiId, unknownId);
			final String result = validateString(invalidXml);
			assertThat("<validation>" + result + "</validation>")
				.valueByXPath("/validation/summary/@status").isEqualTo("invalid");
			assertTrue(result.contains("<error type=\"25\""), unknownId + " -> " + result);
			assertFalse(result.contains("BR-DE-21"), "Must not fall back to XR 3.0 for " + unknownId);
		}

		// Direct validateXR() call with unknown XRechnung guideline ID must also report error 25
		final ValidationContext directCtx = new ValidationContext(null);
		final XMLValidator directXv = new XMLValidator(directCtx);
		directXv.validateXR(
			validCiiXml.replace(validCiiId, "urn:cen.eu:en16931:2017#compliant#urn:xoev-de:kosit:standard:xrechnung_3.0"),
			ESeverity.error
		);
		assertFalse(directCtx.isValid());
		assertTrue(directXv.getXMLResult().contains("<error type=\"25\""));
		assertFalse(directXv.getXMLResult().contains("BR-DE-21"));

		// Unknown XRechnung UBL customization IDs must also fail with error 25 instead of matching only last 3 chars
		final String validUblId = "urn:cen.eu:en16931:2017#compliant#urn:xoev-de:kosit:standard:xrechnung_2.1";
		final String validUblXml = new String(getResourceAsByteArray("01.01a-INVOICE_ubl.xml"), StandardCharsets.UTF_8);
		assertTrue(validUblXml.contains(validUblId));

		for (final String unknownUblId : new String[]{
			"urn:cen.eu:en16931:2017#compliant#urn:xoev-de:kosit:standard:xrechnung_3.0",
			"urn:xoev-de:kosit:standard:xrechnung_2.1"
		}) {
			final String result = validateString(validUblXml.replace(validUblId, unknownUblId));
			assertThat("<validation>" + result + "</validation>")
				.valueByXPath("/validation/summary/@status").isEqualTo("invalid");
			assertTrue(result.contains("<error type=\"25\""), unknownUblId + " -> " + result);
			assertFalse(result.contains("BR-DE-21"), "Must not run XR Schematron for " + unknownUblId);
		}
	}

	@Test
	public void testXRechnungVersionIsTakenFromGuidelineIdNotBodyText() throws Exception {
		final String validCiiXml = new String(getResourceAsByteArray("validXRV30.xml"), StandardCharsets.UTF_8);
		final String noteMarker = "Es gelten unsere Allgem.";
		assertTrue(validCiiXml.contains(noteMarker));
		final String xmlWithOldVersionInNote = validCiiXml.replace(noteMarker, "Migration von :xrechnung_2.0. " + noteMarker);

		final String result = validateString(xmlWithOldVersionInNote);
		assertThat("<validation>" + result + "</validation>")
			.valueByXPath("/validation/summary/@status").isEqualTo("valid");
		assertFalse(result.contains("XR_20"), "Body text must not override BT-24 XRechnung version");
	}

	/***
	 * BR-CO-09 accepts the prefix EL of Greek VAT IDs in CII, but still rejects unknown prefixes (#1411)
	 */
	@Test
	public void testGreekVATPrefixCII() throws Exception {
		assertGreekVATPrefixAccepted("validV2Basic.xml");
	}

	/***
	 * BR-CO-09 accepts the prefix EL of Greek VAT IDs in UBL, but still rejects unknown prefixes (#1411)
	 */
	@Test
	public void testGreekVATPrefixUBL() throws Exception {
		assertGreekVATPrefixAccepted("EN16931_Einfach.ubl.xml");
	}

	private void assertGreekVATPrefixAccepted(String resource) throws Exception {
		final String xml = new String(getResourceAsByteArray(resource), StandardCharsets.UTF_8);
		assertTrue(xml.contains(">DE123456789<"));

		final String unknownPrefix = validateString(xml.replace(">DE123456789<", ">XX123456789<"));
		assertTrue(unknownPrefix.contains("[BR-CO-09]"));
		assertThat("<validation>" + unknownPrefix + "</validation>").valueByXPath("/validation/summary/@status").isEqualTo("invalid");

		final String greekPrefix = validateString(xml.replace(">DE123456789<", ">EL123456789<"));
		assertFalse(greekPrefix.contains("[BR-CO-09]"));
		assertThat("<validation>" + greekPrefix + "</validation>").valueByXPath("/validation/summary/@status").isEqualTo("valid");
	}

	private static String validateString(String xml) throws IrrecoverableValidationError {
		final XMLValidator xv = new XMLValidator(new ValidationContext(null));
		xv.setStringContent(xml);
		xv.validate();
		return xv.getXMLResult();
	}
}
