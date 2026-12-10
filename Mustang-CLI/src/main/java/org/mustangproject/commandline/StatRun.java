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
package org.mustangproject.commandline;

import java.math.BigDecimal;

/***
 * recursive check through directories on how many files are e.g. ZUGFeRD
 */
public class StatRun {
	private int pdfCount;
	private int horseCount;
	private int fileCount;
	private int dirCount;
	private BigDecimal total = BigDecimal.ZERO;
	private boolean checkFileExt = true;

	/**
	 * check all files, not only those with a PDF or XML file extension
	 */
	public void ignoreFileExtension() {
		checkFileExt = false;
	}

	/***
	 * in some cases, files need to be checked, even if they lack PDF or XML file extensions
	 * @return
	 */
	public boolean shallIgnoreFileExt() {
		return !checkFileExt;
	}

	/**
	 * count a checked file
	 */
	public void incFileCount() {
		fileCount++;
	}

	/**
	 * count a PDF file
	 */
	public void incPDFCount() {
		pdfCount++;
	}

	/**
	 * count a ZUGFeRD/Factur-X file
	 * @param version the ZUGFeRD version of the file (not yet evaluated)
	 */
	public void incZUGFeRDCount(int version) {
		horseCount++;
	}

	/**
	 * count a visited directory
	 */
	public void incDirCount() {
		dirCount++;
	}

	/***
	 * how many files were parsed
	 * @return the number
	 */
	public int getFileCount() {
		return fileCount;
	}

	public int getPDFCount() {
		return pdfCount;
	}

	public int getZUGFeRDCount() {
		return horseCount;
	}

	/***
	 * how many (sub) directories were parsed
	 * @return the number
	 */
	public int getDirCount() {
		return dirCount;
	}

	/**
	 * returns final statistics
	 *
	 * @return english string with linefeeds detailling number of files, directories, number of pdfs and of zugferd files
	 */
	public String getSummaryLine() {
		return "\r\n===================================================================\r\n" + String.format(
				"Files:\t%d\tDirs:\t%d\tPDF:\t%d\tZUGFeRD:\t%d\tTotal:\t%s\r\n",
				getFileCount(), getDirCount(), getPDFCount(), getZUGFeRDCount(), total.toString());
	}

	/**
	 * show that something is happening
	 *
	 * @return String, usually a dot
	 */
	public String getOutputLine() {
		return ".";
	}

	/**
	 * add an invoice amount to the total
	 * @param delta the amount to add
	 */
	public void incTotal(BigDecimal delta) {
		total = total.add(delta);
	}


}
