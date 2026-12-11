package org.mustangproject;

import org.mustangproject.ZUGFeRD.IZUGFeRDLegalOrganisation;
import org.mustangproject.util.StringUtils;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/***
 * A organization, i.e. usually a company
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class LegalOrganisation implements IZUGFeRDLegalOrganisation {

	protected SchemedID schemedID;
	protected String tradingBusinessName;

	/**
	 * bean constructor
	 */
	public LegalOrganisation() {
	}

	/**
	 * @param ID the legal registration identifier (BT-30)
	 * @param scheme the scheme of the identifier
	 */
	public LegalOrganisation(String ID, String scheme) {
		this.schemedID = new SchemedID(scheme, ID);
	}

	/**
	 * @param ID the legal registration identifier (BT-30) without scheme
	 */
	public LegalOrganisation(String ID) {
		this.schemedID = new SchemedID(null, ID);
	}

	/**
	 * @param schemedID the legal registration identifier (BT-30) including scheme
	 * @param tradingBusinessName the trading name (BT-28)
	 */
	public LegalOrganisation(SchemedID schemedID, String tradingBusinessName) {
		this.schemedID = schemedID;
		this.tradingBusinessName = tradingBusinessName;
	}

	/***
	 * XML parsing constructor
	 * @param nodes the nodelist returned e.g. from xpath
	 */
	public LegalOrganisation(NodeList nodes) {
		if (nodes.getLength() > 0) {
		/*
			will parse sth like
			<ram:SpecifiedLegalOrganization>
				<ram:ID schemeID="0002">4711</ram:ID>
				<ram:TradingBusinessName>Test GmbH &amp; Co.KG</ram:TradingBusinessName>
			</ram:SpecifiedLegalOrganization>
		 */
			for (int nodeIndex = 0; nodeIndex < nodes.getLength(); nodeIndex++) {
				Node currentItemNode = nodes.item(nodeIndex);
				if (currentItemNode.getLocalName() != null) {
					if (currentItemNode.getLocalName().equals("ID")) {
						if (currentItemNode.getAttributes().getNamedItem("schemeID") != null) {
							SchemedID gid = new SchemedID().setScheme(currentItemNode.getAttributes().getNamedItem("schemeID").getNodeValue()).setId(currentItemNode.getTextContent());
							this.setSchemedID(gid);
						} else if (StringUtils.isNotBlank(currentItemNode.getTextContent())) {
							this.setSchemedID(new SchemedID(null, currentItemNode.getTextContent()));
						}
					}
					if (currentItemNode.getLocalName().equals("TradingBusinessName") && currentItemNode.getFirstChild() != null) {
						setTradingBusinessName(currentItemNode.getFirstChild().getNodeValue());
					}
				}
			}
		}
	}

	@Override
	public SchemedID getSchemedID() {
		return this.schemedID;
	}

	@Override
	public String getTradingBusinessName() {
		return this.tradingBusinessName;
	}

	/**
	 * @param schemedID the legal registration identifier (BT-30) including scheme
	 * @return fluent setter
	 */
	public LegalOrganisation setSchemedID(SchemedID schemedID) {
		this.schemedID = schemedID;
		return this;
	}

	/**
	 * @param tradingBusinessName the trading name (BT-28)
	 * @return fluent setter
	 */
	public LegalOrganisation setTradingBusinessName(String tradingBusinessName) {
		this.tradingBusinessName = tradingBusinessName;
		return this;
	}
}
