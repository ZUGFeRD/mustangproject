package org.mustangproject.commandline;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

public class CliIT {

	public static File getResourceAsFile(String resourcePath) {
		try {
			InputStream in = ClassLoader.getSystemClassLoader().getResourceAsStream(resourcePath);
			if (in == null) {
				return null;
			}

			File tempFile = File.createTempFile(String.valueOf(in.hashCode()), ".tmp");
			tempFile.deleteOnExit();

			try (FileOutputStream out = new FileOutputStream(tempFile)) {
				// copy stream
				byte[] buffer = new byte[1024];
				int bytesRead;
				while ((bytesRead = in.read(buffer)) != -1) {
					out.write(buffer, 0, bytesRead);
				}
			}
			return tempFile;
		} catch (IOException e) {
			return null;
		}
	}

	@Test
	public void testCii2Ubl() throws Exception {
		Path output = Paths.get("target/ubl.xml");
		Files.deleteIfExists(output);
		// failsafe passes the path of the shaded jar, which only exists after the package phase,
		// when running from an IDE instead just take what is in target
		String configuredJar = System.getProperty("cli.jar");
		Path jar = configuredJar != null ? Paths.get(configuredJar)
			: Files.newDirectoryStream(Paths.get("target"), "Mustang-CLI-*.jar").iterator().next();
		ProcessBuilder pb = new ProcessBuilder("java", "-jar", jar.toString(),
			"--action", "ubl", "--source", "src/test/resources/cii.xml", "--out",
			output.toString());
		pb.redirectErrorStream(true);
		Process process = pb.start();
		String result = getOutput(process);
		process.waitFor(10, TimeUnit.SECONDS);
		if (!result.isEmpty()) {
			System.out.println(result);
		}
		assertTrue(Files.readString(output).contains("Invoice"));
	}

	/**
	 * Factur-X 1 (= ZUGFeRD 2.x) uses the Factur-X conventions for the hybrid PDF, and the XMP
	 * ConformanceLevel has to match the profile of the embedded XML (Factur-X BR-HYBRID-04 to -15).
	 */
	@Test
	public void testCombineFX1UsesFacturXConventions() throws Exception {
		Path output = Paths.get("target/combined-fx1.pdf");
		// cii.xml declares EN 16931, EXTENDED is requested on purpose
		String result = combine(output, "fx", "1");
		assertTrue(result.contains("Using EN16931"), "mismatching profile is reported");
		assertFalse(result.contains("ZUGFeRD 2.0"), "no ZUGFeRD 2.0 warning");

		String pdf = new String(Files.readAllBytes(output), java.nio.charset.StandardCharsets.ISO_8859_1);
		assertTrue(pdf.contains("(factur-x.xml)"), "embedded file is named factur-x.xml");
		assertFalse(pdf.contains("zugferd-invoice.xml"), "no ZUGFeRD 2.0 file name");
		assertTrue(pdf.contains("urn:factur-x:pdfa:CrossIndustryDocument:invoice:1p0#"), "Factur-X XMP namespace");
		assertTrue(pdf.contains("fx:ConformanceLevel>EN 16931<"), "XMP ConformanceLevel matches the XML");
		assertTrue(pdf.contains("fx:Version>1.0<"), "XMP version is 1.0");
	}

	/**
	 * --format zf --version 2 creates a ZUGFeRD 2.0 file (zugferd-invoice.xml, XMP prefix zf)
	 * and warns that Factur-X 1 should be used for ZUGFeRD 2.x.
	 */
	@Test
	public void testCombineZF2CreatesZUGFeRD20AndWarns() throws Exception {
		Path output = Paths.get("target/combined-zf2.pdf");
		String result = combine(output, "zf", "2");
		assertTrue(result.contains("creates a ZUGFeRD 2.0 file"), "ZUGFeRD 2.0 warning");
		assertTrue(result.contains("--format fx --version 1"), "warning recommends Factur-X 1");

		String pdf = new String(Files.readAllBytes(output), java.nio.charset.StandardCharsets.ISO_8859_1);
		assertTrue(pdf.contains("(zugferd-invoice.xml)"), "embedded file is named zugferd-invoice.xml");
		assertFalse(pdf.contains("factur-x.xml"), "no Factur-X file name");
		assertTrue(pdf.contains("urn:zugferd:pdfa:CrossIndustryDocument:invoice:2p0#"), "ZUGFeRD XMP namespace");
		assertFalse(pdf.contains("urn:factur-x:pdfa:CrossIndustryDocument:invoice:1p0#"), "no Factur-X XMP namespace");
	}

	/**
	 * The ConformanceLevel also has to follow the XML if it uses a profile ID of ZUGFeRD 2.0 (#1392).
	 */
	@Test
	public void testCombineZF2RecognizesZUGFeRD20ProfileIDs() throws Exception {
		String[][] profiles = {
			{"urn:zugferd.de:2p0:minimum", "MINIMUM"},
			{"urn:zugferd.de:2p0:basicwl", "BASIC WL"},
			{"urn:cen.eu:en16931:2017#compliant#urn:zugferd.de:2p0:basic", "BASIC"},
		};
		String cii = Files.readString(Paths.get("src/test/resources/cii.xml"));
		for (String[] profile : profiles) {
			Path xml = Paths.get("target/zf20.xml");
			Files.writeString(xml, cii.replace(">urn:cen.eu:en16931:2017<", ">" + profile[0] + "<"));
			Path output = Paths.get("target/combined-zf20-profile.pdf");
			// EXTENDED is requested on purpose
			combine(xml, output, "zf", "2");

			String pdf = new String(Files.readAllBytes(output), java.nio.charset.StandardCharsets.ISO_8859_1);
			assertTrue(pdf.contains("(zugferd-invoice.xml)"), "embedded file is named zugferd-invoice.xml");
			assertTrue(pdf.contains("zf:ConformanceLevel>" + profile[1] + "<"), "XMP ConformanceLevel matches " + profile[0]);
		}
	}

	private String combine(Path output, String format, String version) throws Exception {
		return combine(Paths.get("src/test/resources/cii.xml"), output, format, version);
	}

	private String combine(Path xml, Path output, String format, String version) throws Exception {
		Files.deleteIfExists(output);
		String configuredJar = System.getProperty("cli.jar");
		Path jar = configuredJar != null ? Paths.get(configuredJar)
			: Files.newDirectoryStream(Paths.get("target"), "Mustang-CLI-*.jar").iterator().next();
		ProcessBuilder pb = new ProcessBuilder("java", "-jar", jar.toString(),
			"--action", "combine", "--source", "src/test/resources/EmptyPDFA1.pdf",
			"--source-xml", xml.toString(), "--out", output.toString(),
			"--format", format, "--version", version, "--profile", "T", "--no-additional-attachments",
			"--disable-file-logging");
		pb.redirectErrorStream(true);
		Process process = pb.start();
		String result = getOutput(process);
		process.waitFor(30, TimeUnit.SECONDS);
		System.out.println(result);
		return result;
	}

	/** the PDF report is written in the requested language, an unknown one is rejected */
	@Test
	public void testValidateLogAsPDFLanguage() throws Exception {
		Path report = Paths.get("target/cii_result.pdf");
		assertTrue(validateLogAsPDF(report, "fr").contains("<validation"));
		assertTrue(Files.exists(report));
		String pdf = new String(Files.readAllBytes(report), java.nio.charset.StandardCharsets.ISO_8859_1);
		assertTrue(pdf.contains("/Lang (fr"), "the PDF is marked as French");

		assertTrue(validateLogAsPDF(report, "xx").contains("Unknown language 'xx'"));
		assertFalse(Files.exists(report));
	}

	private String validateLogAsPDF(Path report, String language) throws Exception {
		Files.deleteIfExists(report);
		String configuredJar = System.getProperty("cli.jar");
		Path jar = configuredJar != null ? Paths.get(configuredJar)
			: Files.newDirectoryStream(Paths.get("target"), "Mustang-CLI-*.jar").iterator().next();
		ProcessBuilder pb = new ProcessBuilder("java", "-jar", jar.toAbsolutePath().toString(),
			"--action", "validate", "--source", Paths.get("src/test/resources/cii.xml").toAbsolutePath().toString(),
			"--log-as-pdf", "--language", language, "--disable-file-logging");
		// the report is written to the working directory
		pb.directory(new File("target"));
		pb.redirectErrorStream(true);
		Process process = pb.start();
		String result = getOutput(process);
		process.waitFor(30, TimeUnit.SECONDS);
		return result;
	}

	private String getOutput(Process process) throws IOException {
		BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
		StringBuilder builder = new StringBuilder();
		String line;
		while ((line = reader.readLine()) != null) {
			builder.append(line);
			builder.append(System.lineSeparator());
		}
		return builder.toString();
	}

	@Test
	public void testMetric() {
		StatRun sr = new StatRun();
		File tempFile = getResourceAsFile("corrupt-factur-x-waytoosmall.pdf");

		FileChecker fc = new FileChecker(tempFile.getAbsolutePath(), sr);

		fc.checkForZUGFeRD();
		System.out.print(fc.getOutputLine());


	}

}
