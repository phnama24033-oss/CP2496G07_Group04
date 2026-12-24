//--------------------------- MAIN ---------------------------//
//  Filename	:	PasswordUtil.java
//  Purpose		:	Bam va kiem tra mat khau (PBKDF2)
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.account.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Bằm mật khẩu bằng PBKDF2 kèm muối ngẫu nhiên. Chuỗi lưu vào cột
 * passwordHash có dạng pbkdf2$số lần lặp$muối$giá trị bằm.
 * @author Project Team
 */
public final class PasswordUtil {

	private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
	private static final String PREFIX = "pbkdf2";
	private static final int ITERATIONS = 120000;
	private static final int KEY_BITS = 256;
	private static final int SALT_BYTES = 16;
	private static final SecureRandom RANDOM = new SecureRandom();


	// Constructors -------------------------------------------------

	private PasswordUtil() {
		// Lớp tiện ích, không tạo đối tượng
	}


	// Methods ---------------------------------------------------

	/**
	 * Bằm một mật khẩu để lưu vào CSDL.
	 * @author Project Team
	 * @param password Mật khẩu gốc
	 * @return Chuỗi đã bằm
	 */
	public static String hashPassword(String password) {
		byte[] salt = new byte[SALT_BYTES];

		RANDOM.nextBytes(salt);
		return PREFIX + "$" + ITERATIONS + "$" + encode(salt) + "$"
				+ encode(derive(password, salt, ITERATIONS));
	}

	/**
	 * Kiểm tra mật khẩu nhập vào có khớp chuỗi đã lưu không.
	 * @author Project Team
	 * @param password Mật khẩu người dùng nhập
	 * @param stored Chuỗi đã lưu trong CSDL
	 * @return true nếu khớp
	 */
	public static boolean matches(String password, String stored) {
		String[] partArray = null;
		byte[] salt = null;
		byte[] expected = null;
		int iterations = 0;

		if (password == null || stored == null) {
			return false;
		}
		partArray = stored.split("\\$");
		if (partArray.length != 4 || !PREFIX.equals(partArray[0])) {
			return false;
		}
		try {
			iterations = Integer.parseInt(partArray[1]);
			salt = Base64.getDecoder().decode(partArray[2]);
			expected = Base64.getDecoder().decode(partArray[3]);
		} catch (IllegalArgumentException e) {
			return false;
		}
		return MessageDigest.isEqual(expected,
				derive(password, salt, iterations));
	}

	private static byte[] derive(String password, byte[] salt,
			int iterations) {
		PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt,
				iterations, KEY_BITS);

		try {
			return SecretKeyFactory.getInstance(ALGORITHM)
					.generateSecret(spec).getEncoded();
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Không bằm được mật khẩu", e);
		} finally {
			spec.clearPassword();
		}
	}

	private static String encode(byte[] data) {
		return Base64.getEncoder().encodeToString(data);
	}
}
