package com.antravel.content.util;

import com.antravel.common.BusinessException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.UUID;

public final class CommentImageStorage {

	private static final int MAX_IMAGE_BYTES = 5 * 1024 * 1024;
	private static final String FILE_NAME_REGEX =
			"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.(jpg|png|webp)";

	private CommentImageStorage() {
	}

	public static String store(byte[] data) {
		String extension = detectExtension(data);
		try {
			Path directory = getDirectory();
			Files.createDirectories(directory);
			String fileName = UUID.randomUUID().toString() + "." + extension;
			Files.write(directory.resolve(fileName), data,
					StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
			return fileName;
		} catch (IOException e) {
			throw new BusinessException("Không thể lưu ảnh bình luận trên máy chủ.");
		}
	}

	public static Path resolveExisting(String fileName) {
		if (!isValidFileName(fileName)) {
			return null;
		}
		Path directory = getDirectory();
		Path file = directory.resolve(fileName).normalize();
		return file.startsWith(directory) && Files.isRegularFile(file)
				? file : null;
	}

	public static void delete(String fileName) {
		if (!isValidFileName(fileName)) {
			throw new BusinessException("Tên ảnh bình luận không hợp lệ.");
		}
		try {
			Files.deleteIfExists(getDirectory().resolve(fileName));
		} catch (IOException e) {
			throw new BusinessException("Không thể xóa ảnh bình luận.");
		}
	}

	public static boolean isValidFileName(String fileName) {
		return fileName != null && fileName.matches(FILE_NAME_REGEX);
	}

	public static String contentType(String fileName) {
		String lower = fileName.toLowerCase(Locale.ROOT);
		if (lower.endsWith(".png")) {
			return "image/png";
		}
		if (lower.endsWith(".webp")) {
			return "image/webp";
		}
		return "image/jpeg";
	}

	private static Path getDirectory() {
		String configuredDirectory = System.getProperty(
				"travelvie.comment.images.dir");
		Path directory;
		if (configuredDirectory == null || configuredDirectory.isBlank()) {
			String userHome = System.getProperty("user.home");
			if (userHome == null || userHome.isBlank()) {
				throw new BusinessException(
						"Chưa cấu hình thư mục lưu ảnh bình luận riêng tư.");
			}
			directory = Paths.get(userHome, "TravelVie",
					"private-comment-images");
		} else {
			directory = Paths.get(configuredDirectory);
		}
		return directory.toAbsolutePath().normalize();
	}

	private static String detectExtension(byte[] data) {
		if (data == null || data.length == 0) {
			throw new BusinessException("Vui lòng chọn ảnh.");
		}
		if (data.length > MAX_IMAGE_BYTES) {
			throw new BusinessException("Mỗi ảnh không được vượt quá 5 MB.");
		}
		if (data.length >= 3 && (data[0] & 0xff) == 0xff
				&& (data[1] & 0xff) == 0xd8
				&& (data[2] & 0xff) == 0xff) {
			return "jpg";
		}
		if (data.length >= 8 && (data[0] & 0xff) == 0x89
				&& data[1] == 'P' && data[2] == 'N'
				&& data[3] == 'G') {
			return "png";
		}
		if (data.length >= 12 && data[0] == 'R' && data[1] == 'I'
				&& data[2] == 'F' && data[3] == 'F'
				&& data[8] == 'W' && data[9] == 'E'
				&& data[10] == 'B' && data[11] == 'P') {
			return "webp";
		}
		throw new BusinessException("Chỉ hỗ trợ ảnh JPG, PNG hoặc WebP.");
	}
}
