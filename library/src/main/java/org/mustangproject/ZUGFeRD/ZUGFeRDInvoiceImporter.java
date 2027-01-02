package org.mustangproject.ZUGFeRD;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpression;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentNameDictionary;
import org.apache.pdfbox.pdmodel.PDEmbeddedFilesNameTreeNode;
import org.apache.pdfbox.pdmodel.common.PDNameTreeNode;
import org.apache.pdfbox.pdmodel.common.filespecification.PDComplexFileSpecification;
import org.apache.pdfbox.pdmodel.common.filespecification.PDEmbeddedFile;
import org.mustangproject.Allowance;
import org.mustangproject.BankDetails;
import org.mustangproject.CalculatedInvoice;
import org.mustangproject.CashDiscount;
import org.mustangproject.Charge;
import org.mustangproject.DirectDebit;
import org.mustangproject.EStandard;
import org.mustangproject.FileAttachment;
import org.mustangproject.IncludedNote;
import org.mustangproject.Invoice;
import org.mustangproject.Item;
import org.mustangproject.LogisticsServiceCharge;
import org.mustangproject.PaymentCard;
import org.mustangproject.PaymentTerms;
import org.mustangproject.ReferencedDocument;
import org.mustangproject.SchemedID;
import org.mustangproject.SubjectCode;
import org.mustangproject.TradeParty;
import org.mustangproject.XMLTools;
import org.mustangproject.Exceptions.StructureException;
import org.mustangproject.util.NodeMap;
import org.mustangproject.util.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;


/**
 * imports CII or UBL invoices, standalone or embedded in a PDF, into an {@link org.mustangproject.Invoice}
 */
public class ZUGFeRDInvoiceImporter {

	private static final Logger LOGGER = LoggerFactory.getLogger(ZUGFeRDInvoiceImporter.class.getCanonicalName()); // log
	/**
	 * map filenames of additional XML files to their contents
	 */
	protected final HashMap<String, byte[]> additionalXMLs = new HashMap<>();
	/**
	 * map filenames of all embedded files in the respective PDF
	 */
	protected final ArrayList<FileAttachment> pdfAttachments = new ArrayList<>();
	/**
	 * if metadata has been found
	 */
	protected boolean containsMeta;
	/**
	 * Raw XML form of the extracted data - may be directly obtained.
	 */
	protected byte[] rawXML;
	/**
	 * XMP metadata
	 */
	protected String xmpString; // XMP metadata
	/**
	 * parsed Document
	 */
	protected Document document;
	/***
	 * automatically parse into importedInvoice
	 */
	protected boolean parseAutomatically = true;
	protected Integer version;
	protected CalculatedInvoice importedInvoice;
	protected boolean recalcPrice;
	protected boolean ignoreCalculationErrors;
	protected boolean containsAXMLFileAttachment;

	/**
	 * creates an importer, the source has to be set afterwards
	 */
	public ZUGFeRDInvoiceImporter() {
		//constructor for extending classes
	}

	/***
	 * Can throw an {@link ArithmeticException} during the recalculation of the aggregated values comparing them with the given ones.
	 * To avoid this, call {@link ZUGFeRDInvoiceImporter#ZUGFeRDInvoiceImporter()} first, then {@link ZUGFeRDInvoiceImporter#doIgnoreCalculationErrors()} followed by {@link ZUGFeRDInvoiceImporter#setPDFFilename(String)}.
	 * @param pdfFilename	the PDF file name
	 * @throws ArithmeticException when calculated total doesn't match the given total
	 */
	public ZUGFeRDInvoiceImporter(String pdfFilename) {
		setPDFFilename(pdfFilename);
	}

	/***
	 * Can throw an {@link ArithmeticException} during the recalculation of the aggregated values comparing them with the given ones.
	 * To avoid this, call {@link ZUGFeRDInvoiceImporter#ZUGFeRDInvoiceImporter()} first, then {@link ZUGFeRDInvoiceImporter#doIgnoreCalculationErrors()} followed by {@link ZUGFeRDInvoiceImporter#setInputStream(InputStream)}.
	 * @param pdfStream	InputStream to the PDF file
	 * @throws ArithmeticException when calculated total doesn't match the given total
	 */
	public ZUGFeRDInvoiceImporter(InputStream pdfStream) {
		setInputStream(pdfStream);
	}

	/***
	 * Can throw an {@link ArithmeticException} during the recalculation of the aggregated values comparing them with the given ones.
	 * To avoid this, call {@link ZUGFeRDInvoiceImporter#ZUGFeRDInvoiceImporter()} first, then {@link ZUGFeRDInvoiceImporter#doIgnoreCalculationErrors()} followed by {@link ZUGFeRDInvoiceImporter#setPDFFilename(String)}.
	 * @param pdfFilename	the PDF file name
	 * @throws ArithmeticException when calculated total doesn't match the given total
	 */
	public void setPDFFilename(String pdfFilename) {
		try (InputStream bis = Files.newInputStream(Paths.get(pdfFilename), StandardOpenOption.READ)) {
			extractLowLevel(bis);
		} catch (final IOException e) {
			LOGGER.error("Failed to extract ZUGFeRD data", e);
			throw new ZUGFeRDExportException(e);
		}
	}

	/***
	 * Can throw an {@link ArithmeticException} during the recalculation of the aggregated values comparing them with the given ones.
	 * To avoid this, call {@link ZUGFeRDInvoiceImporter#ZUGFeRDInvoiceImporter()} first, then {@link ZUGFeRDInvoiceImporter#doIgnoreCalculationErrors()} followed by {@link ZUGFeRDInvoiceImporter#setInputStream(InputStream)}.
	 * @param pdfStream	InputStream to the PDF file
	 * @throws ArithmeticException when calculated total doesn't match the given total
	 */
	public void setInputStream(InputStream pdfStream) {
		try {
			extractLowLevel(pdfStream);
		} catch (final IOException e) {
			LOGGER.error("Failed to extract ZUGFeRD data", e);
			throw new ZUGFeRDExportException(e);
		}
	}

	/***
	 * return the file names of all files embedded into the PDF
	 * @see ZUGFeRDInvoiceImporter for XML embedded files please use ZUGFeRDInvoiceImporter.getFileAttachmentsXML
	 * @return a ArrayList of FileAttachments, empty if none
	 */
	public List<FileAttachment> getFileAttachmentsPDF() {
		return pdfAttachments;
	}

	/**
	 * Extracts a ZUGFeRD invoice from a PDF document represented by an input stream. Errors are reported via exception handling.
	 *
	 * @param inStream a inputstream of a pdf file
	 */
	private void extractLowLevel(InputStream inStream) throws IOException {
		BufferedInputStream pdfStream = new BufferedInputStream(inStream);
		byte[] pad = new byte[4];
		pdfStream.mark(0);
		int count = pdfStream.read(pad);
		pdfStream.reset();
		byte[] pdfSignature = {'%', 'P', 'D', 'F'};
		if (count == 4 && Arrays.equals(pad, pdfSignature)) { // we have a pdf

			try (PDDocument doc = Loader.loadPDF(pdfStream.readAllBytes())) {
				// PDDocumentInformation info = doc.getDocumentInformation();

				if (doc.getDocumentCatalog() == null) {
					LOGGER.info("no-xmlpart");
					return;
				}

				final PDDocumentNameDictionary names = new PDDocumentNameDictionary(doc.getDocumentCatalog());
				//start

				if (doc.getDocumentCatalog().getMetadata() != null) {
					try (InputStream XMP = doc.getDocumentCatalog().getMetadata().exportXMPMetadata()) {
						xmpString = new String(XMLTools.getBytesFromStream(XMP), StandardCharsets.UTF_8);
					}
				}

				final PDEmbeddedFilesNameTreeNode etn = names.getEmbeddedFiles();
				if (etn == null) {
					return;
				}

				final Map<String, PDComplexFileSpecification> efMap = etn.getNames();
				// String filePath = "/tmp/";

				if (efMap != null) {
					extractFiles(efMap); // see
					// https://memorynotfound.com/apache-pdfbox-extract-embedded-file-pdf-document/
				} else {

					final List<PDNameTreeNode<PDComplexFileSpecification>> kids = etn.getKids();
					if (kids == null) {
						return;
					}
					for (final PDNameTreeNode<PDComplexFileSpecification> node : kids) {
						final Map<String, PDComplexFileSpecification> namesL = node.getNames();
						if (namesL == null || namesL.isEmpty()) {
							continue;
						}
						extractFiles(namesL);
					}
				}
			} catch (Exception e) {
				LOGGER.error("Failed to parse PDF", e);
				//ignore otherwise
			}
		} else {
			// no PDF probably XML
			containsMeta = true;
			setRawXML(XMLTools.getBytesFromStream(pdfStream));
		}
	}

	/***
	 * have the item prices be determined from the line total.
	 * That's a workaround for some invoices which just put 0 as item price
	 */
	public void doRecalculateItemPricesFromLineTotals() {
		recalcPrice = true;
	}

	/***
	 * do not raise ArithmeticException even if the reproduced invoice total does not match the given value
	 */
	public void doIgnoreCalculationErrors() {
		ignoreCalculationErrors = true;
	}


	/***
	 * if the file attachment is not in the list of allowed file names we can't import the XML,
	 * but the validator needs to know if maybe some other .xml-File is embedded because it would
	 * raise an additional notice that the filename is probably wrong
	 *
	 * @return
	 */
	public boolean hasXMLFileAttachment() {
		return containsAXMLFileAttachment;
	}

	/***
	 * sets th pdf attachments, and if a file is recognized (e.g. a factur-x.xml) triggers processing
	 * @param names the Hashmap of String, PDComplexFileSpecification
	 * @throws IOException
	 */
	private void extractFiles(Map<String, PDComplexFileSpecification> names) throws IOException {
		containsAXMLFileAttachment = false;
		for (final Entry<String, PDComplexFileSpecification> entry : names.entrySet()) {
			final String filename = entry.getValue().getFilename();
			if (filename.toUpperCase().endsWith(".XML")) {
				containsAXMLFileAttachment = true;
			}
			/**
			 * filenames for invoice data (ZUGFeRD v1 and v2, Factur-X)
			 */

			final PDEmbeddedFile embeddedFile = entry.getValue().getEmbeddedFile();
			List<String> validFilenames = Arrays.asList(
				"ZUGFeRD-invoice.xml",
				"zugferd-invoice.xml",
				"factur-x.xml",
				"xrechnung.xml",
				"order-x.xml",
				"cida.xml"
			);

			if (validFilenames.contains(filename)) {
				containsMeta = true;
				setRawXML(embeddedFile.toByteArray());
			}
			if (filename.startsWith("additional_data")) {
				additionalXMLs.put(filename, embeddedFile.toByteArray());
			}
			pdfAttachments.add(new FileAttachment(filename, embeddedFile.getSubtype(), "Data", embeddedFile.toByteArray()));
		}
	}

	/***
	 * set the xml of a CII invoice
	 * @param rawXML the xml string
	 * @param doParse automatically parse input for zugferdImporter (not ZUGFeRDInvoiceImporter)
	 * @throws IOException if parsing xml throws it (unlikely its string based)
	 */
	public void setRawXML(byte[] rawXML, boolean doParse) throws IOException {
		this.containsMeta = true;
		this.rawXML = rawXML;
		this.version = null;
		parseAutomatically = doParse;

		try {
			setDocument();
		} catch (ParseException e) {
			LOGGER.error("Failed to parse XML", e);
			throw new ZUGFeRDExportException(e);
		}

	}

	/***
	 * set the xml of a CII invoice, simple version
	 * @param rawXML the cii(?) as a string
	 * @throws IOException  if parsing xml throws it (unlikely its string based)
	 */
	public void setRawXML(byte[] rawXML) throws IOException {
		setRawXML(rawXML, true);
	}


	/**
	 * @return raw XML of the invoice
	 */
	public String getMeta() {
		if (rawXML == null) {
			return null;
		}

		return new String(rawXML, StandardCharsets.UTF_8);
	}

	/**
	 * will return true if the metadata (just extract-ed or set with setMeta) contains ZUGFeRD XML
	 *
	 * @return true if the invoice contains ZUGFeRD XML
	 */
	public boolean canParse() {

		// SpecifiedExchangedDocumentContext is in the schema, so a relatively good
		// indication if zugferd is present - better than just invoice
		final String meta = getMeta();
		if (meta == null || meta.isEmpty()) {
			return false;
		}

		final ByteArrayInputStream is = new ByteArrayInputStream(rawXML);
		///    is.skip(guessBOMSize(is));
		try {
			DocumentBuilder builder = XMLTools.getDocumentBuilder(true);
			document = builder.parse(is);

		} catch (Exception e) {
			return false;
		}
		return meta.contains("SpecifiedExchangedDocumentContext") /* ZF1 */
				|| meta.contains("ExchangedDocumentContext") /* ZF2 */;
	}

	private void setDocument() throws ParseException {
		if (canParse()) {
			// canParse() already parsed rawXML and assigned it to the `document` field
			if (parseAutomatically) {
				try {
					importedInvoice = new CalculatedInvoice();
					extractInto(importedInvoice);
				} catch (XPathExpressionException e) {
					throw new RuntimeException(e);
				}
			}

		}
	}

	/***
	 * This will parse a XML into the given invoice object
	 * @param zpp the invoice to be altered
	 * @return the parsed invoice object
	 * @throws XPathExpressionException if xpath could not be evaluated
	 * @throws ParseException if the invoice xml cannot be parsed, e.g. caused by unparsable date values
	 * @throws ArithmeticException when calculated total doesn't match the given total
	 */
	public Invoice extractInto(Invoice zpp) throws XPathExpressionException, ParseException {

		String number = "";
		String documentName = null;
		String typeCode = null;
		String deliveryPeriodStart = null;
		String deliveryPeriodEnd = null;
		/*
		 * dummywerte sind derzeit noch setDueDate setIssueDate setDeliveryDate
		 * setSender setRecipient setnumber bspw. due date
		 * //ExchangedDocument//IssueDateTime//DateTimeString : due date optional
		 */
		XPathFactory xpathFact = XPathFactory.newInstance();
		XPath xpath = xpathFact.newXPath();
		XPathExpression xpr = xpath.compile("//*[local-name()=\"SellerTradeParty\"]|//*[local-name()=\"AccountingSupplierParty\"]/*");
		NodeList SellerNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);

		XPathExpression shipEx = xpath.compile("//*[local-name()=\"ApplicableHeaderTradeDelivery\" or local-name()=\"ApplicableSupplyChainTradeDelivery\"]/*[local-name()=\"ShipToTradeParty\"]");
		NodeList deliveryNodes = (NodeList) shipEx.evaluate(getDocument(), XPathConstants.NODESET);
		if (deliveryNodes.getLength() > 0) {
			zpp.setDeliveryAddress(new TradeParty(deliveryNodes));
		}

		XPathExpression ultimateShipEx = xpath.compile("//*[local-name()=\"ApplicableHeaderTradeDelivery\" or local-name()=\"ApplicableSupplyChainTradeDelivery\"]/*[local-name()=\"UltimateShipToTradeParty\"]");
		NodeList ultimateDeliveryNodes = (NodeList) ultimateShipEx.evaluate(getDocument(), XPathConstants.NODESET);
		if (ultimateDeliveryNodes.getLength() > 0) {
			zpp.setEndCustomerDeliveryAddress(new TradeParty(ultimateDeliveryNodes));
		}

		List<IncludedNote> includedNotes = new ArrayList<>();

		//UBL...
		XPathExpression UBLNotesEx = xpath.compile("/*[local-name()=\"Invoice\"  or local-name()=\"CreditNote\"]/*[local-name()=\"Note\"]");
		NodeList UBLNotesNd = (NodeList) UBLNotesEx.evaluate(getDocument(), XPathConstants.NODESET);
		if (UBLNotesNd.getLength() > 0) {
			for (int nodeIndex = 0; nodeIndex < UBLNotesNd.getLength(); nodeIndex++) {
				includedNotes.add(IncludedNote.generalNote(UBLNotesNd.item(nodeIndex).getTextContent()));
			}
		}

		XPathExpression shipExUBL = xpath.compile("//*[local-name()=\"Delivery\"]");
		Node deliveryNode = (Node) shipExUBL.evaluate(getDocument(), XPathConstants.NODE);

		if (deliveryNode != null) {
			TradeParty delivery = new TradeParty();
			new NodeMap(deliveryNode).getAsNodeMap("DeliveryLocation").ifPresent(
				deliveryLocationNodeMap -> {

					deliveryLocationNodeMap.getNode("ID").ifPresent(s -> {
						if (s.getAttributes().getNamedItem("schemeID") != null) {
							SchemedID sID = new SchemedID().setScheme(s.getAttributes().getNamedItem("schemeID").getTextContent()).setId(s.getTextContent());
							delivery.addGlobalID(sID);
						}
					});
					Optional<NodeMap> addressNodeMapp = deliveryLocationNodeMap.getAsNodeMap("Address");
					addressNodeMapp.flatMap(s -> s.getAsString("StreetName"))
						.ifPresent(delivery::setStreet);
					addressNodeMapp.flatMap(s -> s.getAsString("AdditionalStreetName"))
						.ifPresent(delivery::setAdditionalAddress);
					addressNodeMapp.flatMap(s -> s.getAsString("CityName"))
						.ifPresent(delivery::setLocation);
					addressNodeMapp.flatMap(s -> s.getAsString("PostalZone"))
						.ifPresent(delivery::setZIP);
					addressNodeMapp.flatMap(s -> s.getAsNodeMap("Country")).flatMap(t -> t.getAsString("IdentificationCode"))
						.ifPresent(delivery::setCountry);
					addressNodeMapp.flatMap(s -> s.getAsNodeMap("AddressLine")).flatMap(t -> t.getAsString("Line"))
						.ifPresent(delivery::setAdditionalAddressExtension);
					addressNodeMapp.flatMap(s -> s.getAsString("AdditionalStreetName"))
						.ifPresent(delivery::setAdditionalAddress);
					addressNodeMapp.flatMap(s -> s.getAsString("AdditionalStreetName"))
						.ifPresent(delivery::setAdditionalAddress);
				});


			new NodeMap(deliveryNode).getAsNodeMap("DeliveryParty")
				.flatMap(partyMap -> partyMap.getAsNodeMap("PartyName"))
				.flatMap(s -> s.getAsString("Name"))
				.ifPresent(delivery::setName);

			zpp.setDeliveryAddress(delivery);

		}


		xpr = xpath.compile("//*[local-name()=\"BuyerTradeParty\"]|//*[local-name()=\"AccountingCustomerParty\"]/*");
		NodeList BuyerNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);

		xpr = xpath.compile("//*[local-name()=\"InvoicerTradeParty\"]");
		NodeList invoicerNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);

		xpr = xpath.compile("//*[local-name()=\"InvoiceeTradeParty\"]");
		NodeList invoiceeNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);

		xpr = xpath.compile("//*[local-name()=\"PayeeTradeParty\"]");
		NodeList payeeNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);

		// UBL
		XPathExpression shipPayee = xpath.compile("//*[local-name()=\"PayeeParty\"]/*");
		NodeList ublPayeeNodes = (NodeList) shipPayee.evaluate(getDocument(), XPathConstants.NODESET);

		//NodeList UBLpayeeNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		if (ublPayeeNodes.getLength() > 0) {
			zpp.setPayee(new TradeParty(ublPayeeNodes));
		}
//		TradeParty payee =new TradeParty();
//		NodeMap payeeID = new NodeMap(UBLpayeeNodes).getAsNodeMap("PartyIdentification").get();
//		if (payeeID !=null) {
//			payeeID.getAsString("Name").ifPresent(t->payee.setName(t));
//		}
//		if (payeeNodes != null) {
//			TradeParty payee =new TradeParty();
//			NodeMap nodeMap = new NodeMap(payeeNodes).getAsNodeMap("PartyIdentification").get();
//			if (nodeMap != null) {
//				nodeMap.getNode("ID").ifPresent(s -> {
//					SchemedID sID = new SchemedID().setScheme(s.getAttributes().getNamedItem("schemeID").getTextContent()).setId(s.getTextContent());
//					payee.addGlobalID(sID);
//				});
//			}
//		}


		xpr = xpath.compile("//*[local-name()=\"ExchangedDocument\"]|//*[local-name()=\"HeaderExchangedDocument\"]");
		NodeList ExchangedDocumentNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);

		xpr = xpath.compile("//*[local-name()=\"SpecifiedTradeSettlementMonetarySummation\"]/*[local-name()=\"GrandTotalAmount\"]|//*[local-name()=\"SpecifiedTradeSettlementHeaderMonetarySummation\"]/*[local-name()=\"GrandTotalAmount\"]|//*[local-name()=\"LegalMonetaryTotal\"]/*[local-name()=\"TaxInclusiveAmount\"]");
		BigDecimal expectedGrandTotal = null;
		NodeList totalNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		if (totalNodes.getLength() > 0) {
			expectedGrandTotal = XMLTools.tryBigDecimal(totalNodes.item(0));
			if (zpp instanceof CalculatedInvoice) {
				// usually we would re-calculate the invoice to get expectedGrandTotal
				// however, for "minimal" invoices or other invoices without lines
				// this will not work
				((CalculatedInvoice) zpp).setGrandTotal(expectedGrandTotal);
			}
		}

		xpr = xpath.compile("//*[local-name()=\"SpecifiedTradeSettlementMonetarySummation\"]/*[local-name()=\"TaxBasisTotalAmount\"]|//*[local-name()=\"SpecifiedTradeSettlementHeaderMonetarySummation\"]/*[local-name()=\"TaxBasisTotalAmount\"]|//*[local-name()=\"LegalMonetaryTotal\"]/*[local-name()=\"TaxExclusiveAmount\"]");
		BigDecimal expectedTaxBasis = null;
		NodeList basisNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		if (basisNodes.getLength() > 0) {
			expectedTaxBasis = XMLTools.tryBigDecimal(basisNodes.item(0));
			if (zpp instanceof CalculatedInvoice) {
				// usually we would re-calculate the invoice to get expectedGrandTotal
				// however, for "minimal" invoices or other invoices without lines
				// this will not work
				((CalculatedInvoice) zpp).setTaxBasis(expectedTaxBasis);
			}
		}

		xpr = xpath.compile("//*[local-name()=\"TotalPrepaidAmount\"]|//*[local-name()=\"PrepaidAmount\"]");
		NodeList prepaidNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		if (prepaidNodes.getLength() > 0) {
			zpp.setTotalPrepaidAmount(XMLTools.tryBigDecimal(prepaidNodes.item(0)));
		}


		xpr = xpath.compile("//*[local-name()=\"SpecifiedTradeSettlementHeaderMonetarySummation\"]/*[local-name()=\"LineTotalAmount\"]|//*[local-name()=\"LegalMonetaryTotal\"]/*[local-name()=\"LineExtensionAmount\"]");
		NodeList lineTotalNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		if (lineTotalNodes.getLength() > 0) {
			if (zpp instanceof CalculatedInvoice) {
				((CalculatedInvoice) zpp).setLineTotalAmount(XMLTools.tryBigDecimal(lineTotalNodes.item(0)));
			}
		}

		String currency = extractString("//*[local-name()=\"ApplicableHeaderTradeSettlement\"]/*[local-name()=\"InvoiceCurrencyCode\"]|//*[local-name()=\"DocumentCurrencyCode\"]");
		zpp.setCurrency(currency);
		String taxCurrency = extractString("//*[local-name()=\"ApplicableHeaderTradeSettlement\"]/*[local-name()=\"TaxCurrencyCode\"]");
		if (!taxCurrency.isEmpty()) {
			zpp.setTaxCurrency(taxCurrency);
		}
		xpr = xpath.compile("//*[local-name()=\"SpecifiedTradeSettlementHeaderMonetarySummation\"]/*[local-name()=\"TaxTotalAmount\"]|//*[local-name()=\"TaxTotal\"]/*[local-name()=\"TaxAmount\"]");
		NodeList taxTotalNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		if (zpp instanceof CalculatedInvoice) {
			for (int i = 0; i < taxTotalNodes.getLength(); i++) {
				BigDecimal taxTotal = XMLTools.tryBigDecimal(taxTotalNodes.item(i));
				if (taxTotal == null) {
					continue;
				}
				String currencyID = XMLTools.trimOrNull(taxTotalNodes.item(i).getAttributes().getNamedItem("currencyID"));
				if (zpp.getCurrency() != null && zpp.getCurrency().equalsIgnoreCase(currencyID)) {
					((CalculatedInvoice) zpp).setVATtotal(taxTotal);
				} else if (taxCurrency.equalsIgnoreCase(currencyID)) {
					((CalculatedInvoice) zpp).setVATTotalInTaxCurrency(taxTotal);
				} else if (taxTotalNodes.getLength() == 1) {
					// try to be lenient if the currencyID doesn't match or is missing, yet this is the only value provided
					//  Might be wrong though.
					((CalculatedInvoice) zpp).setVATtotal(taxTotal);
				}
			}
		}

		xpr = xpath.compile("//*[local-name()=\"ApplicableHeaderTradeSettlement\"]/*[local-name()=\"TaxApplicableTradeCurrencyExchange\"]");
		NodeList nodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		if (nodes.getLength() > 0 ) {
			NodeList children = nodes.item(0).getChildNodes();
			for (int index = 0; index < children.getLength(); index++) {
				Node item = children.item(index);
				if (item.getLocalName() != null && item.getLocalName().equals("ConversionRate")) {
					String s = XMLTools.trimOrNull(item);
					zpp.setTaxConversionRate(new BigDecimal(s));
				}
				if (item.getLocalName() != null && item.getLocalName().equals("ConversionRateDateTime")) {
					NodeList dateTimeChilds = item.getChildNodes();
					for (int dateChildIndex = 0; dateChildIndex < dateTimeChilds.getLength(); dateChildIndex++) {
						if (dateTimeChilds.item(dateChildIndex).getLocalName() != null && dateTimeChilds.item(dateChildIndex).getLocalName().equals("DateTimeString")) {
							String dateString = XMLTools.trimOrNull(dateTimeChilds.item(dateChildIndex));
							zpp.setTaxConversionRateDateTime(parseDate(dateString, "yyyyMMdd"));
						}
					}
				}
			}
		}

		xpr = xpath.compile("//*[local-name()=\"SpecifiedTradeSettlementHeaderMonetarySummation\"]/*[local-name()=\"DuePayableAmount\"]|//*[local-name()=\"LegalMonetaryTotal\"]/*[local-name()=\"PayableAmount\"]");
		NodeList lineDueNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		BigDecimal duePayableAmount = null;
		if (lineDueNodes.getLength() > 0) {
			duePayableAmount = XMLTools.tryBigDecimal(lineDueNodes.item(0));
			if (zpp instanceof CalculatedInvoice) {
				((CalculatedInvoice) zpp).setDuePayable(duePayableAmount);
			}
		}

		Date issueDate = null;
		Date dueDate = null;
		Date deliveryDate = null;

		for (int i = 0; i < ExchangedDocumentNodes.getLength(); i++) {
			Node exchangedDocumentNode = ExchangedDocumentNodes.item(i);
			NodeList exchangedDocumentChilds = exchangedDocumentNode.getChildNodes();
			for (int documentChildIndex = 0; documentChildIndex < exchangedDocumentChilds.getLength(); documentChildIndex++) {
				Node item = exchangedDocumentChilds.item(documentChildIndex);
				if (item.getLocalName() != null && item.getLocalName().equals("ID")) {
					number = XMLTools.trimOrNull(item);
				}
				if (item.getLocalName() != null && item.getLocalName().equals("Name")) {
					documentName = XMLTools.trimOrNull(item);
				}
				if (item.getLocalName() != null && item.getLocalName().equals("TypeCode")) {
					typeCode = XMLTools.trimOrNull(item);
				}
				if (item.getLocalName() != null && item.getLocalName().equals("IssueDateTime")) {
					NodeList issueDateTimeChilds = item.getChildNodes();
					for (int issueDateChildIndex = 0; issueDateChildIndex < issueDateTimeChilds.getLength(); issueDateChildIndex++) {
						if (issueDateTimeChilds.item(issueDateChildIndex).getLocalName() != null
							&& issueDateTimeChilds.item(issueDateChildIndex).getLocalName().equals("DateTimeString")) {
							String issueDateString = XMLTools.trimOrNull(issueDateTimeChilds.item(issueDateChildIndex));
							issueDate = parseDate(issueDateString, "yyyyMMdd");
						}
					}
				}
				if (item.getLocalName() != null && item.getLocalName().equals("IncludedNote")) {
					String subjectCode = "";
					String content = null;
					NodeList includedNodeChilds = item.getChildNodes();
					for (int issueDateChildIndex = 0; issueDateChildIndex < includedNodeChilds.getLength(); issueDateChildIndex++) {
						if (includedNodeChilds.item(issueDateChildIndex).getLocalName() != null
							&& includedNodeChilds.item(issueDateChildIndex).getLocalName().equals("Content")) {
							content = XMLTools.trimOrNull(includedNodeChilds.item(issueDateChildIndex));
						}
						if (includedNodeChilds.item(issueDateChildIndex).getLocalName() != null
							&& includedNodeChilds.item(issueDateChildIndex).getLocalName().equals("SubjectCode")) {
							subjectCode = XMLTools.trimOrNull(includedNodeChilds.item(issueDateChildIndex));
						}
					}
					boolean foundCode = false;
					for (SubjectCode code : SubjectCode.values()) {
						if (code.toString().equals(subjectCode)) {
							includedNotes.add(new IncludedNote(content, code));
							foundCode = true;
							break;
						}
					}
					if (!foundCode) {
						includedNotes.add(IncludedNote.unspecifiedNote(content));
					}
				}
			}
		}
		zpp.addNotes(includedNotes);
		String rootNode = extractString("local-name(/*)");
		String potentialCashDiscountTerms;
		if (rootNode != null && Arrays.asList("Invoice", "CreditNote").contains(rootNode)) {
			// UBL...
			// //*[local-name()="Invoice" or local-name()="CreditNote"]
			number = extractString("/*[local-name()=\"Invoice\" or local-name()=\"CreditNote\"]/*[local-name()=\"ID\"]").trim();
			potentialCashDiscountTerms = extractString("/*[local-name()=\"Invoice\" or local-name()=\"CreditNote\"]/*[local-name()=\"PaymentTerms\"]/*[local-name()=\"Note\"]").trim();
			typeCode = extractString("/*[local-name()=\"Invoice\"]/*[local-name()=\"InvoiceTypeCode\"] | /*[local-name()=\"CreditNote\"]/*[local-name()=\"CreditNoteTypeCode\"]").trim();
			String issueDateStr = extractString("/*[local-name()=\"Invoice\" or local-name()=\"CreditNote\"]/*[local-name()=\"IssueDate\"]").trim();
			if (!issueDateStr.isEmpty()) {
				issueDate = parseDate(issueDateStr, "yyyy-MM-dd");
			}

			String receivingAdviceReference = extractString("/*[local-name()=\"Invoice\" or local-name()=\"CreditNote\"]/*[local-name()=\"ReceiptDocumentReference\"]/*[local-name()=\"ID\"]").trim();
			if (!receivingAdviceReference.isEmpty()) {
				zpp.setReceivingAdviceReferencedDocument(new ReferencedDocument(receivingAdviceReference));
			}

			String tenderReference = extractString("/*[local-name()=\"Invoice\" or local-name()=\"CreditNote\"]/*[local-name()=\"OriginatorDocumentReference\"]/*[local-name()=\"ID\"]").trim();
			if (tenderReference != null && !tenderReference.isEmpty()) {
				zpp.setTenderReferencedDocument(tenderReference);
			}

			String paymentReference = extractString("/*/*[local-name()=\"PaymentMeans\"]/*[local-name()=\"PaymentID\"]");
			if (StringUtils.isNotBlank(paymentReference)) {
				zpp.setPaymentReference(paymentReference);
			}

			String dueDt = extractString("/*[local-name()=\"Invoice\" or local-name()=\"CreditNote\"]/*[local-name()=\"DueDate\"] | /*[local-name()=\"CreditNote\"]/*[local-name()=\"PaymentMeans\"]/*[local-name()=\"PaymentDueDate\"]").trim();
			if (!dueDt.isEmpty()) {
				dueDate = parseDate(dueDt, "yyyy-MM-dd");
			}
			String deliveryDt = extractString("//*[local-name()=\"Delivery\"]/*[local-name()=\"ActualDeliveryDate\"]").trim();
			if (!deliveryDt.isEmpty()) {
				deliveryDate = parseDate(deliveryDt, "yyyy-MM-dd");
			}
		} else {
			//CII — collect ALL Description texts so that #SKONTO# lines in any term block are found
			XPathExpression descXpr = xpath.compile("//*[local-name()=\"SpecifiedTradePaymentTerms\"]/*[local-name()=\"Description\"]");
			NodeList descNodes = (NodeList) descXpr.evaluate(getDocument(), XPathConstants.NODESET);
			StringBuilder sbDesc = new StringBuilder();
			for (int di = 0; di < descNodes.getLength(); di++) {
				String txt = descNodes.item(di).getTextContent();
				if (txt != null && !txt.trim().isEmpty()) {
					if (sbDesc.length() > 0) {
						sbDesc.append("\n");
					}
					sbDesc.append(txt.trim());
				}
			}
			potentialCashDiscountTerms = sbDesc.toString();
		}

		String creditorReferenceID = extractString("//*[local-name()=\"ApplicableHeaderTradeSettlement\"]/*[local-name()=\"CreditorReferenceID\"]").trim(); //BT-90
		if (creditorReferenceID == null || creditorReferenceID.isEmpty()) {
			//maybe it's there in UBL?
			creditorReferenceID = extractString("//*[local-name()=\"AccountingSupplierParty\"]/*[local-name()=\"Party\"]/*[local-name()=\"PartyIdentification\"]/*[local-name()=\"ID\"][@schemeID=\"SEPA\"]"
				+ "|//*[local-name()=\"PayeeParty\"]/*[local-name()=\"PartyIdentification\"]/*[local-name()=\"ID\"][@schemeID=\"SEPA\"]").trim();
		}
		if (creditorReferenceID != null && !creditorReferenceID.isEmpty()) {
			zpp.setCreditorReferenceID(creditorReferenceID);
		}

		xpr = xpath.compile("//*[local-name()=\"ApplicableHeaderTradeDelivery\"]|//*[local-name()=\"Delivery\"]");
		NodeList headerTradeDeliveryNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);

		for (int i = 0; i < headerTradeDeliveryNodes.getLength(); i++) {
			Node headerTradeDeliveryNode = headerTradeDeliveryNodes.item(i);
			NodeList headerTradeDeliveryChilds = headerTradeDeliveryNode.getChildNodes();
			for (int deliveryChildIndex = 0; deliveryChildIndex < headerTradeDeliveryChilds.getLength(); deliveryChildIndex++) {
				if (headerTradeDeliveryChilds.item(deliveryChildIndex).getLocalName() != null) {
					if (headerTradeDeliveryChilds.item(deliveryChildIndex).getLocalName().equals("ActualDeliverySupplyChainEvent")) {
						NodeList actualDeliveryChilds = headerTradeDeliveryChilds.item(deliveryChildIndex).getChildNodes();
						for (int actualDeliveryChildIndex = 0; actualDeliveryChildIndex < actualDeliveryChilds.getLength(); actualDeliveryChildIndex++) {
							if (actualDeliveryChilds.item(actualDeliveryChildIndex).getLocalName() != null
								&& actualDeliveryChilds.item(actualDeliveryChildIndex).getLocalName().equals("OccurrenceDateTime")) {
								NodeList occurenceChilds = actualDeliveryChilds.item(actualDeliveryChildIndex).getChildNodes();
								for (int occurenceChildIndex = 0; occurenceChildIndex < occurenceChilds.getLength(); occurenceChildIndex++) {
									if (occurenceChilds.item(occurenceChildIndex).getLocalName() != null
										&& occurenceChilds.item(occurenceChildIndex).getLocalName().equals("DateTimeString")) {
										String deliveryDateString = XMLTools.trimOrNull(occurenceChilds.item(occurenceChildIndex));
										deliveryDate = parseDate(deliveryDateString, "yyyyMMdd");
									}
								}
							}
						}
					}
				}
			}
			NodeMap headerTradeDeliveryNodesMap = new NodeMap(headerTradeDeliveryChilds);
			headerTradeDeliveryNodesMap.getNode("DespatchAdviceReferencedDocument").map(ReferencedDocument::fromNode).ifPresent(rd -> zpp.setDespatchAdviceReferencedDocument(rd));
			headerTradeDeliveryNodesMap.getNode("ReceivingAdviceReferencedDocument").map(ReferencedDocument::fromNode).ifPresent(rd -> zpp.setReceivingAdviceReferencedDocument(rd));
			headerTradeDeliveryNodesMap.getNode("DeliveryNoteReferencedDocument").map(ReferencedDocument::fromNode).ifPresent(rd -> zpp.setDeliveryNoteReferencedDocument(rd));
		}


		xpr = xpath.compile("//*[local-name()=\"ApplicableHeaderTradeAgreement\"]");
		NodeList headerTradeAgreementNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);

		for (int i = 0; i < headerTradeAgreementNodes.getLength(); i++) {
			// XMLTools.trimOrNull(nodes.item(i)))) {
			Node headerTradeAgreementNode = headerTradeAgreementNodes.item(i);
			NodeList headerTradeAgreementChilds = headerTradeAgreementNode.getChildNodes();
			for (int agreementChildIndex = 0; agreementChildIndex < headerTradeAgreementChilds.getLength(); agreementChildIndex++) {
				if (headerTradeAgreementChilds.item(agreementChildIndex).getLocalName() != null) {
					if (headerTradeAgreementChilds.item(agreementChildIndex).getLocalName().equals("ApplicableTradeDeliveryTerms")) {
						NodeList applicableTradeDeliveryTermsChilds = headerTradeAgreementChilds.item(agreementChildIndex).getChildNodes();
						for (int applicableTradeDeliveryTermsChildIndex = 0; applicableTradeDeliveryTermsChildIndex < applicableTradeDeliveryTermsChilds.getLength(); applicableTradeDeliveryTermsChildIndex++) {
							if (applicableTradeDeliveryTermsChilds.item(applicableTradeDeliveryTermsChildIndex).getLocalName() != null
								&& applicableTradeDeliveryTermsChilds.item(applicableTradeDeliveryTermsChildIndex).getLocalName().equals("DeliveryTypeCode")) {
								zpp.setDeliveryTypeCode(XMLTools.trimOrNull(applicableTradeDeliveryTermsChilds.item(applicableTradeDeliveryTermsChildIndex)));
							}
						}
					}
				}
			}
			NodeMap headerTradeAgreementNodesMap = new NodeMap(headerTradeAgreementChilds);
			headerTradeAgreementNodesMap.getNode("BuyerOrderReferencedDocument").map(ReferencedDocument::fromNode).ifPresent(rd -> zpp.setBuyerOrderReferencedDocument(rd));
			headerTradeAgreementNodesMap.getNode("SellerOrderReferencedDocument").map(ReferencedDocument::fromNode).ifPresent(rd -> zpp.setSellerOrderReferencedDocument(rd));
			headerTradeAgreementNodesMap.getNode("ContractReferencedDocument").map(ReferencedDocument::fromNode).ifPresent(rd -> zpp.setContractReferencedDocument(rd));
			headerTradeAgreementNodesMap.getAllNodes("AdditionalReferencedDocument").map(ReferencedDocument::fromNode).filter(Objects::nonNull).filter(rd -> "50".equals(rd.getTypeCode())).findFirst().ifPresent(rd -> zpp.setTenderReferencedDocument(rd));
			headerTradeAgreementNodesMap.getAllNodes("AdditionalReferencedDocument").map(ReferencedDocument::fromNode).filter(Objects::nonNull).filter(rd -> "130".equals(rd.getTypeCode())).findFirst().ifPresent(rd -> zpp.setObjectIdentifierReferencedDocument(rd));
			headerTradeAgreementNodesMap.getAllNodes("AdditionalReferencedDocument").map(ReferencedDocument::fromNode).filter(Objects::nonNull).filter(rd -> "916".equals(rd.getTypeCode())).filter(rd -> !isPlainEmbeddedAttachment(rd)).findFirst().ifPresent(rd -> zpp.setRelatedReferencedDocument(rd));
		}


		// Backward-compatible: keep the first Description as the plain-text paymentTermDescription
		String paymentTermsDescription = extractString("//*[local-name()=\"SpecifiedTradePaymentTerms\"]/*[local-name()=\"Description\"]|//*[local-name()=\"PaymentTerms\"]/*[local-name()=\"Note\"]");
		if (!paymentTermsDescription.isEmpty()) {
			zpp.setPaymentTermDescription(paymentTermsDescription);
		}


		xpr = xpath.compile("//*[local-name()=\"ApplicableHeaderTradeSettlement\"]|//*[local-name()=\"ApplicableSupplyChainTradeSettlement\"]");
		NodeList headerTradeSettlementNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		List<BankDetails> bankDetails = new ArrayList<>();
		List<BankDetails> debitedAccounts = new ArrayList<>(); // CII only
		String directDebitMandateID = null;
		String IBAN = null, proprietaryID = null, BIC = null, paymentMeansCode = null, paymentMeansInformation = null;
		String accountName = null;
		Date discountBasisDate = null;

		for (int i = 0; i < headerTradeSettlementNodes.getLength(); i++) {
			// XMLTools.trimOrNull(nodes.item(i)))) {
			Node headerTradeSettlementNode = headerTradeSettlementNodes.item(i);

			NodeList headerTradeSettlementChilds = headerTradeSettlementNode.getChildNodes();
			for (int settlementChildIndex = 0; settlementChildIndex < headerTradeSettlementChilds.getLength(); settlementChildIndex++) {
				if (headerTradeSettlementChilds.item(settlementChildIndex).getLocalName() != null
					&& headerTradeSettlementChilds.item(settlementChildIndex).getLocalName().equals("PaymentReference")) {
					String paymentReference = headerTradeSettlementChilds.item(settlementChildIndex).getTextContent();
					zpp.setPaymentReference(paymentReference);
				}

				if (headerTradeSettlementChilds.item(settlementChildIndex).getLocalName() != null
					&& headerTradeSettlementChilds.item(settlementChildIndex).getLocalName().equals("SpecifiedTradePaymentTerms")) {
					NodeList paymentTermChilds = headerTradeSettlementChilds.item(settlementChildIndex).getChildNodes();
					PaymentTerms pt = new PaymentTerms();
					Date ptDueDate = null;
					Date cdBasisDate = null;
					boolean hasDiscountTerms = false;
					for (int paymentTermChildIndex = 0; paymentTermChildIndex < paymentTermChilds.getLength(); paymentTermChildIndex++) {
						if (paymentTermChilds.item(paymentTermChildIndex).getLocalName() != null && paymentTermChilds.item(paymentTermChildIndex).getLocalName().equals("Description")) {
							pt.setDescription(paymentTermChilds.item(paymentTermChildIndex).getTextContent());
						}
						if (paymentTermChilds.item(paymentTermChildIndex).getLocalName() != null && paymentTermChilds.item(paymentTermChildIndex).getLocalName().equals("DueDateDateTime")) {
							NodeList dueDateChilds = paymentTermChilds.item(paymentTermChildIndex).getChildNodes();
							for (int dueDateChildIndex = 0; dueDateChildIndex < dueDateChilds.getLength(); dueDateChildIndex++) {
								if (dueDateChilds.item(dueDateChildIndex).getLocalName() != null && dueDateChilds.item(dueDateChildIndex).getLocalName().equals("DateTimeString")) {
									String dueDateString = XMLTools.trimOrNull(dueDateChilds.item(dueDateChildIndex));
									ptDueDate = parseDate(dueDateString, "yyyyMMdd");
								}
							}
						}
						if (paymentTermChilds.item(paymentTermChildIndex).getLocalName() != null && paymentTermChilds.item(paymentTermChildIndex).getLocalName().equals("ApplicableTradePaymentDiscountTerms")) {
							hasDiscountTerms = true;
							NodeList cashDiscountChilds = paymentTermChilds.item(paymentTermChildIndex).getChildNodes();
							for (int cashDiscountChildIndex = 0; cashDiscountChildIndex < cashDiscountChilds.getLength(); cashDiscountChildIndex++) {
								if (cashDiscountChilds.item(cashDiscountChildIndex).getLocalName() != null && cashDiscountChilds.item(cashDiscountChildIndex).getLocalName().equals("BasisDateTime")) {
									NodeList basisDateChilds = cashDiscountChilds.item(cashDiscountChildIndex).getChildNodes();
									for (int dueDateChildIndex = 0; dueDateChildIndex < basisDateChilds.getLength(); dueDateChildIndex++) {
										if (basisDateChilds.item(dueDateChildIndex).getLocalName() != null && basisDateChilds.item(dueDateChildIndex).getLocalName().equals("DateTimeString")) {
											String dueDateString = XMLTools.trimOrNull(basisDateChilds.item(dueDateChildIndex));
											cdBasisDate = parseDate(dueDateString, "yyyyMMdd");
										}
									}
								}
							}
						}
						if (paymentTermChilds.item(paymentTermChildIndex).getLocalName() != null && paymentTermChilds.item(paymentTermChildIndex).getLocalName().equals("DirectDebitMandateID")) {
							directDebitMandateID = paymentTermChilds.item(paymentTermChildIndex).getTextContent();
						}
					}
					pt.setDueDate(ptDueDate);
					zpp.addPaymentTerms(pt);

					if (hasDiscountTerms) {
						if (cdBasisDate != null) {
							discountBasisDate = cdBasisDate;
						}
					} else if (ptDueDate != null) {
						dueDate = ptDueDate;
					}
				}

				if (headerTradeSettlementChilds.item(settlementChildIndex).getLocalName() != null
					&& headerTradeSettlementChilds.item(settlementChildIndex).getLocalName().equals("SpecifiedTradeSettlementPaymentMeans")) {
					NodeList paymentMeansChilds = headerTradeSettlementChilds.item(settlementChildIndex).getChildNodes();
					IBAN = null;
					proprietaryID = null;
					BIC = null;
					accountName = null;
					paymentMeansCode = null;
					paymentMeansInformation = null;
					String payerIBAN = null;
					for (int paymentMeansChildIndex = 0; paymentMeansChildIndex < paymentMeansChilds.getLength(); paymentMeansChildIndex++) {

						if (paymentMeansChilds.item(paymentMeansChildIndex).getLocalName() != null && paymentMeansChilds.item(paymentMeansChildIndex).getLocalName().equals("TypeCode")) {
							paymentMeansCode = XMLTools.trimOrNull(paymentMeansChilds.item(paymentMeansChildIndex));
						}

						if (paymentMeansChilds.item(paymentMeansChildIndex).getLocalName() != null && paymentMeansChilds.item(paymentMeansChildIndex).getLocalName().equals("Information")) {
							paymentMeansInformation = XMLTools.trimOrNull(paymentMeansChilds.item(paymentMeansChildIndex));
						}

						if (paymentMeansChilds.item(paymentMeansChildIndex).getLocalName() != null && (paymentMeansChilds.item(paymentMeansChildIndex).getLocalName().equals("PayeePartyCreditorFinancialAccount") || paymentMeansChilds.item(paymentMeansChildIndex).getLocalName().equals("PayerPartyDebtorFinancialAccount"))) {
							NodeList accountChilds = paymentMeansChilds.item(paymentMeansChildIndex).getChildNodes();
							for (int accountChildIndex = 0; accountChildIndex < accountChilds.getLength(); accountChildIndex++) {
								if (accountChilds.item(accountChildIndex).getLocalName() != null && accountChilds.item(accountChildIndex).getLocalName().equals("IBANID")) { //CII
									IBAN = XMLTools.trimOrNull(accountChilds.item(accountChildIndex));
									if (paymentMeansChilds.item(paymentMeansChildIndex).getLocalName().equals("PayerPartyDebtorFinancialAccount")) {
										payerIBAN = IBAN;
									}
								}
								if (paymentMeansChilds.item(paymentMeansChildIndex).getLocalName().equals("PayeePartyCreditorFinancialAccount")
									&& accountChilds.item(accountChildIndex).getLocalName() != null && accountChilds.item(accountChildIndex).getLocalName().equals("ProprietaryID")) { //CII
									proprietaryID = XMLTools.trimOrNull(accountChilds.item(accountChildIndex));
								}
								if (accountChilds.item(accountChildIndex).getLocalName() != null && accountChilds.item(accountChildIndex).getLocalName().equals("AccountName")) { //CII
									accountName = XMLTools.trimOrNull(accountChilds.item(accountChildIndex));
								}
							}
						}
						if (paymentMeansChilds.item(paymentMeansChildIndex).getLocalName() != null && paymentMeansChilds.item(paymentMeansChildIndex).getLocalName().equals("PayeeSpecifiedCreditorFinancialInstitution")) {
							NodeList accountChilds = paymentMeansChilds.item(paymentMeansChildIndex).getChildNodes();
							for (int accountChildIndex = 0; accountChildIndex < accountChilds.getLength(); accountChildIndex++) {
								if (accountChilds.item(accountChildIndex).getLocalName() != null && accountChilds.item(accountChildIndex).getLocalName().equals("BICID")) { //CII
									BIC = XMLTools.trimOrNull(accountChilds.item(accountChildIndex));
								}
							}
						}

					}
					if (IBAN != null || proprietaryID != null) {
						BankDetails bd = new BankDetails(IBAN).setProprietaryID(proprietaryID);
						if (paymentMeansCode != null) {
							bd.setPaymentMeansCode(paymentMeansCode);
						}
						// optional (BT-82), null replaces the default text of the class
						bd.setPaymentMeansInformation(paymentMeansInformation);
						if (BIC != null) {
							bd.setBIC(BIC);
						}
						if (accountName != null) {
							bd.setAccountName(accountName);
						}
						bankDetails.add(bd);

						if (payerIBAN != null) {
							// the payee account may be given as well, it must not replace the debited account (BT-91)
							debitedAccounts.add(payerIBAN.equals(IBAN) ? bd
								: new BankDetails(payerIBAN).setPaymentMeansCode(bd.getPaymentMeansCode()).setPaymentMeansInformation(paymentMeansInformation));
						}
					}
				}
				if (headerTradeSettlementChilds.item(settlementChildIndex).getLocalName() != null
					&& headerTradeSettlementChilds.item(settlementChildIndex).getLocalName().equals("BillingSpecifiedPeriod")) {
					NodeList periodChilds = headerTradeSettlementChilds.item(settlementChildIndex).getChildNodes();
					for (int periodChildIndex = 0; periodChildIndex < periodChilds.getLength(); periodChildIndex++) {
						if (periodChilds.item(periodChildIndex).getLocalName() != null && periodChilds.item(periodChildIndex).getLocalName().equals("StartDateTime")) {

							NodeList startPeriodChilds = periodChilds.item(periodChildIndex).getChildNodes();
							for (int startPeriodIndex = 0; startPeriodIndex < startPeriodChilds.getLength(); startPeriodIndex++) {
								if (startPeriodChilds.item(startPeriodIndex).getLocalName() != null && startPeriodChilds.item(startPeriodIndex).getLocalName().equals("DateTimeString")) { //CII
									deliveryPeriodStart = XMLTools.trimOrNull(startPeriodChilds.item(startPeriodIndex));
								}
							}
						}
						if (periodChilds.item(periodChildIndex).getLocalName() != null && periodChilds.item(periodChildIndex).getLocalName().equals("EndDateTime")) {
							NodeList endPeriodChilds = periodChilds.item(periodChildIndex).getChildNodes();
							for (int endPeriodIndex = 0; endPeriodIndex < endPeriodChilds.getLength(); endPeriodIndex++) {
								if (endPeriodChilds.item(endPeriodIndex).getLocalName() != null && endPeriodChilds.item(endPeriodIndex).getLocalName().equals("DateTimeString")) { //CII
									deliveryPeriodEnd = XMLTools.trimOrNull(endPeriodChilds.item(endPeriodIndex));
								}
							}
						}
					}
				}
			}
		}

		if (!debitedAccounts.isEmpty()) {
			// use the account, code and text of the payment means with the debited account for the direct debit below
			BankDetails debitedAccount = debitedAccounts.get(debitedAccounts.size() - 1);
			IBAN = debitedAccount.getIBAN();
			paymentMeansCode = debitedAccount.getPaymentMeansCode();
			paymentMeansInformation = debitedAccount.getPaymentMeansInformation();
		}

		xpr = xpath.compile("/*[local-name()=\"Invoice\" or local-name()=\"CreditNote\"]/*[local-name()=\"InvoicePeriod\"]/*"); //UBL only
		NodeList periodNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);

		for (int periodChildIndex = 0; periodChildIndex < periodNodes.getLength(); periodChildIndex++) {
			String localName = periodNodes.item(periodChildIndex).getLocalName();
			if (localName != null && periodNodes.item(periodChildIndex).getLocalName().equals("StartDate")) {
				deliveryPeriodStart = XMLTools.trimOrNull(periodNodes.item(periodChildIndex));
			}
			if (localName != null && periodNodes.item(periodChildIndex).getLocalName().equals("EndDate")) {
				deliveryPeriodEnd = XMLTools.trimOrNull(periodNodes.item(periodChildIndex));
			}

		}


		if (deliveryPeriodStart != null && deliveryPeriodEnd != null) {
			zpp.setDetailedDeliveryPeriod(XMLTools.tryDate(deliveryPeriodStart), XMLTools.tryDate(deliveryPeriodEnd));
		} else if (deliveryPeriodStart != null) {
			zpp.setDeliveryDate(XMLTools.tryDate(deliveryPeriodStart));
		}

		xpr = xpath.compile("//*[local-name()=\"PaymentMeans\"]"); //UBL only
		NodeList paymentMeansNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);

		for (int i = 0; i < paymentMeansNodes.getLength(); i++) {
			// XMLTools.trimOrNull(nodes.item(i)))) {
			Node paymentMeansNode = paymentMeansNodes.item(i);
			NodeList paymentMeansChilds = paymentMeansNode.getChildNodes();
			// the last IBAN found is used for the direct debit below
			String previousIBAN = IBAN;
			IBAN = null;
			BIC = null;
			accountName = null;
			for (int meansChildIndex = 0; meansChildIndex < paymentMeansChilds.getLength(); meansChildIndex++) {
				if (paymentMeansChilds.item(meansChildIndex).getLocalName() != null
					&& paymentMeansChilds.item(meansChildIndex).getLocalName().equals("PayeeFinancialAccount")) {
					NodeList paymentTermChilds = paymentMeansChilds.item(meansChildIndex).getChildNodes();
					for (int paymentTermChildIndex = 0; paymentTermChildIndex < paymentTermChilds.getLength(); paymentTermChildIndex++) {

						if (paymentTermChilds.item(paymentTermChildIndex).getLocalName() != null && paymentTermChilds.item(paymentTermChildIndex).getLocalName().equals("Name")) {
							accountName = XMLTools.trimOrNull(paymentTermChilds.item(paymentTermChildIndex));
						}
						if (paymentTermChilds.item(paymentTermChildIndex).getLocalName() != null && paymentTermChilds.item(paymentTermChildIndex).getLocalName().equals("ID")) {
							IBAN = XMLTools.trimOrNull(paymentTermChilds.item(paymentTermChildIndex));
						}
						if (paymentTermChilds.item(paymentTermChildIndex).getLocalName() != null
							&& paymentTermChilds.item(paymentTermChildIndex).getLocalName().equals("FinancialInstitutionBranch")) {
							NodeList branchChilds = paymentTermChilds.item(paymentTermChildIndex).getChildNodes();
							for (int branchChildIndex = 0; branchChildIndex < branchChilds.getLength(); branchChildIndex++) {
								if (branchChilds.item(branchChildIndex).getLocalName() != null
									&& branchChilds.item(branchChildIndex).getLocalName().equals("ID")) {
									BIC = XMLTools.trimOrNull(branchChilds.item(branchChildIndex));
								}
							}
						}
					}
				}
				if (paymentMeansChilds.item(meansChildIndex).getLocalName() != null
					&& paymentMeansChilds.item(meansChildIndex).getLocalName().equals("PaymentMandate")) {
					NodeList paymentMandateChilds = paymentMeansChilds.item(meansChildIndex).getChildNodes();
					for (int paymentMandateChildIndex = 0; paymentMandateChildIndex < paymentMandateChilds.getLength(); paymentMandateChildIndex++) {
						if (paymentMandateChilds.item(paymentMandateChildIndex).getLocalName() != null && paymentMandateChilds.item(paymentMandateChildIndex).getLocalName().equals("ID")) {
							directDebitMandateID = paymentMandateChilds.item(paymentMandateChildIndex).getTextContent();
						}
					}

				}
			}
			if (IBAN != null) {
				BankDetails bd = new BankDetails(IBAN);
				if (BIC != null) {
					bd.setBIC(BIC);
				}
				if (accountName != null) {
					bd.setAccountName(accountName);
				}
				bankDetails.add(bd);
			} else {
				IBAN = previousIBAN;
			}


		}

		if (dueDate == null) {
			dueDate = discountBasisDate;
		}
		zpp.setIssueDate(issueDate).setDueDate(dueDate).setDeliveryDate(deliveryDate).setSender(new TradeParty(SellerNodes)).setRecipient(new TradeParty(BuyerNodes)).setNumber(number).setDocumentName(documentName).setDocumentCode(typeCode);

		if (directDebitMandateID != null && IBAN != null) {
			DirectDebit d = new DirectDebit(IBAN, directDebitMandateID);
			if (paymentMeansCode != null) {
				d.setPaymentMeansCode(paymentMeansCode);
			}
			if (paymentMeansNodes.getLength() == 0) { // CII only, the text is not read from UBL
				d.setPaymentMeansInformation(paymentMeansInformation);
			}
			zpp.getSender().addDebitDetails(d);
			if (debitedAccounts.isEmpty()) {
				bankDetails.forEach(bankDetail -> zpp.getRecipient().addBankDetails(bankDetail));
			} else {
				debitedAccounts.forEach(bankDetail -> zpp.getRecipient().addBankDetails(bankDetail));
				bankDetails.stream().filter(bankDetail -> !debitedAccounts.contains(bankDetail)).forEach(bankDetail -> zpp.getSender().addBankDetails(bankDetail));
			}
		} else {
			bankDetails.forEach(bankDetail -> zpp.getSender().addBankDetails(bankDetail));
		}

		xpr = xpath.compile("/*[local-name()=\"CrossIndustryInvoice\"]/*[local-name()=\"SupplyChainTradeTransaction\"]/*[local-name()=\"ApplicableHeaderTradeSettlement\"]/*[local-name()=\"SpecifiedTradeSettlementPaymentMeans\"][*[local-name()=\"ApplicableTradeSettlementFinancialCard\"]]"
			+ " | /*[local-name()=\"Invoice\" or local-name()=\"CreditNote\"]/*[local-name()=\"PaymentMeans\"][*[local-name()=\"CardAccount\"]]");
		NodeList cardMeansNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		for (int i = 0; i < cardMeansNodes.getLength(); i++) {
			PaymentCard card = extractPaymentCard(cardMeansNodes.item(i));
			if (card != null) {
				shareUBLPaymentMeans(cardMeansNodes.item(i), card, zpp.getSender());
				zpp.getSender().addCardDetails(card);
			}
		}


		if (invoicerNodes.getLength() > 0) {
			zpp.setInvoicer(new TradeParty(invoicerNodes));
		}

		if (invoiceeNodes.getLength() > 0) {
			zpp.setInvoicee(new TradeParty(invoiceeNodes));
		}

		if (payeeNodes.getLength() > 0) {
			zpp.setPayee(new TradeParty(payeeNodes));
		}

		if (zpp.getBuyerOrderReferencedDocument() == null) {
			String s = extractString("//*[local-name()=\"OrderReference\"]/*[local-name()=\"ID\"]");
			if (!s.isEmpty()) {
				zpp.setBuyerOrderReferencedDocument(new ReferencedDocument(s));
			}
		}

		if (zpp.getSellerOrderReferencedDocument() == null) {
			String s = extractString("//*[local-name()=\"OrderReference\"]/*[local-name()=\"SalesOrderID\"]");
			if (!s.isEmpty()) {
				zpp.setSellerOrderReferencedDocument(new ReferencedDocument(s));
			}
		}

		if (zpp.getDespatchAdviceReferencedDocument() == null) {
			xpr = xpath.compile("//*[local-name()=\"DespatchDocumentReference\"]");
			nodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
			if (nodes != null && nodes.getLength() > 0) {
				ReferencedDocument doc = ReferencedDocument.fromNode(nodes.item(0));
				zpp.setDespatchAdviceReferencedDocument(doc);
			}
		}

		// UBL
		xpr = xpath.compile("//*[local-name()=\"BillingReference\"]/*[local-name()=\"InvoiceDocumentReference\"]|//*[local-name()=\"BillingReference\"]/*[local-name()=\"CreditNoteDocumentReference\"]");
		nodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		if (nodes.getLength() != 0) {
			for (int i = 0; i < nodes.getLength(); i++) {
				Node currentItemNode = nodes.item(i);
				ReferencedDocument doc = ReferencedDocument.fromNode(currentItemNode);
				zpp.addInvoiceReferencedDocument(doc);
			}
		}

		// CII
		xpr = xpath.compile("//*[local-name()=\"InvoiceReferencedDocument\"]");
		nodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		if (nodes.getLength() != 0) {
			for (int i = 0; i < nodes.getLength(); i++) {
				Node currentItemNode = nodes.item(i);
				ReferencedDocument doc = ReferencedDocument.fromNode(currentItemNode);
				zpp.addInvoiceReferencedDocument(doc);
			}
		}

		String rounding = extractString("//*[local-name()=\"SpecifiedTradeSettlementHeaderMonetarySummation\"]/*[local-name()=\"RoundingAmount\"]|//*[local-name()=\"LegalMonetaryTotal\"]/*[local-name()=\"PayableRoundingAmount\"]");
		if (!rounding.isEmpty()) {
			zpp.setRoundingAmount(new BigDecimal(rounding.trim()));
		}

		xpr = xpath.compile("//*[local-name()=\"BuyerReference\"]");
		String buyerReference = null;
		lineTotalNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		if (lineTotalNodes.getLength() > 0) {
			buyerReference = XMLTools.trimOrNull(lineTotalNodes.item(0));
		}
		if (buyerReference != null) {
			zpp.setReferenceNumber(buyerReference);
		}

		String accountingReference = extractString("/*[local-name()=\"CrossIndustryInvoice\"]/*[local-name()=\"SupplyChainTradeTransaction\"]"
			+ "/*[local-name()=\"ApplicableHeaderTradeSettlement\"]/*[local-name()=\"ReceivableSpecifiedTradeAccountingAccount\"]/*[local-name()=\"ID\"]"
			+ "|/*[local-name()=\"Invoice\" or local-name()=\"CreditNote\"]/*[local-name()=\"AccountingCost\"]");
		if (StringUtils.isNotBlank(accountingReference)) {
			zpp.setAccountingReference(accountingReference);
		}

		xpr = xpath.compile("//*[local-name()=\"IncludedSupplyChainTradeLineItem\"]|//*[local-name()=\"InvoiceLine\"]|//*[local-name()=\"CreditNoteLine\"]");
		nodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);

		xpr = xpath.compile("//*[local-name()=\"ApplicableHeaderTradeSettlement\"]/*[local-name()=\"ApplicableTradeTax\"]"
			+ "|/*[local-name()=\"Invoice\" or local-name()=\"CreditNote\"]/*[local-name()=\"TaxTotal\"]/*[local-name()=\"TaxSubtotal\"]/*[local-name()=\"TaxCategory\"]"); // CII and UBL
		NodeList docTaxNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);

		xpr = xpath.compile("//*[local-name() = 'ApplicableHeaderTradeSettlement']//*[local-name() = 'ApplicableTradeTax']//*[local-name() = 'TaxPointDate']//*[local-name() = 'DateString']");
		NodeList docTaxNodesTaxPointDate = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
		if (docTaxNodesTaxPointDate.getLength() > 0) {
			String dueDateString = XMLTools.trimOrNull(docTaxNodesTaxPointDate.item(0));
			dueDate = parseDate(dueDateString, "yyyyMMdd");
			zpp.setTaxPointDate(dueDate);
		}

		if (nodes.getLength() != 0) {
			for (int i = 0; i < nodes.getLength(); i++) {
				Node currentItemNode = nodes.item(i);
				Item it = new Item(currentItemNode.getChildNodes(), recalcPrice);
				it.enrichProductFromVATBreakdown(docTaxNodes);
				zpp.addItem(it);
			}

			// now handling base64 encoded attachments AttachmentBinaryObject=CII, EmbeddedDocumentBinaryObject=UBL
			xpr = xpath.compile("//*[local-name()=\"AttachmentBinaryObject\"]|//*[local-name()=\"EmbeddedDocumentBinaryObject\"]");
			NodeList attachmentNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
			for (int i = 0; i < attachmentNodes.getLength(); i++) {
				FileAttachment fa = new FileAttachment(attachmentNodes.item(i).getAttributes().getNamedItem("filename").getNodeValue(), attachmentNodes.item(i).getAttributes().getNamedItem("mimeCode").getNodeValue(), "Data", Base64.getMimeDecoder().decode(XMLTools.trimOrNull(attachmentNodes.item(i))));
				NodeList nl = attachmentNodes.item(i).getParentNode().getChildNodes();
				for (int j = 0; j < nl.getLength(); j++) {
					if (nl.item(j).getLocalName() != null && nl.item(j).getLocalName().equals("Name")) {
						fa.setDescription(nl.item(j).getTextContent());
					}
				}
				Node parent = attachmentNodes.item(i).getParentNode();
				if ("Attachment".equals(parent.getLocalName())) {
					// UBL: the description is a sibling of cac:Attachment, not of the binary object
					new NodeMap(parent.getParentNode()).getNode("DocumentDescription").map(XMLTools::trimOrNull).filter(StringUtils::isNotBlank).ifPresent(fa::setDescription);
				}
				zpp.embedFileInXML(fa);
				// filename = "Aufmass.png" mimeCode = "image/png"
				//EmbeddedDocumentBinaryObject cbc:EmbeddedDocumentBinaryObject mimeCode="image/png" filename="Aufmass.png"
			}

			// item level charges+allowances are not yet handled but a lower item price will
			// be read,
			// so the invoice remains arithmetically correct
			// -> parse document level charges+allowances
			xpr = xpath.compile("//*[local-name()=\"ApplicableHeaderTradeSettlement\"]/*[local-name()=\"SpecifiedTradeAllowanceCharge\"]|/*[local-name()=\"Invoice\" or local-name()=\"CreditNote\"]/*[local-name()=\"AllowanceCharge\"]"); //CII and UBL
			NodeList chargeNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
			for (int i = 0; i < chargeNodes.getLength(); i++) {
				NodeList chargeNodeChilds = chargeNodes.item(i).getChildNodes();
				boolean isCharge = true;
				String chargeAmount = null;
				String basisAmount = null;
				String percent = null;
				String reason = null;
				String reasonCode = null;
				String taxPercent = null;
				String taxExemptionReason = null;
				String categoryCode = null;
				String taxExemptionReasonCode = null;
				for (int chargeChildIndex = 0; chargeChildIndex < chargeNodeChilds.getLength(); chargeChildIndex++) {
					String chargeChildName = chargeNodeChilds.item(chargeChildIndex).getLocalName();
					if (chargeChildName != null) {

						if (chargeChildName.equals("ChargeIndicator")) {
							if (chargeNodeChilds.item(chargeChildIndex).getTextContent().trim().equalsIgnoreCase("false")) {
								// UBL
								isCharge = false;
							} else if (chargeNodeChilds.item(chargeChildIndex).getTextContent().trim().equalsIgnoreCase("true")) {
								// still UBL
								isCharge = true;
							} else {
								//CII
								NodeList indicatorChilds = chargeNodeChilds.item(chargeChildIndex).getChildNodes();
								for (int indicatorChildIndex = 0; indicatorChildIndex < indicatorChilds.getLength(); indicatorChildIndex++) {
									if (indicatorChilds.item(indicatorChildIndex).getLocalName() != null
										&& indicatorChilds.item(indicatorChildIndex).getLocalName().equals("Indicator")) {
										isCharge = XMLTools.trimOrNull(indicatorChilds.item(indicatorChildIndex)).equalsIgnoreCase("true");
									}
								}
							}

						} else if (chargeChildName.equals("ActualAmount") || chargeChildName.equals("Amount")) {
							chargeAmount = XMLTools.trimOrNull(chargeNodeChilds.item(chargeChildIndex));
						} else if (chargeChildName.equals("BasisAmount") || chargeChildName.equals("BaseAmount")) {
							basisAmount = XMLTools.trimOrNull(chargeNodeChilds.item(chargeChildIndex));
						} else if (chargeChildName.equals("CalculationPercent") || chargeChildName.equals("MultiplierFactorNumeric")) {
							percent = XMLTools.trimOrNull(chargeNodeChilds.item(chargeChildIndex));
						} else if (chargeChildName.equals("Reason") || chargeChildName.equals("AllowanceChargeReason")) {
							reason = XMLTools.trimOrNull(chargeNodeChilds.item(chargeChildIndex));
						} else if (chargeChildName.equals("ReasonCode") || chargeChildName.equals("AllowanceChargeReasonCode")) {
							reasonCode = XMLTools.trimOrNull(chargeNodeChilds.item(chargeChildIndex));
						} else if (chargeChildName.equals("CategoryTradeTax") || chargeChildName.equals("TaxCategory")) {
							NodeList taxChilds = chargeNodeChilds.item(chargeChildIndex).getChildNodes();
							for (int taxChildIndex = 0; taxChildIndex < taxChilds.getLength(); taxChildIndex++) {
								String taxItemName = taxChilds.item(taxChildIndex).getLocalName();
								if (taxItemName != null && (taxItemName.equals("RateApplicablePercent") || taxItemName.equals("ApplicablePercent") || taxItemName.equals("Percent"))) {
									taxPercent = XMLTools.trimOrNull(taxChilds.item(taxChildIndex));
								}
								if (taxItemName != null && (taxItemName.equals("ExemptionReason") || taxItemName.equals("TaxExemptionReason"))) {
									taxExemptionReason = XMLTools.trimOrNull(taxChilds.item(taxChildIndex));
								}
								if (taxItemName != null && (taxItemName.equals("CategoryCode") || taxItemName.equals("ID"))) {
									categoryCode = XMLTools.trimOrNull(taxChilds.item(taxChildIndex));
								}
								if (taxItemName != null && (taxItemName.equals("ExemptionReasonCode") || taxItemName.equals("TaxExemptionReasonCode"))) {
									taxExemptionReasonCode = XMLTools.trimOrNull(taxChilds.item(taxChildIndex));
								}
							}
						}
					}
				}

				if (isCharge) {
					Charge c = new Charge();
					if (chargeAmount != null) {
						c.setTotalAmount(new BigDecimal(chargeAmount));
					}
					if (percent != null) {
						c.setPercent(new BigDecimal(percent));
					}
					if (reason != null) {
						c.setReason(reason);
					}
					if (reasonCode != null) {
						c.setReasonCode(reasonCode);
					}
					if (taxPercent != null) {
						c.setTaxRateApplicablePercent(new BigDecimal(taxPercent));
					}
					if (basisAmount != null) {
						c.setBasisAmount(new BigDecimal(basisAmount));
					}
					if (taxExemptionReason != null) {
						c.setTaxExemptionReason(taxExemptionReason);
					}
					if (categoryCode != null) {
						c.setTaxCategoryCode(categoryCode);
					}
					if (taxExemptionReasonCode != null) {
						c.setTaxExemptionReasonCode(taxExemptionReasonCode);
					}
					zpp.addCharge(c);
				} else {
					Allowance a = new Allowance();
					if (chargeAmount != null) {
						a.setTotalAmount(new BigDecimal(chargeAmount));
					}
					if (percent != null) {
						a.setPercent(new BigDecimal(percent));
					}
					if (reason != null) {
						a.setReason(reason);
					}
					if (reasonCode != null) {
						a.setReasonCode(reasonCode);
					}
					if (taxPercent != null) {
						a.setTaxRateApplicablePercent(new BigDecimal(taxPercent));
					}
					if (basisAmount != null) {
						a.setBasisAmount(new BigDecimal(basisAmount));
					}
					if (taxExemptionReason != null) {
						a.setTaxExemptionReason(taxExemptionReason);
					}
					if (categoryCode != null) {
						a.setTaxCategoryCode(categoryCode);
					}
					if (taxExemptionReasonCode != null) {
						a.setTaxExemptionReasonCode(taxExemptionReasonCode);
					}
					zpp.addAllowance(a);
				}

			}
			xpr = xpath.compile("//*[local-name()=\"ApplicableHeaderTradeSettlement\"]/*[local-name()=\"SpecifiedLogisticsServiceCharge\"]"); // UBL unknown
			chargeNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
			for (int i = 0; i < chargeNodes.getLength(); i++) {
				NodeList chargeNodeChilds = chargeNodes.item(i).getChildNodes();
				String chargeAmount = null;
				String taxPercent = null;
				for (int chargeChildIndex = 0; chargeChildIndex < chargeNodeChilds.getLength(); chargeChildIndex++) {
					String chargeChildName = chargeNodeChilds.item(chargeChildIndex).getLocalName();
					if (chargeChildName != null) {
						if (chargeChildName.equals("AppliedAmount")) {
							chargeAmount = XMLTools.trimOrNull(chargeNodeChilds.item(chargeChildIndex));
						} else if (chargeChildName.equals("AppliedTradeTax")) {
							NodeList taxChilds = chargeNodeChilds.item(chargeChildIndex).getChildNodes();
							for (int taxChildIndex = 0; taxChildIndex < taxChilds.getLength(); taxChildIndex++) {
								String taxItemName = taxChilds.item(taxChildIndex).getLocalName();
								if (taxItemName != null && taxItemName.equals("RateApplicablePercent")) {
									taxPercent = XMLTools.trimOrNull(taxChilds.item(taxChildIndex));
								}
							}
						}
					}
					//appliedAmount
					//AppliedTradeTax
				}
				if (chargeAmount != null) {
					LogisticsServiceCharge c = new LogisticsServiceCharge(new BigDecimal(chargeAmount));
					if (taxPercent != null) {
						c.setTaxRateApplicablePercent(new BigDecimal(taxPercent));
					}
					zpp.addLogisticServiceCharge(c);
				}
			}

			xpr = xpath.compile("//*[local-name()=\"SpecifiedTradePaymentTerms\"]/*[local-name()=\"ApplicableTradePaymentDiscountTerms\"]"); // cash discounts, UBL unknown
			NodeList cashdiscountNodes = (NodeList) xpr.evaluate(getDocument(), XPathConstants.NODESET);
			for (int i = 0; i < cashdiscountNodes.getLength(); i++) {
				NodeList cashDiscountNodeChilds = cashdiscountNodes.item(i).getChildNodes();
				CashDiscount cd = new CashDiscount();
				for (int cashDiscountChildIndex = 0; cashDiscountChildIndex < cashDiscountNodeChilds.getLength(); cashDiscountChildIndex++) {
					Node currentNode = cashDiscountNodeChilds.item(cashDiscountChildIndex);
					String chargeChildName = currentNode.getLocalName();
					if (chargeChildName != null) {
						if (chargeChildName.equals("BasisDateTime")) {
							NodeList basisDateChilds = currentNode.getChildNodes();
							for (int basisDateChildIndex = 0; basisDateChildIndex < basisDateChilds.getLength(); basisDateChildIndex++) {
								if (basisDateChilds.item(basisDateChildIndex).getLocalName() != null && basisDateChilds.item(basisDateChildIndex).getLocalName().equals("DateTimeString")) {
									String basisDateString = XMLTools.trimOrNull(basisDateChilds.item(basisDateChildIndex));
									dueDate = parseDate(basisDateString, "yyyyMMdd");
									cd.setBasisDateTime(dueDate);
								}
							}
						} else if (chargeChildName.equals("BasisPeriodMeasure")) {
							Node unitCode = currentNode.getAttributes().getNamedItem("unitCode");
							if (unitCode != null && unitCode.getNodeValue().equals("DAY")) {
								cd.setDays(Integer.valueOf(Math.round(Float.parseFloat(XMLTools.trimOrNull(currentNode)))));
								// in case someone writes 30.00 days (happens!) we still want 30 integer days
							}
						} else if (chargeChildName.equals("BasisAmount")) {
							cd.setBasisAmount(XMLTools.tryBigDecimal(currentNode));
						} else if (chargeChildName.equals("CalculationPercent")) {
							cd.setPercent(XMLTools.tryBigDecimal(currentNode));
						} else if (chargeChildName.equals("ActualDiscountAmount")) {
							cd.setActualAmount(XMLTools.tryBigDecimal(currentNode));
						}
					}
				}

				NodeList siblingNodes = cashdiscountNodes.item(i).getParentNode().getChildNodes();
				for (int siblingIndex = 0; siblingIndex < siblingNodes.getLength(); siblingIndex++) {
					if (siblingNodes.item(siblingIndex).getLocalName() != null && siblingNodes.item(siblingIndex).getLocalName().equals("DueDateDateTime")) {
						NodeList dueDateChilds = siblingNodes.item(siblingIndex).getChildNodes();
						for (int dueDateChildIndex = 0; dueDateChildIndex < dueDateChilds.getLength(); dueDateChildIndex++) {
							if (dueDateChilds.item(dueDateChildIndex).getLocalName() != null && dueDateChilds.item(dueDateChildIndex).getLocalName().equals("DateTimeString")) {
								String dueDateString = XMLTools.trimOrNull(dueDateChilds.item(dueDateChildIndex));
								dueDate = parseDate(dueDateString, "yyyyMMdd");
								cd.setDueDate(dueDate);
								if (cd.getDays() == null) {
									// calendar days: a day on which daylight saving time starts only has 23 hours
									long diffInDays = Math.abs(ChronoUnit.DAYS.between(toLocalDate(zpp.getIssueDate()), toLocalDate(dueDate)));
									cd.setDays(Integer.valueOf((int) diffInDays));
								}
							}
						}
					}
				}

				if (cd.getPercent() != null && cd.getDays() != null) {
					zpp.addCashDiscount(cd);
				}
			}
			if (potentialCashDiscountTerms != null && potentialCashDiscountTerms.length() > 3) {
				for (String currentLine : potentialCashDiscountTerms.split("\\n")) {
					if (currentLine.startsWith("#SKONTO#")) {
						CashDiscount cd = new CashDiscount();
						Pattern pattern = Pattern.compile("#TAGE=(.*?)#", Pattern.CASE_INSENSITIVE);
						Matcher matcher = pattern.matcher(currentLine);
						boolean daysFound = matcher.find();
						String days = daysFound ? matcher.group(1) : null;
						pattern = Pattern.compile("#PROZENT=(.*?)#", Pattern.CASE_INSENSITIVE);
						matcher = pattern.matcher(currentLine);
						boolean percentFound = matcher.find();
						String percent = percentFound ? matcher.group(1) : null;
						// optional, the closing # may be missing
						pattern = Pattern.compile("#BASISBETRAG=([^#]*)", Pattern.CASE_INSENSITIVE);
						matcher = pattern.matcher(currentLine);
						String basis = matcher.find() ? matcher.group(1) : null;

						if (daysFound && percentFound) {
							try {
								cd.setDays(Integer.valueOf(days));
								cd.setPercent(new BigDecimal(percent));
								if (basis != null) {
									// an unreadable basis also skips the line, the percentage would otherwise apply to the whole amount
									cd.setBasisAmount(new BigDecimal(basis));
								}
								zpp.addCashDiscount(cd);
							} catch (NumberFormatException e) {
								// markers present but their values are not numeric: could not parse skonto
							}
						} //else : could not parse skonto




/*
						String percent=;

						cd.setDays()
							cd.setPercent()*/

					}
				}
			}

			TransactionCalculator tc = new TransactionCalculator(zpp);
			String calculatedPayableTotal = tc.getDuePayable().toPlainString();
			EStandard whichType;
			try {
				whichType = getStandard();
			} catch (Exception e) {
				throw new StructureException("Could not find out if it's an invoice, order, or delivery advice", 0);
			}

			if (whichType != EStandard.DELIVER_X && !ignoreCalculationErrors) {
				// Check calculation if document type allows it and calculation errors should not be ignored

				String payableTotalFromXml = XMLTools.nDigitFormat(duePayableAmount != null ? duePayableAmount : expectedGrandTotal, 2);
				if (!calculatedPayableTotal.equals(payableTotalFromXml)) {
					String moreDetails = "";
					try {
						moreDetails = " with tax basis " + tc.getTaxBasis() + " and with positions " + tc.getTotal() + " = "
							+ Stream.of(tc.trans.getZFItems())
							.map(item -> item.getCalculation().getItemTotalNetAmount().toPlainString())
							.collect(Collectors.joining(" + "));
						if (tc.trans.getRoundingAmount() != null) {
							moreDetails += " and rounding amount " + tc.trans.getRoundingAmount().toPlainString();
						}
					} catch (Exception ignored) {
						// ignore
					}
					throw new ArithmeticException("Payable total in XML is " + payableTotalFromXml + ", but calculated total is " + calculatedPayableTotal + moreDetails);
				}
			}
		}
		return zpp;
	}

	/**
	 * Whether this TypeCode-916 element is a BG-24 supporting document that the AttachmentBinaryObject /
	 * EmbeddedDocumentBinaryObject scan already imports as an additionalReferencedDocument
	 * (Invoice#embedFileInXML). Importing it into relatedReferencedDocument as well would make
	 * ZUGFeRD2PullProvider write the very same element - payload included - a second time.
	 *
	 * Reported only when the FileAttachment can carry every value the element holds, so that dropping the
	 * second copy cannot change what is written. The FileAttachment branch of the writer emits BT-122 from
	 * the FILENAME, the type code, BT-123 from the description and BT-125 from the mime type + payload:
	 *
	 * - an element whose IssuerAssignedID differs from AttachmentBinaryObject/@filename (both are allowed
	 *   to differ) would come back re-labelled with the filename, so it is kept;
	 * - so is one declaring URIID, LineID, ReferenceTypeCode or FormattedIssueDateTime, which that branch
	 *   cannot express at all.
	 *
	 * Writing a document twice is recoverable, losing a field the source declared is not.
	 */
	private static boolean isPlainEmbeddedAttachment(ReferencedDocument rd) {
		return rd.getAttachmentBinaryObject() != null
			&& Objects.equals(rd.getIssuerAssignedID(), rd.getAttachmentBinaryObject().getFilename())
			&& StringUtils.isBlank(rd.getUriID())
			&& StringUtils.isBlank(rd.getLineID())
			&& StringUtils.isBlank(rd.getReferenceTypeCode())
			&& rd.getFormattedIssueDateTime() == null;
	}

	private static PaymentCard extractPaymentCard(Node paymentMeans) {
		NodeMap means = new NodeMap(paymentMeans);
		NodeMap card = new NodeMap(means.getNode("ApplicableTradeSettlementFinancialCard", "CardAccount").get());
		String id = textOrNull(card.getNode("ID", "PrimaryAccountNumberID").orElse(null));
		if (id == null) {
			return null;
		}
		PaymentCard paymentCard = new PaymentCard(id, textOrNull(card.getNode("CardholderName", "HolderName").orElse(null)));
		Node codeNode = means.getNode("TypeCode", "PaymentMeansCode").orElse(null);
		String code = textOrNull(codeNode);
		if (code != null) {
			paymentCard.setPaymentMeansCode(code);
		}
		Node informationNode = means.getNode("Information").orElse(null); // CII
		if (codeNode != null && "PaymentMeansCode".equals(codeNode.getLocalName())) {
			informationNode = codeNode.getAttributes().getNamedItem("name"); // UBL
		}
		return paymentCard.setPaymentMeansInformation(textOrNull(informationNode));
	}

	// Code and text of UBL bank accounts and direct debits are not read. A card in the same payment means takes theirs,
	// so that both are written together again.
	private static void shareUBLPaymentMeans(Node paymentMeans, PaymentCard card, TradeParty sender) {
		NodeMap means = new NodeMap(paymentMeans);
		List<String> accounts = means.getAllNodes("PayeeFinancialAccount").map(account -> new NodeMap(account).getNode("ID").map(XMLTools::trimOrNull).orElse(null))
			.filter(Objects::nonNull).collect(Collectors.toList());
		if (!sender.getDebitDetails().isEmpty()) {
			DirectDebit debit = sender.getDebitDetails().get(0);
			if (!accounts.isEmpty() || means.getNode("PaymentMandate").isPresent()) {
				card.setPaymentMeansCode(debit.getPaymentMeansCode()).setPaymentMeansInformation(debit.getPaymentMeansInformation());
			}
		} else {
			sender.getBankDetails().stream().filter(bank -> accounts.contains(bank.getIBAN())).findFirst()
				.ifPresent(bank -> card.setPaymentMeansCode(bank.getPaymentMeansCode()).setPaymentMeansInformation(bank.getPaymentMeansInformation()));
		}
	}

	private static String textOrNull(Node node) {
		String text = XMLTools.trimOrNull(node);
		return StringUtils.isBlank(text) ? null : text;
	}

	private static Date parseDate(String issueDateString, String datePattern) {
		Date parsedDate = null;
		if (issueDateString != null) {
			try {
				parsedDate = new SimpleDateFormat(datePattern).parse(issueDateString);
			} catch (ParseException e) {
				LOGGER.warn("Failed to parse date {} with pattern {}", issueDateString, datePattern, e);
			}
		}
		return parsedDate;
	}

	/**
	 * @param date a date from parseDate, i.e. midnight in the default time zone
	 * @return the calendar day
	 */
	private static LocalDate toLocalDate(Date date) {
		return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
	}

	protected Document getDocument() {
		return document;
	}

	protected String extractString(String xpathStr) {
		if (!containsMeta) {
			throw new ZUGFeRDExportException("No suitable data/ZUGFeRD file could be found.");
		}
		final String result;
		try {
			final Document doc = getDocument();
			final XPathFactory xpathFact = XPathFactory.newInstance();
			final XPath xpath = xpathFact.newXPath();
			result = xpath.evaluate(xpathStr, doc);
		} catch (final XPathExpressionException e) {
			LOGGER.error("Failed to evaluate XPath", e);
			throw new ZUGFeRDExportException(e);
		}
		return result;
	}

	/**
	 * @return the standard of the imported file, derived from its root element
	 * @throws Exception if nothing has been parsed yet
	 */
	public EStandard getStandard() throws Exception {
		if (!containsMeta) {
			throw new Exception("Not yet parsed");
		}
		String rootNode = extractString("local-name(/*)");
		if (rootNode.equals("CrossIndustryDocument")) {
			return EStandard.ZUGFERD;
		} else if (rootNode.equals("Invoice")) {
			return EStandard.UBL;
		} else if (rootNode.equals("CreditNote")) {
			return EStandard.UBL_CREDITNOTE;
		} else if (rootNode.equals("CrossIndustryInvoice")) {
			return EStandard.FACTUR_X;
		} else if (rootNode.equals("SCRDMCCBDACIDAMessageStructure")) {
			return EStandard.DELIVER_X;
		} else if (rootNode.equals("SCRDMCCBDACIOMessageStructure")) {
			return EStandard.ORDER_X;
		}

		throw new Exception("ZUGFeRD version could not be determined");

	}

	/**
	 * @return return UTF8 XML (without BOM) of the invoice
	 */
	public String getUTF8() {
		if (rawXML == null) {
			return null;
		}
		if (rawXML.length < 3) {
			return new String(rawXML, StandardCharsets.UTF_8);
		}


		final byte[] bomlessData;

		if (rawXML[0] == (byte) 0xEF && rawXML[1] == (byte) 0xBB && rawXML[2] == (byte) 0xBF) {
			// I don't like BOMs, lets remove it
			bomlessData = new byte[rawXML.length - 3];
			System.arraycopy(rawXML, 3, bomlessData, 0, rawXML.length - 3);
		} else {
			bomlessData = rawXML;
		}

		return new String(bomlessData, StandardCharsets.UTF_8);
	}

	/***
	 *
	 * @return the file attachments embedded in XML (using base64) decoded as byte array,
	 * for PDF embedded files in FX use getFileAttachmentsPDF()
	 * may return empty array
	 * @deprecated use invoice.getAdditionalReferencedDocuments
	 */
	@Deprecated
	public List<FileAttachment> getFileAttachmentsXML() {
		if (importedInvoice.getAdditionalReferencedDocuments() != null) {
			return new ArrayList<>(Arrays.asList(importedInvoice.getAdditionalReferencedDocuments()));
		} else {
			return new ArrayList<>();
		}

	}

	/***
	 * This will parse a XML into a invoice object
	 *
	 * @return the parsed invoice object
	 * @throws XPathExpressionException if internal xpath expressions were wrong
	 * @throws ParseException if the grand total of the parsed invoice could not be replicated with the new invoice
	 */
	public Invoice extractInvoice() throws XPathExpressionException, ParseException {
		Invoice i = new Invoice();
		return extractInto(i);


	}


	/***
	 * sets the XML for the importer to parse
	 * @param XML the UBL or CII
	 */
	public void fromXML(String XML) {
		try {
			containsMeta = true;
			setRawXML(XML.getBytes(StandardCharsets.UTF_8));
		} catch (IOException e) {
			LOGGER.error(e.getMessage(), e);
		}
	}
}
