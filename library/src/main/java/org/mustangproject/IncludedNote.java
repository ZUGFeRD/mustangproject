package org.mustangproject;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * A grouping of business terms to indicate accounting-relevant free texts including a qualification of these.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class IncludedNote {
	private static final String INCLUDE_START = "<ram:IncludedNote>";
	private static final String INCLUDE_END = "</ram:IncludedNote>";
	private static final String CONTENT_START = "<ram:Content>";
	private static final String CONTENT_END = "</ram:Content>";
	private static final String SUBJECT_CODE_START = "<ram:SubjectCode>";
	private static final String SUBJECT_CODE_END = "</ram:SubjectCode>";

	private String content;

	private SubjectCode subjectCode;

	/**
	 * bean constructor
	 */
	public IncludedNote() {
	}

	/**
	 * @param content the text of the note
	 * @param subjectCode the subject of the note, null if unspecified
	 */
	public IncludedNote(String content, SubjectCode subjectCode) {
		this.content = content;
		this.subjectCode = subjectCode;
	}

	/**
	 * @param content the text of the note
	 * @return a general note (subject code AAI)
	 */
	public static IncludedNote generalNote(String content) {
		return new IncludedNote(content, SubjectCode.AAI);
	}

	/**
	 * @param content the text of the note
	 * @return a regulatory note (subject code REG)
	 */
	public static IncludedNote regulatoryNote(String content) {
		return new IncludedNote(content, SubjectCode.REG);
	}

	/**
	 * @param content the text of the note
	 * @return a legal note (subject code ABL)
	 */
	public static IncludedNote legalNote(String content) {
		return new IncludedNote(content, SubjectCode.ABL);
	}

	/**
	 * @param content the text of the note
	 * @return a customs note (subject code CUS)
	 */
	public static IncludedNote customsNote(String content) {
		return new IncludedNote(content, SubjectCode.CUS);
	}

	/**
	 * @param content the text of the note
	 * @return a seller note (subject code SUR)
	 */
	public static IncludedNote sellerNote(String content) {
		return new IncludedNote(content, SubjectCode.SUR);
	}

	/**
	 * @param content the text of the note
	 * @return a tax note (subject code TXD)
	 */
	public static IncludedNote taxNote(String content) {
		return new IncludedNote(content, SubjectCode.TXD);
	}

	/**
	 * @param content the text of the note
	 * @return an introduction note (subject code ACY)
	 */
	public static IncludedNote introductionNote(String content) {
		return new IncludedNote(content, SubjectCode.ACY);
	}

	/**
	 * @param content the text of the note
	 * @return a discount/bonus note (subject code AAK)
	 */
	public static IncludedNote discountBonusNote(String content) {
		return new IncludedNote(content, SubjectCode.AAK);
	}

	/**
	 * @param content the text of the note
	 * @return a payment term note (subject code AAB)
	 */
	public static IncludedNote paymentTermNote(String content) {
		return new IncludedNote(content, SubjectCode.AAB);
	}

	/**
	 * @param content the text of the note
	 * @return a payment detail/remittance information note (subject code PMD)
	 */
	public static IncludedNote paymentDetailRemittanceInformationNote(String content) {
		return new IncludedNote(content, SubjectCode.PMD);
	}

	/**
	 * @param content the text of the note
	 * @return an additional information note (subject code ACB)
	 */
	public static IncludedNote additionalInformationNote(String content) {
		return new IncludedNote(content, SubjectCode.ACB);
	}

	/**
	 * @param content the text of the note
	 * @return an invoice instruction note (subject code INV)
	 */
	public static IncludedNote invoiceInstructionNote(String content) {
		return new IncludedNote(content, SubjectCode.INV);
	}

	/**
	 * @param content the text of the note
	 * @return a delivery instructions note (subject code DIN)
	 */
	public static IncludedNote deliveryInstructions(String content) {
		return new IncludedNote(content, SubjectCode.DIN);
	}

	/**
	 * @param content the text of the note
	 * @return a note without subject code
	 */
	public static IncludedNote unspecifiedNote(String content) {
		return new IncludedNote(content, null);
	}

	public String getContent() {
		return content;
	}

	public SubjectCode getSubjectCode() {
		return subjectCode;
	}


	/**
	 * @param subjectCode the subject of the note, null if unspecified
	 * @return fluent setter
	 */
	public IncludedNote setSubjectCode(SubjectCode subjectCode) {
		this.subjectCode = subjectCode;
		return this;
	}

	/**
	 * @param content the text of the note
	 * @return fluent setter
	 */
	public IncludedNote setContent(String content) {
		this.content = content;
		return this;
	}


	/**
	 * @return the note as CII ram:IncludedNote element
	 */
	public String toCiiXml() {
		String result = INCLUDE_START + CONTENT_START +
			XMLTools.encodeXML(getContent()) + CONTENT_END;
		if (getSubjectCode() != null) {
			result += SUBJECT_CODE_START + getSubjectCode() + SUBJECT_CODE_END;
		}
		return result + INCLUDE_END;
	}

}
