package org.mustangproject.validator;

import org.mustangproject.XMLTools;

/***
 * an entry in a validation result, usually a warning or an error, along with some data like location
 */
public class ValidationResultItem {
	protected String message, location;
	protected int section = -1;
	protected String id = ""; // e.g. "FX-SCH-A-000026"


	private ESeverity severity = ESeverity.error;
	private String criterion;


	private String stacktrace;
	private boolean hasBeenOutputted;


	private EPart part;
	private XMLTools xt;

	/**
	 * creates a finding
	 * @param sev the severity
	 * @param msg the message
	 */
	public ValidationResultItem(ESeverity sev, String msg) {
		setSeverity(sev);
		setMessage(msg);
		xt = new XMLTools();
	}
	/**
	 * @param msg the message of the finding
	 * @return this item, for a fluent interface
	 */
	public ValidationResultItem setMessage(String msg) {
		message = msg;
		return this;
	}

	/**
	 * @param sec the section, i.e. the error type code, of the finding
	 * @return this item, for a fluent interface
	 */
	public ValidationResultItem setSection(int sec) {
		section = sec;
		return this;
	}
	/**
	 * @param loc the location of the finding, usually an XPath
	 * @return this item, for a fluent interface
	 */
	public ValidationResultItem setLocation(String loc) {
		location = loc;
		return this;
	}
	/**
	 * @param loc the part of the file the finding refers to, e.g. the PDF or the XML
	 * @return this item, for a fluent interface
	 */
	public ValidationResultItem setPart(EPart loc) {
		part = loc;
		return this;
	}
	public EPart getPart() {
		return part;
	}
	/**
	 * @param sev the severity of the finding
	 * @return this item, for a fluent interface
	 */
	public ValidationResultItem setSeverity(ESeverity sev) {
		severity = sev;
		return this;
	}
	/**
	 * @param stack the stack trace of the exception causing the finding
	 * @return this item, for a fluent interface
	 */
	public ValidationResultItem setStacktrace(String stack) {
		stacktrace = stack;
		return this;
	}


	/**
	 * @return the finding as XML element of the validation report, its name is the severity (error, exception,
	 * warning or notice). Marks the item as output, see {@link #getXMLOnce()}.
	 */
	public String getXML() {
		String tagname = "error";
		if (severity == ESeverity.exception) {
			tagname = "exception";
		} else if (severity == ESeverity.warning) {
			tagname = "warning";
		} else if (severity == ESeverity.notice) {
			tagname = "notice";
		}
		String additionalAttributes = "";
		String additionalContents = "";
		if (section != -1) {
			additionalAttributes += " type=\"" + section + "\"";
		}
		if (location != null) {
			additionalAttributes += " location=\"" + xt.escapeAttributeEntities(location) + "\"";
		}
		if (criterion != null) {
			additionalAttributes += " criterion=\"" + xt.escapeAttributeEntities(criterion) + "\"";
		}
		if (stacktrace != null) {
			additionalContents += "<stacktrace>" + xt.escapeAttributeEntities(stacktrace) + "</stacktrace>";
		}
		hasBeenOutputted = true;
		return "<" + tagname + additionalAttributes + ">" + xt.escapeElementEntities(message + additionalContents) + "</" + tagname + ">";
	}

	/**
	 * @return the finding as XML like {@link #getXML()}, or an empty string if it has already been output
	 */
	public String getXMLOnce() {
		if (!hasBeenOutputted) {
			return getXML();
		} else {
			return "";
		}
	}

	/**
	 * @param test the test of the rule which failed, e.g. the Schematron test expression
	 * @return this item, for a fluent interface
	 */
	public ValidationResultItem setCriterion(String test) {
		 criterion = test;
		 return this;
	}
	public ESeverity getSeverity() {
		return severity;
	}

	/**
	 * @param id the ID of the rule which failed, e.g. BR-01
	 * @return this item, for a fluent interface
	 */
	public ValidationResultItem setID(String id) {
		this.id = id;
		return this;
	}

	public String getID() {
		return id;
	}

	public int getSection() {
		return section;
	}

	public String getMessage() {
		return message;
	}

	public String getLocation() {
		return location;
	}

}
