//--------------------------- MAIN ---------------------------//
//  Filename	:	AuthCodeSender.java
//  Purpose		:	Gui ma OTP dat lai mat khau qua email
//  Create date	:	14/12/2026
//  Author		:	Project Team
//  Version		:	1.3
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	25/12/2026
//  Content		:	Đăng ký bằng email/SĐT, xác thực email OTP
//  ChangedSign	:	@regotp
package com.antravel.account.service;

import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.security.KeyStore;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Nơi DUY NHẤT gửi mã OTP ra bên ngoài. Gửi email qua SMTP (mặc định Gmail).
 * Khai báo tài khoản gửi bằng biến môi trường hoặc tùy chọn JVM:
 * <ul>
 * <li>ANTRAVEL_MAIL_USER / -Dantravel.mail.user: địa chỉ Gmail dùng để gửi</li>
 * <li>ANTRAVEL_MAIL_PASSWORD / -Dantravel.mail.password: MẬT KHẨU ỨNG DỤNG
 * của Gmail (không phải mật khẩu đăng nhập Gmail)</li>
 * <li>ANTRAVEL_MAIL_HOST, ANTRAVEL_MAIL_PORT: mặc định smtp.gmail.com, 587</li>
 * </ul>
 * Chưa khai báo thì OTP chỉ được ghi vào LOG máy chủ để chạy thử. Không bao
 * giờ ghi mật khẩu vào mã nguồn hoặc đẩy lên GitHub.
 * @author Project Team
 */
@Stateless
public class AuthCodeSender {

	private static final Logger LOG =
			Logger.getLogger(AuthCodeSender.class.getName());


	// Methods ---------------------------------------------------

	/**
	 * Gửi mã OTP đặt lại mật khẩu tới email của người dùng.
	 * @author Project Team
	 * @param user Người nhận (phải có email)
	 * @param code Mã OTP 6 số
	 * @param minutes Số phút mã còn hiệu lực
	 */
	public void sendResetCode(UserAccount user, String code, int minutes) {
		sendEmail(user, code, minutes, "đặt lại mật khẩu");
	}

	/**
	 * Gửi mã OTP xác thực email khi khách đăng ký
	 * @author Project Team
	 * @param user Người nhận (phải có email)
	 * @param code Mã OTP 6 số
	 * @param minutes Số phút mã còn hiệu lực
	 */
	public void sendVerifyCode(UserAccount user, String code, int minutes) {
		sendEmail(user, code, minutes, "xác thực tài khoản");
	}

	/**
	 * Gửi email chứa mã OTP
	 * @author Project Team
	 * @param user Người nhận
	 * @param code Mã OTP 6 số
	 * @param minutes Số phút mã còn hiệu lực
	 * @param action Mục đích của mã
	 */
	private void sendEmail(UserAccount user, String code, int minutes,
			String action) {
		final String mailUser = setting("antravel.mail.user",
				"ANTRAVEL_MAIL_USER");
		final String mailPassword = setting("antravel.mail.password",
				"ANTRAVEL_MAIL_PASSWORD");
		Properties props = new Properties();
		Session session = null;
		MimeMessage message = null;

		if (mailUser == null || mailPassword == null) {
			// Chưa cấu hình email: chỉ để chạy thử, ghi OTP vào log
			LOG.log(Level.WARNING, "[AN-TRAVEL][DEV] Chua cau hinh email. "
					+ "OTP {0} cho {1}: {2}",
					new Object[] {action, user.getEmail(), code});
			return;
		}
		props.put("mail.smtp.auth", "true");
		props.put("mail.smtp.starttls.enable", "true");
		props.put("mail.smtp.host", setting("antravel.mail.host",
				"ANTRAVEL_MAIL_HOST", "smtp.gmail.com"));
		props.put("mail.smtp.port", setting("antravel.mail.port",
				"ANTRAVEL_MAIL_PORT", "587"));
		props.put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3");
		props.put("mail.smtp.ssl.checkserveridentity", "true");
		props.put("mail.smtp.connectiontimeout", "10000");
		props.put("mail.smtp.timeout", "10000");
		try {
			// Kho chứng chỉ riêng của GlassFish thường thiếu chứng chỉ gốc
			// của Gmail hoặc không có chứng chỉ của phần mềm diệt virus
			props.put("mail.smtp.ssl.socketFactory",
					SSLContextHolder.create().getSocketFactory());
		} catch (Exception e) {
			LOG.log(Level.WARNING, "Khong tao duoc kho chung chi, dung mac "
					+ "dinh cua may chu", e);
		}
		session = Session.getInstance(props, new Authenticator() {
			@Override
			protected PasswordAuthentication getPasswordAuthentication() {
				return new PasswordAuthentication(mailUser, mailPassword);
			}
		});
		try {
			message = new MimeMessage(session);
			message.setFrom(new InternetAddress(mailUser,
					"An Travel and Events"));
			message.setRecipient(Message.RecipientType.TO,
					new InternetAddress(user.getEmail()));
			message.setSubject("Mã OTP " + action, "UTF-8");
			message.setText("Xin chào " + user.getFullName() + ",\n\n"
					+ "Mã OTP " + action + " của bạn là: " + code + "\n"
					+ "Mã có hiệu lực trong " + minutes + " phút và chỉ dùng "
					+ "được một lần.\n\n"
					+ "Nếu bạn không yêu cầu, hãy bỏ qua email này và không "
					+ "chia sẻ mã cho ai.\n\nAn Travel and Events", "UTF-8");
			Transport.send(message);
		} catch (MessagingException | java.io.UnsupportedEncodingException e) {
			// Không ghi OTP vào log khi đã cấu hình email thật
			LOG.log(Level.SEVERE, "Khong gui duoc email OTP toi "
					+ user.getEmail(), e);
		}
	}

	/**
	 * Gửi mã OTP bằng SMS qua eSMS. Cấu hình bằng biến môi trường hoặc tùy
	 * chọn JVM: ANTRAVEL_SMS_TOKEN (ApiKey), ANTRAVEL_SMS_SECRET
	 * (SecretKey), ANTRAVEL_SMS_SENDER (brandname đã được duyệt),
	 * ANTRAVEL_SMS_TEMPLATE (mẫu tin không dấu đã đăng ký, có {code}),
	 * ANTRAVEL_SMS_SANDBOX (1: chỉ thử kết nối, không gửi tin).
	 * Chưa có ApiKey thì chỉ ghi OTP vào log.
	 * @author Project Team
	 * @param user Người nhận (phải có số điện thoại)
	 * @param code Mã OTP 6 số
	 * @param minutes Số phút mã còn hiệu lực
	 */
	public void sendSms(UserAccount user, String code, int minutes) {
		String apiKey = setting("antravel.sms.token", "ANTRAVEL_SMS_TOKEN");
		String secretKey = setting("antravel.sms.secret",
				"ANTRAVEL_SMS_SECRET", "");
		String brandName = setting("antravel.sms.sender",
				"ANTRAVEL_SMS_SENDER", "");
		String template = setting("antravel.sms.template",
				"ANTRAVEL_SMS_TEMPLATE", "");
		String sandbox = setting("antravel.sms.sandbox",
				"ANTRAVEL_SMS_SANDBOX", "0");
		String safeValue = "[A-Za-z0-9 ._,:{}!()-]+";
		String body = null;

		// @regotp: chuyển nhà cung cấp từ SpeedSMS sang eSMS
		if (apiKey == null) {
			LOG.log(Level.WARNING, "[AN-TRAVEL][DEV] Chua cau hinh SMS. "
					+ "OTP cho {0}: {1}",
					new Object[] {user.getPhone(), code});
			return;
		}
		if (!apiKey.matches(safeValue) || !secretKey.matches(safeValue)
				|| !brandName.matches(safeValue)
				|| !template.matches(safeValue)
				|| !template.contains("{code}")
				|| !sandbox.matches("[01]")) {
			LOG.severe("Cau hinh eSMS thieu hoac khong hop le");
			return;
		}
		body = "{\"ApiKey\":\"" + apiKey
				+ "\",\"SecretKey\":\"" + secretKey
				+ "\",\"Brandname\":\"" + brandName
				+ "\",\"Phone\":\"" + user.getPhone()
				+ "\",\"Content\":\"" + template.replace("{code}", code)
						.replace("{minutes}", String.valueOf(minutes))
				+ "\",\"SmsType\":\"2\",\"IsUnicode\":\"0\""
				+ ",\"Sandbox\":\"" + sandbox + "\"}";
		try {
			HttpRequest request = HttpRequest.newBuilder(URI.create(
					"https://rest.esms.vn/MainService.svc/json/"
					+ "SendMultipleMessage_V4_post_json/"))
					.timeout(Duration.ofSeconds(10))
					.header("Content-Type", "application/json")
					.POST(HttpRequest.BodyPublishers.ofString(body))
					.build();
			HttpResponse<String> response = HttpClient.newBuilder()
					.connectTimeout(Duration.ofSeconds(10)).build()
					.send(request, HttpResponse.BodyHandlers.ofString());

			if (response.statusCode() != 200 || !response.body().matches(
					"(?s).*\"CodeResult\"\\s*:\\s*\"100\".*")) {
				// Không ghi OTP hay khóa API vào log
				LOG.log(Level.SEVERE, "eSMS tu choi, HTTP {0}: {1}",
						new Object[] {response.statusCode(), response.body()});
			}
		} catch (IOException e) {
			LOG.log(Level.SEVERE, "Khong gui duoc SMS OTP", e);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	/**
	 * Tạo SSLContext tin cậy theo ba nguồn: kho mặc định của máy chủ, kho
	 * cacerts của JDK và kho chứng chỉ của Windows (nếu chạy trên Windows).
	 * Chỉ cần MỘT nguồn tin cậy là kết nối được chấp nhận. Việc kiểm tra tên
	 * máy chủ vẫn được giữ nguyên.
	 */
	private static final class SSLContextHolder {

		static SSLContext create() throws Exception {
			List<X509TrustManager> managers = new ArrayList<>();
			SSLContext context = SSLContext.getInstance("TLS");

			addManager(managers, null);
			addManager(managers, load(new File(System.getProperty("java.home"),
					"lib/security/cacerts")));
			if (System.getProperty("os.name", "").toLowerCase()
					.contains("win")) {
				try {
					KeyStore windows = KeyStore.getInstance("Windows-ROOT");

					windows.load(null, null);
					addManager(managers, windows);
				} catch (Exception e) {
					LOG.log(Level.FINE, "Khong doc duoc kho Windows-ROOT", e);
				}
			}
			context.init(null, new TrustManager[] {new Composite(managers)},
					null);
			return context;
		}

		private static KeyStore load(File file) {
			try {
				return KeyStore.getInstance(file, "changeit".toCharArray());
			} catch (Exception e) {
				LOG.log(Level.FINE, "Khong doc duoc " + file, e);
				return null;
			}
		}

		private static void addManager(List<X509TrustManager> list,
				KeyStore store) throws Exception {
			TrustManagerFactory factory = TrustManagerFactory.getInstance(
					TrustManagerFactory.getDefaultAlgorithm());

			if (store == null && list.size() > 0) {
				return;
			}
			if (store == null) {
				factory.init((KeyStore) null);
			} else {
				factory.init(store);
			}
			for (TrustManager tm : factory.getTrustManagers()) {
				// Bỏ qua kho trống (kho mặc định của GlassFish có thể trống)
				if (tm instanceof X509TrustManager && ((X509TrustManager) tm)
						.getAcceptedIssuers().length > 0) {
					list.add((X509TrustManager) tm);
				}
			}
		}
	}

	/** Chấp nhận chuỗi chứng chỉ nếu BẤT KỲ kho nào tin cậy nó. */
	private static final class Composite implements X509TrustManager {

		private final List<X509TrustManager> managers;

		Composite(List<X509TrustManager> managers) {
			this.managers = managers;
		}

		@Override
		public void checkClientTrusted(X509Certificate[] chain, String type)
				throws CertificateException {
			throw new CertificateException("Khong dung de xac thuc client");
		}

		@Override
		public void checkServerTrusted(X509Certificate[] chain, String type)
				throws CertificateException {
			CertificateException last = null;

			for (X509TrustManager tm : managers) {
				try {
					tm.checkServerTrusted(chain, type);
					return;
				} catch (CertificateException e) {
					last = e;
				} catch (RuntimeException e) {
					// Kho hỏng hoặc trống: thử kho tiếp theo
					last = new CertificateException(e.getMessage(), e);
				}
			}
			throw last != null ? last : new CertificateException(
					"Khong co kho chung chi nao");
		}

		@Override
		public X509Certificate[] getAcceptedIssuers() {
			List<X509Certificate> all = new ArrayList<>();

			for (X509TrustManager tm : managers) {
				for (X509Certificate c : tm.getAcceptedIssuers()) {
					all.add(c);
				}
			}
			return all.toArray(new X509Certificate[0]);
		}
	}

	private String setting(String property, String envName) {
		return setting(property, envName, null);
	}

	/** Ưu tiên tùy chọn JVM, rồi tới biến môi trường. */
	private String setting(String property, String envName, String fallback) {
		String value = System.getProperty(property);

		if (value == null || value.trim().isEmpty()) {
			value = System.getenv(envName);
		}
		return value == null || value.trim().isEmpty() ? fallback
				: value.trim();
	}
}