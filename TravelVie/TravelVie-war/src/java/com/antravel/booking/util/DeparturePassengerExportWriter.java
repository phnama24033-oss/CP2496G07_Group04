package com.antravel.booking.util;

import com.antravel.booking.service.BookingView;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class DeparturePassengerExportWriter {

	private static final DateTimeFormatter DATE_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final DateTimeFormatter DATE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	private DeparturePassengerExportWriter() {
	}

	public static byte[] toXlsx(BookingView.DepartureSummary departure,
			List<BookingView.PassengerExportRow> passengers) {
		try {
			ByteArrayOutputStream output = new ByteArrayOutputStream();
			try (ZipOutputStream zip = new ZipOutputStream(output,
					StandardCharsets.UTF_8)) {
				addEntry(zip, "[Content_Types].xml",
						"<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
						+ "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
						+ "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
						+ "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
						+ "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
						+ "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
						+ "</Types>");
				addEntry(zip, "_rels/.rels",
						"<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
						+ "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
						+ "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
						+ "</Relationships>");
				addEntry(zip, "xl/workbook.xml",
						"<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
						+ "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
						+ "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
						+ "<sheets><sheet name=\"Hành khách\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
						+ "</workbook>");
				addEntry(zip, "xl/_rels/workbook.xml.rels",
						"<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
						+ "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
						+ "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
						+ "</Relationships>");
				addEntry(zip, "xl/worksheets/sheet1.xml",
						buildWorksheet(departure, passengers));
			}
			return output.toByteArray();
		} catch (IOException e) {
			throw new IllegalStateException("Không thể tạo tệp Excel.", e);
		}
	}

	public static byte[] toPdf(BookingView.DepartureSummary departure,
			List<BookingView.PassengerExportRow> passengers) {
		List<String> lines = new ArrayList<>();
		lines.add("DANH SACH HANH KHACH");
		lines.add("Tour: " + departure.getTourName());
		lines.add("Khoi hanh: " + formatDateTime(departure.getStartAt())
				+ " | Ket thuc: " + formatDateTime(departure.getEndAt()));
		lines.add("Xe: " + nullSafe(departure.getVehicleName()) + " | Bien so: "
				+ nullSafe(departure.getPlateNumber()));
		lines.add("");
		lines.add("Ho ten | Ngay sinh | So dien thoai | Ma don");
		for (BookingView.PassengerExportRow passenger : passengers) {
			lines.add(nullSafe(passenger.getFullName()) + " | "
					+ (passenger.getBirthDate() == null ? ""
					: passenger.getBirthDate().format(DATE_FORMAT))
					+ " | " + nullSafe(passenger.getPhone()) + " | #"
					+ passenger.getBookingId());
		}
		List<List<String>> pages = paginate(lines, 52);
		List<byte[]> objects = new ArrayList<>();
		objects.add(null);
		objects.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
		StringBuilder pageReferences = new StringBuilder();
		for (int index = 0; index < pages.size(); index++) {
			int pageObjectId = 4 + index * 2;
			pageReferences.append(pageObjectId).append(" 0 R ");
		}
		objects.add(ascii("<< /Type /Pages /Kids ["
				+ pageReferences + "] /Count " + pages.size() + " >>"));
		objects.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica "
				+ "/Encoding /WinAnsiEncoding >>"));
		for (int index = 0; index < pages.size(); index++) {
			int pageObjectId = 4 + index * 2;
			int streamObjectId = pageObjectId + 1;
			byte[] stream = buildPdfPage(pages.get(index));
			objects.add(ascii("<< /Type /Page /Parent 2 0 R "
					+ "/MediaBox [0 0 595 842] "
					+ "/Resources << /Font << /F1 3 0 R >> >> "
					+ "/Contents " + streamObjectId + " 0 R >>"));
			ByteArrayOutputStream streamObject = new ByteArrayOutputStream();
			try {
				streamObject.write(ascii("<< /Length " + stream.length
						+ " >>\nstream\n"));
				streamObject.write(stream);
				streamObject.write(ascii("\nendstream"));
			} catch (IOException e) {
				throw new IllegalStateException("Không thể tạo tệp PDF.", e);
			}
			objects.add(streamObject.toByteArray());
		}
		return buildPdf(objects);
	}

	private static String buildWorksheet(
			BookingView.DepartureSummary departure,
			List<BookingView.PassengerExportRow> passengers) {
		StringBuilder xml = new StringBuilder(
				"<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
				+ "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
		int rowNumber = 1;
		xml.append(row(rowNumber, cell(rowNumber, "Tour",
				departure.getTourName())));
		rowNumber++;
		xml.append(row(rowNumber, cell(rowNumber, "Chuyến",
				"#" + departure.getDepartureId(), "Khởi hành",
				formatDateTime(departure.getStartAt()))));
		rowNumber++;
		xml.append(row(rowNumber, cell(rowNumber, "Kết thúc",
				formatDateTime(departure.getEndAt()))));
		rowNumber++;
		xml.append(row(rowNumber, cell(rowNumber, "Họ tên", "Ngày sinh",
				"Số điện thoại", "Mã đơn")));
		rowNumber++;
		for (BookingView.PassengerExportRow passenger : passengers) {
			xml.append(row(rowNumber, cell(rowNumber,
					nullSafe(passenger.getFullName()),
					passenger.getBirthDate() == null ? ""
							: passenger.getBirthDate().format(DATE_FORMAT),
					nullSafe(passenger.getPhone()),
					"#" + passenger.getBookingId())));
			rowNumber++;
		}
		return xml.append("</sheetData></worksheet>").toString();
	}

	private static String row(int rowNumber, String cells) {
		return "<row r=\"" + rowNumber + "\">" + cells + "</row>";
	}

	private static String cell(int rowNumber, String... values) {
		StringBuilder cells = new StringBuilder();
		for (int index = 0; index < values.length; index++) {
			String reference = columnName(index + 1) + rowNumber;
			cells.append("<c r=\"").append(reference)
					.append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
					.append(xmlEscape(values[index]))
					.append("</t></is></c>");
		}
		return cells.toString();
	}

	private static String columnName(int index) {
		StringBuilder name = new StringBuilder();
		int value = index;
		while (value > 0) {
			int remainder = (value - 1) % 26;
			name.insert(0, (char) ('A' + remainder));
			value = (value - 1) / 26;
		}
		return name.toString();
	}

	private static String xmlEscape(String value) {
		return nullSafe(value).replace("&", "&amp;").replace("<", "&lt;")
				.replace(">", "&gt;").replace("\"", "&quot;")
				.replace("'", "&apos;");
	}

	private static void addEntry(ZipOutputStream zip, String name,
			String content) throws IOException {
		zip.putNextEntry(new ZipEntry(name));
		zip.write(content.getBytes(StandardCharsets.UTF_8));
		zip.closeEntry();
	}

	private static List<List<String>> paginate(List<String> lines,
			int linesPerPage) {
		List<List<String>> pages = new ArrayList<>();
		for (int start = 0; start < lines.size(); start += linesPerPage) {
			pages.add(new ArrayList<>(lines.subList(start,
					Math.min(lines.size(), start + linesPerPage))));
		}
		return pages;
	}

	private static byte[] buildPdfPage(List<String> lines) {
		StringBuilder stream = new StringBuilder("BT\n/F1 9 Tf\n14 TL\n40 800 Td\n");
		for (int index = 0; index < lines.size(); index++) {
			if (index > 0) {
				stream.append("T*\n");
			}
			String line = toPdfText(lines.get(index));
			if (line.length() > 112) {
				line = line.substring(0, 112);
			}
			stream.append('(').append(pdfEscape(line)).append(") Tj\n");
		}
		stream.append("ET");
		return ascii(stream.toString());
	}

	private static byte[] buildPdf(List<byte[]> objects) {
		ByteArrayOutputStream document = new ByteArrayOutputStream();
		List<Integer> offsets = new ArrayList<>();
		offsets.add(0);
		try {
			document.write(ascii("%PDF-1.4\n"));
			for (int objectId = 1; objectId < objects.size(); objectId++) {
				offsets.add(document.size());
				document.write(ascii(objectId + " 0 obj\n"));
				document.write(objects.get(objectId));
				document.write(ascii("\nendobj\n"));
			}
			int xrefOffset = document.size();
			document.write(ascii("xref\n0 " + objects.size() + "\n"));
			document.write(ascii("0000000000 65535 f \n"));
			for (int objectId = 1; objectId < objects.size(); objectId++) {
				document.write(ascii(String.format("%010d 00000 n \n",
						offsets.get(objectId))));
			}
			document.write(ascii("trailer\n<< /Size " + objects.size()
					+ " /Root 1 0 R >>\nstartxref\n" + xrefOffset
					+ "\n%%EOF"));
		} catch (IOException e) {
			throw new IllegalStateException("Không thể tạo tệp PDF.", e);
		}
		return document.toByteArray();
	}

	private static String toPdfText(String value) {
		String normalized = Normalizer.normalize(nullSafe(value),
				Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
				.replace('Đ', 'D').replace('đ', 'd');
		StringBuilder asciiText = new StringBuilder();
		for (int index = 0; index < normalized.length(); index++) {
			char character = normalized.charAt(index);
			asciiText.append(character >= 32 && character <= 126
					? character : '?');
		}
		return asciiText.toString();
	}

	private static String pdfEscape(String value) {
		return value.replace("\\", "\\\\").replace("(", "\\(")
				.replace(")", "\\)");
	}

	private static byte[] ascii(String value) {
		return value.getBytes(StandardCharsets.ISO_8859_1);
	}

	private static String formatDateTime(
			java.time.LocalDateTime value) {
		return value == null ? "" : value.format(DATE_TIME_FORMAT);
	}

	private static String nullSafe(String value) {
		return value == null ? "" : value;
	}
}
