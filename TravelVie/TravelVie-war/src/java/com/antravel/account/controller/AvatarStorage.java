package com.antravel.account.controller;

import com.antravel.common.BusinessException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/** Lưu ảnh đại diện bên ngoài thư mục triển khai ứng dụng. */
public final class AvatarStorage {

	private static final long MAX_SIZE = 5L * 1024 * 1024;
	private static final Path FOLDER = Paths.get(
			System.getProperty("user.home"), "travelvie", "avatars");

	private AvatarStorage() {
	}

	/** Kiểm tra nội dung ảnh, lưu và trả về tên file mới. */
	public static String store(byte[] data) throws IOException {
		if (data == null || data.length == 0 || data.length > MAX_SIZE) {
			throw new BusinessException("Vui lòng chọn ảnh không quá 5 MB.");
		}
		String extension = extension(data);
		if (extension == null) {
			throw new BusinessException("Chỉ hỗ trợ ảnh JPG, PNG hoặc WebP.");
		}
		Files.createDirectories(FOLDER);
		String name = UUID.randomUUID() + "." + extension;
		Files.write(FOLDER.resolve(name), data);
		return name;
	}

	/**
	 * Đường dẫn ảnh dùng cho h:graphicImage. JSF tự thêm context path cho
	 * đường dẫn bắt đầu bằng "/", nên bỏ phần đó nếu đã có sẵn.
	 * @return null nếu chưa có ảnh
	 */
	public static String imageUrl(String url, String contextPath) {
		if (url == null || url.isBlank()) {
			return null;
		}
		String value = url.trim();
		if (contextPath != null && !contextPath.isEmpty()
				&& value.startsWith(contextPath + "/")) {
			return value.substring(contextPath.length());
		}
		return value;
	}

	/** null nếu tên file không đúng dạng do store tạo ra. */
	public static Path find(String name) {
		return name != null && name.matches("[0-9a-f-]{36}\\.(jpg|png|webp)")
				? FOLDER.resolve(name) : null;
	}

	private static String extension(byte[] d) {
		if (d.length >= 3 && d[0] == (byte) 0xFF && d[1] == (byte) 0xD8
				&& d[2] == (byte) 0xFF) {
			return "jpg";
		}
		if (d.length >= 8 && d[0] == (byte) 0x89 && d[1] == 'P' && d[2] == 'N'
				&& d[3] == 'G') {
			return "png";
		}
		if (d.length >= 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F'
				&& d[3] == 'F' && d[8] == 'W' && d[9] == 'E' && d[10] == 'B'
				&& d[11] == 'P') {
			return "webp";
		}
		return null;
	}
}
