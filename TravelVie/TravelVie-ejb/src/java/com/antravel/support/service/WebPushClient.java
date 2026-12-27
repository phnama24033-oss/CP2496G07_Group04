//--------------------------- MAIN ---------------------------//
//  Filename	:	WebPushClient.java
//  Purpose		:	Gui yeu cau toi dich vu push cua trinh duyet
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

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

/**
 * Gửi thông báo đã mã hóa tới FCM, Mozilla, Apple hoặc Windows. Cấu hình
 * bằng tùy chọn JVM hoặc biến môi trường:
 * antravel.push.publicKey / ANTRAVEL_PUSH_PUBLIC_KEY,
 * antravel.push.privateKey / ANTRAVEL_PUSH_PRIVATE_KEY,
 * antravel.push.subject / ANTRAVEL_PUSH_SUBJECT.
 * Không ghi khóa bí mật vào mã nguồn.
 * @author Project Team
 */
public final class WebPushClient {

	private static final Logger LOG =
			Logger.getLogger(WebPushClient.class.getName());
	private static final Duration TIMEOUT = Duration.ofSeconds(5);
	private static final long TOKEN_SECONDS = 12 * 60 * 60;
	private static final int TTL_SECONDS = 24 * 60 * 60;
	// Chỉ gửi tới các dịch vụ push thật, tránh bị lợi dụng gọi máy nội bộ
	private static final List<String> HOST_LIST = List.of(
			"fcm.googleapis.com", ".push.services.mozilla.com",
			".push.apple.com", ".notify.windows.com");

	// Constructors -------------------------------------------------

	private WebPushClient() {
	}


	// Methods ---------------------------------------------------

	/** @return Khóa công khai VAPID, null nếu chưa cấu hình đủ cặp khóa */
	public static String findPublicKey() {
		if (setting("antravel.push.privateKey",
				"ANTRAVEL_PUSH_PRIVATE_KEY") == null) {
			return null;
		}
		return setting("antravel.push.publicKey", "ANTRAVEL_PUSH_PUBLIC_KEY");
	}

	/**
	 * Kiểm tra địa chỉ đẩy có thuộc dịch vụ push được phép hay không.
	 * @author Project Team
	 * @param endpoint Địa chỉ do trình duyệt cung cấp
	 * @return true nếu được phép gửi
	 */
	public static boolean isAllowed(String endpoint) {
		URI uri = null;
		String host = null;

		try {
			uri = URI.create(endpoint);
		} catch (IllegalArgumentException | NullPointerException e) {
			return false;
		}
		host = uri.getHost();
		if (!"https".equals(uri.getScheme()) || host == null) {
			return false;
		}
		for (String allowed : HOST_LIST) {
			if (allowed.startsWith(".") ? host.endsWith(allowed)
					: host.equals(allowed)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Gửi song song để một thiết bị chậm không giữ các thiết bị khác.
	 * @author Project Team
	 * @param messageList Danh sách cần gửi, SOS xếp trước
	 * @return Mã các đăng ký đã hết hiệu lực, cần xóa
	 */
	public static List<Integer> send(List<PushMessage> messageList) {
		List<Integer> expiredList = new ArrayList<Integer>();
		List<CompletableFuture<Void>> taskList =
				new ArrayList<CompletableFuture<Void>>();
		HttpClient client = createClient();

		for (PushMessage message : messageList) {
			try {
				taskList.add(client.sendAsync(createRequest(message),
						HttpResponse.BodyHandlers.discarding())
						.handle((response, error) -> {
							readResult(message, response, error, expiredList);
							return null;
						}));
			} catch (GeneralSecurityException | IllegalArgumentException e) {
				LOG.log(Level.WARNING, "Khong tao duoc thong bao day cho "
						+ "dang ky " + message.subscriptionId(), e);
			}
		}
		CompletableFuture.allOf(taskList.toArray(new CompletableFuture<?>[0]))
				.join();
		return expiredList;
	}

	private static void readResult(PushMessage message,
			HttpResponse<Void> response, Throwable error,
			List<Integer> expiredList) {
		int status = 0;

		if (error != null) {
			LOG.log(Level.WARNING, "Khong ket noi duoc dich vu push", error);
			return;
		}
		status = response.statusCode();
		if (status == 404 || status == 410) {
			synchronized (expiredList) {
				expiredList.add(message.subscriptionId());
			}
		} else if (status >= 300) {
			LOG.log(Level.WARNING, "Dich vu push tu choi, HTTP {0}", status);
		}
	}

	private static HttpRequest createRequest(PushMessage message)
			throws GeneralSecurityException {
		URI uri = URI.create(message.endpoint());
		String subject = setting("antravel.push.subject",
				"ANTRAVEL_PUSH_SUBJECT");
		String authorization = WebPushCrypto.vapidHeader(
				uri.getScheme() + "://" + uri.getHost(),
				subject == null ? "mailto:admin@antravel.invalid" : subject,
				findPublicKey(),
				setting("antravel.push.privateKey",
						"ANTRAVEL_PUSH_PRIVATE_KEY"),
				Instant.now().getEpochSecond() + TOKEN_SECONDS);
		byte[] body = WebPushCrypto.encrypt(
				message.payload().getBytes(StandardCharsets.UTF_8),
				message.publicKey(), message.authKey());

		return HttpRequest.newBuilder(uri)
				.timeout(TIMEOUT)
				.header("Authorization", authorization)
				.header("Content-Encoding", "aes128gcm")
				.header("Content-Type", "application/octet-stream")
				.header("TTL", String.valueOf(TTL_SECONDS))
				.header("Urgency", message.urgent() ? "high" : "normal")
				.POST(HttpRequest.BodyPublishers.ofByteArray(body))
				.build();
	}

	/** Dùng kho chứng chỉ của Windows hoặc JDK như khi gửi email OTP. */
	private static HttpClient createClient() {
		HttpClient.Builder builder =
				HttpClient.newBuilder().connectTimeout(TIMEOUT);
		KeyStore store = null;
		SSLContext context = null;
		TrustManagerFactory factory = null;

		try {
			if (System.getProperty("os.name", "").startsWith("Windows")) {
				store = KeyStore.getInstance("Windows-ROOT");
				store.load(null, null);
			} else {
				store = KeyStore.getInstance(new File(
						System.getProperty("java.home"),
						"lib/security/cacerts"), "changeit".toCharArray());
			}
			factory = TrustManagerFactory.getInstance(
					TrustManagerFactory.getDefaultAlgorithm());
			factory.init(store);
			context = SSLContext.getInstance("TLS");
			context.init(null, factory.getTrustManagers(), null);
			builder.sslContext(context);
		} catch (IOException | GeneralSecurityException e) {
			LOG.log(Level.WARNING, "Dung kho chung chi cua may chu", e);
		}
		return builder.build();
	}

	/** Ưu tiên tùy chọn JVM, rồi tới biến môi trường. */
	private static String setting(String property, String envName) {
		String value = System.getProperty(property);

		if (value == null || value.trim().isEmpty()) {
			value = System.getenv(envName);
		}
		return value == null || value.trim().isEmpty() ? null : value.trim();
	}
}
