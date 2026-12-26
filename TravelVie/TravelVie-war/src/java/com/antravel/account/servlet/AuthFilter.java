//--------------------------- MAIN ---------------------------//
//  Filename	:	AuthFilter.java
//  Purpose		:	Bat buoc dang nhap truoc khi vao trang
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	24/12/2026
//  Content		:	Mở đường dẫn chat cho khách vãng lai
//  ChangedSign	:	@guestchat
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	25/12/2026
//  Content		:	Đăng ký bằng email/SĐT, xác thực email OTP
//  ChangedSign	:	@regotp
package com.antravel.account.servlet;

import com.antravel.common.RoleAccess;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Set;

/**
 * Chặn mọi trang khi chưa đăng nhập và chuyển về AC_Login.xhtml. Các trang
 * công khai khai báo trong PUBLIC_PATH_SET. Quyền theo vai trò khai báo ở
 * RoleAccess (module nào có trang mới thì thêm rule ở đó).
 * @author Project Team
 */
@WebFilter("/*")
public class AuthFilter implements Filter {

	private static final String LOGIN_PATH = "/AC_Login.xhtml";
	private static final Set<String> PUBLIC_PATH_SET = Set.of(
			"/", "/index.xhtml", "/AC_Login.xhtml", "/AC_Register.xhtml",
			// @regotp
			"/AC_VerifyEmail.xhtml",
			"/AC_ForgotPassword.xhtml", "/AC_ResetOtp.xhtml",
			"/AC_ResetPassword.xhtml", "/auth/google", "/payment/callback",
			// @guestchat: servlet và WebSocket tự kiểm tra quyền
			"/guest-chat", "/ws/chat");
	private static final String RESOURCE_PATH = "/jakarta.faces.resource/";


	// Methods ---------------------------------------------------

	@Override
	public void doFilter(ServletRequest servletRequest,
			ServletResponse servletResponse, FilterChain chain)
			throws IOException, ServletException {
		HttpServletRequest request = (HttpServletRequest) servletRequest;
		HttpServletResponse response = (HttpServletResponse) servletResponse;
		String path = request.getServletPath();
		HttpSession session = request.getSession(false);
		boolean loggedIn = session != null
				&& session.getAttribute("userId") != null;

		if (PUBLIC_PATH_SET.contains(path)
				|| path.startsWith(RESOURCE_PATH)
				|| path.startsWith("/resources/")) {
			chain.doFilter(request, response);
			return;
		}
		if (!loggedIn) {
			redirectToLogin(request, response);
			return;
		}
		if (!isRoleAllowed((String) session.getAttribute("roleName"),
				path)) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		if ("/AC_CNPassword.xhtml".equals(path)
				&& Boolean.TRUE.equals(session.getAttribute("googleLogin"))) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		// Không cho trình duyệt lưu trang, để nút Back sau đăng xuất an toàn
		response.setHeader("Cache-Control", "no-store");
		chain.doFilter(request, response);
	}

	/**
	 * Luật phân quyền trang theo vai trò, khai báo trong RoleAccess.
	 * @author Project Team
	 * @param roleName Vai trò, so sánh với IConstants.ROLE_...
	 * @param path Đường dẫn trang, ví dụ /DM_DSCategory.xhtml
	 * @return true nếu được vào
	 */
	private boolean isRoleAllowed(String roleName, String path) {
		return RoleAccess.isAllowed(roleName, path);
	}

	private void redirectToLogin(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		String url = request.getContextPath() + LOGIN_PATH;

		if ("partial/ajax".equals(request.getHeader("Faces-Request"))) {
			// Yêu cầu AJAX của Faces cần phản hồi XML để chuyển trang
			response.setContentType("text/xml;charset=UTF-8");
			response.getWriter().write("<?xml version=\"1.0\" "
					+ "encoding=\"UTF-8\"?><partial-response><redirect url=\""
					+ url + "\"/></partial-response>");
			return;
		}
		response.sendRedirect(url);
	}
}
