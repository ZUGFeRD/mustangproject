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
 * generates the XML of a transaction for a certain profile
 */
public interface IXMLProvider {

	/**
	 * @return the generated XML, see {@link #generateXML(IExportableTransaction)}
	 */
	byte[] getXML();

	/**
	 * generate the XML of the transaction, afterwards available via {@link #getXML()}
	 * @param trans the transaction, e.g. an invoice
	 */
	void generateXML(IExportableTransaction trans);

	/**
	 * @param p the profile to generate the XML for
	 */
	void setProfile(Profile p);

	/**
	 * @return the profile the XML is generated for
	 */
	Profile getProfile();
}
