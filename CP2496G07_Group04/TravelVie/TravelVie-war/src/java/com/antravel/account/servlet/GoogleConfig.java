//--------------------------- MAIN ---------------------------//
//  Filename	:	GoogleConfig.java
//  Purpose		:	Doc Client ID dang nhap Google
//  Create date	:	13/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.account.servlet;

import jakarta.servlet.ServletContext;

/**
 * Lấy Google Client ID theo thứ tự: -Dantravel.google.clientId, biến môi
 * trường GOOGLE_CLIENT_ID, rồi context-param trong web.xml.
 * @author Project Team
 */
public final class GoogleConfig {

	private static final String PARAM_NAME = "antravel.google.clientId";
	private static final String ENV_NAME = "GOOGLE_CLIENT_ID";
	private static final String PLACEHOLDER = "YOUR_GOOGLE_CLIENT_ID";

	private GoogleConfig() {
		// Lớp tiện ích
	}

	/**
	 * @param context ServletContext của ứng dụng
	 * @return Client ID, null nếu chưa cấu hình (nút Google sẽ bị ẩn)
	 */
	public static String getClientId(ServletContext context) {
		String value = System.getProperty(PARAM_NAME);

		if (isBlank(value)) {
			value = System.getenv(ENV_NAME);
		}
		if (isBlank(value) && context != null) {
			value = context.getInitParameter(PARAM_NAME);
		}
		if (isBlank(value) || PLACEHOLDER.equals(value.trim())) {
			return null;
		}
		return value.trim();
	}

	private static boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}
}
