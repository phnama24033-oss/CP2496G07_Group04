//--------------------------- MAIN ---------------------------//
//  Filename	:	VapidKeyTool.java
//  Purpose		:	Sinh cap khoa VAPID, chay: java VapidKeyTool.java
//  Create date	:	26/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;

/**
 * Công cụ chạy một lần để sinh khóa VAPID. Giữ kín khóa bí mật.
 * @author Project Team
 */
public class VapidKeyTool {

	/**
	 * In ra hai tùy chọn JVM cần thêm vào GlassFish.
	 * @author Project Team
	 * @param args Không dùng
	 * @throws Exception Máy không hỗ trợ đường cong P-256
	 */
	public static void main(String[] args) throws Exception {
		KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
		KeyPair pair = null;
		ECPublicKey publicKey = null;
		byte[] point = new byte[65];

		generator.initialize(new ECGenParameterSpec("secp256r1"));
		pair = generator.generateKeyPair();
		publicKey = (ECPublicKey) pair.getPublic();
		point[0] = 4;
		copy(publicKey.getW().getAffineX(), point, 1);
		copy(publicKey.getW().getAffineY(), point, 33);
		print("publicKey", point);
		point = new byte[32];
		copy(((ECPrivateKey) pair.getPrivate()).getS(), point, 0);
		print("privateKey", point);
	}

	private static void copy(BigInteger number, byte[] target, int offset) {
		byte[] raw = number.toByteArray();
		int length = Math.min(raw.length, 32);

		System.arraycopy(raw, raw.length - length, target,
				offset + 32 - length, length);
	}

	private static void print(String name, byte[] value) {
		System.out.println("-Dantravel.push." + name + "="
				+ Base64.getUrlEncoder().withoutPadding()
						.encodeToString(value));
	}
}
