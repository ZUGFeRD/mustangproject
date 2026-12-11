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

import java.io.IOException;
import java.io.OutputStream;

/**
 * exporter writing a transaction (e.g. an invoice) into a file or stream
 */
public interface IExporter {

	/**
	 * @param trans the transaction to export
	 * @return fluent setter
	 * @throws IOException if the transaction can not be processed
	 */
	IExporter setTransaction(IExportableTransaction trans) throws IOException;
	/**
	 * @param ZUGFeRDfilename the name of the file to write
	 * @throws IOException if the file can not be written
	 */
	void export(String ZUGFeRDfilename) throws IOException;
	/**
	 * @param output the stream to write to
	 * @throws IOException if the stream can not be written
	 */
	void export(OutputStream output) throws IOException;

}
