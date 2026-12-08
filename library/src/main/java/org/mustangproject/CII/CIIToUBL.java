package org.mustangproject.CII;

import java.io.File;
import java.io.IOException;
import java.io.Serializable;
import java.util.Locale;

import javax.xml.parsers.ParserConfigurationException;

import com.helger.diagnostics.error.list.ErrorList;
import com.helger.en16931.cii2ubl.en2017.CIID16BToUBL21Converter;
import com.helger.ubl21.UBL21Marshaller;
import org.mustangproject.XMLTools;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * Converts Cross Industry Invoice XML to UBL XML using Philip Helger's library.
 */
public class CIIToUBL {
	private static final String RAM = "urn:un:unece:uncefact:data:standard:ReusableAggregateBusinessInformationEntity:100";

	/**
	 * @param input the CII file to convert
	 * @param output the UBL file to write
	 * @throws IllegalArgumentException if the input cannot be converted
	 * @throws IllegalStateException if the UBL cannot be written
	 */
	public void convert(File input, File output) {
		final ErrorList errors = new ErrorList();
		final Serializable ubl = new CIID16BToUBL21Converter().convertCIItoUBL(input, errors);
		final boolean written;
		if (ubl instanceof oasis.names.specification.ubl.schema.xsd.invoice_21.InvoiceType invoice) {
			written = UBL21Marshaller.invoice().setFormattedOutput(true).write(invoice, output).isSuccess();
		} else if (ubl instanceof oasis.names.specification.ubl.schema.xsd.creditnote_21.CreditNoteType creditNote) {
			written = UBL21Marshaller.creditNote().setFormattedOutput(true).write(creditNote, output).isSuccess();
		} else {
			String message = "Could not convert CII to UBL.";
			if (hasMultipleXRechnungReferences(input)) {
				message += " XRechnung CII allows only one preceding invoice reference.";
			}
			if (!errors.isEmpty()) {
				message += " " + String.join("; ", errors.getAllTexts(Locale.ROOT));
			}
			throw new IllegalArgumentException(message);
		}
		if (!written) {
			throw new IllegalStateException("Could not write UBL to " + output);
		}
	}

	private boolean hasMultipleXRechnungReferences(File input) {
		try {
			Document document = XMLTools.getDocumentBuilder(true).parse(input);
			NodeList guidelines = document.getElementsByTagNameNS(RAM, "GuidelineSpecifiedDocumentContextParameter");
			if (guidelines.getLength() != 1
					|| !guidelines.item(0).getTextContent().contains("urn:xeinkauf.de:kosit:xrechnung_")) {
				return false;
			}
			NodeList settlements = document.getElementsByTagNameNS(RAM, "ApplicableHeaderTradeSettlement");
			if (settlements.getLength() != 1) {
				return false;
			}
			int references = 0;
			for (Node child = settlements.item(0).getFirstChild(); child != null; child = child.getNextSibling()) {
				if (RAM.equals(child.getNamespaceURI()) && "InvoiceReferencedDocument".equals(child.getLocalName())
						&& ++references > 1) {
					return true;
				}
			}
		} catch (IOException | SAXException | ParserConfigurationException ignored) {
			// The converter's diagnostics already describe the input error.
		}
		return false;
	}
}
