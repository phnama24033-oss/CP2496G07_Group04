//--------------------------- MAIN ---------------------------//
//  Filename	:	PushServlet.java
//  Purpose		:	Nhan dang ky thong bao day tu trinh duyet
//  Create date	:	26/12/2026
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
import com.antravel.support.service.NoticeService;
import jakarta.ejb.EJB;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * GET trả khóa công khai; POST lưu hoặc hủy đăng ký của thiết bị. AuthFilter
 * bảo đảm người gọi đã đăng nhập.
 * @author Project Team
 */
@WebServlet("/push")
public class PushServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	@EJB
	private NoticeService noticeService;


	// Methods ---------------------------------------------------

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		String key = noticeService.findPushKey();

		response.setContentType("text/plain;charset=UTF-8");
		response.setHeader("Cache-Control", "no-store");
		response.getWriter().write(key == null ? "" : key);
	}

	@Override
	protected void doPost(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		Integer userId =
				(Integer) request.getSession().getAttribute("userId");
		String endpoint = request.getParameter("endpoint");

		// Trang khác tên miền không tự gắn được header này
		if (!"push".equals(request.getHeader("X-Requested-With"))) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		try {
			if ("remove".equals(request.getParameter("action"))) {
				noticeService.removeSubscription(userId, endpoint);
				request.getSession().removeAttribute("pushEndpoint");
			} else {
				noticeService.saveSubscription(userId, endpoint,
						request.getParameter("publicKey"),
						request.getParameter("authKey"));
				request.getSession().setAttribute("pushEndpoint", endpoint);
			}
			response.setStatus(HttpServletResponse.SC_NO_CONTENT);
		} catch (BusinessException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
		}
	}
}
