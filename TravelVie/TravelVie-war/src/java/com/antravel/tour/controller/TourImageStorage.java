package com.antravel.tour.controller;

import com.antravel.common.BusinessException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

/**
 * Lưu ảnh tour bên ngoài thư mục triển khai ứng dụng.
 */
public final class TourImageStorage {

	static final long MAX_SIZE = 5L * 1024 * 1024;
	private static final Path FOLDER = Paths.get(
			System.getProperty("user.home"), "travelvie", "tours");

	private TourImageStorage() {
	}

	public static String store(byte[] data) throws IOException {
		if (data == null || data.length == 0) {
			throw new BusinessException("Vui lòng chọn ảnh từ máy.");
		}
		if (data.length > MAX_SIZE) {
			throw new BusinessException("Ảnh không được vượt quá 5 MB.");
		}
		String extension = imageExtension(data);
		if (extension == null) {
			throw new BusinessException(
					"Ảnh không hợp lệ. Chỉ hỗ trợ JPG, PNG hoặc WebP.");
		}

		Files.createDirectories(FOLDER);
		String fileName = UUID.randomUUID().toString() + "." + extension;
		Files.write(FOLDER.resolve(fileName), data,
				StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
		return fileName;
	}

	public static Path find(String fileName) {
		if (fileName == null
				|| !fileName.matches("[0-9a-f-]{36}\\.(jpg|png|webp)")) {
			return null;
		}
		return FOLDER.resolve(fileName).normalize();
	}

	public static String normalizeImageUrl(String imageUrl) {
		if (imageUrl == null) {
			return null;
		}
		String marker = "/tour-image/";
		int markerIndex = imageUrl.indexOf(marker);
		if (markerIndex <= 0 || imageUrl.charAt(0) != '/'
				|| imageUrl.startsWith("//")
				|| imageUrl.substring(0, markerIndex).contains(":")) {
			return imageUrl;
		}
		String fileName = imageUrl.substring(markerIndex + marker.length());
		return find(fileName) == null ? imageUrl : imageUrl.substring(markerIndex);
	}

	public static String contentType(String fileName) {
		if (fileName.endsWith(".png")) {
			return "image/png";
		}
		if (fileName.endsWith(".webp")) {
			return "image/webp";
		}
		return "image/jpeg";
	}

	private static String imageExtension(byte[] data) {
		if (data.length >= 3 && data[0] == (byte) 0xFF
				&& data[1] == (byte) 0xD8
				&& data[2] == (byte) 0xFF) {
			return "jpg";
		}
		if (data.length >= 8 && data[0] == (byte) 0x89
				&& data[1] == 'P' && data[2] == 'N' && data[3] == 'G'
				&& data[4] == 0x0D && data[5] == 0x0A
				&& data[6] == 0x1A && data[7] == 0x0A) {
			return "png";
		}
		if (data.length >= 12 && data[0] == 'R' && data[1] == 'I'
				&& data[2] == 'F' && data[3] == 'F'
				&& data[8] == 'W' && data[9] == 'E'
				&& data[10] == 'B' && data[11] == 'P') {
			return "webp";
		}
		return null;
	}
}
