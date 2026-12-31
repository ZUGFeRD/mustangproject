/** **********************************************************************
 *
 * Copyright 2018 Jochen Staerk
 *
 * Use is subject to license terms.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy
 * of the License at http://www.apache.org/licenses/LICENSE-2.0.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 *********************************************************************** */
package org.mustangproject.ZUGFeRD;
/**
 * Mustangproject's ZUGFeRD implementation
 * Necessary interface for ZUGFeRD exporter
 * Licensed under the APLv2
 * @date 2014-05-10
 * @version 1.2.0
 * @author jstaerk
 **/

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.mustangproject.util.DateConversion;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import org.mustangproject.IncludedNote;
import org.mustangproject.Item;
import org.mustangproject.ReferencedDocument;
import org.mustangproject.TradeParty;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

/**
 * an invoice line item
 */
@JsonDeserialize(as = Item.class)
public interface IZUGFeRDExportableItem extends IAbsoluteValueProvider {
	/**
	 * @return the product of this item
	 */
	IZUGFeRDExportableProduct getProduct();

	/**
	 * item level discounts
	 * @return array of the discounts on a single item
	 */
	default IZUGFeRDAllowanceCharge[] getItemAllowances() {
		if (getProduct() != null) {
			return getProduct().getAllowances();
		}
		return null;
	}

	/**
	 * item level price additions
	 * @return array of the additional charges on the item
	 */
	default IZUGFeRDAllowanceCharge[] getItemCharges() {
		if (getProduct() != null) {
			return getProduct().getCharges();
		}
		return null;
	}

	/***
	 * buyer order reference document
	 * @return  the document (defaults to {@code null})
	 */
	default ReferencedDocument getBuyerOrderReferencedDocument() {
		return null;
	}

	/***
	 * seller order reference document
	 * @return  the document id (defaults to {@code null})
	 */
	default ReferencedDocument getSellerOrderReferencedDocument() {
		return null;
	}

	/***
	 * contract reference document
	 * @return  the document id (defaults to {@code null})
	 */
	default ReferencedDocument getContractReferencedDocument() {
		return null;
	}

	/***
	 * BT 132 (issue https://github.com/ZUGFeRD/mustangproject/issues/247)
	 * @deprecated use getBuyerOrderReferencedDocument.getLineID
	 * @return the line ID of the order (BT-132)
	 */
	@Deprecated(forRemoval = true, since = "2.24.1")
	default String getBuyerOrderReferencedDocumentLineID() {
		return null;
	}


	/**
	 * The price of one item excl. taxes
	 *
	 * @return The price of one item excl. taxes
	 */
	BigDecimal getPrice();

	/**
	 * @deprecated use getPrice
	 */
	@Override
	@Deprecated
	default BigDecimal getValue() {
		return getPrice();
	}

	/**
	 * how many get billed
	 *
	 * @return the quantity of the item
	 */
	@Override
	BigDecimal getQuantity();

	/**
	 * how many items units per price
	 *
	 * @return item units per price
	 */
	default BigDecimal getBasisQuantity() {
		return BigDecimal.ONE.setScale(4);
	}

	default BigDecimal getLineTotalAmount() {
		return null;
	}

	/***
	 * allows to specify multiple references (billing information)
	 * @return the referenced documents
	 */
	default IReferencedDocument[] getAdditionalReferences() {
		return null;
	}


	/***
	 * allows to specify multiple(!) referenced documents along with e.g. their typecodes
	 * @return the referenced documents
	 */
	default IReferencedDocument[] getReferencedDocuments() {
		return null;
	}
	/***
	 * descriptive texts
	 * @return an array of strings of item specific "includedNotes", text values
	 */
	default String[] getNotes() {
		return null;
	}


	/***
	 * specifies the item level delivery period (there is also one on document level),
	 * this will be included in a BillingSpecifiedPeriod element
	 * @return the beginning of the delivery period
	 */
	default Date getDetailedDeliveryPeriodFrom() {
		return null;
	}

	/**
	 * LocalDate variant of {@link #getDetailedDeliveryPeriodFrom()}, converted in the default zone, see {@link DateConversion}
	 *
	 * @return the calendar day, or null
	 */
	@JsonIgnore
	default LocalDate getDetailedDeliveryPeriodFromAsLocalDate() {
		return DateConversion.toLocalDate(getDetailedDeliveryPeriodFrom());
	}

	/***
	 * specifies the item level delivery period (there is also one on document level),
	 * this will be included in a BillingSpecifiedPeriod element
	 * @return the end of the delivery period
	 */
	default Date getDetailedDeliveryPeriodTo() {
		return null;
	}

	/**
	 * LocalDate variant of {@link #getDetailedDeliveryPeriodTo()}, converted in the default zone, see {@link DateConversion}
	 *
	 * @return the calendar day, or null
	 */
	@JsonIgnore
	default LocalDate getDetailedDeliveryPeriodToAsLocalDate() {
		return DateConversion.toLocalDate(getDetailedDeliveryPeriodTo());
	}

	/***
	 *
	 * @return the line ID
	 */
	default String getId() {
		return null;
	}

	/***
	 * for sub invoice lines in ZUGFeRD Extended: the line ID of the parent line
	 * @return the parent line ID or null if this is a top-level line
	 */
	default String getParentLineID() {
		return null;
	}

	/***
	 * for sub invoice lines in ZUGFeRD Extended: the status reason code
	 * determines if a line is relevant for calculation
	 * @return DETAIL, GROUP, INFORMATION or null for standard lines
	 */
	default String getLineStatusReasonCode() {
		return null;
	}

	/***
	 * checks if this line should be included in sum calculation.
	 * GROUP and INFORMATION lines are not calculation-relevant,
	 * only DETAIL lines (or lines without status code) are.
	 * @return true if the line should be included in calculation
	 */
	@com.fasterxml.jackson.annotation.JsonIgnore
	default boolean isCalculationRelevant() {
		String status = getLineStatusReasonCode();
		// null means standard line (backwards compatible), DETAIL is explicitly relevant
		return status == null || "DETAIL".equals(status);
	}

	/**
	 * A grouping of business terms to indicate accounting-relevant free texts including a qualification of these.
	 *
	 * The information are written to the same xml nodes like {@link #getNotes()} but with explicit subjectCode.
	 * @return list of the notes
	 */
	default List<IncludedNote> getNotesWithSubjectCode() {
		return null;
	}

	/***
	 * BT-133 invoice line buyer accounting reference.
	 * @return the buyer accounting reference for this invoice line
	 */
	default String getAccountingReference() {
		return null;
	}

	default LineCalculator getCalculation() {
		return new LineCalculator(this);
	}

    /***
	 * For line seller
	 * @return the seller
	 */
	default TradeParty getLineSeller() {
		return null;
	}

	default TradeParty getLineShipTo() {
		return null;
	}

	/**
	 * get delivery note document ID (per Item - ZUGFeRD EXTENDED)
	 * rsm:SupplyChainTradeTransaction/ram:IncludedSupplyChainTradeLineItem/ram:SpecifiedLineTradeDelivery/ram:DeliveryNoteReferencedDocument/IssuerAssignedID
	 * @deprecated use getDeliveryNoteReferencedDocument.getIssuerAssignedID
	 * @return the ID of the delivery note document
	 */
	@Deprecated(forRemoval = true, since = "2.24.1")
	default String getDeliveryNoteReferencedDocumentID() {
		return null;
	}

	/**
	 * get delivery note document date (per Item - ZUGFeRD EXTENDED)
	 * rsm:SupplyChainTradeTransaction/ram:IncludedSupplyChainTradeLineItem/ram:SpecifiedLineTradeDelivery/ram:DeliveryNoteReferencedDocument/FormattedIssueDateTime
	 * @deprecated use getDeliveryNoteReferencedDocument.getFormattedIssueDateTime
	 * @return the date of the delivery note document
	 */
	@Deprecated(forRemoval = true, since = "2.24.1")
	default Date getDeliveryNoteReferencedDocumentDate() {
		return null;
	}

	/**
	 * LocalDate variant of {@link #getDeliveryNoteReferencedDocumentDate()}, converted in the default zone, see {@link DateConversion}
	 *
	 * @return the calendar day, or null
	 */
	@JsonIgnore
	default LocalDate getDeliveryNoteReferencedDocumentDateAsLocalDate() {
		return DateConversion.toLocalDate(getDeliveryNoteReferencedDocumentDate());
	}

	/**
	 * get delivery note document LineID (per Item - ZUGFeRD EXTENDED)
	 * rsm:SupplyChainTradeTransaction/ram:IncludedSupplyChainTradeLineItem/ram:SpecifiedLineTradeDelivery/ram:DeliveryNoteReferencedDocument/LineID
	 * @deprecated use getDeliveryNoteReferencedDocument.getLineID
	 * @return the LineID of the delivery note document item
	 */
	@Deprecated(forRemoval = true, since = "2.24.1")
	default String getDeliveryNoteReferencedDocumentLineID() {
		return null;
	}

	/**
	 * get despatch advice document (per Item - ZUGFeRD EXTENDED)
	 * rsm:SupplyChainTradeTransaction/ram:IncludedSupplyChainTradeLineItem/ram:SpecifiedLineTradeDelivery/ram:DespatchAdviceReferencedDocument
	 *
	 * @return the ID of the despatch advice document
	 */
	default ReferencedDocument getDespatchAdviceReferencedDocument() {
		return null;
	}

	/**
	 * get delivery note document (per Item - ZUGFeRD EXTENDED)
	 * rsm:SupplyChainTradeTransaction/ram:IncludedSupplyChainTradeLineItem/ram:SpecifiedLineTradeDelivery/ram:DeliveryNoteReferencedDocument/
	 *
	 * @return the ID of the delivery note document
	 */
	default ReferencedDocument getDeliveryNoteReferencedDocument() {
		return null;
	}
}
