package org.mustangproject;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;

import org.mustangproject.ZUGFeRD.IDesignatedProductClassification;
import org.mustangproject.ZUGFeRD.IProductCharacteristicType;
import org.mustangproject.ZUGFeRD.ITradeProductInstanceType;
import org.mustangproject.ZUGFeRD.IZUGFeRDExportableProduct;
import org.mustangproject.util.NodeMap;
import org.mustangproject.util.StringUtils;
import org.w3c.dom.Node;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonSetter;

/***
 * describes a product, good or service used in an invoice item line
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class Product implements IZUGFeRDExportableProduct {
	private static final HashMap<String, HashMap<String, String>> unitAbbrevs = new HashMap<>();

	/**
	 * product instance, i.e. batch and serial number of a product
	 */
	public static class TradeProductInstanceType implements ITradeProductInstanceType {
		private SchemedID batchID;
		private SchemedID supplierAssignedSerialID;

		/**
		 * @return the batchID
		 */
		@Override
		public SchemedID getBatchID() {
			return batchID;
		}

		/**
		 * @param batchID the batchID to set
		 */
		public TradeProductInstanceType setBatchID(SchemedID batchID) {
			this.batchID = batchID;
			return this;
		}

		/**
		 * @return the supplierAssignedSerialID
		 */
		@Override
		public SchemedID getSupplierAssignedSerialID() {
			return supplierAssignedSerialID;
		}

		/**
		 * @param supplierAssignedSerialID the supplierAssignedSerialID to set
		 */
		public TradeProductInstanceType setSupplierAssignedSerialID(SchemedID supplierAssignedSerialID) {
			this.supplierAssignedSerialID = supplierAssignedSerialID;
			return this;
		}
	}

	protected String unit, name, sellerAssignedID, buyerAssignedID, industryAssignedID;
	protected String description;
	protected String taxExemptionReason;
	protected String taxExemptionReasonCode;
	protected String taxCategoryCode;
	protected BigDecimal vatPercent;
	protected boolean isReverseCharge;
	protected boolean isIntraCommunitySupply;
	protected SchemedID globalId;
	protected String countryOfOrigin;
	protected ArrayList<Charge> charges = new ArrayList<>();
	protected ArrayList<Allowance> allowances = new ArrayList<>();
	protected HashMap<String, ProductCharacteristicType> attributes = new HashMap<>();
	protected List<IDesignatedProductClassification> classifications = new ArrayList<>();
	protected List<TradeProductInstanceType> individualTradeProductInstances = new ArrayList<>();

	/***
	 * default constructor
	 * @param name product short name
	 * @param description product long name
	 * @param unit a two/three letter UN/ECE rec 20 unit code, e.g. "C62" for piece
	 * @param VATPercent product vat rate
	 */
	public Product(String name, String description, String unit, BigDecimal VATPercent) {
		this.unit = unit;
		this.name = name;
		this.description = description;
		this.vatPercent = VATPercent;
	}

	/***
	 * special constructor for parent items without VAT (because of child items with diverging VAT)
	 * @param name product short name
	 * @param description product long name
	 * @param unit a two/three letter UN/ECE rec 20 unit code, e.g. "C62" for piece
	 */
	public Product(String name, String description, String unit) {
		this.unit = unit;
		this.name = name;
		this.description = description;
	}

	/**
	 * create a product from the XML of an imported CII or UBL invoice
	 * @param node the product (e.g. ram:SpecifiedTradeProduct) node
	 */
	public Product(Node node) {
		NodeMap nodeMap = new NodeMap(node);

		nodeMap.getNode("GlobalID").ifPresent(idNode -> {
			if (idNode.hasAttributes()
				&& idNode.getAttributes().getNamedItem("schemeID") != null) {
				globalId = new SchemedID()
					.setScheme(idNode.getAttributes().getNamedItem("schemeID").getNodeValue())
					.setId(idNode.getTextContent());
			}
		});


		nodeMap.getAsString("SellerAssignedID").ifPresent(this::setSellerAssignedID);
		nodeMap.getAsString("BuyerAssignedID").ifPresent(this::setBuyerAssignedID);
		nodeMap.getAsString("Name").ifPresent(this::setName);
		nodeMap.getAsString("Description").ifPresent(this::setDescription);


		nodeMap.getAllNodes("ApplicableProductCharacteristic").map(NodeMap::new).forEach(apcNodes -> { // ApplicableProductCharacteristic is 0 .. unbounded
			Optional<Node> typeCodeNode = apcNodes.getNode("TypeCode");
			String desc = apcNodes.getAsStringOrNull("Description");
			Optional<Node> valueMeasureNode = apcNodes.getNode("ValueMeasure");
			String value = apcNodes.getAsStringOrNull("Value");
			if (desc != null) { // key value of the map
				if (attributes == null) {
					attributes = new HashMap<>();
				}
				ProductCharacteristicType characteristic = new ProductCharacteristicType();
				if (typeCodeNode.isPresent()) {
					ClassCode typeCode = new ClassCode(typeCodeNode.get().getTextContent());
					if (typeCodeNode.get().hasAttributes()) {
						if (typeCodeNode.get().getAttributes().getNamedItem("listID") != null) {
							typeCode.setListID(typeCodeNode.get().getAttributes().getNamedItem("listID").getNodeValue());
						}
						if (typeCodeNode.get().getAttributes().getNamedItem("listVersionID") != null) {
							typeCode.setListVersionID(typeCodeNode.get().getAttributes().getNamedItem("listVersionID").getNodeValue());
						}
					}
					characteristic.setTypeCode(typeCode);
				}
				characteristic.setDescription(desc);
				if (valueMeasureNode.isPresent()) {
					characteristic.setValueMeasure(new BigDecimal(valueMeasureNode.get().getTextContent()));
					if (valueMeasureNode.get().getAttributes().getNamedItem("unitCode") != null) {
						characteristic.setUnitCode(valueMeasureNode.get().getAttributes().getNamedItem("unitCode").getNodeValue());
					}
				}
				if (StringUtils.isNotBlank(value)) {
					characteristic.setValue(value);
				}
				attributes.put(desc, characteristic);
			}
		});

		nodeMap.getAllNodes("IndividualTradeProductInstance").map(NodeMap::new).forEach(apcNodes -> { // IndividualTradeProductInstance is 0 .. unbounded
			SchemedID batch = null;
			Optional<Node> batchNode = apcNodes.getNode("BatchID");
			if (batchNode.isPresent()) {
				batch = new SchemedID();
				batch.setId(batchNode.get().getTextContent());
				if (batchNode.get().hasAttributes() && batchNode.get().getAttributes().getNamedItem("schemeID") != null) {
					batch.setScheme(batchNode.get().getAttributes().getNamedItem("schemeID").getNodeValue());
				}
			}

			SchemedID serial = null;
			Optional<Node> serialNode = apcNodes.getNode("SupplierAssignedSerialID");
			if (serialNode.isPresent()) {
				serial = new SchemedID();
				serial.setId(serialNode.get().getTextContent());
				if (serialNode.get().hasAttributes() && serialNode.get().getAttributes().getNamedItem("schemeID") != null) {
					serial.setScheme(serialNode.get().getAttributes().getNamedItem("schemeID").getNodeValue());
				}
			}

			TradeProductInstanceType instance = new TradeProductInstanceType();
			instance.setBatchID(batch);
			instance.setSupplierAssignedSerialID(serial);

			if ( this.individualTradeProductInstances == null ) {
				this.individualTradeProductInstances = new ArrayList<>();
			}
			this.individualTradeProductInstances.add(instance);
		});

		//UBL
		nodeMap.getAsNodeMap("AdditionalItemProperty").ifPresent(aipNodes -> {
			String propertyName = aipNodes.getAsStringOrNull("Name");
			String propertyValue = aipNodes.getAsStringOrNull("Value");
			if (propertyName != null && propertyValue != null) {
				if (attributes == null) {
					attributes = new HashMap<>();
				}
				ProductCharacteristicType characteristic = new ProductCharacteristicType();
				characteristic.setDescription(propertyName);
				characteristic.setValue(propertyValue);
				attributes.put(propertyName, characteristic);
			}
		});

		nodeMap.getAsNodeMap("CommodityClassification").ifPresent(dpcNodes -> {
			String className = dpcNodes.getAsStringOrNull("ClassName");
			dpcNodes.getNode("ItemClassificationCode").map(ClassCode::fromNode).ifPresent(classCode ->
				classifications.add(new DesignatedProductClassification(classCode, className)));
		});

		//UBL
		nodeMap.getAsNodeMap("DesignatedProductClassification").ifPresent(dpcNodes -> {
			String className = dpcNodes.getAsStringOrNull("ClassName");
			dpcNodes.getNode("ClassCode").map(ClassCode::fromNode).ifPresent(classCode ->
				classifications.add(new DesignatedProductClassification(classCode, className)));
		});

		nodeMap.getAsNodeMap("OriginTradeCountry")
			   .flatMap(nodes -> nodes.getNode("ID"))
			   .map(Node::getTextContent)
			   .ifPresent(this::setCountryOfOrigin);
	}

	/***
	 * empty constructor
	 * just for jackson etc
	 */
	public Product() {

	}

	@Override
	public String getGlobalID() {
		if (globalId == null) {
			return null;
		} else {
			return globalId.getID();
		}
	}

	@Override
	public String getGlobalIDScheme() {
		if (globalId == null) {
			return null;
		} else {
			return globalId.getScheme();
		}
	}

	/**
	 * @param schemedID the global ID of the product (BT-157), e.g. a GTIN
	 * @return fluent setter
	 */
	public Product addGlobalID(SchemedID schemedID) {
		globalId = schemedID;
		return this;
	}


	/***
	 *
	 * @return e.g. intra-commnunity supply or small business
	 */
	@Override
	public String getTaxExemptionReason() {
		return taxExemptionReason;
	}

	/***
	 *
	 * @param taxExemptionReasonText String e.g. Kleinunternehmer gemäß §19 UStG https://github.com/ZUGFeRD/mustangproject/issues/463
	 * @return fluent setter
	 */
	public Product setTaxExemptionReason(String taxExemptionReasonText) {
		this.taxExemptionReason = taxExemptionReasonText;
		return this;
	}

	@Override
	public String getTaxExemptionReasonCode() {
		return taxExemptionReasonCode;
	}

	/***
	 *
	 * @param taxExemptionReasonCode	https://docs.peppol.eu/poacc/billing/3.0/codelist/vatex/
	 * @return fluent setter
	 */
	public Product setTaxExemptionReasonCode(String taxExemptionReasonCode) {
		this.taxExemptionReasonCode = taxExemptionReasonCode;
		return this;
	}

	/***
	 *
	 * @return e.g. S (normal tax), Z=zero rated,  E (e.g. small business) or K (intrra community supply)
	 */
	@Override
	public String getTaxCategoryCode() {
		if (taxCategoryCode == null) {
			return IZUGFeRDExportableProduct.super.getTaxCategoryCode();
		}
		return taxCategoryCode;
	}

	/***
	 *
	 * @param code e.g. S (normal tax), Z=zero rated,  E (e.g. small business) or K (intrra community supply) see also https://github.com/ZUGFeRD/mustangproject/issues/463
	 * @return fluent setter
	 */
	public Product setTaxCategoryCode(String code) {
		taxCategoryCode = code;
		return this;
	}


	@Override
	public String getSellerAssignedID() {
		return sellerAssignedID;
	}

	/***
	 * how the seller identifies this type of product
	 * @param sellerAssignedID a unique String
	 * @return fluent setter
	 */
	public Product setSellerAssignedID(String sellerAssignedID) {
		this.sellerAssignedID = sellerAssignedID;
		return this;
	}

	@Override
	public String getIndustryAssignedID() {
		return industryAssignedID;
	}

	/***
	 * how the manufacturer/producer identifies this type of product
	 * @param industryAssignedID a unique String
	 * @return fluent setter
	 */
	public Product setIndustryAssignedID(String industryAssignedID) {
		this.industryAssignedID = industryAssignedID;
		return this;
	}

	@Override
	public String getBuyerAssignedID() {
		return buyerAssignedID;
	}

	/***
	 * if the buyer provided an ID how he refers to this product
	 * @param buyerAssignedID a string the buyer provided
	 * @return fluent setter
	 */
	public Product setBuyerAssignedID(String buyerAssignedID) {
		this.buyerAssignedID = buyerAssignedID;
		return this;
	}

	@JsonIgnore
	@Override
	public boolean isReverseCharge() {
		return isReverseCharge;
	}


	@JsonIgnore
	@Override
	public boolean isIntraCommunitySupply() {
		return isIntraCommunitySupply;
	}

	/***
	 * sets reverse charge(=delivery to outside EU)
	 * @return fluent setter
	 */
	public Product setReverseCharge() {
		isReverseCharge = true;
		if (getTaxExemptionReason() == null || getTaxExemptionReason().isEmpty()) {
			setTaxExemptionReason("Reverse charge");
		}
		setVATPercent(BigDecimal.ZERO);
		return this;
	}


	/***
	 * sets intra community supply(=delivery outside the country inside the EU)
	 * @return fluent setter
	 */
	public Product setIntraCommunitySupply() {
		isIntraCommunitySupply = true;
		setVATPercent(BigDecimal.ZERO);
		setTaxExemptionReasonCode("VATEX-EU-IC");
		setTaxExemptionReason("Intra-community supply");
		setTaxCategoryCode("K");
		return this;
	}

	@Override
	public String getUnit() {
		return unit;
	}

	/***
	 * sets a UN/ECE rec 20 or 21 code which unit the product ships in, e.g. C62=piece
	 * @param unit 2-3 letter UN/ECE rec 20 or 21
	 * @return fluent setter
	 */
	public Product setUnit(String unit) {
		this.unit = unit;
		return this;
	}

	@Override
	public String getName() {
		return name;
	}

	/**
	 * name of the product
	 *
	 * @param name short name
	 * @return fluent setter
	 */
	public Product setName(String name) {
		this.name = name;
		return this;
	}

	@Override
	public String getDescription() {
		return description;
	}

	/**
	 * description of the product (required)
	 *
	 * @param description long name
	 * @return fluent setter
	 */
	public Product setDescription(String description) {
		this.description = description;
		return this;
	}

	@Override
	public BigDecimal getVATPercent() {
		return vatPercent;
	}

	/****
	 * VAT rate of the product
	 * @param VATPercent vat rate of the product
	 * @return fluent setter
	 */
	public Product setVATPercent(BigDecimal VATPercent) {
		if (VATPercent == null) {
			this.vatPercent = BigDecimal.ZERO;
		} else {
			this.vatPercent = VATPercent;
		}
		return this;
	}

	@Override
	public String getCountryOfOrigin() {
		return this.countryOfOrigin;
	}

	/**
	 * @param countryOfOrigin the two character country ISO code of origin (BT-159)
	 * @return fluent setter
	 */
	public Product setCountryOfOrigin(String countryOfOrigin) {
		this.countryOfOrigin = countryOfOrigin;
		return this;
	}

	@Override
	public IProductCharacteristicType[] getCharacteristics() {
		if (attributes.isEmpty()) {
			return null;
		} else {
			return attributes.values().toArray(new IProductCharacteristicType[0]);
		}
	}

	@Override
	public HashMap<String, String> getAttributes() {
		if (attributes.isEmpty()) {
			return null;
		} else {
			HashMap<String, String> values = new HashMap<>();
			for (Entry<String, ProductCharacteristicType> entry : attributes.entrySet()) {
				values.put(entry.getKey(), entry.getValue().getValue());
			}
			return values;
		}
	}

	/**
	 * set the product attributes (BG-32), replacing all existing ones
	 * @param attributes the attributes, name and value
	 * @return fluent setter
	 */
	public Product setAttributes(Map<String, String> attributes) {
		this.attributes.clear();
		if (attributes != null) {
			for (Entry<String, String> entry : attributes.entrySet()) {
				ProductCharacteristicType characteristic = new ProductCharacteristicType();
				characteristic.setDescription(entry.getKey());
				characteristic.setValue(entry.getValue());
				this.attributes.put(entry.getKey(), characteristic);
			}
		}
		return this;
	}

	/**
	 * @param characteristic the product attribute to add
	 * @return fluent setter
	 */
	public Product addCharacteristic(ProductCharacteristicType characteristic) {
		this.attributes.put(characteristic.getDescription(), characteristic);
		return this;
	}

	/**
	 * @param name the name of the product attribute (BT-160)
	 * @param value the value of the product attribute (BT-161)
	 * @return fluent setter
	 */
	public Product addAttribute(String name, String value) {
		ProductCharacteristicType characteristic = new ProductCharacteristicType();
		characteristic.setDescription(name);
		characteristic.setValue(value);
		this.attributes.put(name, characteristic);
		return this;
	}

	@Override
	public IDesignatedProductClassification[] getClassifications() {
		if (classifications.isEmpty()) {
			return null;
		} else {
			return classifications.toArray(new IDesignatedProductClassification[0]);
		}
	}

	/**
	 * Replace the current set of {@link IDesignatedProductClassification}s with a new set
	 *
	 * @param classifications the new set of classifications
	 * @return the modified object
	 */
	public Product setClassifications(IDesignatedProductClassification[] classifications) {
		this.classifications.clear();
		if (classifications != null) {
			this.classifications.addAll(Arrays.asList(classifications));
		}
		return this;
	}


	/**
	 * Provide Jackson a hint as to use DesignatedProductClassification for the
	 * IDesignatedProductClassification product classifications
	 *
	 * @param classifications the new set of classifications
	 * @return fluent setter
	 */
	@JsonSetter("classifications")
	public Product setClassificationsClass(DesignatedProductClassification[] classifications) {
		this.classifications.clear();
		if (classifications != null) {
			this.classifications.addAll(Arrays.asList(classifications));
		}
		return this;
	}

	/**
	 * Add a {@link IDesignatedProductClassification} classification
	 *
	 * @param classification the classification
	 * @return the modified object
	 */
	public Product addClassification(IDesignatedProductClassification classification) {
		this.classifications.add(classification);
		return this;
	}

	/**
	 * @return individualTradeProductInstances
	 */
	@Override
	public ITradeProductInstanceType[] getIndividualTradeProductInstances() {
		if (individualTradeProductInstances.isEmpty()) {
			return null;
		} else {
			return individualTradeProductInstances.toArray(new ITradeProductInstanceType[0]);
		}
	}

	/***
	 * Replace the current set of {@link TradeProductInstanceType}s with a new set
	 * @param individualTradeProductInstances the new set of individualTradeProductInstance
	 * @return
	 */
	public Product setIndividualTradeProductInstances(TradeProductInstanceType[] individualTradeProductInstances) {
		this.individualTradeProductInstances.clear();
		if (individualTradeProductInstances != null) {
			this.individualTradeProductInstances.addAll(Arrays.asList(individualTradeProductInstances));
		}
		return this;
	}

	/**
	 * Add a {@link TradeProductInstanceType} individualTradeProductInstance
	 *
	 * @param individualTradeProductInstance the individualTradeProductInstance
	 * @return the modified object
	 */
	public Product addIndividualTradeProductInstance(TradeProductInstanceType individualTradeProductInstance) {
		this.individualTradeProductInstances.add(individualTradeProductInstance);
		return this;
	}

	/**
	 * @param e the product charge to add
	 * @return fluent setter
	 */
	public Product addCharge(Charge e) {
		charges.add(e);
		return this;
	}

	/**
	 * @param a the product allowance to add
	 * @return fluent setter
	 */
	public Product addAllowance(Allowance a) {
		allowances.add(a);
		return this;
	}


	/***
	 * Jackson courtesy function, please use addCharge if you have the choice
	 * @return array of or null, if none
	 */
	public Product setCharges(List<Charge> charges) {
		this.charges.clear();
		this.charges.addAll(charges);
		return this;
	}

	/***
	 * returns the AppliedTradeAllowanceCharges of this product which are actually Charges
	 * @return array of or null, if none
	 */
	@Override
	public Charge[] getCharges() {
		if (charges.isEmpty()) {
			return null;
		}
		Charge[] chargeArr = new Charge[charges.size()];
		return charges.toArray(chargeArr);
	}

	@Override
	/***
	 * returns the AppliedTradeAllowanceCharges of this product which are actually Allowances
	 * @return array of or null, if none
	 */
	public Allowance[] getAllowances() {
		if (allowances.isEmpty()) {
			return null;
		}
		Allowance[] allowanceArr = new Allowance[allowances.size()];
		return allowances.toArray(allowanceArr);
	}

	/***
	 * Jackson courtesy function, please use addAllowance if you have the choice
	 * @return array of or null, if none
	 */
	public Product setAllowances(List<Allowance> allowances) {
		this.allowances.clear();
		this.allowances.addAll(allowances);
		return this;
	}

	static {
		HashMap<String, String> inner1 = new HashMap<>();
		inner1.put("H87", "Piece");
		inner1.put("C62", "One");
		inner1.put("ANN", "Years");
		inner1.put("DAY", "Days");
		inner1.put("H18", "Hectar");
		inner1.put("HUR", "Hours");
		inner1.put("KGM", "Kilogram");
		inner1.put("KTM", "Kilometre");
		inner1.put("KWH", "Kilowatt hour");
		inner1.put("LS", "Lump sum");
		inner1.put("MIN", "Minutes");
		inner1.put("MMK", "Square millimetre");
		inner1.put("MMT", "Millimetre");
		inner1.put("MON", "Months");
		inner1.put("MTK", "Square metre");
		inner1.put("MTQ", "Cubic metre");
		inner1.put("MTR", "Metre");
		inner1.put("NAR", "Number of articles");
		inner1.put("P1", "Percent");
		inner1.put("SET", "Sets");
		inner1.put("TNE", "Metric ton");
		inner1.put("WEE", "Weeks");

		HashMap<String, String> inner2 = new HashMap<>();
		inner2.put("H87", "Stück");
		inner2.put("C62", "Einzeln");
		inner2.put("ANN", "Jahre");
		inner2.put("DAY", "Tage");
		inner2.put("H18", "Hektar");
		inner2.put("HUR", "Stunden");
		inner2.put("KGM", "Kilogramm");
		inner2.put("KTM", "Kilometer");
		inner2.put("KWH", "Kilowattstunde");
		inner2.put("LS", "Pauschale");
		inner2.put("MIN", "Minuten");
		inner2.put("MMK", "Quadratmillimeter");
		inner2.put("MMT", "Millimeter");
		inner2.put("MON", "Monate");
		inner2.put("MTK", "Quadratmeter");
		inner2.put("MTQ", "Kubikmeter");
		inner2.put("MTR", "Meter");
		inner2.put("NAR", "Anzahl Artikel");
		inner2.put("P1", "Prozent");
		inner2.put("SET", "Sets");
		inner2.put("TNE", "Tonne (metrisch)");
		inner2.put("WEE", "Wochen");

		unitAbbrevs.put("EN", inner1);
		unitAbbrevs.put("DE", inner2);
	}



	/**
	 * @param language the language, e.g. de
	 * @param unitcode the UN/ECE unit code, e.g. C62
	 * @return the human readable abbreviation of the unit, e.g. Stk., or the unit code if there is no abbreviation
	 * @throws RuntimeException if the language is not supported
	 */
	public static String getHumanReadableUnit(String language, String unitcode) {
		if (!unitAbbrevs.containsKey(language)) {
			throw new RuntimeException("Language unknown");
		}
		if (unitAbbrevs.get(language).containsKey(unitcode)) {
			return unitAbbrevs.get(language).get(unitcode);
		} else {
			return unitcode;
		}
	}

}
