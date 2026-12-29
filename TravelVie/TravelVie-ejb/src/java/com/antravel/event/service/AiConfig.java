//--------------------------- MAIN ---------------------------//
//  Filename	:	AiConfig.java
//  Purpose		:	Cấu hình AI: khóa API, địa chỉ dịch vụ, model theo tác vụ
//  Create date	:	16/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	16/12/2026
//  Content		:	Tích hợp AI Gemini hỗ trợ tổ chức sự kiện
//  ChangedSign	:	@event
package com.antravel.event.service;

import java.util.ArrayList;
import java.util.List;

/**
 * Đọc cấu hình AI theo thứ tự: -D (JVM option của GlassFish), rồi biến môi
 * trường. Khóa API không bao giờ ghi vào code hoặc cơ sở dữ liệu.
 * <ul>
 * <li>antravel.gemini.apiKey hoặc GEMINI_API_KEY: khóa API Gemini</li>
 * <li>antravel.gemini.models.BUDGET (tương tự cho từng tác vụ): danh sách
 * model cách nhau dấu phẩy, ghi đè mặc định trong AiFeature</li>
 * <li>antravel.gemini.baseUrl: địa chỉ dịch vụ (dùng khi kiểm thử)</li>
 * </ul>
 * @author Project Team
 */
public final class AiConfig {

	private static final String KEY_PROPERTY = "antravel.gemini.apiKey";
	private static final String KEY_ENV = "GEMINI_API_KEY";
	private static final String URL_PROPERTY = "antravel.gemini.baseUrl";
	private static final String MODEL_PROPERTY = "antravel.gemini.models.";
	private static final String DEFAULT_URL =
			"https://generativelanguage.googleapis.com/v1beta";

	private AiConfig() {
		// Lớp tiện ích
	}


	// Methods ---------------------------------------------------

	/** @return Khóa API, null nếu chưa cấu hình */
	public static String getApiKey() {
		String value = System.getProperty(KEY_PROPERTY);

		if (isBlank(value)) {
			value = System.getenv(KEY_ENV);
		}
		return isBlank(value) ? null : value.trim();
	}

	/** @return true nếu đã có khóa API */
	public static boolean isConfigured() {
		return getApiKey() != null;
	}

	/** @return Địa chỉ gốc của dịch vụ Gemini, không có dấu / cuối */
	public static String getBaseUrl() {
		String value = System.getProperty(URL_PROPERTY);

		if (isBlank(value)) {
			value = DEFAULT_URL;
		}
		value = value.trim();
		return value.endsWith("/") ? value.substring(0, value.length() - 1)
				: value;
	}

	/**
	 * Danh sách model của một tác vụ, theo thứ tự ưu tiên.
	 * @author Project Team
	 * @param feature Tác vụ AI
	 * @return Danh sách mã model
	 */
	public static List<String> getModelList(AiFeature feature) {
		String value = System.getProperty(MODEL_PROPERTY + feature.name());
		List<String> modelList = new ArrayList<String>();

		if (isBlank(value)) {
			return feature.getModelList();
		}
		for (String part : value.split(",")) {
			if (!part.trim().isEmpty()) {
				modelList.add(part.trim());
			}
		}
		return modelList.isEmpty() ? feature.getModelList() : modelList;
	}

	/**
	 * Tên dễ đọc của model, ví dụ gemini-3.8-flash thành Gemini 3.8 Flash.
	 * @author Project Team
	 * @param modelId Mã model
	 * @return Tên hiển thị
	 */
	public static String modelLabel(String modelId) {
		StringBuilder label = new StringBuilder();

		if (modelId == null || modelId.isEmpty()) {
			return "";
		}
		for (String part : modelId.split("-")) {
			if (part.isEmpty()) {
				continue;
			}
			if (label.length() > 0) {
				label.append(' ');
			}
			label.append(Character.toUpperCase(part.charAt(0)))
					.append(part.substring(1));
		}
		return label.toString();
	}

	private static boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}
}
