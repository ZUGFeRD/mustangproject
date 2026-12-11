package org.mustangproject.ZUGFeRD;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.mustangproject.util.DateConversion;
import java.time.LocalDate;
import java.util.Date;

/**
 * a document referenced e.g. by an invoice or an item
 */
public interface IReferencedDocument {

	/***
	 * sets an ID assigned by the sender
	 * @return String of an ID
	 */
	String getIssuerAssignedID();

	/***
	 * sets a line ID assigned by the sender
	 * @return String of a lineID
	 */
	String getLineID();

	/***
	 * which type is the document? e.g. "916" for additional invoice related
	 * @return string of a most likely numeric code
	 */
	String getTypeCode();

	/***
	 * sets the Name assigned by the sender
	 * @return String of the Name
	 */
	default String getName() {
		return null;
	}

	/***
	 * type of the reference of this line, a UNTDID 1153 code
	 * @return String of a code
	 */
	String getReferenceTypeCode();

	/***
	 *
	 * issue date of this line
	 *
	 * @return date of the issue
	 */
	Date getFormattedIssueDateTime();

	/**
	 * LocalDate variant of {@link #getFormattedIssueDateTime()}, converted in the default zone, see {@link DateConversion}
	 *
	 * @return the calendar day, or null
	 */
	@JsonIgnore
	default LocalDate getFormattedIssueDateTimeAsLocalDate() {
		return DateConversion.toLocalDate(getFormattedIssueDateTime());
	}

	/***
	 * @return this particular cash discount as cross industry invoice XML
	 */
	String getAsCII(Profile profile);
}
