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

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;

import jakarta.activation.DataSource;
import org.mustangproject.FileAttachment;

/**
 * exporter which embeds the XML of a transaction into a PDF/A-3, i.e. creates a ZUGFeRD/Factur-X or Order-X PDF
 */
public interface IZUGFeRDExporter extends Closeable, IExporter {
	/**
	 * factory: loads a PDF file and returns an appropriate exporter
	 *
	 * @param pdfFilename binary of a PDF/A1 compliant document
	 * @return the generated exporter
	 * @throws IOException if anything is wrong with filename
	 */
	IZUGFeRDExporter load(String pdfFilename) throws IOException;

	/**
	 * Makes A PDF/A3a-compliant document from a PDF-A1 compliant document (on the
	 * metadata level, this will not e.g. convert graphics to JPG-2000)
	 *
	 * @param pdfBinary binary of a PDF/A1 compliant document
	 * @return the generated exporter
	 * @throws IOException (should not happen at all)
	 */
	IZUGFeRDExporter load(byte[] pdfBinary) throws IOException;

	/**
	 * Makes A PDF/A3a-compliant document from a PDF-A1 compliant document (on the
	 * metadata level, this will not e.g. convert graphics to JPG-2000)
	 *
	 * @param pdfSource source to read a PDF/A1 compliant document from
	 * @throws IOException if anything is wrong with inputstream
	 * @return the generated ZUGFeRDExporter
	 */
	IZUGFeRDExporter load(InputStream pdfSource) throws IOException;

	/***
	 * sets the name of the author
	 * @param creator the name of the author
	 * @return fluent setter
	 */
	IZUGFeRDExporter setCreator(String creator);
	/**
	 * @param newLevel the PDF/A conformance level, e.g. {@link PDFAConformanceLevel#UNICODE}
	 * @return fluent setter
	 */
	IZUGFeRDExporter setConformanceLevel(PDFAConformanceLevel newLevel);
	/**
	 * @param enablePDFAttachmentCompression whether embedded files shall be compressed
	 * @return fluent setter
	 */
	IZUGFeRDExporter setEnablePDFAttachmentCompression(boolean enablePDFAttachmentCompression);
	/**
	 * @param enablePDFCompression whether the PDF shall be compressed on save
	 * @return fluent setter
	 */
	IZUGFeRDExporter setEnablePDFCompression(boolean enablePDFCompression);

	/***
	 * set the PDF "producer" application attribute
	 * @param producer the name of the application producing the PDF
	 * @return fluent setter
	 */
	IZUGFeRDExporter setProducer(String producer);
	/**
	 * @param title the PDF title
	 * @return fluent setter
	 */
	IZUGFeRDExporter setTitle(String title);
	/**
	 * @param subject the PDF subject
	 * @return fluent setter
	 */
	IZUGFeRDExporter setSubject(String subject);
	/**
	 * @param keywords the PDF keywords
	 * @return fluent setter
	 */
	IZUGFeRDExporter setKeywords(String keywords);
	/**
	 * @param version the ZUGFeRD version, 1 or 2 (2 includes Factur-X)
	 * @return fluent setter
	 */
	IZUGFeRDExporter setZUGFeRDVersion(int version);
	/**
	 * @param dataSource the source PDF
	 * @return true if the source PDF is valid input for this exporter
	 * @throws IOException if the PDF is not valid input or can not be read
	 */
	boolean ensurePDFIsValid(DataSource dataSource) throws IOException;

	/***
	 * Allow to manually specify XML to attach to the PDF/A file
	 * @param zugferdData XML
	 * @return fluent setter
	 * @throws IOException if the XML can not be processed
	 */
	IZUGFeRDExporter setXML(byte[] zugferdData) throws IOException;

	/***
	 * by default (and intention), a ZUGFeRD-2 file will be written with
	 * Factur-X namespace. This function allows to use the deprecated ZUGFeRD namespace.
	 * @return fluent setter
	 */
	IZUGFeRDExporter disableFacturX();
	/**
	 * @param zugferdConformanceLevel the profile, e.g. Profiles.getByName("EN16931")
	 * @return fluent setter
	 */
	IZUGFeRDExporter setProfile(Profile zugferdConformanceLevel);
	/**
	 * @param ver the ZUGFeRD version
	 * @return the namespace of the XMP metadata for the version, the Factur-X one unless Factur-X has been disabled
	 */
	String getNamespaceForVersion(int ver);
	/**
	 * @param ver the ZUGFeRD version
	 * @return the prefix of the XMP metadata, fx for Factur-X, zf otherwise
	 */
	String getPrefixForVersion(int ver) ;
	/**
	 * @param disableAutoClose true to keep the document open after export, false to close it automatically
	 * @return fluent setter
	 */
	IZUGFeRDExporter disableAutoClose(boolean disableAutoClose);

	/***
	 * attach an additional PDF file attachment for Factur-X attachments
	 * (for attached files embedded into XML, within Germany domestically preferred,
	 * please refer to @see Invoice.embedFileInXML)
	 * @param file mime type and data
	 */
	void attachFile(FileAttachment file);

	/***
	 * attach an additional PDF file attachment for Factur-X attachments
	 * (for attached files embedded into XML, within Germany domestically preferred,
	 * please refer to @see Invoice.embedFileInXML
	 *
	 * @param filename the filename to be suggested
	 * @param data the binary data
	 * @param mimetype the mime type, from the list of allowed mime types
	 * @param relation the PDF relation
	 */
	void attachFile(String filename, byte[] data, String mimetype, String relation);

	/**
	 * @return the XML provider generating the embedded XML
	 */
	IXMLProvider getProvider();

}
