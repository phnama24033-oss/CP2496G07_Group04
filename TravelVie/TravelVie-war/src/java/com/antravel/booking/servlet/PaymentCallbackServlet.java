package com.antravel.booking.servlet;

import com.antravel.common.BusinessException;
import com.antravel.finance.service.PaymentService;
import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Endpoint server-to-server của cổng thanh toán.
 */
@WebServlet(name = "PaymentCallbackServlet",
		urlPatterns = {"/payment/callback"})
public class PaymentCallbackServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER =
			Logger.getLogger(PaymentCallbackServlet.class.getName());

	@EJB
	private PaymentService paymentService;

	@Override
	protected void doPost(HttpServletRequest request,
			HttpServletResponse response)
			throws ServletException, IOException {
		request.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.setContentType("application/json");
		response.setHeader("Cache-Control", "no-store");

		try {
			paymentService.handleCallback(
					request.getParameter("ref"),
					request.getParameter("status"),
					request.getParameter("amount"),
					request.getParameter("ts"),
					request.getParameter("signature"));
			response.setStatus(HttpServletResponse.SC_OK);
			response.getWriter().write("{\"status\":\"accepted\"}");
		} catch (BusinessException e) {
			if (!"Chữ ký giao dịch không hợp lệ.".equals(e.getMessage())) {
				LOGGER.log(Level.WARNING,
						"Từ chối callback thanh toán theo quy tắc nghiệp vụ.");
			}
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			response.getWriter().write("{\"error\":\"callback_rejected\"}");
		} catch (RuntimeException e) {
			LOGGER.log(Level.SEVERE,
					"Lỗi xử lý callback thanh toán.", e);
			response.setStatus(
					HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			response.getWriter().write("{\"error\":\"processing_error\"}");
		}
	}

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		response.setHeader("Allow", "POST");
		response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
	}
}
