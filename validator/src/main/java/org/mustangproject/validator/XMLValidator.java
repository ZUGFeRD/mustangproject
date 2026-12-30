package org.mustangproject.validator;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.ParseException;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.transform.stream.StreamSource;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpression;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;

import org.mustangproject.CalculatedInvoice;
import org.mustangproject.XMLTools;
import org.mustangproject.ZUGFeRD.IZUGFeRDExportableItem;
import org.mustangproject.ZUGFeRD.LineCalculator;
import org.mustangproject.ZUGFeRD.Version;
import org.mustangproject.ZUGFeRD.ZUGFeRDInvoiceImporter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import com.helger.schematron.ISchematronResource;
import com.helger.schematron.xslt.SchematronResourceXSLT;

/**
 * Validator for the XML part of a Factur-X/ZUGFeRD or Order-X file, or of a standalone CII or UBL XML file
 * (including XRechnung). Checks XML schema, Schematron rules and, unless disabled, the arithmetics of the invoice.
 */
public class XMLValidator extends Validator {

	/**
	 * Resource directory (below schema/, schematron/ and xslt/) of the current ZUGFeRD/Factur-X version
	 * used to validate ZUGFeRD 2.x/Factur-X documents.
	 */
	protected static final String CURRENT_ZF_VERSION_DIR = "ZF_260";

	private static final Logger LOGGER = LoggerFactory.getLogger(XMLValidator.class.getCanonicalName()); // log output
	// is
	// ignored for the
	// time being

	private static final String ZUGEFERD_1_XSLT = "/xslt/ZUGFeRD_1p0.xslt";
	private static final String EN16931_UBL_SCHEMATRON = "/xslt/en16931schematron/EN16931-UBL-validation.xslt";
	private static final String OX10_COMFORT_XSLT = "/xslt/OX_10/comfort/SCRDMCCBDACIOMessageStructure_100pD20B_COMFORT.xslt";
	private static final String BYTE_ORDER_MARK = "\uFEFF";
	private static final Map<String, String> XRECHNUNG_PROFILES = Map.ofEntries(
		Map.entry("urn:cen.eu:en16931:2017#compliant#urn:xoev-de:kosit:standard:xrechnung_1.2", "12"),
		Map.entry("urn:cen.eu:en16931:2017#compliant#urn:xoev-de:kosit:standard:xrechnung_2.0", "20"),
		Map.entry("urn:cen.eu:en16931:2017#compliant#urn:xoev-de:kosit:standard:xrechnung_2.0#conformant#urn:xoev-de:kosit:extension:xrechnung_2.0", "20"),
		Map.entry("urn:cen.eu:en16931:2017#compliant#urn:xoev-de:kosit:standard:xrechnung_2.1", "21"),
		Map.entry("urn:cen.eu:en16931:2017#compliant#urn:xoev-de:kosit:standard:xrechnung_2.1#conformant#urn:xoev-de:kosit:extension:xrechnung_2.1", "21"),
		Map.entry("urn:cen.eu:en16931:2017#compliant#urn:xoev-de:kosit:standard:xrechnung_2.2", "22"),
		Map.entry("urn:cen.eu:en16931:2017#compliant#urn:xoev-de:kosit:standard:xrechnung_2.2#conformant#urn:xoev-de:kosit:extension:xrechnung_2.2", "22"),
		Map.entry("urn:cen.eu:en16931:2017#compliant#urn:xoev-de:kosit:standard:xrechnung_2.3", "23"),
		Map.entry("urn:cen.eu:en16931:2017#compliant#urn:xoev-de:kosit:standard:xrechnung_2.3#conformant#urn:xoev-de:kosit:extension:xrechnung_2.3", "23"),
		Map.entry("urn:cen.eu:en16931:2017#compliant#urn:xeinkauf.de:kosit:xrechnung_3.0", "30"),
		Map.entry("urn:cen.eu:en16931:2017#compliant#urn:xeinkauf.de:kosit:xrechnung_3.0#conformant#urn:xeinkauf.de:kosit:extension:xrechnung_3.0", "30")
	);

	/** the XML to validate, without a leading byte order mark */
	protected String zfXML = "";
	/** the file the XML has been read from, empty if the content has been set directly */
	protected String filename = "";
	int firedRules;
	int failedRules;
	boolean disableNotices;
	boolean disableArithmeticCheck;
	boolean disableXRechnungXSDValidation;
	private boolean contentSet;

	/**
	 * Creates a validator which reports its results into the given context.
	 *
	 * @param ctx the validation context collecting the results, may be shared with e.g. a PDFValidator
	 */
	public XMLValidator(ValidationContext ctx) {
		super(ctx);
	}

	/***
	 * set source file and, if autoload is enabled, read its content
	 * @param name the absolute filename of an xml file to validate
	 * @throws IrrecoverableValidationError if the file can not be read, so no further validation can take place.
	 * Whether the content is well-formed XML is only checked in {@link #validate()}.
	 */
	@Override
	public void setFilename(String name) throws IrrecoverableValidationError { // from XML Filename
		filename = name;
		// file existence must have been checked before
		if (autoload) {
			try {
				zfXML = new String(XMLTools.removeBOM(Files.readAllBytes(Paths.get(filename))), StandardCharsets.UTF_8);
			} catch (final IOException e) {
				final ValidationResultItem vri = new ValidationResultItem(ESeverity.exception, e.getMessage()).setSection(9)
					.setPart(EPart.fx);
				try (StringWriter sw = new StringWriter();
					 PrintWriter pw = new PrintWriter(sw)) {
					e.printStackTrace(pw);
					vri.setStacktrace(sw.toString());
					context.addResultItem(vri);
				} catch (IOException ex) {
					throw new UncheckedIOException(ex);
				}
			}

		}

	}

	/***
	 * manually set the xml content
	 * @param xml the xml to be checked, a leading UTF-8 byte order mark is removed like in {@link #setFilename(String)} (#190)
	 */
	public void setStringContent(String xml) {
		contentSet = true;
		if (xml != null && xml.startsWith(BYTE_ORDER_MARK)) {
			zfXML = xml.substring(1);
		} else {
			zfXML = xml;
		}
	}

	/**
	 * whether the guideline ID uri1 is the guideline ID uri2 or a refinement of it, i.e. it equals uri2 or
	 * starts with uri2 followed by a fragment introduced by #. Example: urn:cen.eu:en16931:2017#compliant#urn:factur-x.eu:1p0:basic
	 * matches urn:cen.eu:en16931:2017, but not the other way around.
	 *
	 * @param uri1 guideline ID to be checked, usually the one found in the document
	 * @param uri2 known guideline ID to compare with
	 * @return true if uri1 is uri2 or a refinement of it, false if they differ or one of them is null
	 */
	public static boolean matchesURI(String uri1, String uri2) {
		return uri1 != null && uri2 != null && (uri1.equals(uri2) || uri1.startsWith(uri2 + "#"));
	}


	/***
	 * don't report notices in validation report, i.e. skip the XRechnung check which is otherwise run on
	 * BASIC and EN16931 invoices only to report notices
	 */
	public void disableNotices() {
		disableNotices = true;
	}

	/***
	 * don't recalculate the invoice during validation, i.e. skip the arithmetic check and the check of
	 * sub invoice line (GROUP/DETAIL) totals
	 */
	public void disableArithmeticCheck() {
		disableArithmeticCheck = true;
	}


	/***
	 * perform validation: detect format and profile, then check XML schema, Schematron and arithmetics.
	 * The findings are added to the validation context.
	 * @throws IrrecoverableValidationError if a fatal error or an exception is reported, e.g. no XML has been
	 * given, the source file can not be read, the root element is not supported or a Schematron can not be applied
	 */
	@Override
	public void validate() throws IrrecoverableValidationError {
		final long startXMLTime = Calendar.getInstance().getTimeInMillis();
		firedRules = 0;
		failedRules = 0;

		if (!contentSet && filename.isEmpty() && !context.getFilename().isEmpty()) {
			// #967 fall back to the filename set in the ValidationContext, unless content was given
			setFilename(context.getFilename());
		}

		if (zfXML.isEmpty()) {
			final ValidationResultItem res = new ValidationResultItem(ESeverity.exception,
				"XML data not found in " + filename
					+ ": did you specify a pdf or xml file and does the xml file contain an embedded XML file?")
				.setSection(3);
			context.addResultItem(res);

		} else {

			// final ISchematronResource aResSCH =
			// SchematronResourceSCH.fromFile (new File("ZUGFeRD_1p0.scmt"));
			// ... DOES work but is highly deprecated (and rightly so) because
			// it takes 30-40min,

			try {
				ESeverity XrechnungSeverity = ESeverity.notice;
				/***
				 * private static final String VALID_SCHEMATRON = "test-sch/valid01.sch";
				 * private static final String VALID_XMLINSTANCE = "test-xml/valid01.xml";
				 *
				 * @Test public void testWriteValid () throws Exception { final Document aDoc =
				 *       SchematronResourceSCH.fromClassPath (VALID_SCHEMATRON)
				 *       .applySchematronValidation (new ClassPathResource (VALID_XMLINSTANCE));
				 *
				 */

				final DocumentBuilder db = XMLTools.getDocumentBuilder(true);
				final InputSource is = new InputSource(new StringReader(zfXML));
				final Document doc = db.parse(is);

				final Element root = doc.getDocumentElement();

				final NodeList ndList;

				// rootNode = document.getDocumentElement();
				// ApplicableSupplyChainTradeSettlement

				// Create XPathFactory object
				final XPathFactory xpathFactory = XPathFactory.newInstance();

				// Create XPath object
				final XPath xpath = xpathFactory.newXPath();
				final XPathExpression expr = xpath.compile(
					"(//*[local-name()=\"GuidelineSpecifiedDocumentContextParameter\"]/*[local-name()=\"ID\"])/text()|//*[local-name()=\"CustomizationID\"]/text()");
				// evaluate expression result on XML document
				ndList = (NodeList) expr.evaluate(doc, XPathConstants.NODESET);

				for (int bookingIndex = 0; bookingIndex < ndList.getLength(); bookingIndex++) {
					final Node booking = ndList.item(bookingIndex);
					// if there is a attribute in the tag number:value
					// urn:ferd:CrossIndustryDocument:invoice:1p0:extended
					// setForeignReference(booking.getTextContent());

					context.setProfile(booking.getNodeValue());
				}
				boolean isOrderX = false;
				boolean isMiniumum = false;
				boolean isBasic = false;
				boolean isBasicWithoutLines = false;
				boolean isEN16931 = false;
				boolean isExtended = false;
				boolean isExtendedFR = false;
				boolean isXRechnung = false;
				String xrechnungVersion = null;
				String currentXPZ12VersionDir = "XP_Z12_014";
				int mainSchematronSectionErrorTypeCode = 4;
				String xsltFilename = null;
				boolean runFrenchCiiSchematron = false;
				// urn:ferd:CrossIndustryDocument:invoice:1p0:extended,
				// urn:ferd:CrossIndustryDocument:invoice:1p0:comfort,
				// urn:ferd:CrossIndustryDocument:invoice:1p0:basic,

				// urn:cen.eu:en16931:2017
				// urn:cen.eu:en16931:2017:compliant:factur-x.eu:1p0:basic
				String rootLocalName = root.getLocalName();
				String contextProfile = context.getProfile();
				if ("SCRDMCCBDACIOMessageStructure".equalsIgnoreCase(rootLocalName)) {
					context.setGeneration("1");
					context.setFormat("CII");
					isOrderX = true;
					isBasic = contextProfile.contains("basic");
					isEN16931 = contextProfile.contains("comfort");
					validateSchema(zfXML.getBytes(StandardCharsets.UTF_8), "OX_10/comfort/SCRDMCCBDACIOMessageStructure_100pD20B.xsd", 99, EPart.ox);
					xsltFilename = XMLValidator.OX10_COMFORT_XSLT;

				} else if (root.getLocalName().equalsIgnoreCase("CrossIndustryInvoice")) { // ZUGFeRD 2.0 or Factur-X
					context.setGeneration("2");
					context.setFormat("CII");
					final String sellerCountry = getXPathString(doc,
						"//*[local-name() = 'CrossIndustryInvoice']//*[local-name() = 'SupplyChainTradeTransaction']//*[local-name() = 'ApplicableHeaderTradeAgreement']//*[local-name() = 'SellerTradeParty']//*[local-name() = 'PostalTradeAddress']/*[local-name() = 'CountryID']/text()");
					final String buyerCountry = getXPathString(doc,
						"//*[local-name() = 'CrossIndustryInvoice']//*[local-name() = 'SupplyChainTradeTransaction']//*[local-name() = 'ApplicableHeaderTradeAgreement']//*[local-name() = 'BuyerTradeParty']//*[local-name() = 'PostalTradeAddress']/*[local-name() = 'CountryID']/text()");
					runFrenchCiiSchematron = "FR".equalsIgnoreCase(sellerCountry) && "FR".equalsIgnoreCase(buyerCountry);

					isMiniumum = contextProfile.contains("minimum");
					isBasic = contextProfile.contains("basic");
					isBasicWithoutLines = contextProfile.contains("basicwl");
					if (isBasicWithoutLines) {
						isBasic = false; // basicwl also contains the string basic...
					}
					isEN16931 = Arrays.asList(
							"urn:cen.eu:en16931:2017:compliant:factur-x.eu:1p0:en16931",
							"urn:cen.eu:en16931:2017"
						)
						.stream()
						.anyMatch(profile -> matchesURI(contextProfile, profile));

					isExtended = contextProfile.contains("extended");
					isExtendedFR = contextProfile.contains("extended-ctc-fr");
					isXRechnung = isXRechnungProfile(contextProfile);
					if (isXRechnung) {
						xrechnungVersion = XRECHNUNG_PROFILES.get(contextProfile);
					}

					if (isExtended || isXRechnung) {
						isEN16931 = false; // the uri for extended is urn:cen.eu:en16931:2017#conformant#urn:zugferd.de:2p0:extended and thus contains en16931...
					}
					if (isMiniumum) {
						LOGGER.debug("is Minimum");
						validateSchema(zfXML.getBytes(StandardCharsets.UTF_8), CURRENT_ZF_VERSION_DIR + "/MINIMUM/Factur-X_MINIMUM.xsd", 18, EPart.fx);
						xsltFilename = "/xslt/" + CURRENT_ZF_VERSION_DIR + "/FACTUR-X_MINIMUM.xslt";
					} else if (isBasicWithoutLines) {
						LOGGER.debug("is Basic/WL");
						validateSchema(zfXML.getBytes(StandardCharsets.UTF_8), CURRENT_ZF_VERSION_DIR + "/BASIC-WL/Factur-X_BASICWL.xsd", 18, EPart.fx);
						xsltFilename = "/xslt/" + CURRENT_ZF_VERSION_DIR + "/FACTUR-X_BASIC-WL.xslt";
					} else if (isBasic) {
						LOGGER.debug("is Basic");
						validateSchema(zfXML.getBytes(StandardCharsets.UTF_8), CURRENT_ZF_VERSION_DIR + "/BASIC/Factur-X_BASIC.xsd", 18, EPart.fx);
						xsltFilename = "/xslt/" + CURRENT_ZF_VERSION_DIR + "/FACTUR-X_BASIC.xslt";
					} else if (isEN16931) {
						LOGGER.debug("is EN16931");
						validateSchema(zfXML.getBytes(StandardCharsets.UTF_8), CURRENT_ZF_VERSION_DIR + "/EN16931/Factur-X_EN16931.xsd", 18, EPart.fx);
						xsltFilename = "/xslt/" + CURRENT_ZF_VERSION_DIR + "/FACTUR-X_EN16931.xslt";
					} else if (isXRechnung) {
						LOGGER.debug("is XRechnung");
						/*
							the validation against the XRechnung Schematron will happen below but a
							XRechnung is a EN16931 subset so the validation vis a vis FACTUR-X_EN16931.xslt=schematron also has to pass
						*/
						if (!disableXRechnungXSDValidation) {
							validateSchema(zfXML.getBytes(StandardCharsets.UTF_8), CURRENT_ZF_VERSION_DIR + "/EN16931/Factur-X_EN16931.xsd", 18, EPart.fx);
						}
						XrechnungSeverity = ESeverity.error;
					} else if (isExtended) {
						LOGGER.debug("is EXTENDED");
						validateSchema(zfXML.getBytes(StandardCharsets.UTF_8), CURRENT_ZF_VERSION_DIR + "/EXTENDED/Factur-X_EXTENDED.xsd", 18, EPart.fx);
						if (isExtendedFR) {
							xsltFilename = "/xslt/" + currentXPZ12VersionDir + "/EXTENDED-CTC-FR-CII_V1.4.04.xslt";
						} else {
							xsltFilename = "/xslt/" + CURRENT_ZF_VERSION_DIR + "/FACTUR-X_EXTENDED.xslt";
						}
					}

					// takes around 10 Seconds. //
					// http://www.bentoweb.org/refs/TCDL2.0/tsdtf_schematron.html // explains that
					// this xslt can be created using sth like
					// saxon java net.sf.saxon.Transform -o tcdl2.0.tsdtf.sch.tmp.xsl -s
					// tcdl2.0.tsdtf.sch iso_svrl.xsl

				} else if ("Invoice".equalsIgnoreCase(rootLocalName) || rootLocalName.equalsIgnoreCase("CreditNote")) {
					context.setGeneration("2");
					context.setFormat("UBL");
					isXRechnung = isXRechnungProfile(contextProfile);
					// UBL
					LOGGER.debug("UBL");
					validateSchema(zfXML.getBytes(StandardCharsets.UTF_8), "UBL_21/maindoc/UBL-" + rootLocalName + "-2.1.xsd", 18, EPart.fx);
					xsltFilename = XMLValidator.EN16931_UBL_SCHEMATRON;

					mainSchematronSectionErrorTypeCode = 24;

					if (isXRechnung) {
						xrechnungVersion = XRECHNUNG_PROFILES.get(contextProfile);
						if (xrechnungVersion == null) {
							addUnsupportedProfileResultItem();
						} else {
							validateSchematron(zfXML, xsltFilename, 24, ESeverity.error);
							/*
							the validation against the XRechnung Schematron will happen below but a
							XRechnung is a EN16931 subset so the validation vis a vis FACTUR-X_EN16931.xslt=schematron also has to pass
							* */
							LOGGER.debug("is XRechnung v{}", xrechnungVersion);
							// from XRechnung 3 on the published XSLT (.xsl) is used, older versions are compiled from the schematron (.xslt)
							xsltFilename = getXRechnungXslt(xrechnungVersion, "UBL");
							XrechnungSeverity = ESeverity.error;
							mainSchematronSectionErrorTypeCode = 27;
						}
					}

				} else if ("CrossIndustryDocument".equalsIgnoreCase(rootLocalName)) { // ZUGFeRD 1.0
					context.setGeneration("1");
					context.setFormat("CII");
					//
					List<String> validZF1Profiles = Arrays.asList(
						"urn:ferd:CrossIndustryDocument:invoice:1p0:basic",
						"urn:ferd:CrossIndustryDocument:invoice:1p0:comfort",
						"urn:ferd:CrossIndustryDocument:invoice:1p0:extended"
					);
					if (validZF1Profiles.stream().noneMatch(profile -> matchesURI(contextProfile, profile))) {
						addUnsupportedProfileResultItem();
					}
					validateSchema(zfXML.getBytes(StandardCharsets.UTF_8), "ZF_10/ZUGFeRD1p0.xsd", 18, EPart.fx);

					xsltFilename = XMLValidator.ZUGEFERD_1_XSLT;
				} else { // unknown document root
					context.addResultItem(new ValidationResultItem(ESeverity.fatal, "Unsupported root element")
						.setSection(3).setPart(EPart.fx));
				}
				if ("CII".equals(context.getFormat())) {

					if ("2".equals(context.getGeneration())) {
						List<String> validZF2Profiles = Arrays.asList(
							"urn:factur-x.eu:1p0:minimum",
							"urn:zugferd.de:2p0:minimum",
							"urn:factur-x.eu:1p0:basicwl",
							"urn:zugferd.de:2p0:basicwl",
							"urn:cen.eu:en16931:2017#compliant#urn:factur-x.eu:1p0:basic",
							"urn:cen.eu:en16931:2017#compliant#urn:zugferd.de:2p0:basic",
							"urn:cen.eu:en16931:2017",
							"urn:cen.eu:en16931:2017#conformant#urn:factur-x.eu:1p0:extended",
							"urn:cen.eu:en16931:2017#conformant#urn:zugferd.de:2p0:extended"
						);
						if (isXRechnung) {
							if (xrechnungVersion == null) {
								addUnsupportedProfileResultItem();
							}
						} else if (validZF2Profiles.stream().noneMatch(profile -> matchesURI(contextProfile, profile))) {
							addUnsupportedProfileResultItem();
						}
					} else /** v1 */ {
						if (isOrderX) {
							//order-x 1.0
							if (Arrays.asList(
								"urn:order-x.eu:1p0:basic",
								"urn:order-x.eu:1p0:comfort",
								"urn:order-x.eu:1p0:extended"
							).stream().noneMatch(profile -> matchesURI(contextProfile, profile))) {
								addUnsupportedProfileResultItem();
							}

						} else if (Arrays.asList(
							"urn:ferd:CrossIndustryDocument:invoice:1p0:basic",
							"urn:ferd:CrossIndustryDocument:invoice:1p0:comfort",
							"urn:ferd:CrossIndustryDocument:invoice:1p0:extended"
						).stream().noneMatch(profile -> matchesURI(contextProfile, profile))) {
							//zf 1.0
							addUnsupportedProfileResultItem();
						}
					}
				} else {
					// no CII -> has to be UBL
					if (context.hasPDF()) {
						final ValidationResultItem vri = new ValidationResultItem(ESeverity.error, "Factur-X/ZUGFeRD and Order-X are always strictly CII only, no UBL allowed.").setSection(17)
							.setPart(EPart.fx);
						context.addResultItem(vri);

					}
				}

				if (xsltFilename != null) {
					// main schematron validation
					validateSchematron(zfXML, xsltFilename, mainSchematronSectionErrorTypeCode, ESeverity.error);

					if (isExtendedFR && runFrenchCiiSchematron) {
						String xsltFRFilename = "/xslt/" + currentXPZ12VersionDir + "/BR-FR-Flux2-Schematron-CII_V1.4.04.xslt";
						validateSchematron(zfXML, xsltFRFilename, mainSchematronSectionErrorTypeCode, ESeverity.error);
					}

				}

				if ("CII".equals(context.getFormat()) && ("2".equals(context.getGeneration()))) {

					if (isXRechnung || isBasic || isEN16931) {
						validateSchematron(zfXML, "/xslt/en16931schematron/EN16931-CII-validation.xslt", 24, ESeverity.error);
						//potentially (basic or EN) or definitely validate against XR
						if ((!isXRechnung || xrechnungVersion != null) && (!disableNotices || XrechnungSeverity != ESeverity.notice)) {
							validateXR(zfXML, XrechnungSeverity);
						}
					}
				}
				if (!disableArithmeticCheck) {
					checkArithmetics(context);
				}


			} catch (final IrrecoverableValidationError er) {
				throw er;
			} catch (final Exception e) {
				final ValidationResultItem vri = new ValidationResultItem(ESeverity.exception, e.getMessage()).setSection(22).setPart(EPart.fx);
				final StringWriter sw = new StringWriter();
				final PrintWriter pw = new PrintWriter(sw);
				e.printStackTrace(pw);
				vri.setStacktrace(sw.toString());
				context.addResultItem(vri);
			}

		}
		final long endTime = Calendar.getInstance().getTimeInMillis();

		context.addCustomXML(getInfoXml(endTime, startXMLTime));
	}

	/** reports the profile found in the document as unsupported (section 25) */
	private void addUnsupportedProfileResultItem() throws IrrecoverableValidationError {
		context.addResultItem(new ValidationResultItem(ESeverity.error, "Unsupported profile type " + context.getProfile())
			.setSection(25).setPart(EPart.fx));
	}

	/**
	 * @param endTime end of the validation in ms
	 * @param startXMLTime start of the validation in ms
	 * @return the info element of the validation report: generation, profile, validator version, rule counts and duration
	 */
	private String getInfoXml(long endTime, long startXMLTime) {
		String generation = context.getGeneration() != null ? context.getGeneration() : "invalid";
		String profile = context.getProfile() != null ? XMLTools.encodeXML(context.getProfile()) : "invalid";
		String validatorVersion = Version.VERSION;
		long duration = endTime - startXMLTime;

		return String.format(
			"<info>" +
				"<version>%s</version>" +
				"<profile>%s</profile>" +
				"<validator version=\"%s\"></validator>" +
				"<rules><fired>%d</fired><failed>%d</failed></rules>" +
				"<duration unit=\"ms\">%d</duration>" +
				"</info>",
			generation, profile, validatorVersion, firedRules, failedRules, duration
		);
	}

	/**
	 * imports the invoice and recalculates it, arithmetic problems and inconsistent sub invoice line totals
	 * are reported as warnings (section 10)
	 * @param context the context to report into
	 */
	private void checkArithmetics(ValidationContext context) {
		ZUGFeRDInvoiceImporter zi = new ZUGFeRDInvoiceImporter();
		try {
			zi.fromXML(zfXML);
			CalculatedInvoice ci = new CalculatedInvoice();
			zi.extractInto(ci);

			// check sub invoice line hierarchy if present
			checkSubInvoiceLineHierarchy(ci, context);
		} catch ( ArithmeticException e) {
			try {
				context.addResultItem(new ValidationResultItem(ESeverity.warning, "Arithmetical issue:" + e.getMessage()).setSection(10));
			} catch (IrrecoverableValidationError ie) {
				LOGGER.error(ie.getMessage(), ie);
			}
		} catch (ParseException | XPathExpressionException e) {
			LOGGER.error(e.getMessage(), e);
		}
	}

	/***
	 * validates that GROUP line totals match the sum of their direct DETAIL and GROUP child lines,
	 * mismatches are reported as warnings (section 10)
	 * @param invoice the recalculated invoice
	 * @param context the context to report into
	 */
	private void checkSubInvoiceLineHierarchy(CalculatedInvoice invoice, ValidationContext context) {
		IZUGFeRDExportableItem[] items = invoice.getZFItems();
		if (items == null || items.length == 0) {
			return;
		}

		// check if we have any sub invoice lines at all
		boolean hasSubInvoiceLines = false;
		for (IZUGFeRDExportableItem item : items) {
			if (item.getLineStatusReasonCode() != null) {
				hasSubInvoiceLines = true;
				break;
			}
		}
		if (!hasSubInvoiceLines) {
			return;
		}

		// build a map of line ID to item for quick lookup
		HashMap<String, IZUGFeRDExportableItem> itemMap = new HashMap<>();
		for (IZUGFeRDExportableItem item : items) {
			if (item.getId() != null) {
				itemMap.put(item.getId(), item);
			}
		}

		// for each GROUP line, sum up the DETAIL children and compare
		for (IZUGFeRDExportableItem item : items) {
			if ("GROUP".equals(item.getLineStatusReasonCode())) {
				String groupId = item.getId();
				if (groupId == null) {
					continue;
				}

				// sum up direct DETAIL children
				BigDecimal childSum = BigDecimal.ZERO;
				for (IZUGFeRDExportableItem child : items) {
					if (groupId.equals(child.getParentLineID()) && "DETAIL".equals(child.getLineStatusReasonCode())) {
						LineCalculator lc = child.getCalculation();
						childSum = childSum.add(lc.getItemTotalNetAmount());
					}
				}

				// also sum up nested GROUP children (their totals should already include their DETAIL children)
				for (IZUGFeRDExportableItem child : items) {
					if (groupId.equals(child.getParentLineID()) && "GROUP".equals(child.getLineStatusReasonCode())) {
						LineCalculator lc = child.getCalculation();
						childSum = childSum.add(lc.getItemTotalNetAmount());
					}
				}

				// compare with GROUP total
				LineCalculator groupLc = item.getCalculation();
				BigDecimal groupTotal = groupLc.getItemTotalNetAmount();
				if (childSum.compareTo(groupTotal) != 0) {
					try {
						context.addResultItem(new ValidationResultItem(ESeverity.warning,
							"Sub invoice line hierarchy mismatch: GROUP line " + groupId +
							" has total " + groupTotal + " but sum of child lines is " + childSum)
							.setSection(10));
					} catch (IrrecoverableValidationError ie) {
						LOGGER.error(ie.getMessage(), ie);
					}
				}
			}
		}
	}

	/** gets the String result of a xpath expression
	 * @param doc the document to evaluate
	 * @param expression the XPath expression
	 * @return the trimmed string value of the expression, empty if there is none
	 * @throws IrrecoverableValidationError if the expression is invalid
	 */
	private String getXPathString(Document doc, String expression) throws IrrecoverableValidationError {
		try {
			XPath xpath = XPathFactory.newInstance().newXPath();
			String value = (String) xpath.compile(expression).evaluate(doc, XPathConstants.STRING);
			return value == null ? "" : value.trim();
		} catch (XPathExpressionException e) {
			throw new IrrecoverableValidationError(e.getMessage());
		}
	}

	/**
	 * validate a CII XML against the XRechnung Schematron. If the document declares a known XRechnung
	 * guideline ID (1.2, 2.0 to 2.3, or 3.0, including extensions), the matching XRechnung Schematron
	 * is used. Unknown XRechnung guideline IDs are reported as unsupported profiles instead of falling
	 * back to XRechnung 3. Non-XRechnung invoices (e.g. EN16931 or BASIC checked for notices) are
	 * checked against XRechnung 3.
	 * @param xml the CII xml to be checked
	 * @param errorImpact the severity of the findings, see {@link #validateSchematron(String, String, int, ESeverity)}:
	 *                    notice for e.g. EN16931 invoices which only should be hinted at XRechnung issues
	 * @throws IrrecoverableValidationError if anything happened that prevents further checks
	 */
	public void validateXR(String xml, ESeverity errorImpact) throws IrrecoverableValidationError {
		String profile = context.getProfile();
		if (profile == null) {
			profile = extractProfileFromXml(xml);
			if (profile != null) {
				context.setProfile(profile);
			}
		}
		if (isXRechnungProfile(profile)) {
			String xrVersion = XRECHNUNG_PROFILES.get(profile);
			if (xrVersion == null) {
				addUnsupportedProfileResultItem();
				return;
			}
			validateSchematron(xml, getXRechnungXslt(xrVersion, "CII"), 27, errorImpact);
		} else { // This is the default check which is also run on en16931 files to generate notices.
			validateSchematron(xml, getXRechnungXslt("30", "CII"), 27, errorImpact);
		}
	}

	private static boolean isXRechnungProfile(String profile) {
		return profile != null && profile.toLowerCase(Locale.ROOT).contains("xrechnung");
	}

	private static String getXRechnungXslt(String xrVersion, String syntax) {
		String ext = "30".equals(xrVersion) ? ".xsl" : ".xslt";
		return "/xslt/XR_" + xrVersion + "/XRechnung-" + syntax + "-validation" + ext;
	}

	private static String extractProfileFromXml(String xml) {
		try {
			DocumentBuilder db = XMLTools.getDocumentBuilder(true);
			Document doc = db.parse(new InputSource(new StringReader(xml)));
			XPath xpath = XPathFactory.newInstance().newXPath();
			XPathExpression expr = xpath.compile(
				"(//*[local-name()=\"GuidelineSpecifiedDocumentContextParameter\"]/*[local-name()=\"ID\"])/text()|//*[local-name()=\"CustomizationID\"]/text()");
			NodeList ndList = (NodeList) expr.evaluate(doc, XPathConstants.NODESET);
			String profile = null;
			for (int i = 0; i < ndList.getLength(); i++) {
				profile = ndList.item(i).getNodeValue();
			}
			return profile == null ? null : profile.trim();
		} catch (Exception e) {
			LOGGER.debug("Could not extract guideline profile from XML", e);
			return null;
		}
	}


	/***
	 * validate using an XSLT file compiled from a Schematron, either in the build preparation of this software
	 * or as published (e.g. XRechnung 3). Failed asserts and flagged successful reports are added to the context.
	 * @param xml the xml to be checked
	 * @param xsltFilename the classpath resource name of the XSLT file
	 * @param section the error type code (section) of the reported findings
	 * @param defaultSeverity notice to report all findings as notices only, otherwise the severity follows the
	 *                        SVRL flag of the finding: warning becomes warning, information becomes notice,
	 *                        anything else (including no flag) becomes error
	 * @throws IrrecoverableValidationError if the Schematron can not be applied or produces no report
	 * @throws IllegalArgumentException if the XSLT file is not a valid Schematron
	 */
	public void validateSchematron(String xml, String xsltFilename, int section, ESeverity defaultSeverity) throws IrrecoverableValidationError {
		int firedRulesThisRun = 0;
		ISchematronResource aResSCH = null;
		aResSCH = SchematronResourceXSLT.fromClassPath(xsltFilename);

		if (aResSCH != null) {
			if (!aResSCH.isValidSchematron()) {
				throw new IllegalArgumentException(xsltFilename + " is invalid Schematron!");
			}

			// Use the SVRL DOM directly: reading it into SchematronOutputType validates it against the SVRL XSD of
			// ph-schematron, which rejects the svrl:metadata written by SchXslt compiled stylesheets such as XRechnung 3.
			Document SVRLReport;
			try {
				SVRLReport = aResSCH.applySchematronValidation(new StreamSource(new StringReader(xml)));
			} catch (final Exception e) {
				// report it, otherwise the XML would still count as valid
				context.addResultItem(new ValidationResultItem(ESeverity.exception, e.getMessage()).setSection(section)
						.setPart(EPart.fx));
				throw new IrrecoverableValidationError(e.getMessage());
			}
			if (SVRLReport == null) {
				String message = xsltFilename + " did not produce a validation report";
				context.addResultItem(new ValidationResultItem(ESeverity.exception, message).setSection(section)
						.setPart(EPart.fx));
				throw new IrrecoverableValidationError(message);
			}
			XPath xPath = XPathFactory.newInstance().newXPath();
			// Failed assertions and successful reports are both findings. Their SVRL
			// flag decides the severity, so a flagged warning or information never
			// invalidates the document.
			String expression = "//*[local-name() = 'failed-assert' or local-name() = 'successful-report']";
			NodeList failedAsserts = null;
			try {
				failedAsserts = (NodeList) xPath.compile(expression).evaluate(SVRLReport, XPathConstants.NODESET);

				if (failedAsserts.getLength() > 0) {

					for (int nodeIndex = 0; nodeIndex < failedAsserts.getLength(); nodeIndex++) {
						//nodes.item(i).getTextContent())) {
						Node currentFailNode = failedAsserts.item(nodeIndex);
						boolean successfulReport = "successful-report".equals(localName(currentFailNode));
						Node failNode = currentFailNode.getAttributes().getNamedItem("flag");
						String failVal = failNode == null ? null : failNode.getNodeValue();
						if (successfulReport && failVal == null) {
							// Older embedded stylesheets (e.g. ZUGFeRD 1.0 and 2.0) emit unflagged
							// reports for components not used in a profile; they were never findings.
							continue;
						}
						// Each finding carries only its own metadata.
						String thisFailText = "";
						String thisFailID = "";
						String thisFailIDStr = "";
						String thisFailTest = "";
						String thisFailLocation = "";
						if (currentFailNode.getAttributes().getNamedItem("id") != null) {
							thisFailID = currentFailNode.getAttributes().getNamedItem("id").getNodeValue();
							thisFailIDStr = "[ID " + thisFailID + "] ";
						}
						if (currentFailNode.getAttributes().getNamedItem("test") != null) {
							thisFailTest = currentFailNode.getAttributes().getNamedItem("test").getNodeValue();
						}
						if (currentFailNode.getAttributes().getNamedItem("location") != null) {
							thisFailLocation = currentFailNode.getAttributes().getNamedItem("location").getNodeValue();
						}

						ESeverity severity;
						if (defaultSeverity == ESeverity.notice) {
							severity = defaultSeverity;
						} else if ("warning".equals(failVal)) {
							// the XR issues warnings with flag=warning
							severity = ESeverity.warning;
						} else if ("information".equals(failVal)) {
							severity = ESeverity.notice;
						} else {
							// fatal, error, and a missing assertion flag invalidate the document;
							// ESeverity.fatal would abort the validation instead
							severity = ESeverity.error;
						}

						NodeList failChilds = currentFailNode.getChildNodes();
						for (int failChildIndex = 0; failChildIndex < failChilds.getLength(); failChildIndex++) {
							if (failChilds.item(failChildIndex).getLocalName() != null) {

								if (failChilds.item(failChildIndex).getLocalName().equals("text")) {
									//	if (itemChilds.item(failChildIndex).getAttributes().getNamedItem("schemeID") != null) {
									thisFailText = failChilds.item(failChildIndex).getTextContent();

								}
							}
						}

						LOGGER.info(successfulReport ? "SuccessfulReport {}" : "FailedAssert {}", thisFailText);

						context.addResultItem(new ValidationResultItem(severity, thisFailText + " (" + thisFailIDStr + "from " + xsltFilename + ")")
								.setLocation(thisFailLocation).setCriterion(thisFailTest).setSection(section).setID(thisFailID)
								.setPart(EPart.fx));
						failedRules++;

					}

				}

			} catch (XPathExpressionException e) {
				LOGGER.error(e.getMessage(), e);
			}
			expression = "//*[local-name() = 'fired-rule']";
			NodeList firedAsserts = null;
			try {
				firedAsserts = (NodeList) xPath.compile(expression).evaluate(SVRLReport, XPathConstants.NODESET);
				firedRulesThisRun = firedAsserts.getLength();
				firedRules += firedRulesThisRun;
			} catch (XPathExpressionException e) {
				LOGGER.error(e.getMessage(), e);
			}
		}
		/*	int activePatterns=0;
			expression = "//*[local-name() = 'active-pattern']";
			 firedAsserts = null;
			try {
				firedAsserts = (NodeList) xPath.compile(expression).evaluate(SVRLReport, XPathConstants.NODESET);
				activePatterns = firedAsserts.getLength();
			} catch (XPathExpressionException e) {
				LOGGER.error(e.getMessage(), e);
			}*/


		if (firedRulesThisRun == 0) {
			context.addResultItem(new ValidationResultItem(ESeverity.error, "No rules matched, XML too minimal?").setSection(26)
					.setPart(EPart.fx));

		}
		//  for (String currentString : sout.getText()) {
		// schematronValidationString += "<output>" + currentString + "</output>";
		// }

		// schematronValidationString += new SVRLMarshaller ().getAsString (sout);
		// returns the complete SVRL

	}


	/** gets the name of the node without namespace prefix
	 * @param node a DOM node
	 * @return the local name of the node, also if the DOM was built without namespace awareness
	 */
	private static String localName(Node node) {
		if (node.getLocalName() != null) {
			return node.getLocalName();
		}
		String name = node.getNodeName();
		return name.substring(name.indexOf(':') + 1);
	}

	/**
	 * @return the number of fired Schematron rules of all Schematron runs of the last validation
	 */
	public int getFiredRules() {
		return firedRules;
	}

	/**
	 * @return the number of findings of all Schematron runs of the last validation
	 */
	public int getFailedRules() {
		return failedRules;
	}

}
