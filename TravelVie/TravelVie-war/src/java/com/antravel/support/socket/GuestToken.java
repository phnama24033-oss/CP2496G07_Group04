//--------------------------- MAIN ---------------------------//
//  Filename	:	GuestToken.java
//  Purpose		:	Ký và kiểm tra mã cookie của khách vãng lai
//  Create date	:	24/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.socket;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Mã có dạng requestId.hạnDùng.chữKý. Đặt biến môi trường GUEST_CHAT_SECRET
 * để cookie còn hiệu lực sau khi khởi động lại máy chủ.
 * @author Project Team
 */
public final class GuestToken {

	public static final int LIFE_SECONDS = 7 * 24 * 60 * 60;
	private static final String ALGORITHM = "HmacSHA256";
	private static final byte[] KEY = loadKey();

	private GuestToken() {
	}

	public static String create(int requestId) {
		String data = requestId + "."
				+ (System.currentTimeMillis() / 1000 + LIFE_SECONDS);
		return data + "." + sign(data);
	}

	/**
	 * Đọc mã phiên từ cookie
	 * @author Project Team
	 * @param token Giá trị cookie
	 * @return Mã phiên, hoặc null nếu sai chữ ký hay hết hạn
	 */
	public static Integer read(String token) {
		String[] part = token == null ? new String[0] : token.split("\\.");
		if (part.length != 3 || !MessageDigest.isEqual(
				sign(part[0] + "." + part[1])
						.getBytes(StandardCharsets.UTF_8),
				part[2].getBytes(StandardCharsets.UTF_8))) {
			return null;
		}
		return Long.parseLong(part[1]) < System.currentTimeMillis() / 1000
				? null : Integer.valueOf(part[0]);
	}

	private static String sign(String data) {
		try {
			Mac mac = Mac.getInstance(ALGORITHM);
			mac.init(new SecretKeySpec(KEY, ALGORITHM));
			return Base64.getUrlEncoder().withoutPadding().encodeToString(
					mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException(e);
		}
	}

	private static byte[] loadKey() {
		String secret = System.getenv("GUEST_CHAT_SECRET");
		if (secret != null && secret.length() >= 32) {
			return secret.getBytes(StandardCharsets.UTF_8);
		}
		byte[] key = new byte[32];
		new SecureRandom().nextBytes(key);
		return key;
	}
}
