package org.mustangproject.ZUGFeRD;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentNameDictionary;
import org.apache.pdfbox.pdmodel.common.PDNameTreeNode;
import org.apache.pdfbox.pdmodel.common.filespecification.PDComplexFileSpecification;
import org.junit.jupiter.api.Test;
import org.mustangproject.Invoice;
import org.mustangproject.Item;
import org.mustangproject.Product;
import org.mustangproject.TradeParty;

/**
 * disableFacturX() makes ZUGFeRD 2 files use the ZUGFeRD 2.0 conventions instead of the
 * Factur-X ones: the embedded file is called zugferd-invoice.xml (not factur-x.xml) and the
 * XMP metadata uses the prefix zf with the ZUGFeRD namespace (not fx with the Factur-X one).
 */
public class DisableFacturXTest {

	private static final String ZF_NAMESPACE = "urn:zugferd:pdfa:CrossIndustryDocument:invoice:2p0#";
	private static final String FX_NAMESPACE = "urn:factur-x:pdfa:CrossIndustryDocument:invoice:1p0#";

	@Test
	public void testDisableFacturXUsesZUGFeRDConventions() throws Exception {
		byte[] pdf = export(true);

		assertEquals(List.of("zugferd-invoice.xml"), embeddedFileNames(pdf));

		String xmp = xmp(pdf);
		assertTrue(xmp.contains(ZF_NAMESPACE), "XMP should use the ZUGFeRD namespace");
		assertTrue(xmp.contains("zf:DocumentFileName"), "XMP should use the prefix zf");
		assertTrue(xmp.contains("zugferd-invoice.xml"), "XMP should name zugferd-invoice.xml");
		assertFalse(xmp.contains(FX_NAMESPACE), "XMP should not use the Factur-X namespace");
		assertFalse(xmp.contains("fx:"), "XMP should not use the prefix fx");
		assertFalse(xmp.contains("factur-x.xml"), "XMP should not name factur-x.xml");
	}

	/** Counter-check: without disableFacturX() a ZUGFeRD 2 file uses the Factur-X conventions. */
	@Test
	public void testDefaultUsesFacturXConventions() throws Exception {
		byte[] pdf = export(false);

		assertEquals(List.of("factur-x.xml"), embeddedFileNames(pdf));

		String xmp = xmp(pdf);
		assertTrue(xmp.contains(FX_NAMESPACE), "XMP should use the Factur-X namespace");
		assertTrue(xmp.contains("fx:DocumentFileName"), "XMP should use the prefix fx");
		assertFalse(xmp.contains(ZF_NAMESPACE), "XMP should not use the ZUGFeRD namespace");
		assertFalse(xmp.contains("zf:"), "XMP should not use the prefix zf");
	}

	private byte[] export(boolean disableFacturX) throws Exception {
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (InputStream source = getClass().getResourceAsStream("/MustangGnuaccountingBeispielRE-20170509_505PDFA3.pdf");
			 ZUGFeRDExporterFromA3 ze = new ZUGFeRDExporterFromA3()) {
			ze.setCreator("DisableFacturXTest").setZUGFeRDVersion(2).setProfile(Profiles.getByName("EN16931"));
			if (disableFacturX) {
				ze.disableFacturX();
			}
			ze.load(source);
			ze.setTransaction(new Invoice().setDueDate(new Date()).setIssueDate(new Date()).setDeliveryDate(new Date())
				.setSender(new TradeParty("Test GmbH", "Teststr. 1", "55232", "Teststadt", "DE").addVATID("DE136695976"))
				.setRecipient(new TradeParty("Franz Müller", "Teststr. 12", "55232", "Entenhausen", "DE"))
				.setNumber("DFX-1")
				.addItem(new Item(new Product("Testprodukt", "", "H87", new BigDecimal(19)), new BigDecimal("10.00"), new BigDecimal("1"))));
			ze.export(bos);
		}
		return bos.toByteArray();
	}

	private static List<String> embeddedFileNames(byte[] pdf) throws Exception {
		List<String> names = new ArrayList<>();
		try (PDDocument doc = Loader.loadPDF(pdf)) {
			PDDocumentNameDictionary nameDict = doc.getDocumentCatalog().getNames();
			if (nameDict != null && nameDict.getEmbeddedFiles() != null) {
				collect(nameDict.getEmbeddedFiles(), names);
			}
		}
		return names;
	}

	private static void collect(PDNameTreeNode<PDComplexFileSpecification> node, List<String> names) throws Exception {
		Map<String, PDComplexFileSpecification> files = node.getNames();
		if (files != null) {
			for (PDComplexFileSpecification spec : files.values()) {
				names.add(spec.getFilename());
			}
		}
		if (node.getKids() != null) {
			for (PDNameTreeNode<PDComplexFileSpecification> kid : node.getKids()) {
				collect(kid, names);
			}
		}
	}

	private static String xmp(byte[] pdf) throws Exception {
		try (PDDocument doc = Loader.loadPDF(pdf)) {
			return new String(doc.getDocumentCatalog().getMetadata().toByteArray(), StandardCharsets.UTF_8);
		}
	}
}
