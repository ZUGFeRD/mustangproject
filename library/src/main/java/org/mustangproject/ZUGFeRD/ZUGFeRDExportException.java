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
 * thrown if a ZUGFeRD/Factur-X file can not be exported
 */
public class ZUGFeRDExportException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	/**
	 * creates an exception without message
	 */
	public ZUGFeRDExportException() {
	}

	/**
	 * @param message the detail message
	 */
	public ZUGFeRDExportException(String message) {
		super(message);
	}

	/**
	 * @param message the detail message
	 * @param cause the cause
	 */
	public ZUGFeRDExportException(String message, Throwable cause) {
		super(message, cause);
	}

	/**
	 * @param cause the cause
	 */
	public ZUGFeRDExportException(Throwable cause) {
		super(cause);
	}
}
