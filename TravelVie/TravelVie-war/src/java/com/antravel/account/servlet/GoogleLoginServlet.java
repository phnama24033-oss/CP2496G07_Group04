//--------------------------- MAIN ---------------------------//
//  Filename	:	GoogleLoginServlet.java
//  Purpose		:	Nhan ID token tu Google va dang nhap khach hang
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

import com.antravel.account.service.AccountService;
import com.antravel.common.BusinessException;
import com.antravel.common.RoleAccess;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.EJBException;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.time.Duration;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Google gửi ID token về đây (POST) sau khi khách chọn tài khoản. Servlet
 * kiểm tra chống CSRF, nhờ Google xác minh token, đối chiếu Client ID và
 * email đã xác minh, rồi gọi AccountService.loginGoogle và ghi session giống
 * AccountController.actionLogin.
 * @author Project Team
 */
@WebServlet("/auth/google")
public class GoogleLoginServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final String LOGIN_PAGE = "/AC_Login.xhtml";
	private static final String TOKEN_URL =
			"https://oauth2.googleapis.com/tokeninfo?id_token=";
	private static final String GENERIC_ERROR =
			"Đăng nhập bằng Google không thành công. Vui lòng thử lại.";

	private static final Logger LOG =
			Logger.getLogger(GoogleLoginServlet.class.getName());

	private static SSLContext jdkSslContext;
	private static boolean jdkSslFailed;

	@EJB
	private AccountService accountService;


	// Methods ---------------------------------------------------

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		response.sendRedirect(request.getContextPath() + LOGIN_PAGE);
	}

	@Override
	protected void doPost(HttpServletRequest request,
			HttpServletResponse response)
			throws ServletException, IOException {
		String clientId = GoogleConfig.getClientId(getServletContext());
		String credential = request.getParameter("credential");
		JsonObject token = null;
		UserAccount user = null;
		HttpSession session = null;

		if (clientId == null) {
			LOG.warning("Google login: chua cau hinh Client ID");
			fail(request, response, "Chưa cấu hình đăng nhập Google.");
			return;
		}
		if (!isCsrfValid(request) || credential == null
				|| credential.isEmpty()) {
			LOG.warning("Google login: thieu credential hoac CSRF khong khop"
					+ " (credential co: " + (credential != null)
					+ ", g_csrf_token param co: "
					+ (request.getParameter("g_csrf_token") != null)
					+ ", cookie co: " + (request.getCookies() != null) + ")");
			fail(request, response, GENERIC_ERROR);
			return;
		}
		token = verifyToken(credential, clientId);
		if (token == null) {
			fail(request, response, GENERIC_ERROR);
			return;
		}
		try {
			user = accountService.loginGoogle(token.getString("sub"),
					token.getString("email"),
					token.getString("name", null));
		} catch (BusinessException e) {
			LOG.log(Level.INFO, "Google login bi tu choi: {0}",
					e.getMessage());
			fail(request, response, e.getMessage());
			return;
		} catch (EJBException e) {
			Throwable root = e;

			while (root.getCause() != null && root.getCause() != root) {
				root = root.getCause();
			}
			LOG.log(Level.SEVERE, "Google login: loi he thong, nguyen nhan goc: "
					+ root, e);
			fail(request, response, "Lỗi hệ thống khi đăng nhập Google. "
					+ "Vui lòng thử lại hoặc liên hệ quản trị viên.");
			return;
		}
		// Hủy session cũ, tạo session mới để chống chiếm phiên
		session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		session = request.getSession(true);
		session.setAttribute("userId", user.getUserId());
		session.setAttribute("roleName", user.getRoleName());
		session.setAttribute("fullName", user.getFullName());
		// Phiên đăng nhập bằng Google: không dùng trang đổi mật khẩu
		session.setAttribute("googleLogin", Boolean.TRUE);
		response.sendRedirect(request.getContextPath() + "/"
				+ RoleAccess.loginLandingPage(user.getRoleName()) + ".xhtml");
	}

	/** Cookie g_csrf_token (do thư viện Google đặt) phải trùng tham số POST. */
	private boolean isCsrfValid(HttpServletRequest request) {
		String param = request.getParameter("g_csrf_token");
		Cookie[] cookieArray = request.getCookies();

		if (param == null || param.isEmpty() || cookieArray == null) {
			return false;
		}
		for (Cookie cookie : cookieArray) {
			if ("g_csrf_token".equals(cookie.getName())) {
				return param.equals(cookie.getValue());
			}
		}
		return false;
	}

	/**
	 * Nhờ Google kiểm tra chữ ký và hạn của token, rồi đối chiếu thêm.
	 * @return Nội dung token, null nếu không hợp lệ
	 */
	private JsonObject verifyToken(String credential, String clientId) {
		try {
			HttpClient.Builder builder = HttpClient.newBuilder()
					.connectTimeout(Duration.ofSeconds(8));
			SSLContext sslContext = getJdkSslContext();
			HttpClient client = null;

			if (sslContext != null) {
				builder.sslContext(sslContext);
			}
			client = builder.build();
			HttpRequest tokenRequest = HttpRequest.newBuilder(URI.create(
					TOKEN_URL + URLEncoder.encode(credential,
							StandardCharsets.UTF_8)))
					.timeout(Duration.ofSeconds(8)).GET().build();
			HttpResponse<String> tokenResponse = client.send(tokenRequest,
					HttpResponse.BodyHandlers.ofString());
			JsonObject json = null;
			String issuer = null;

			if (tokenResponse.statusCode() != 200) {
				LOG.log(Level.WARNING, "Google login: tokeninfo tra ve {0}: {1}",
						new Object[]{tokenResponse.statusCode(),
							tokenResponse.body()});
				return null;
			}
			json = Json.createReader(
					new StringReader(tokenResponse.body())).readObject();
			issuer = json.getString("iss", "");
			if (!clientId.equals(json.getString("aud", ""))) {
				LOG.log(Level.WARNING, "Google login: aud khong khop. Token: {0}"
						+ ", web.xml: {1}", new Object[]{
						json.getString("aud", ""), clientId});
				return null;
			}
			if (!("accounts.google.com".equals(issuer)
					|| "https://accounts.google.com".equals(issuer))) {
				LOG.log(Level.WARNING, "Google login: iss la lạ: {0}", issuer);
				return null;
			}
			if (!"true".equals(String.valueOf(
					json.get("email_verified")).replace("\"", ""))) {
				LOG.warning("Google login: email chua duoc Google xac minh");
				return null;
			}
			if (json.getString("sub", "").isEmpty()
					|| json.getString("email", "").isEmpty()) {
				LOG.warning("Google login: token thieu sub hoac email");
				return null;
			}
			return json;
		} catch (IOException | RuntimeException e) {
			// Thường gặp: SSLHandshakeException (GlassFish thiếu chứng chỉ gốc)
			// hoặc không ra được Internet
			LOG.log(Level.WARNING, "Google login: khong goi duoc tokeninfo", e);
			return null;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return null;
		}
	}

	/**
	 * GlassFish dùng kho chứng chỉ riêng (domain1/config/cacerts.jks) và có
	 * thể thiếu chứng chỉ gốc của Google, gây lỗi "PKIX path building
	 * failed". Hàm này dùng kho chứng chỉ của chính JDK đang chạy để gọi
	 * Google, nên máy nào cũng chạy được mà không phải chỉnh GlassFish.
	 * @return SSLContext dùng cacerts của JDK, null nếu không đọc được
	 */
	private static synchronized SSLContext getJdkSslContext() {
		if (jdkSslContext != null || jdkSslFailed) {
			return jdkSslContext;
		}
		Path path = Paths.get(System.getProperty("java.home"),
				"lib", "security", "cacerts");

		try (InputStream in = Files.newInputStream(path)) {
			KeyStore keyStore = KeyStore.getInstance(
					KeyStore.getDefaultType());
			TrustManagerFactory factory = TrustManagerFactory.getInstance(
					TrustManagerFactory.getDefaultAlgorithm());
			SSLContext context = SSLContext.getInstance("TLS");

			keyStore.load(in, "changeit".toCharArray());
			factory.init(keyStore);
			context.init(null, factory.getTrustManagers(), null);
			jdkSslContext = context;
		} catch (IOException | GeneralSecurityException e) {
			jdkSslFailed = true;
			LOG.log(Level.WARNING,
					"Google login: khong doc duoc cacerts cua JDK", e);
		}
		return jdkSslContext;
	}

	/** Lưu lỗi vào session để trang đăng nhập hiển thị rồi chuyển về đó. */
	private void fail(HttpServletRequest request,
			HttpServletResponse response, String message)
			throws IOException {
		request.getSession(true).setAttribute("authError", message);
		response.sendRedirect(request.getContextPath() + LOGIN_PAGE);
	}
}