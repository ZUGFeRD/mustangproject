package org.mustangproject;

import com.fasterxml.jackson.annotation.JsonSetter;
import org.mustangproject.util.DateConversion;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.List;

import org.mustangproject.ZUGFeRD.IAbsoluteValueProvider;
import org.mustangproject.ZUGFeRD.IReferencedDocument;
import org.mustangproject.ZUGFeRD.IZUGFeRDAllowanceCharge;
import org.mustangproject.ZUGFeRD.IZUGFeRDExportableItem;
import org.mustangproject.util.BigDecimalUtils;
import org.mustangproject.util.NodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/***
 * describes any invoice line
 */

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class Item implements IZUGFeRDExportableItem {
	protected BigDecimal price = BigDecimal.ZERO;
	protected BigDecimal quantity;
	protected BigDecimal tax;
	protected BigDecimal grossPrice;
	protected BigDecimal lineTotalAmount;
	protected BigDecimal basisQuantity = BigDecimal.ONE;
	protected Date detailedDeliveryPeriodFrom;
	protected Date detailedDeliveryPeriodTo;
	protected String id;
	protected ReferencedDocument sellerOrderReferencedDocument;
	protected ReferencedDocument buyerOrderReferencedDocument;
	protected ReferencedDocument contractReferencedDocument;
	protected Product product;
	protected ArrayList<String> notes;
	protected ArrayList<ReferencedDocument> referencedDocuments;
	protected ArrayList<ReferencedDocument> additionalReference;
	protected ArrayList<IZUGFeRDAllowanceCharge> allowances = new ArrayList<>();
	protected ArrayList<IZUGFeRDAllowanceCharge> charges = new ArrayList<>();
	protected List<IncludedNote> includedNotes;
	protected String accountingReference;
	protected String parentLineID;
	protected String lineStatusReasonCode;
 	protected TradeParty lineSeller;
	protected TradeParty lineShipTo;
	protected ReferencedDocument despatchAdviceReferencedDocument;
	protected ReferencedDocument deliveryNoteReferencedDocument;

	/***
	 * default constructor
	 * @param product contains the products name, tax rate, and unit
	 * @param price the base price of one item the product
	 * @param quantity the number, dimensions or the weight of the delivered product or good in this context
	 */
	public Item(Product product, BigDecimal price, BigDecimal quantity) {
		this.price = price;
		this.quantity = quantity;
		this.product = product;
	}

	/***
	 * empty constructor
	 * do not use, but might be used e.g. by jackson
	 * */
	public Item() {
	}

	/**
	 * create an item from the line item XML of an imported CII or UBL invoice
	 * @param itemChilds the child nodes of the line item element
	 * @param recalcPrice true to calculate the price from line total and quantity
	 */
	public Item(NodeList itemChilds, boolean recalcPrice) {
		NodeMap itemMap = new NodeMap(itemChilds);

		itemMap.getAsNodeMap("Item").ifPresent(icnm -> {
			// ubl
			//we need: name description unitcode
			//and we additionally have vat%

			setProduct(new Product(itemMap.getNode("Item").get()));
			icnm.getAsString("Name").ifPresent(product::setName);
			icnm.getAsString("Description").ifPresent(product::setDescription);

			icnm.getAsNodeMap("SellersItemIdentification")
				.flatMap(SellersItemIdentification -> SellersItemIdentification.getAsString("ID"))
				.ifPresent(product::setSellerAssignedID);

			icnm.getAsNodeMap("BuyersItemIdentification")
				.flatMap(BuyersItemIdentification -> BuyersItemIdentification.getAsString("ID"))
				.ifPresent(product::setBuyerAssignedID);

			icnm.getAsNodeMap("ClassifiedTaxCategory")
				.flatMap(m -> m.getAsBigDecimal("Percent"))
				.ifPresent(product::setVATPercent);
			icnm.getAsNodeMap("ClassifiedTaxCategory")
				.flatMap(m -> m.getAsString("ID"))
				.map(String::trim)
				.filter(code -> !code.isEmpty())
				.ifPresent(product::setTaxCategoryCode);



		});
		itemMap.getAsNodeMap("AssociatedDocumentLineDocument").ifPresent(adld -> {
			adld.getAsString("LineID").ifPresent(this::setId);
			adld.getAsString("ParentLineID").ifPresent(this::setParentLineID);
			adld.getAsString("LineStatusReasonCode").ifPresent(this::setLineStatusReasonCode);
		});

		itemMap.getAsNodeMap("Price").ifPresent(icnm -> {
			// ubl
			// PriceAmount with currencyID and  BaseQuantity with unitCode
			icnm.getAsBigDecimal("PriceAmount").ifPresent(this::setPrice);
			icnm.getAsBigDecimal("BaseQuantity").ifPresent(this::setBasisQuantity);

			// ubl equivalent of CII's GrossPriceProductTradePrice/AppliedTradeAllowanceCharge:
			// a per-unit price allowance/charge nested under cac:Price
			icnm.getAsNodeMap("AllowanceCharge").ifPresent(priceAtacNodes -> {
				String chargeIndicator = priceAtacNodes.getAsStringOrNull("ChargeIndicator");
				String percentString = priceAtacNodes.getAsStringOrNull("MultiplierFactorNumeric");
				String basisAmountString = priceAtacNodes.getAsStringOrNull("BaseAmount");
				String reason = priceAtacNodes.getAsStringOrNull("AllowanceChargeReason");
				String reasonCode = priceAtacNodes.getAsStringOrNull("AllowanceChargeReasonCode");
				if (chargeIndicator != null && priceAtacNodes.getAsBigDecimal("Amount").isPresent()) {
					BigDecimal actual = priceAtacNodes.getAsBigDecimal("Amount").get();
					if (chargeIndicator.equalsIgnoreCase("true")) {
						Charge izac = new Charge();
						izac.setTotalAmount(actual);
						if (percentString != null) {
							izac.setPercent(new BigDecimal(percentString));
						}
						if (basisAmountString != null) {
							izac.setBasisAmount(new BigDecimal(basisAmountString));
						}
						if (reason != null) {
							izac.setReason(reason);
						}
						if (reasonCode != null) {
							izac.setReasonCode(reasonCode);
						}
						product.addCharge(izac);
						setPrice(getPrice().subtract(actual)); // the gross price affects the net price, which is read,
						// so if we do not ignore charges|allowances we have to re-compensate the net price
					} else {
						Allowance izac = new Allowance();
						izac.setTotalAmount(actual);
						if (percentString != null) {
							izac.setPercent(new BigDecimal(percentString));
						}
						if (basisAmountString != null) {
							izac.setBasisAmount(new BigDecimal(basisAmountString));
						}
						if (reason != null) {
							izac.setReason(reason);
						}
						if (reasonCode != null) {
							izac.setReasonCode(reasonCode);
						}
						product.addAllowance(izac);
						setPrice(getPrice().add(actual));
					}
				}
			});
		});

		itemMap.getNode("InvoicedQuantity", "CreditedQuantity").ifPresent(icn -> {
			// ubl
			setQuantity(new BigDecimal(icn.getTextContent().trim()));
			product.setUnit(icn.getAttributes().getNamedItem("unitCode").getNodeValue());
		});

		itemMap.getAllNodes("DocumentReference").map(ReferencedDocument::fromNode)
			.forEach(this::addAdditionalReference);

		// ubl
		itemMap.getAsNodeMap("OrderLineReference")
			// ubl
			.flatMap(bordNodes -> bordNodes.getAsString("LineID"))
			.ifPresent(this::addBuyerOrderReferencedDocumentLineID);

		itemMap.getAsString("ID")
			.ifPresent(this::setId);

		itemMap.getAsString("Note")
			.ifPresent(this::addNote);

		itemMap.getAsString("AccountingCost")
			.ifPresent(this::setAccountingReference);

		if (product == null) { // CII
			itemMap.getNode("SpecifiedTradeProduct").ifPresentOrElse(p -> product = new Product(p), () -> product = new Product());
		}


		itemMap.getAsNodeMap("SpecifiedLineTradeAgreement", "SpecifiedSupplyChainTradeAgreement").ifPresent(icnm -> {
			icnm.getNode("SellerOrderReferencedDocument").map(ReferencedDocument::fromNode).ifPresent(this::setSellerOrderReferencedDocument);
			icnm.getNode("BuyerOrderReferencedDocument").map(ReferencedDocument::fromNode).ifPresent(this::setBuyerOrderReferencedDocument);
			icnm.getNode("ContractReferencedDocument").map(ReferencedDocument::fromNode).ifPresent(this::setContractReferencedDocument);

			icnm.getAsNodeMap("NetPriceProductTradePrice").ifPresent(npptpNodes -> {
				npptpNodes.getAsBigDecimal("ChargeAmount").ifPresent(this::setPrice);
				npptpNodes.getAsBigDecimal("BasisQuantity").ifPresent(this::setBasisQuantity);
			});
			icnm.getAsNodeMap("GrossPriceProductTradePrice").ifPresent(gpptpNodes ->
				gpptpNodes.getAllNodes("AppliedTradeAllowanceCharge").map(NodeMap::new).forEach(gpptpAtacNodes ->
					gpptpAtacNodes.getAsNodeMap("ChargeIndicator").ifPresent(ci -> {
						String isChargeString = ci.getAsString("Indicator").get();
						String percentString = gpptpAtacNodes.getAsStringOrNull("CalculationPercent");
						String amountString = gpptpAtacNodes.getAsStringOrNull("ActualAmount");
						String basisAmountString = gpptpAtacNodes.getAsStringOrNull("BasisAmount");
						String reason = gpptpAtacNodes.getAsStringOrNull("Reason");
						String reasonCode = gpptpAtacNodes.getAsStringOrNull("ReasonCode");
						if (amountString == null && percentString == null) {
							return;
						}
						Allowance allowance = new Allowance();
						Charge charge = new Charge();
						if (amountString != null) {
							allowance.setTotalAmount(new BigDecimal(amountString.trim()));
							charge.setTotalAmount(new BigDecimal(amountString.trim()));
						}
						if (basisAmountString != null) {
							allowance.setBasisAmount(new BigDecimal(basisAmountString.trim()));
							charge.setBasisAmount(new BigDecimal(basisAmountString.trim()));
						}
						if (percentString != null) {
							allowance.setPercent(new BigDecimal(percentString.trim()));
							charge.setPercent(new BigDecimal(percentString.trim()));
						}
						if (reason != null) {
							allowance.setReason(reason);
							charge.setReason(reason);
						}
						if (reasonCode != null) {
							allowance.setReasonCode(reasonCode);
							charge.setReasonCode(reasonCode);
						}

						if (isChargeString.equalsIgnoreCase("false")) {
							product.addAllowance(allowance);
							if (allowance.getTotalAmount() != null) {
								setPrice(getPrice().add(allowance.getTotalAmount()));
							}
						} else {
							product.addCharge(charge);
							if (charge.getTotalAmount() != null) {
								setPrice(getPrice().subtract(charge.getTotalAmount()));
							}
						}
					})));
			icnm.getAllNodes("AdditionalReferencedDocument").map(ReferencedDocument::fromNode).forEach(this::addReferencedDocument);
		});

		// RequestedQuantity is for Order-X, BilledQuantity for FX and ZF
		itemMap.getAsNodeMap("SpecifiedLineTradeDelivery", "SpecifiedSupplyChainTradeDelivery")
			.flatMap(icnm -> icnm.getNode("BilledQuantity", "RequestedQuantity", "DespatchedQuantity"))
			.ifPresent(bq -> {
				setQuantity(XMLTools.tryBigDecimal(bq.getTextContent().trim()));
				if (bq.hasAttributes()) {
					Node unitAttr = bq.getAttributes().getNamedItem("unitCode");
					if (unitAttr != null) {
						product.setUnit(unitAttr.getNodeValue());
					}
				}
			});

		itemMap.getAsNodeMap("SpecifiedLineTradeDelivery").flatMap(icnm -> icnm.getNode("ShipToTradeParty")).ifPresent(shipTo -> setLineShipTo(new TradeParty(new NodeList() {
			@Override
			public Node item(int index) {
				return index == 0 ? shipTo : null;
			}

			@Override
			public int getLength() {
				return 1;
			}
		})));
		itemMap.getAsNodeMap("SpecifiedLineTradeDelivery").flatMap(icnm -> icnm.getNode("DespatchAdviceReferencedDocument")).map(ReferencedDocument::fromNode).ifPresent(this::setDespatchAdviceReferencedDocument);
		itemMap.getAsNodeMap("SpecifiedLineTradeDelivery").flatMap(icnm -> icnm.getNode("DeliveryNoteReferencedDocument")).map(ReferencedDocument::fromNode).ifPresent(this::setDeliveryNoteReferencedDocument);
/*
		itemMap.getAsNodeMap("SpecifiedLineTradeDelivery").ifPresent(icnm -> {
			icnm.getNode("DespatchAdviceReferencedDocument").map(ReferencedDocument::fromNode).ifPresent(this::setDespatchAdviceReferencedDocument);
			icnm.getNode("DeliveryNoteReferencedDocument").map(ReferencedDocument::fromNode).ifPresent(this::setDeliveryNoteReferencedDocument);
		});
*/
		itemMap.getAsNodeMap("SpecifiedLineTradeSettlement", "SpecifiedSupplyChainTradeSettlement").ifPresent(icnm -> {
			icnm.getAsNodeMap("ApplicableTradeTax")
				.flatMap(cnm -> cnm.getAsBigDecimal("RateApplicablePercent", "ApplicablePercent"))
				.ifPresent(product::setVATPercent);
			icnm.getAsNodeMap("ApplicableTradeTax")
				.flatMap(cnm -> cnm.getAsString("CategoryCode"))
				.ifPresent(product::setTaxCategoryCode);
			icnm.getAsNodeMap("ApplicableTradeTax")
				.flatMap(cnm -> cnm.getAsString("ExemptionReason"))
				.ifPresent(product::setTaxExemptionReason);
			icnm.getAsNodeMap("ApplicableTradeTax")
				.flatMap(cnm -> cnm.getAsString("ExemptionReasonCode"))
				.ifPresent(product::setTaxExemptionReasonCode);

			icnm.getAllNodes("SpecifiedTradeAllowanceCharge").map(NodeMap::new).forEach(stac ->
				stac.getAsNodeMap("ChargeIndicator").ifPresent(ci -> {
					String isChargeString = ci.getAsString("Indicator").get();
					String percentString = stac.getAsStringOrNull("CalculationPercent");
					String amountString = stac.getAsStringOrNull("ActualAmount");
					String basisAmountString = stac.getAsStringOrNull("BasisAmount");
					String reason = stac.getAsStringOrNull("Reason");
					String reasonCode = stac.getAsStringOrNull("ReasonCode");
					Charge izac;
					if (isChargeString.equalsIgnoreCase("false")) {
						izac = new Allowance();
					} else {
						izac = new Charge();
					}
					if (amountString != null) {
						izac.setTotalAmount(new BigDecimal(amountString.trim()));
					}
					if (basisAmountString != null) {
						izac.setBasisAmount(new BigDecimal(basisAmountString.trim()));
					}
					if (percentString != null) {
						izac.setPercent(new BigDecimal(percentString.trim()));
					}
					if (reason != null) {
						izac.setReason(reason);
					}
					if (reasonCode != null) {
						izac.setReasonCode(reasonCode);
					}

					if (isChargeString.equalsIgnoreCase("false")) {
						addAllowance(izac);
					} else {
						addCharge(izac);
					}
				})
			);
			if (recalcPrice && quantity != null && quantity.signum() != 0) {
				icnm.getAsNodeMap("SpecifiedTradeSettlementLineMonetarySummation")
					.flatMap(cnm -> cnm.getAsBigDecimal("LineTotalAmount"))
					.ifPresent(this::setPriceFromLineTotal);
			}
			icnm.getAsNodeMap("SpecifiedTradeSettlementLineMonetarySummation")
				.flatMap(cnm -> cnm.getAsBigDecimal("LineTotalAmount"))
				.ifPresent(lineTotal -> setLineTotalAmount(lineTotal.setScale(Math.max(2, lineTotal.scale()), RoundingMode.HALF_UP)));

			icnm.getAllNodes("AdditionalReferencedDocument").map(ReferencedDocument::fromNode).forEach(this::addAdditionalReference);

			icnm.getAsNodeMap("ReceivableSpecifiedTradeAccountingAccount")
				.flatMap(account -> account.getAsString("ID"))
				.ifPresent(this::setAccountingReference);

			icnm.getAsNodeMap("BillingSpecifiedPeriod").ifPresent(periodNode -> {
				Date start = periodNode.getAsNodeMap("StartDateTime").flatMap(dateTimeNode -> dateTimeNode.getNode("DateTimeString")).map(XMLTools::tryDate).orElse(null);
				Date end = periodNode.getAsNodeMap("EndDateTime").flatMap(dateTimeNode -> dateTimeNode.getNode("DateTimeString")).map(XMLTools::tryDate).orElse(null);
				setDetailedDeliveryPeriod(start, end);
			});
		});

		itemMap.getAllNodes("AllowanceCharge").map(NodeMap::new).forEach(stac -> { //CII

			String isChargeString = stac.getAsString("ChargeIndicator").get();
			String percentString = stac.getAsStringOrNull("MultiplierFactorNumeric");
			String amountString = stac.getAsStringOrNull("Amount");
			String reason = stac.getAsStringOrNull("AllowanceChargeReason");
			String reasonCode = stac.getAsStringOrNull("AllowanceChargeReasonCode");
			Charge izac = new Charge();
			if (isChargeString.equalsIgnoreCase("false")) {
				izac = new Allowance();
			} else {
				izac = new Charge();
			}
			if (amountString != null) {
				izac.setTotalAmount(new BigDecimal(amountString));
			}
			if (percentString != null) {
				izac.setPercent(new BigDecimal(percentString));
			}
			if (reason != null) {
				izac.setReason(reason);
			}
			if (reasonCode != null) {
				izac.setReasonCode(reasonCode);
			}

			if (isChargeString.equalsIgnoreCase("false")) {
				addAllowance(izac);
			} else {
				addCharge(izac);
			}

		});

		itemMap.getAsNodeMap("AssociatedDocumentLineDocument").ifPresent(adld -> {
			List<IncludedNote> in = new ArrayList<>();
			adld.getAllNodes("IncludedNote").forEach(item -> {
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
						in.add(new IncludedNote(content, code));
						foundCode = true;
						break;
					}
				}
				if (!foundCode) {
					in.add(new IncludedNote(content, null));
				}
			});
			addNotes(in);
		});
	}

	/***
	 * sets the (gross) price so that the LineCalculator reproduces the given line total, i.e.
	 * line total = quantity * (price - price allowances + price charges) / basis quantity - line allowances + line charges
	 * @param lineTotal the LineTotalAmount of the item
	 */
	private void setPriceFromLineTotal(BigDecimal lineTotal) {
		// imported allowances and charges have absolute amounts, the value provider only matters for percentages without amount
		IAbsoluteValueProvider currentPrice = this::getPrice;
		BigDecimal priceAdjustment = sumTotalAmounts(product.getAllowances(), currentPrice)
			.subtract(sumTotalAmounts(product.getCharges(), currentPrice));
		BigDecimal lineAdjustment = sumTotalAmounts(getItemAllowances(), currentPrice)
			.subtract(sumTotalAmounts(getItemCharges(), currentPrice));
		BigDecimal basis = basisQuantity.signum() == 0 ? BigDecimal.ONE : basisQuantity.stripTrailingZeros();
		// minScale = 2 fits most currencies in practice. Possible improvement could be to determine the scale by the invoices currency dynamically
		BigDecimal netPrice = BigDecimalUtils.divideReversible(lineTotal.add(lineAdjustment).multiply(basis), quantity, 2);
		setPrice(netPrice.add(priceAdjustment));
	}

	private static BigDecimal sumTotalAmounts(IZUGFeRDAllowanceCharge[] allowanceCharges, IAbsoluteValueProvider valueProvider) {
		BigDecimal sum = BigDecimal.ZERO;
		if (allowanceCharges != null) {
			for (IZUGFeRDAllowanceCharge allowanceCharge : allowanceCharges) {
				sum = sum.add(allowanceCharge.getTotalAmount(valueProvider));
			}
		}
		return sum;
	}

	/**
	 * If Item created from Importer, may need to add additional product tax information
	 * because some fields are excluded from per-line item tax in some profiles (e.g. EN16931)
	 */
	public void enrichProductFromVATBreakdown(NodeList taxNodes) {
		// Match tax list with item product tax, set product exemption reason and code if not already set
		// NB: For EN16931, exemption info only included in doc - level VAT Breakdown, not in per-line item nodes
		if (taxNodes.getLength() != 0) {
			for (int i = 0; i < taxNodes.getLength(); i++) {
				final Node taxNode = taxNodes.item(i);
				// CII: ApplicableTradeTax, UBL: TaxSubtotal/TaxCategory
				boolean isUBL = taxNode.getLocalName().equals("TaxCategory");
				if (!isUBL && !taxNode.getLocalName().equals("ApplicableTradeTax")) {
					continue;
				}
				NodeList taxChilds = taxNode.getChildNodes();
				NodeMap taxChildMap = new NodeMap(taxChilds);
				String taxCategoryCode = taxChildMap.getAsStringOrNull(isUBL ? "ID" : "CategoryCode");
				if (taxCategoryCode != null) {
					taxCategoryCode = taxCategoryCode.trim();
				}
				BigDecimal rateApplicablePercent = taxChildMap.getAsBigDecimal("RateApplicablePercent", "ApplicablePercent", "Percent").orElse(null);

				if (taxCategoryCode != null && rateApplicablePercent != null && taxCategoryCode.equals(this.product.taxCategoryCode) && (this.product.getVATPercent() == null || rateApplicablePercent.compareTo(this.product.getVATPercent()) == 0)) {
					// If product Exempt not already set (i.e. by per line-item exempt fields, set it from VAT Breakdown
					if (this.product.getTaxExemptionReason() == null) {
						this.product.setTaxExemptionReason(taxChildMap.getAsStringOrNull(isUBL ? "TaxExemptionReason" : "ExemptionReason"));
					}
					if (this.product.getTaxExemptionReasonCode() == null) {
						this.product.setTaxExemptionReasonCode(taxChildMap.getAsStringOrNull(isUBL ? "TaxExemptionReasonCode" : "ExemptionReasonCode"));
					}
					break;
				}
			}
		}
	}

	/**
	 * @deprecated	use setBuyerOrderReferencedDocument
	 * @param s		the lineID
	 * @return fluent setter
	 */
	@Deprecated(forRemoval = true, since = "2.24.1")
	public Item addBuyerOrderReferencedDocumentLineID(String s) {
		if (buyerOrderReferencedDocument == null) {
			buyerOrderReferencedDocument = new ReferencedDocument();
		}
		buyerOrderReferencedDocument.setLineID(s);
		return this;
	}

	/**
	 * @deprecated	use getBuyerOrderReferencedDocument::getIssuerAssigneID
	 * @return buyerOrderReferencedDocument.issuerAssignedID
	 */
	@Deprecated(forRemoval = true, since = "2.24.1")
	public String getBuyerOrderReferencedDocumentID() {
		if (buyerOrderReferencedDocument == null) {
			return null;
		} else {
			return buyerOrderReferencedDocument.getIssuerAssignedID();
		}
	}

	/**
	 * @deprecated	use setBuyerOrderReferencedDocument
	 * @param s		the issuerAssignedID
	 * @return fluent setter
	 */
	@Deprecated(forRemoval = true, since = "2.24.1")
	public Item addBuyerOrderReferencedDocumentID(String s) {
		if (buyerOrderReferencedDocument == null) {
			buyerOrderReferencedDocument = new ReferencedDocument();
		}
		buyerOrderReferencedDocument.setIssuerAssignedID(s);
		return this;
	}

	/***
	 * BT 132 (issue https://github.com/ZUGFeRD/mustangproject/issues/247)
	 * @deprecated	use getBuyerOrderReferencedDocument().getLineID()
	 * @return the line ID of the order (BT132)
	 */
	@Override
	@Deprecated(forRemoval = true, since = "2.24.1")
	public String getBuyerOrderReferencedDocumentLineID() {
		if (buyerOrderReferencedDocument == null) {
			return null;
		} else {
			return buyerOrderReferencedDocument.getLineID();
		}
	}

	@Override
	public ReferencedDocument getSellerOrderReferencedDocument() {
		return sellerOrderReferencedDocument;
	}

	/**
	 * @param rd the seller order referenced document of this item
	 * @return fluent setter
	 */
	public Item setSellerOrderReferencedDocument(ReferencedDocument rd) {
		sellerOrderReferencedDocument = rd;
		return this;
	}

	@Override
	public ReferencedDocument getBuyerOrderReferencedDocument() {
		return buyerOrderReferencedDocument;
	}

	/**
	 * @param rd the buyer order referenced document of this item
	 * @return fluent setter
	 */
	public Item setBuyerOrderReferencedDocument(ReferencedDocument rd) {
		buyerOrderReferencedDocument = rd;
		return this;
	}

	@Override
	public ReferencedDocument getContractReferencedDocument() {
		return contractReferencedDocument;
	}

	/**
	 * @param rd the contract referenced document of this item
	 * @return fluent setter
	 */
	public Item setContractReferencedDocument(ReferencedDocument rd) {
		contractReferencedDocument = rd;
		return this;
	}


	@Override
	public BigDecimal getLineTotalAmount() {
		return lineTotalAmount;
	}

	/**
	 * @param theList the notes including their subject codes, replacing all existing notes
	 * @return fluent setter
	 */
	public Item setNotesWithSubjectCode(List<IncludedNote> theList) {
		includedNotes = theList;
		return this;
	}

	/**
	 * should only be set by calculator classes or maybe when reading from XML
	 *
	 * @param lineTotalAmount price*quantity of this line
	 * @return fluent setter
	 */
	public Item setLineTotalAmount(BigDecimal lineTotalAmount) {
		this.lineTotalAmount = lineTotalAmount;
		return this;
	}

	public BigDecimal getGrossPrice() {
		return grossPrice;
	}


	/***
	 * the list price without VAT (sic!), refer to EN16931-1 for definition
	 * @param grossPrice the list price without VAT
	 * @return fluent setter
	 */
	public Item setGrossPrice(BigDecimal grossPrice) {
		this.grossPrice = grossPrice;
		return this;
	}


	public BigDecimal getTax() {
		return tax;
	}

	/**
	 * @param tax the VAT amount of this item
	 * @return fluent setter
	 */
	public Item setTax(BigDecimal tax) {
		this.tax = tax;
		return this;
	}

	/**
	 * @param id the line ID (BT-126)
	 * @return fluent setter
	 */
	public Item setId(String id) {
		this.id = id;
		return this;
	}

	@Override
	public String getId() {
		return id;
	}

	@Override
	public BigDecimal getPrice() {
		return price;
	}

	/**
	 * @param price the net unit price (BT-146)
	 * @return fluent setter
	 */
	public Item setPrice(BigDecimal price) {
		this.price = price;
		return this;
	}


	@Override
	public BigDecimal getBasisQuantity() {
		return basisQuantity;
	}

	/**
	 * @param basis the base quantity the price refers to (BT-149)
	 * @return fluent setter
	 */
	public Item setBasisQuantity(BigDecimal basis) {
		this.basisQuantity = basis;
		return this;
	}


	@Override
	public BigDecimal getQuantity() {
		return quantity;
	}

	/**
	 * @param quantity the invoiced quantity (BT-129)
	 * @return fluent setter
	 */
	public Item setQuantity(BigDecimal quantity) {
		this.quantity = quantity;
		return this;
	}

	@Override
	public Product getProduct() {
		return product;
	}

	@Override
	public IZUGFeRDAllowanceCharge[] getItemAllowances() {
		if (allowances.isEmpty()) {
			return null;
		} else {
			return allowances.toArray(new IZUGFeRDAllowanceCharge[0]);
		}
	}

	/***
	 * jackson convenience method
	 */
	public void setItemAllowances(List<Allowance> theAllowances) {
		if (theAllowances != null) {
			allowances.clear();
			allowances.addAll(theAllowances);
		}
	}

	/***
	 * jackson convenience method
	 */
	public void setItemCharges(List<Charge> theCharges) {
		if (theCharges != null) {
			charges.clear();
			charges.addAll(theCharges);
		}
	}

	@Override
	public IZUGFeRDAllowanceCharge[] getItemCharges() {
		if (charges.isEmpty()) {
			return null;
		} else {
			return charges.toArray(new IZUGFeRDAllowanceCharge[0]);
		}
	}


	@Override
	public String[] getNotes() {
		if (notes == null) {
			return null;
		}
		return notes.toArray(new String[0]);
	}

	/**
	 * @param product the product of this item
	 * @return fluent setter
	 */
	public Item setProduct(Product product) {
		this.product = product;
		return this;
	}


	/***
	 * Adds a item level addition to the price (will be multiplied by quantity)
	 * @see Charge
	 * @param izac a relative or absolute charge
	 * @return fluent setter
	 */
	public Item addCharge(IZUGFeRDAllowanceCharge izac) {
		charges.add(izac);
		return this;
	}

	/***
	 * Adds a item level reduction the price (will be multiplied by quantity)
	 * @see Allowance
	 * @param izac a relative or absolute allowance
	 * @return fluent setter
	 */
	public Item addAllowance(IZUGFeRDAllowanceCharge izac) {

		allowances.add(izac);
		return this;
	}

	/***
	 * adds item level freetext fields (includednote)
	 * @param text UTF8 plain text
	 * @return fluent setter
	 */
	public Item addNote(String text) {
		if (notes == null) {
			notes = new ArrayList<>();
		}
		notes.add(text);
		return this;
	}

	/***
	 * adds categorized item level freetext fields (includednote)
	 * @param theNote IncludedNote to add
	 * @return fluent setter
	 */
	public Item addNote(IncludedNote theNote) {

		if (includedNotes == null) {
			includedNotes = new ArrayList<>();
		}
		includedNotes.add(theNote);
		return this;
	}

	/***
	 * adds item level Referenced documents along with their typecodes and issuerassignedIDs
	 * @param doc the ReferencedDocument to add
	 * @return fluent setter
	 */
	public Item addReferencedDocument(ReferencedDocument doc) {
		if (referencedDocuments == null) {
			referencedDocuments = new ArrayList<>();
		}
		referencedDocuments.add(doc);
		return this;
	}

	@Override
	public IReferencedDocument[] getReferencedDocuments() {
		if (referencedDocuments == null) {
			return null;
		}
		return referencedDocuments.toArray(new IReferencedDocument[0]);
	}


	/***
	 * adds item level references along with their typecodes and issuerassignedIDs (contract ID, cost centre, ...)
	 * @param doc the ReferencedDocument to add
	 * @return fluent setter
	 */
	public Item addAdditionalReference(ReferencedDocument doc) {
		if (additionalReference == null) {
			additionalReference = new ArrayList<>();
		}
		additionalReference.add(doc);
		return this;
	}

	/***
	 * sets all item level references at once, replacing previously added ones (also used for JSON deserialization)
	 * @param docs the ReferencedDocuments, may be null
	 * @return fluent setter
	 */
	public Item setAdditionalReferences(ReferencedDocument[] docs) {
		additionalReference = docs == null ? null : new ArrayList<>(Arrays.asList(docs));
		return this;
	}

	@Override
	public IReferencedDocument[] getAdditionalReferences() {
		if (additionalReference == null) {
			return null;
		}
		return additionalReference.toArray(new IReferencedDocument[0]);
	}


	/***
	 * specify a item level delivery period
	 * (apart from the document level delivery period, and the document level
	 * delivery day, which is probably anyway required)
	 *
	 * @param from start date
	 * @param to end date
	 * @return fluent setter
	 */
	public Item setDetailedDeliveryPeriod(Date from, Date to) {
		detailedDeliveryPeriodFrom = from;
		detailedDeliveryPeriodTo = to;
		return this;
	}

	/**
	 * LocalDate variant of {@link #setDetailedDeliveryPeriod(Date, Date)}, see {@link DateConversion}
	 *
	 * @param from first day of the delivery period, may be null
	 * @param to last day of the delivery period, may be null
	 * @return fluent setter
	 */
	public Item setDetailedDeliveryPeriod(LocalDate from, LocalDate to) {
		return setDetailedDeliveryPeriod(DateConversion.toDate(from), DateConversion.toDate(to));
	}

	/***
	 * specifies the item level delivery period (there is also one on document level),
	 * this will be included in a BillingSpecifiedPeriod element
	 * @return the beginning of the delivery period
	 */
	@Override
	public Date getDetailedDeliveryPeriodFrom() {
		return detailedDeliveryPeriodFrom;
	}

	/***
	 * specifies the item level delivery period (there is also one on document level),
	 * this will be included in a BillingSpecifiedPeriod element
	 * @return the end of the delivery period
	 */
	@Override
	public Date getDetailedDeliveryPeriodTo() {
		return detailedDeliveryPeriodTo;
	}


	/**
	 * add notes including their subject codes
	 * @param notes the notes to add, null is ignored
	 * @return fluent setter
	 */
	public IZUGFeRDExportableItem addNotes(Collection<IncludedNote> notes) {
		if (notes == null) {
			return this;
		}
		if (includedNotes == null) {
			includedNotes = new ArrayList<>();
		}
		includedNotes.addAll(notes);
		return this;
	}

	@Override
	public List<IncludedNote> getNotesWithSubjectCode() {
		return includedNotes;
	}

	@Override
	public String getAccountingReference() {
		return accountingReference;
	}

	/***
	 * BT-133 invoice line buyer accounting reference.
	 * @param accountingReference buyer accounting reference for this invoice line
	 * @return fluent setter
	 */
	public Item setAccountingReference(String accountingReference) {
		this.accountingReference = accountingReference != null ? accountingReference.trim() : null;
		return this;
	}

	@Override
	public String getParentLineID() {
		return parentLineID;
	}

	/***
	 * for sub invoice lines: set the parent line ID
	 * @param parentLineID the line ID of the parent line
	 * @return fluent setter
	 */
	public Item setParentLineID(String parentLineID) {
		this.parentLineID = parentLineID;
		return this;
	}

	@Override
	public String getLineStatusReasonCode() {
		return lineStatusReasonCode;
	}

	/***
	 * for sub invoice lines: set the status reason code (DETAIL, GROUP, INFORMATION)
	 * @param lineStatusReasonCode the status reason code
	 * @return fluent setter
	 */
	public Item setLineStatusReasonCode(String lineStatusReasonCode) {
		this.lineStatusReasonCode = lineStatusReasonCode;
		return this;
	}

	/***
	 * For line seller
	 * @param seller The line seller
	 * @return fluent setter
	 */
	public Item setLineSeller(TradeParty seller) {
		this.lineSeller = seller;
		return this;
	}
	@Override
	public TradeParty getLineSeller() {
		return this.lineSeller;
	}

	public Item setLineShipTo(TradeParty shipTo) {
		this.lineShipTo = shipTo;
		return this;
	}

	@Override
	public TradeParty getLineShipTo() {
		return this.lineShipTo;
	}

	/**
	 * @deprecated use getDeliveryNoteReferencedDocument.getIssuerAssignedID
	 */
	@Override
	@Deprecated(forRemoval = true, since = "2.24.1")
	public String getDeliveryNoteReferencedDocumentID() {
		if (this.deliveryNoteReferencedDocument == null) {
			return null;
		} else {
			return deliveryNoteReferencedDocument.getIssuerAssignedID();
		}
	}

	/**
	 * @deprecated use setDeliveryNoteReferencedDocument / getDeliveryNoteReferencedDocument.setIssuerAssignedID
	 */
	@Deprecated(forRemoval = true, since = "2.24.1")
	public Item setDeliveryNoteReferencedDocumentID(String deliveryNoteReferencedDocumentID) {
		if (this.deliveryNoteReferencedDocument == null) {
			this.deliveryNoteReferencedDocument = new ReferencedDocument();
		}
		this.deliveryNoteReferencedDocument.setIssuerAssignedID(deliveryNoteReferencedDocumentID);
		return this;
	}

	/**
	 * @deprecated use getDeliveryNoteReferencedDocument.getIssuerAssignedID
	 */
	@Override
	@Deprecated(forRemoval = true, since = "2.24.1")
	public Date getDeliveryNoteReferencedDocumentDate() {
		if (this.deliveryNoteReferencedDocument == null) {
			return null;
		} else {
			return deliveryNoteReferencedDocument.getFormattedIssueDateTime();
		}
	}


	/**
	 * @deprecated use setDeliveryNoteReferencedDocument / getDeliveryNoteReferencedDocument.setFormattedIssueDateTime
	 */
	@Deprecated(forRemoval = true, since = "2.24.1")
	@JsonSetter
	public Item setDeliveryNoteReferencedDocumentDate(Date deliveryNoteReferencedDocumentDate) {
		if (this.deliveryNoteReferencedDocument == null) {
			this.deliveryNoteReferencedDocument = new ReferencedDocument();
		}
		this.deliveryNoteReferencedDocument.setFormattedIssueDateTime(deliveryNoteReferencedDocumentDate);
		return this;
	}

	/**
	 * LocalDate variant of {@link #setDeliveryNoteReferencedDocumentDate(Date)}, converted at midnight of the default zone, see {@link DateConversion}
	 *
	 * @param deliveryNoteReferencedDocumentDate the day, may be null
	 * @return fluent setter
	 */
	public Item setDeliveryNoteReferencedDocumentDate(LocalDate deliveryNoteReferencedDocumentDate) {
		return setDeliveryNoteReferencedDocumentDate(DateConversion.toDate(deliveryNoteReferencedDocumentDate));
	}

	/**
	 * @deprecated use getDeliveryNoteReferencedDocument.getLineID
	 */
	@Override
	@Deprecated(forRemoval = true, since = "2.24.1")
	public String getDeliveryNoteReferencedDocumentLineID() {
		if (this.deliveryNoteReferencedDocument == null) {
			return null;
		} else {
			return deliveryNoteReferencedDocument.getLineID();
		}
	}

	/**
	 * @deprecated use setDeliveryNoteReferencedDocument / getDeliveryNoteReferencedDocument.setLineID
	 */
	@Deprecated(forRemoval = true, since = "2.24.1")
	public Item setDeliveryNoteReferencedDocumentLineID(String deliveryNoteReferencedDocumentLineID) {
		if (this.deliveryNoteReferencedDocument == null) {
			this.deliveryNoteReferencedDocument = new ReferencedDocument();
		}
		this.deliveryNoteReferencedDocument.setLineID(deliveryNoteReferencedDocumentLineID);
		return this;
	}

	/**
	 * @return the despatchAdviceReferencedDocument
	 */
	@Override
	public ReferencedDocument getDespatchAdviceReferencedDocument() {
		return despatchAdviceReferencedDocument;
	}

	/**
	 * @param despatchAdviceReferencedDocument the despatchAdviceReferencedDocument to set
	 */
	public Item setDespatchAdviceReferencedDocument(ReferencedDocument despatchAdviceReferencedDocument) {
		this.despatchAdviceReferencedDocument = despatchAdviceReferencedDocument;
		return this;
	}

	/**
	 * @return the deliveryNoteReferencedDocument
	 */
	@Override
	public ReferencedDocument getDeliveryNoteReferencedDocument() {
		return deliveryNoteReferencedDocument;
	}

	/**
	 * @param deliveryNoteReferencedDocument the deliveryNoteReferencedDocument to set
	 */
	public Item setDeliveryNoteReferencedDocument(ReferencedDocument deliveryNoteReferencedDocument) {
		this.deliveryNoteReferencedDocument = deliveryNoteReferencedDocument;
		return this;
	}
}
