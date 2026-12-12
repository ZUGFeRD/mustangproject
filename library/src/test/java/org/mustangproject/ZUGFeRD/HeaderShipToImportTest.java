package org.mustangproject.ZUGFeRD;

import org.junit.jupiter.api.Test;
import org.mustangproject.Invoice;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

public class HeaderShipToImportTest {

	@Test
	public void lineLevelShipToIsNotMergedIntoHeaderDeliveryAddress() throws Exception {
		File file = new File("src/test/resources/cii/header-ship-to-with-line-ship-to.xml");
		ZUGFeRDInvoiceImporter zii = new ZUGFeRDInvoiceImporter();
		zii.fromXML(new String(java.nio.file.Files.readAllBytes(file.toPath()), java.nio.charset.StandardCharsets.UTF_8));
		Invoice invoice = zii.extractInvoice();
		assertNotNull(invoice.getDeliveryAddress());
		assertNull(invoice.getDeliveryAddress().getID());
		assertEquals("Test header delivery recipient", invoice.getDeliveryAddress().getName());
		assertEquals("Example Street 3", invoice.getDeliveryAddress().getStreet());
		assertEquals("Example City", invoice.getDeliveryAddress().getLocation());
	}
}
