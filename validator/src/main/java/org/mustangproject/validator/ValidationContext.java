package org.mustangproject.validator;

import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

import org.slf4j.Logger;

/***
 * the error list, and some recognized metadata, of a file in validation
 */
public class ValidationContext {
	protected Vector<ValidationResultItem> results;
	/***
	 * XML added manually to the XML result
	 */
	protected String customXML = "";
	/***
	 * the slf4j log file object
	 */
	protected Logger logger;

	private String format = "CII"; // CII or UBL
	private String generation; // generation 1 is ZF1, gen 2 is ZF2, XRechnung, Factur-X or UBL
	private String profile;
	private String signature;
	private boolean isValid = true;
	private boolean failOnWarnings;
	private boolean hasPDF;
	private String filename;

	/**
	 * creates an empty, valid context
	 * @param log the slf4j logger to report findings to, may be null to not log anything
	 */
	public ValidationContext(Logger log) {
		logger = log;
		results = new Vector<>();
	}

	/**
	 * mark that the validated file is a PDF, i.e. the XML is embedded and not standalone
	 */
	public void setHasPDF() {
		hasPDF = true;
	}

	/**
	 * @return true if the validated file is a PDF
	 */
	public boolean hasPDF() {
		return hasPDF;
	}

	/**
	 * add a finding to the results. Errors, exceptions and fatal errors, and warnings if fail on warnings
	 * is enabled, render the file invalid.
	 * @param vr the finding
	 * @throws IrrecoverableValidationError if the finding is fatal or an exception, so the validation can not continue
	 */
	public void addResultItem(ValidationResultItem vr) throws IrrecoverableValidationError {
		results.add(vr);

		if (vr.getSeverity() == ESeverity.fatal || vr.getSeverity() == ESeverity.exception || vr.getSeverity() == ESeverity.error) {
			isValid = false;
		}
		if (failOnWarnings && vr.getSeverity() == ESeverity.warning) {
			isValid = false;
		}
		if (logger != null) {
			if (vr.getSeverity() == ESeverity.fatal || vr.getSeverity() == ESeverity.exception) {
				logger.error("Fatal Error {}: {}", vr.getSection(), vr.getMessage());
			} else if (vr.getSeverity() == ESeverity.error) {
				logger.error("Error {}: {}", vr.getSection(), vr.getMessage());
			} else if (vr.getSeverity() == ESeverity.warning) {
				logger.warn("Warning {}: {}", vr.getSection(), vr.getMessage());
			} else if (vr.getSeverity() == ESeverity.notice) {
				logger.info("Notice {}: {}", vr.getSection(), vr.getMessage());
			}
		}

		if (vr.getSeverity() == ESeverity.fatal || vr.getSeverity() == ESeverity.exception) {
			throw new IrrecoverableValidationError(vr.getMessage());
		}

	}

	/**
	 * remove the XML added via {@link #addCustomXML(String)}
	 */
	public void clearCustomXML() {
		customXML = "";
	}

	/**
	 * add XML to the validation report, e.g. the info section of a validator
	 * @param XML the XML fragment to append
	 */
	public void addCustomXML(String XML) {
		customXML += XML;
	}

	public String getCustomXML() {
		return customXML;
	}

	public void setFormat(String format) {
		this.format = format;
	}

	/**
	 * set the generation of the validated format, see {@link #getGeneration()}
	 * @param version the generation, e.g. "1" for ZUGFeRD 1 or "2" for ZUGFeRD 2/Factur-X/XRechnung
	 * @return this context, for a fluent interface
	 */
	public ValidationContext setGeneration(String version) {
		this.generation = version;
		return this;
	}

	/**
	 * set the profile (guideline ID) of the validated invoice
	 * @param profile the profile, leading and trailing whitespace is removed
	 * @return this context, for a fluent interface
	 */
	public ValidationContext setProfile(String profile) {
		this.profile = profile.trim();
		return this;
	}

	/**
	 * set the signature of the validated file
	 * @param signature the signature, e.g. the PDF producer
	 * @return this context, for a fluent interface
	 */
	public ValidationContext setSignature(String signature) {
		this.signature = signature;
		return this;
	}

	/***
	 * 1st gen is ZUGFeRD 1, 2nd gen is ZUGFeRD 2 and Factur-X 1
	 * @return numeric string
	 */
	public String getGeneration() {
		return generation;
	}

	public String getProfile() {
		return profile;
	}

	public String getSignature() {
		return signature;
	}

	public boolean isValid() {
		return isValid;
	}

	/**
	 * remove all results and custom XML and mark the context as valid again, so it can be reused for another file
	 */
	public void clear() {
		results.clear();
		isValid = true;
		clearCustomXML();
	}

	/***
	 * clear the results and also forget the format, generation, profile, signature, PDF flag and filename
	 * of the previous file, e.g. before validating the next file with the same context
	 */
	public void reset() {
		clear();
		format = "CII";
		generation = null;
		profile = null;
		signature = null;
		hasPDF = false;
		filename = null;
	}

	/***
	 * get the final result
	 * @return the XML of the result
	 */
	public String getXMLResult() {
		StringBuilder res = new StringBuilder(getCustomXML());
		if (results != null && !results.isEmpty()) {
			res.append("<messages>");
			for (final ValidationResultItem validationResultItem : results) {
				// xml and pdf are handled in their respective sections
				res.append(validationResultItem.getXMLOnce()).append("\n");
			}
			res.append("</messages>");
		}
		res.append("<summary status=\"").append(isValid ? "valid" : "invalid").append("\"/>");
		return res.toString();
	}

	/***
	 *
	 * @return the unique error types as comma separated string
	 */
	public String getCSVResult() {
		final ArrayList<String> errorcodes = new ArrayList<>();
		for (final ValidationResultItem validationResultItem : results) {
			final String errorCodeStr = Integer.toString(validationResultItem.getSection());
			errorcodes.add(errorCodeStr);
		}
		return String.join(",", errorcodes);
	}

	/***
	 *
	 * @return the unique error IDs as comma separated string
	 */
	public String getCSVIDResult() {
		final ArrayList<String> errorIDs = new ArrayList<>();
		for (final ValidationResultItem validationResultItem : results) {
			if (!validationResultItem.getID().isEmpty()) {
				final String errorID = validationResultItem.getID();
				errorIDs.add(errorID);

			}
		}
		return String.join(",", errorIDs);
	}

	/**
	 * mark the validated file as invalid without adding a finding
	 */
	public void setInvalid() {
		isValid = false;
	}

	public void setFailOnWarnings(boolean failOnWarnings) {
		this.failOnWarnings = failOnWarnings;
	}

	public void setFilename(String filename) {
		this.filename = filename;
	}
	/**
	 * @return the name of the validated file, empty if there is none
	 */
	public String getFilename() {
		if (filename == null) {
			return "";
		} else {
			return filename;
		}
	}

	public String getFormat() {
		return format;
	}

	public List<ValidationResultItem> getResults() {
		return results;
	}

}
