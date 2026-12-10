package org.mustangproject;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * an ID with an optional scheme, e.g. a GTIN (scheme 0160) or a GLN (scheme 0088)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class SchemedID {
	protected String scheme;
	protected String id;

	/**
	 * bean constructor
	 */
	public SchemedID() {
	}

	/**
	 * @param scheme the scheme of the ID, e.g. 0088 for GLN
	 * @param id the ID
	 */
	public SchemedID(String scheme, String id) {
		setScheme(scheme);
		setId(id);
	}

	public String getScheme() {
		return scheme;
	}

	/**
	 * @param scheme the scheme of the ID, e.g. 0088 for GLN
	 * @return fluent setter
	 */
	public SchemedID setScheme(String scheme) {
		this.scheme = scheme;
		return this;
	}

	public String getID() {
		return id;
	}

	/**
	 * @param id the ID
	 * @return fluent setter
	 */
	public SchemedID setId(String id) {
		this.id = id;
		return this;
	}

	@Override
	public String toString() {
		return "SchemedID{scheme='" + scheme + "', id='" + id + "'}";
	}

}
