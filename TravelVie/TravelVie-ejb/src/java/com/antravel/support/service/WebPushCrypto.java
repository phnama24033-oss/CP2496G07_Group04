//--------------------------- MAIN ---------------------------//
//  Filename	:	WebPushCrypto.java
//  Purpose		:	Ma hoa noi dung va ky VAPID cho Web Push
//  Create date	:	26/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.service;

import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPrivateKeySpec;
import java.security.spec.ECPublicKeySpec;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Mã hóa theo RFC 8291 (aes128gcm) và ký VAPID theo RFC 8292, chỉ dùng
 * thư viện có sẵn của JDK.
 * @author Project Team
 */
public final class WebPushCrypto {

	private static final int KEY_BYTES = 32;
	private static final int RECORD_SIZE = 4096;
	private static final SecureRandom RANDOM = new SecureRandom();

	// Constructors -------------------------------------------------

	private WebPushCrypto() {
	}


	// Methods ---------------------------------------------------

	/**
	 * Mã hóa nội dung để chỉ trình duyệt của người nhận đọc được.
	 * @author Project Team
	 * @param plain Nội dung gốc
	 * @param publicKey Khóa p256dh của thiết bị (Base64 URL)
	 * @param authKey Khóa auth của thiết bị (Base64 URL)
	 * @return Thân yêu cầu gửi tới dịch vụ push
	 * @throws GeneralSecurityException Khóa của thiết bị không hợp lệ
	 */
	public static byte[] encrypt(byte[] plain, String publicKey,
			String authKey) throws GeneralSecurityException {
		byte[] receiver = Base64.getUrlDecoder().decode(publicKey);
		byte[] auth = Base64.getUrlDecoder().decode(authKey);
		byte[] salt = new byte[16];
		byte[] sender = null;
		byte[] secret = null;
		byte[] material = null;
		byte[] contentKey = null;
		byte[] nonce = null;
		byte[] sealed = null;
		KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
		KeyAgreement agreement = KeyAgreement.getInstance("ECDH");
		Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
		KeyPair pair = null;

		RANDOM.nextBytes(salt);
		generator.initialize(new ECGenParameterSpec("secp256r1"));
		pair = generator.generateKeyPair();
		sender = encodePoint((ECPublicKey) pair.getPublic());
		agreement.init(pair.getPrivate());
		agreement.doPhase(decodePoint(receiver), true);
		secret = agreement.generateSecret();
		material = derive(auth, secret, join(
				text("WebPush: info\0"), receiver, sender), KEY_BYTES);
		contentKey = derive(salt, material,
				text("Content-Encoding: aes128gcm\0"), 16);
		nonce = derive(salt, material,
				text("Content-Encoding: nonce\0"), 12);
		cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(contentKey, "AES"),
				new GCMParameterSpec(128, nonce));
		// Byte 2 đánh dấu đây là bản ghi cuối cùng
		sealed = cipher.doFinal(join(plain, new byte[] {2}));
		return join(salt,
				ByteBuffer.allocate(4).putInt(RECORD_SIZE).array(),
				new byte[] {(byte) sender.length}, sender, sealed);
	}

	/**
	 * Tạo header Authorization để dịch vụ push biết máy chủ nào đang gửi.
	 * @author Project Team
	 * @param audience Gốc của địa chỉ đẩy, ví dụ https://fcm.googleapis.com
	 * @param subject Địa chỉ liên hệ dạng mailto:
	 * @param publicKey Khóa công khai VAPID
	 * @param privateKey Khóa bí mật VAPID
	 * @param expiry Thời điểm hết hạn (giây kể từ 1970)
	 * @return Giá trị header
	 * @throws GeneralSecurityException Khóa VAPID không hợp lệ
	 */
	public static String vapidHeader(String audience, String subject,
			String publicKey, String privateKey, long expiry)
			throws GeneralSecurityException {
		Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
		String head = "{\"typ\":\"JWT\",\"alg\":\"ES256\"}";
		String claims = "{\"aud\":\"" + audience + "\",\"exp\":" + expiry
				+ ",\"sub\":\"" + subject + "\"}";
		String input = encoder.encodeToString(text(head)) + "."
				+ encoder.encodeToString(text(claims));
		Signature signer = Signature.getInstance(
				"SHA256withECDSAinP1363Format");

		signer.initSign(decodePrivate(privateKey));
		signer.update(text(input));
		return "vapid t=" + input + "." + encoder.encodeToString(signer.sign())
				+ ", k=" + publicKey;
	}

	private static byte[] text(String value) {
		return value.getBytes(StandardCharsets.UTF_8);
	}

	private static byte[] join(byte[]... parts) {
		ByteArrayOutputStream output = new ByteArrayOutputStream();

		for (byte[] part : parts) {
			output.write(part, 0, part.length);
		}
		return output.toByteArray();
	}

	/** HKDF-SHA256 với độ dài kết quả tối đa 32 byte. */
	private static byte[] derive(byte[] salt, byte[] input, byte[] info,
			int length) throws GeneralSecurityException {
		Mac mac = Mac.getInstance("HmacSHA256");
		byte[] key = null;

		mac.init(new SecretKeySpec(salt, "HmacSHA256"));
		key = mac.doFinal(input);
		mac.init(new SecretKeySpec(key, "HmacSHA256"));
		mac.update(info);
		mac.update((byte) 1);
		return Arrays.copyOf(mac.doFinal(), length);
	}

	private static ECParameterSpec curve() throws GeneralSecurityException {
		AlgorithmParameters parameters = AlgorithmParameters.getInstance("EC");

		parameters.init(new ECGenParameterSpec("secp256r1"));
		return parameters.getParameterSpec(ECParameterSpec.class);
	}

	private static PublicKey decodePoint(byte[] point)
			throws GeneralSecurityException {
		ECPoint position = null;

		if (point.length != 65 || point[0] != 4) {
			throw new GeneralSecurityException("Khoa cong khai khong hop le");
		}
		position = new ECPoint(
				new BigInteger(1, Arrays.copyOfRange(point, 1, 33)),
				new BigInteger(1, Arrays.copyOfRange(point, 33, 65)));
		return KeyFactory.getInstance("EC").generatePublic(
				new ECPublicKeySpec(position, curve()));
	}

	private static PrivateKey decodePrivate(String value)
			throws GeneralSecurityException {
		BigInteger number = new BigInteger(1,
				Base64.getUrlDecoder().decode(value));

		return KeyFactory.getInstance("EC").generatePrivate(
				new ECPrivateKeySpec(number, curve()));
	}

	private static byte[] encodePoint(ECPublicKey key) {
		byte[] result = new byte[65];

		result[0] = 4;
		copyNumber(key.getW().getAffineX(), result, 1);
		copyNumber(key.getW().getAffineY(), result, 33);
		return result;
	}

	private static void copyNumber(BigInteger number, byte[] target,
			int offset) {
		byte[] raw = number.toByteArray();
		int length = Math.min(raw.length, KEY_BYTES);

		System.arraycopy(raw, raw.length - length, target,
				offset + KEY_BYTES - length, length);
	}
}
