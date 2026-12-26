//--------------------------- MAIN ---------------------------//
//  Filename	:	GuestChatServlet.java
//  Purpose		:	Mở phiên chat cho khách chưa đăng nhập
//  Create date	:	24/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.servlet;

import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.SupportRequest;
import com.antravel.support.service.SupportService;
import com.antravel.support.socket.ChatEndpoint;
import com.antravel.support.socket.GuestLimiter;
import com.antravel.support.socket.GuestToken;
import jakarta.ejb.EJB;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * GET khôi phục phiên từ cookie; POST tạo phiên mới. Trả về "1" nếu trình
 * duyệt đang có phiên mở, ngược lại "0".
 * @author Project Team
 */
@WebServlet("/guest-chat")
public class GuestChatServlet extends HttpServlet {

	public static final String SESSION_KEY = "guestRequestId";
	private static final long serialVersionUID = 1L;
	private static final String COOKIE = "guestChat";

	@EJB
	private SupportService supportService;

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		if (isMember(request)) {
			askMember(request, response);
			return;
		}
		if (isRejected(request, response)) {
			return;
		}
		Integer requestId = findOpen(request);
		if (requestId != null) {
			request.getSession().setAttribute(SESSION_KEY, requestId);
		}
		reply(response, requestId != null);
	}

	@Override
	protected void doPost(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		request.setCharacterEncoding("UTF-8");
		if (isMember(request)) {
			answerMember(request, response);
			return;
		}
		if (isRejected(request, response)) {
			return;
		}
		// Mỗi trình duyệt chỉ có một phiên đang mở
		Integer requestId = findOpen(request);
		if (requestId == null) {
			if (!GuestLimiter.allowOpen(request.getRemoteAddr())) {
				fail(response, 429, "Bạn mở quá nhiều phiên, hãy thử lại sau");
				return;
			}
			try {
				requestId = supportService.openGuestChat(
						request.getParameter("name"),
						request.getParameter("phone")).getRequestId();
			} catch (BusinessException e) {
				fail(response, HttpServletResponse.SC_BAD_REQUEST,
						e.getMessage());
				return;
			}
			addCookie(request, response, GuestToken.create(requestId));
		}
		HttpSession session = request.getSession();
		session.setAttribute(SESSION_KEY, requestId);
		reply(response, true);
	}

	/** Khách hàng đã đăng nhập, gọi từ khung chat cùng nguồn */
	private boolean isMember(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		return request.getHeader("X-Chat") != null && session != null
				&& session.getAttribute("userId") != null
				&& IConstants.ROLE_CUSTOMER.equals(
						session.getAttribute("roleName"));
	}

	/** Trả "1" và tên đã khai nếu trình duyệt còn phiên vãng lai */
	private void askMember(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		SupportRequest chat = findChat(request);
		if (chat == null) {
			reply(response, false);
			return;
		}
		reply(response, true);
		// Không gửi số điện thoại: người đăng nhập có thể không phải chủ phiên
		response.getWriter().write("\n" + supportService
				.findGuestLabel(chat.getRequestId())
				.replaceAll(" - \\+?\\d+$", ""));
	}

	/** Đồng ý thì chuyển phiên; đồng ý hay không đều bỏ cookie */
	private void answerMember(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		SupportRequest chat = findChat(request);
		if (chat != null && "yes".equals(request.getParameter("save"))) {
			try {
				supportService.claimGuestChat(chat.getRequestId(),
						(Integer) request.getSession().getAttribute("userId"));
			} catch (BusinessException e) {
				fail(response, HttpServletResponse.SC_BAD_REQUEST,
						e.getMessage());
				return;
			}
			ChatEndpoint.refreshLists();
		}
		request.getSession().removeAttribute(SESSION_KEY);
		addCookie(request, response, "");
		reply(response, false);
	}

	/** Trang khác nguồn không gửi được header riêng này */
	private boolean isRejected(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		HttpSession session = request.getSession(false);
		if (request.getHeader("X-Chat") != null && (session == null
				|| session.getAttribute("userId") == null)) {
			return false;
		}
		response.sendError(HttpServletResponse.SC_FORBIDDEN);
		return true;
	}

	private Integer findOpen(HttpServletRequest request) {
		SupportRequest chat = findChat(request);
		return chat == null || IConstants.REQUEST_CLOSED
				.equals(chat.getStatus()) ? null : chat.getRequestId();
	}

	/** Phiên vãng lai ghi trong cookie, kể cả đã đóng */
	private SupportRequest findChat(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return null;
		}
		for (Cookie cookie : cookies) {
			if (COOKIE.equals(cookie.getName())) {
				return supportService.findGuestChat(
						GuestToken.read(cookie.getValue()));
			}
		}
		return null;
	}

	private void addCookie(HttpServletRequest request,
			HttpServletResponse response, String value) {
		Cookie cookie = new Cookie(COOKIE, value);
		cookie.setHttpOnly(true);
		cookie.setSecure(request.isSecure());
		cookie.setAttribute("SameSite", "Lax");
		cookie.setPath(request.getContextPath().isEmpty() ? "/"
				: request.getContextPath());
		// Giá trị rỗng nghĩa là xóa cookie
		cookie.setMaxAge(value.isEmpty() ? 0 : GuestToken.LIFE_SECONDS);
		response.addCookie(cookie);
	}

	private void reply(HttpServletResponse response, boolean active)
			throws IOException {
		response.setHeader("Cache-Control", "no-store");
		response.setContentType("text/plain;charset=UTF-8");
		response.getWriter().write(active ? "1" : "0");
	}

	private void fail(HttpServletResponse response, int code, String text)
			throws IOException {
		response.setStatus(code);
		response.setContentType("text/plain;charset=UTF-8");
		response.getWriter().write(text);
	}
}
