package org.mustangproject.validator;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.xmlunit.assertj.XmlAssert.assertThat;

public class ZUGFeRDValidatorTest extends ResourceCase {

	@Test
	public void testPDFValidation() {
		File tempFile = getResourceAsFile("invalidPDF.pdf");
		/*used to be Rule	Status
		 Specification: ISO 19005-3:2012, Clause: 6.2.11.4, Test number: 4
		 If the FontDescriptor dictionary of an embedded CID font contains a CIDSet stream, then it shall identify all CIDs which are present in the font program, regardless of whether a CID in the font is referenced or used by the PDF or not.	Failed
		 2 occurrences	Hide
		 PDCIDFont
		 fontFile_size == 0 || fontName.search(/[A-Z]{6}\+/) != 0 || CIDSet_size == 0 || cidSetListsAllGlyphs == true
		 root/document[0]/pages[1](9 0 obj PDPage)/contentStream[0](18 0 obj PDContentStream)/operators[166]/font[0](WIUIIO+CIDFont+F2)/DescendantFonts[0](WIUIIO+CIDFont+F2)
		 root/document[0]/pages[1](9 0 obj PDPage)/contentStream[0](18 0 obj PDContentStream)/operators[192]/font[0](VEXQUA+CIDFont+F1)/DescendantFonts[0](VEXQUA+CIDFont+F1)
		 but new sample since that has been downgraded to warning
		 */
		ZUGFeRDValidator zfv = new ZUGFeRDValidator();

		String res = zfv.validate(tempFile.getAbsolutePath());


		assertThat(res).valueByXPath("/validation/pdf/summary/@status")
			.isEqualTo("invalid");

		assertThat(res).valueByXPath("/validation/xml/summary/@status")
			.isEqualTo("valid");

		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("valid");


		tempFile = getResourceAsFile("validAvoir_FR_type380_BASICWL.pdf");
		zfv = new ZUGFeRDValidator();

		res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("valid");

		tempFile = getResourceAsFile("validAvoir_FR_type380_BASICWL.pdf");
		zfv = new ZUGFeRDValidator();

		res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("valid");

		tempFile = getResourceAsFile("validXRechnung.pdf");
		zfv = new ZUGFeRDValidator();
		res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("valid");
/*
		tempFile = getResourceAsFile("testout-OX.pdf");
		zfv = new ZUGFeRDValidator();
		res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("/validation/summary/@status")
				.isEqualTo("valid");

		tempFile = getResourceAsFile("testout-OX.xml");
		zfv = new ZUGFeRDValidator();
		res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("/validation/summary/@status")
				.isEqualTo("valid");
*/
		tempFile = getResourceAsFile("invalidXRechnung.pdf");
		zfv = new ZUGFeRDValidator();
		res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("invalid");

		zfv = new ZUGFeRDValidator();
		res = zfv.validate("/does/not/exist");
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("invalid");

	}

	@Test
	public void testPDFValidationInputStream() {
		byte[] fileBytes = getResourceAsByteArray("invalidPDF.pdf");
		/*used to be Rule  Status
		 Specification: ISO 19005-3:2012, Clause: 6.2.11.4, Test number: 4
		 If the FontDescriptor dictionary of an embedded CID font contains a CIDSet stream, then it shall identify all CIDs which are present in the font program, regardless of whether a CID in the font is referenced or used by the PDF or not. Failed
		 2 occurrences  Hide
		 PDCIDFont
		 fontFile_size == 0 || fontName.search(/[A-Z]{6}\+/) != 0 || CIDSet_size == 0 || cidSetListsAllGlyphs == true
		 root/document[0]/pages[1](9 0 obj PDPage)/contentStream[0](18 0 obj PDContentStream)/operators[166]/font[0](WIUIIO+CIDFont+F2)/DescendantFonts[0](WIUIIO+CIDFont+F2)
		 root/document[0]/pages[1](9 0 obj PDPage)/contentStream[0](18 0 obj PDContentStream)/operators[192]/font[0](VEXQUA+CIDFont+F1)/DescendantFonts[0](VEXQUA+CIDFont+F1)
		 but new sample since that has been downgraded to warning
		 */
		ZUGFeRDValidator zfv = new ZUGFeRDValidator();

		String res = zfv.validate(new ByteArrayInputStream(fileBytes), "invalidPDF.pdf");


		assertThat(res).valueByXPath("/validation/pdf/summary/@status")
			.isEqualTo("invalid");

		assertThat(res).valueByXPath("/validation/xml/summary/@status")
			.isEqualTo("valid");

		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("valid");


		fileBytes = getResourceAsByteArray("validAvoir_FR_type380_BASICWL.pdf");
		zfv = new ZUGFeRDValidator();

		res = zfv.validate(new ByteArrayInputStream(fileBytes), "validAvoir_FR_type380_BASICWL.pdf");
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("valid");

		fileBytes = getResourceAsByteArray("validXRechnung.pdf");
		zfv = new ZUGFeRDValidator();
		res = zfv.validate(new ByteArrayInputStream(fileBytes), "validXRechnung.pdf");
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("valid");

		fileBytes = getResourceAsByteArray("invalidXRechnung.pdf");
		zfv = new ZUGFeRDValidator();
		res = zfv.validate(new ByteArrayInputStream(fileBytes), "invalidXRechnung.pdf");
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("invalid");

		zfv = new ZUGFeRDValidator();
		res = zfv.validate(new ByteArrayInputStream(new byte[0]), "/does/not/exist");
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("invalid");

	}

	@Test
	public void testPDFA3AValidation() {
		File tempFile = getResourceAsFile("zugferd_2p1_EXTENDED_PDFA-3A.pdf");

		ZUGFeRDValidator zfv = new ZUGFeRDValidator();

		String res = zfv.validate(tempFile.getAbsolutePath());

		assertThat(res).valueByXPath("/validation/pdf/summary/@status")
			.isEqualTo("valid");
	}

	/***
	 * the XMLValidatorTests only cover the <xml></xml> part, this one includes the root element and
	 * the global <summary></summary> part as well
	 */
	@Test
	public void testV1XMLValidation() {
		File tempFile = getResourceAsFile("invalidV1addition.xml");
		ZUGFeRDValidator zfv = new ZUGFeRDValidator();

		String res = zfv.validate(tempFile.getAbsolutePath());

		assertThat(res).valueByXPath("count(//error)")
			.asInt()
			.isNotEqualTo(0);

		assertThat(res).valueByXPath("/validation/summary/@status")
			.asString()
			.isEqualTo("invalid"); // expect to be valid because XR notices are, well, only notices
		assertThat(res).valueByXPath("/validation/xml/summary/@status")
			.asString()
			.isEqualTo("invalid");

	}

	@Test
	public void testXR23Validation() {
		File tempFile = getResourceAsFile("validXRV23.xml");
		ZUGFeRDValidator zfv = new ZUGFeRDValidator();

		String res = zfv.validate(tempFile.getAbsolutePath());


		assertThat(res).valueByXPath("count(//error)")
			.asInt()
			.isEqualTo(0);

		assertThat(res).valueByXPath("count(//notice)")
			.asInt()
			.isEqualTo(0);
		assertThat(res).valueByXPath("/validation/summary/@status")
			.asString()
			.isEqualTo("valid"); // expect to be valid because XR notices are, well, only notices
		assertThat(res).valueByXPath("/validation/xml/summary/@status")
			.asString()
			.isEqualTo("valid");


	}

	@Test
	public void testXR30Validation() {

		File tempFile = getResourceAsFile("validXRV30.xml");
		ZUGFeRDValidator zfv = new ZUGFeRDValidator();

		String res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("count(//error)")
			.asInt()
			.isEqualTo(0);

		assertThat(res).valueByXPath("count(//notice)")
			.asInt()
			.isEqualTo(1);
		assertThat(res).valueByXPath("/validation/summary/@status")
			.asString()
			.isEqualTo("valid"); // expect to be valid because XR notices are, well, only notices
		assertThat(res).valueByXPath("/validation/xml/summary/@status")
			.asString()
			.isEqualTo("valid");

		tempFile = getResourceAsFile("invalidXRV30.xml");
		zfv = new ZUGFeRDValidator();
		res = zfv.validate(tempFile.getAbsolutePath());

		assertThat(res).valueByXPath("count(//error)")
			.asInt()
			.isEqualTo(4);
		assertThat(res).valueByXPath("count(//warning)")
			.asInt()
			.isEqualTo(1);

		assertThat(res).valueByXPath("count(//notice)")
			.asInt()
			.isEqualTo(1); // 12 notices RE XRechnung 3.0
		assertThat(res).valueByXPath("/validation/summary/@status")
			.asString()
			.isEqualTo("invalid"); // expect to be valid
		assertThat(res).valueByXPath("/validation/xml/summary/@status")
			.asString()
			.isEqualTo("invalid"); // expect to be valid


	}

	/***
	 * the XMLValidatorTests only cover the <xml></xml> part, this one includes the root element and
	 * the global <summary></summary> part as well
	 */
	@Test
	public void testXMLValidation() {
		File tempFile = getResourceAsFile("validV2.xml");
		ZUGFeRDValidator zfv = new ZUGFeRDValidator();

		String res = zfv.validate(tempFile.getAbsolutePath());

		assertThat(res).valueByXPath("count(//error)")
			.asInt()
			.isEqualTo(0);
		assertThat(res).valueByXPath("count(//warning)")
			.asInt()
			.isEqualTo(4); // 3 warnings of empty elements+ 1 not used
		assertThat(res).valueByXPath("count(//notice)")
			.asInt()
			.isEqualTo(9); // 9 notices RE XRechnung 3.0
		assertThat(res).valueByXPath("/validation/summary/@status")
			.asString()
			.isEqualTo("valid"); // expect to be valid because XR notices are, well, only notices
		assertThat(res).valueByXPath("/validation/xml/summary/@status")
			.asString()
			.isEqualTo("valid");

	}

	@Test
	public void testXMLFRValidation() {
		File tempFile = getResourceAsFile("validV2FR.xml");
		ZUGFeRDValidator zfv = new ZUGFeRDValidator();

		String res = zfv.validate(tempFile.getAbsolutePath());

		assertThat(res).valueByXPath("count(//error)")
			.asInt()
			.isEqualTo(0);
		assertThat(res).valueByXPath("count(//warning)")
			.asInt()
			.isEqualTo(0);
		assertThat(res).valueByXPath("count(//notice)")
			.asInt()
			.isEqualTo(0);
		assertThat(res).valueByXPath("/validation/summary/@status")
			.asString()
			.isEqualTo("valid");
		assertThat(res).valueByXPath("/validation/xml/summary/@status")
			.asString()
			.isEqualTo("valid");

	}

	@Test
	public void testVAT_O() {
		File tempFile = getResourceAsFile("valid_with_VAT_O.xml");

		ZUGFeRDValidator zfv = new ZUGFeRDValidator();

		String res = zfv.validate(tempFile.getAbsolutePath());

		assertThat(res).valueByXPath("/validation/xml/summary/@status").isEqualTo("valid");
	}

	/***
	 * a validator used for several files has to give each file the result of a new one (#968):
	 * after a UBL file, CII files are validated as CII again
	 */
	@Test
	public void testReusedValidatorAfterUBL() {
		File ublFile = getResourceAsFile("xrechnung-ubl.xml");

		ZUGFeRDValidator zfv = new ZUGFeRDValidator();
		zfv.validate(ublFile.getAbsolutePath());
		File tempFile = getResourceAsFile("validXRechnung.pdf");
		String res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("valid");

		zfv = new ZUGFeRDValidator();
		zfv.validate(ublFile.getAbsolutePath());
		tempFile = getResourceAsFile("invalidXRV30.xml");
		res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("count(//error)")
			.asInt()
			.isEqualTo(4);
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("invalid");
	}

	/***
	 * after a PDF, a UBL XML file is not taken for UBL embedded in a PDF (#968)
	 */
	@Test
	public void testReusedValidatorAfterPDF() {
		ZUGFeRDValidator zfv = new ZUGFeRDValidator();
		File tempFile = getResourceAsFile("validXRechnung.pdf");
		zfv.validate(tempFile.getAbsolutePath());
		tempFile = getResourceAsFile("xrechnung-ubl.xml");
		String res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("valid");
	}

	/***
	 * after an XML file, a PDF whose XML cannot be extracted gets no XML section,
	 * and a missing file is reported as an options error
	 */
	@Test
	public void testReusedValidatorAfterXML() {
		File xmlFile = getResourceAsFile("validV2.xml");

		ZUGFeRDValidator zfv = new ZUGFeRDValidator();
		zfv.validate(xmlFile.getAbsolutePath());
		File tempFile = getResourceAsFile("corruptedV2PDF.pdf");
		String res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("count(/validation/xml)")
			.asInt()
			.isEqualTo(0);

		zfv = new ZUGFeRDValidator();
		zfv.validate(xmlFile.getAbsolutePath());
		zfv.validate("/does/not/exist");
		assertTrue(zfv.hasOptionsError());
	}

	/***
	 * a Schematron that fails to run on the XML makes the XML invalid, it is not skipped (#904)
	 */
	@Test
	public void testSchematronCountsAndTresholds() throws Exception {
		File xmlFile = getResourceAsFile("roundingDifferenceIsInTolerance.xml");
		String taxTotal = "<ram:TaxTotalAmount currencyID=\"EUR\">135.04</ram:TaxTotalAmount>";
		String xml = new String(Files.readAllBytes(xmlFile.toPath()), StandardCharsets.UTF_8);
		assertTrue(xml.contains(taxTotal));
		byte[] twoTaxTotals = xml.replace(taxTotal, taxTotal + taxTotal).getBytes(StandardCharsets.UTF_8);

		ZUGFeRDValidator zfv = new ZUGFeRDValidator();
		String res = zfv.validate(twoTaxTotals, "twoTaxTotals.xml");
		assertThat(res).valueByXPath("/validation/xml/summary/@status")
			.isEqualTo("invalid");
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("invalid");
	}

	@Test
	public void testFailOnWarnings() {
		File tempFile = getResourceAsFile("validV2.xml"); // 3 warnings, no errors
		ZUGFeRDValidator zfv = new ZUGFeRDValidator();
		String res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("count(//error)")
			.asInt()
			.isEqualTo(0);
		assertThat(res).valueByXPath("count(//warning)")
			.asInt()
			.isGreaterThan(0);
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("valid");
		assertTrue(zfv.wasCompletelyValid());

		zfv = new ZUGFeRDValidator();
		zfv.enableFailOnWarnings();
		res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("count(//error)")
			.asInt()
			.isEqualTo(0);
		assertThat(res).valueByXPath("/validation/xml/summary/@status")
			.isEqualTo("invalid");
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("invalid");
		assertFalse(zfv.wasCompletelyValid());

		// a file without warnings stays valid, also when reusing the validator
		tempFile = getResourceAsFile("validV2FR.xml");
		res = zfv.validate(tempFile.getAbsolutePath());
		assertThat(res).valueByXPath("count(//warning)")
			.asInt()
			.isEqualTo(0);
		assertThat(res).valueByXPath("/validation/summary/@status")
			.isEqualTo("valid");
		assertTrue(zfv.wasCompletelyValid());
	}

	@Test
	public void testSpecialCharactersInReport() {
		byte[] fileBytes = getResourceAsByteArray("validV2.xml");
		String filename = "Mueller & Soehne's \"invoice\".xml";
		String res = new ZUGFeRDValidator().validate(fileBytes, filename);
		assertThat(res).valueByXPath("/validation/@filename")
			.isEqualTo(filename);

		String xml = new String(fileBytes, StandardCharsets.UTF_8)
			.replace("<ram:ID>urn:cen.eu:en16931:2017</ram:ID>", "<ram:ID>urn:cen.eu:en16931:2017&amp;&lt;test</ram:ID>");
		res = new ZUGFeRDValidator().validate(xml.getBytes(StandardCharsets.UTF_8), "validV2.xml");
		assertThat(res).valueByXPath("/validation/xml/info/profile")
			.isEqualTo("urn:cen.eu:en16931:2017&<test");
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
										ZUGFeRDValidator zfv = new ZUGFeRDValidator();
										String res = zfv.validate(file.toFile().getAbsolutePath());
										assertEquals(true, zfv.wasCompletelyValid());
										assertThat(res).valueByXPath("/validation/xml/summary/@status").isEqualTo("valid");
										assertThat(res).valueByXPath("/validation/summary/@status").isEqualTo("valid");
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
										ZUGFeRDValidator zfv = new ZUGFeRDValidator();
										String res = zfv.validate(file.toFile().getAbsolutePath());
										assertEquals(true, zfv.wasCompletelyValid());
										assertThat(res).valueByXPath("/validation/xml/summary/@status").isEqualTo("valid");
										assertThat(res).valueByXPath("/validation/summary/@status").isEqualTo("valid");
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
