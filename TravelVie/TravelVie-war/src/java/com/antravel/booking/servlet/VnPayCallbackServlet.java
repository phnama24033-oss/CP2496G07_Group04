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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Xử lý đường return trên trình duyệt và IPN server-to-server của VNPay.
 */
@WebServlet(name = "VnPayCallbackServlet",
		urlPatterns = {"/payment/vnpay-return", "/payment/vnpay-ipn"})
public class VnPayCallbackServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER =
			Logger.getLogger(VnPayCallbackServlet.class.getName());

	@EJB
	private PaymentService paymentService;

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		response.setHeader("Cache-Control", "no-store");
		if ("/payment/vnpay-ipn".equals(request.getServletPath())) {
			handleIpn(request, response);
			return;
		}
		if (!"/payment/vnpay-return".equals(request.getServletPath())) {
			response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
			return;
		}
		try {
			paymentService.handleVnPayCallback(readParameters(request));
			String referenceCode = request.getParameter("vnp_TxnRef");
			if (referenceCode == null || referenceCode.isEmpty()) {
				response.sendError(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}
			String encodedReference = URLEncoder.encode(referenceCode,
					StandardCharsets.UTF_8);
			response.sendRedirect(request.getContextPath()
					+ "/BK_KetQuaThanhToan.xhtml?ref=" + encodedReference);
		} catch (BusinessException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST,
					"Không thể xác thực kết quả thanh toán VNPay.");
		} catch (RuntimeException e) {
			LOGGER.log(Level.SEVERE,
					"Lỗi xử lý kết quả return của VNPay.", e);
			response.sendError(
					HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
		}
	}

	@Override
	protected void doPost(HttpServletRequest request,
			HttpServletResponse response)
			throws ServletException, IOException {
		if (!"/payment/vnpay-ipn".equals(request.getServletPath())) {
			response.setHeader("Allow", "GET");
			response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
			return;
		}
		request.setCharacterEncoding(StandardCharsets.UTF_8.name());
		handleIpn(request, response);
	}

	private void handleIpn(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.setContentType("application/json");
		response.setHeader("Cache-Control", "no-store");
		try {
			String outcome = paymentService.handleVnPayCallback(
					readParameters(request));
			if ("AMOUNT_MISMATCH".equals(outcome)) {
				writeIpnResponse(response, "04",
						"Invalid amount");
				return;
			}
			writeIpnResponse(response, "00", "Confirm Success");
		} catch (BusinessException e) {
			String code = "Chữ ký giao dịch không hợp lệ."
					.equals(e.getMessage()) ? "97" : "99";
			writeIpnResponse(response, code, "Confirm Failed");
		} catch (RuntimeException e) {
			LOGGER.log(Level.SEVERE, "Lỗi xử lý IPN của VNPay.", e);
			response.setStatus(
					HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			writeIpnResponse(response, "99", "Unknown error");
		}
	}

	private Map<String, String> readParameters(
			HttpServletRequest request) {
		Map<String, String> parameters = new HashMap<>();
		request.getParameterMap().forEach((name, values) -> {
			if (values == null || values.length != 1) {
				throw new BusinessException(
						"Tham số callback VNPay không hợp lệ.");
			}
			parameters.put(name, values[0]);
		});
		return parameters;
	}

	private void writeIpnResponse(HttpServletResponse response, String code,
			String message) throws IOException {
		response.getWriter().write("{\"RspCode\":\"" + code
				+ "\",\"Message\":\"" + message + "\"}");
	}
}
