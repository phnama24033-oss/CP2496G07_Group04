//--------------------------- MAIN ---------------------------//
//  Filename	:	PushMuteStore.java
//  Purpose		:	Luu loai thong bao day da tat vao file tren may chu
//  Create date	:	27/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.service;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

/**
 * Mỗi dòng trong file là userId=LOAI,LOAI. Đường dẫn mặc định là
 * .antravel/pushmute.properties trong thư mục người dùng chạy GlassFish,
 * đổi bằng tùy chọn JVM antravel.push.muteFile.
 * @author Project Team
 */
public final class PushMuteStore {

	// Constructors -------------------------------------------------

	private PushMuteStore() {
	}


	// Methods ---------------------------------------------------

	/**
	 * Đọc các loại người dùng đã tắt.
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @return Tập loại đã tắt, rỗng nếu chưa tắt gì
	 * @throws IOException Không đọc được file
	 */
	public static synchronized Set<String> find(Integer userId)
			throws IOException {
		Set<String> typeSet = new HashSet<String>();
		String value = load().getProperty(String.valueOf(userId), "");

		for (String type : value.split(",")) {
			if (!type.isEmpty()) {
				typeSet.add(type);
			}
		}
		return typeSet;
	}

	/**
	 * Ghi đè lựa chọn của một người dùng.
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param typeList Các loại cần tắt
	 * @throws IOException Không ghi được file
	 */
	public static synchronized void save(Integer userId,
			Collection<String> typeList) throws IOException {
		Properties data = load();
		Path file = path();

		data.setProperty(String.valueOf(userId), String.join(",", typeList));
		Files.createDirectories(file.getParent());
		try (Writer writer = Files.newBufferedWriter(file,
				StandardCharsets.UTF_8)) {
			data.store(writer, "Loai thong bao day da tat");
		}
	}

	private static Properties load() throws IOException {
		Properties data = new Properties();
		Path file = path();

		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file,
					StandardCharsets.UTF_8)) {
				data.load(reader);
			}
		}
		return data;
	}

	private static Path path() {
		String value = System.getProperty("antravel.push.muteFile");

		if (value == null || value.trim().isEmpty()) {
			return Path.of(System.getProperty("user.home"), ".antravel",
					"pushmute.properties");
		}
		return Path.of(value.trim()).toAbsolutePath();
	}
}
