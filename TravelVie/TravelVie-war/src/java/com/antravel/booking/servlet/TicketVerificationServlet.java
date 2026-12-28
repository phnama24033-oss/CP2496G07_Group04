package com.antravel.booking.servlet;

import com.antravel.booking.service.TicketService;
import jakarta.ejb.EJB;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Endpoint công khai xác minh chữ ký QR và trạng thái thanh toán booking.
 */
@WebServlet(name = "TicketVerificationServlet",
		urlPatterns = {"/booking/ticket-verify"})
public class TicketVerificationServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER =
			Logger.getLogger(TicketVerificationServlet.class.getName());

	@EJB
	private TicketService ticketService;

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.setContentType("text/plain");
		response.setHeader("Cache-Control", "no-store");
		response.setHeader("X-Content-Type-Options", "nosniff");

		if (!hasSingleValue(request, "bookingId")
				|| !hasSingleValue(request, "ref")
				|| !hasSingleValue(request, "sig")) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}
		Integer bookingId;
		try {
			bookingId = Integer.valueOf(request.getParameter("bookingId"));
		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		try {
			String referenceCode = request.getParameter("ref");
			boolean valid = ticketService.verifyTicket(bookingId,
					referenceCode, request.getParameter("sig"));
			if (!valid) {
				response.setStatus(HttpServletResponse.SC_NOT_FOUND);
				response.getWriter().write(
						"Vé không hợp lệ hoặc đã bị thu hồi.");
				return;
			}
			response.getWriter().write("Vé hợp lệ. Đơn đặt tour #"
					+ bookingId + " đã thanh toán.");
		} catch (RuntimeException e) {
			LOGGER.log(Level.SEVERE,
					"Lỗi xác minh vé QR.", e);
			response.sendError(
					HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
		}
	}

	private boolean hasSingleValue(HttpServletRequest request, String name) {
		String[] values = request.getParameterValues(name);
		return values != null && values.length == 1;
	}
}
