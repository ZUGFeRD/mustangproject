/** **********************************************************************
 *
 * Copyright 2020 Jochen Staerk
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


import java.io.IOException;
import java.io.InputStream;

import org.apache.pdfbox.preflight.PreflightDocument;
import org.apache.pdfbox.preflight.ValidationResult;
import org.apache.pdfbox.preflight.exception.ValidationException;
import org.apache.pdfbox.preflight.parser.PreflightParser;

import jakarta.activation.DataSource;

/***
 * exports a Deliver-X file
 */
public class DXExporterFromA1 extends DXExporterFromA3 {

	/***
	 * constructor
	 */
	public DXExporterFromA1() {
		setZUGFeRDVersion(ZUGFeRDExporterFromA3.defaultZUGFeRDVersion);

	}

	@Override
	public DXExporterFromA1 ignorePDFAErrors() {
		this.ignorePDFAErrors = true;
		return this;
	}

	private static boolean isValidA1(DataSource dataSource) throws IOException {
		return getPDFAParserValidationResult(PreflightParserHelper.createPreflightParser (dataSource));
	}

	private static boolean getPDFAParserValidationResult(PreflightParser parser) throws IOException {
		/*
		 * Parse the PDF file with PreflightParser that inherits from the
		 * NonSequentialParser. Some additional controls are present to check a set of
		 * PDF/A requirements. (Stream length consistency, EOL after some Keyword...)
		 */
		// might add a Format.PDF_A1A as parameter and iterate through A1 and A3

		try (PreflightDocument document = (PreflightDocument) parser.parse()) {
			/*
			 * Once the syntax validation is done, the parser can provide a
			 * PreflightDocument (that inherits from PDDocument) This document process the
			 * end of PDF/A validation.
			 */

			ValidationResult res = document.validate();

			// Get validation result
			return res.isValid();
		} catch (ValidationException e) {
			/*
			 * the parse method can throw a SyntaxValidationException if the PDF file can't
			 * be parsed. In this case, the exception contains an instance of
			 * ValidationResult
			 */
			return false;
		}
	}


	@Override
	public DXExporterFromA1 setProfile(Profile p) {
		return (DXExporterFromA1) super.setProfile(p);
	}
	@Override
	public DXExporterFromA1 setProfile(String profileName) {
		return (DXExporterFromA1) super.setProfile(profileName);
	}

	@Override
	public boolean ensurePDFIsValid(final DataSource dataSource) throws IOException {
		if (!ignorePDFAErrors && !isValidA1(dataSource)) {
			throw new IOException("File is not a valid PDF/A input file");
		}
		return true;
	}

	@Override
	public DXExporterFromA1 load(String pdfFilename) throws IOException {
		return (DXExporterFromA1) super.load(pdfFilename);
	}
	@Override
	public DXExporterFromA1 load(byte[] pdfBinary) throws IOException {
		return (DXExporterFromA1) super.load(pdfBinary);
	}
	@Override
	public DXExporterFromA1 load(InputStream pdfSource) throws IOException {
		return (DXExporterFromA1) super.load(pdfSource);
	}
	@Override
	public DXExporterFromA1 setCreator(String creator) {
		return (DXExporterFromA1) super.setCreator(creator);
	}
	@Override
	public DXExporterFromA1 setConformanceLevel(PDFAConformanceLevel newLevel) {
		return (DXExporterFromA1) super.setConformanceLevel(newLevel);
	}

	@Override
	public DXExporterFromA1 setProducer(String producer) {
		return (DXExporterFromA1) super.setProducer(producer);
	}

	@Override
	public DXExporterFromA1 setTitle(String title) {
		return (DXExporterFromA1) super.setTitle(title);
	}

	@Override
	public DXExporterFromA1 setSubject(String subject) {
		return (DXExporterFromA1) super.setSubject(subject);
	}

	@Override
	public DXExporterFromA1 setKeywords(String keywords) {
		return (DXExporterFromA1) super.setKeywords(keywords);
	}

	@Override
	public DXExporterFromA1 setZUGFeRDVersion(int version) {
		return (DXExporterFromA1) super.setZUGFeRDVersion(version);
	}
	@Override
	public DXExporterFromA1 setXML(byte[] zugferdData) throws IOException {
		return (DXExporterFromA1) super.setXML(zugferdData);
	}

	@Override
	public DXExporterFromA1 disableAutoClose(boolean disableAutoClose) {
		return (DXExporterFromA1) super.disableAutoClose(disableAutoClose);
	}
	/**
	 * only convert the PDF/A-1 to PDF/A-3, without adding Deliver-X XML and metadata
	 * @return fluent setter
	 */
	public DXExporterFromA1 convertOnly() {
		setAttachZUGFeRDHeaders(false);
		return this;
	}

}
