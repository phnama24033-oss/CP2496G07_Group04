package com.antravel.booking.servlet;

import com.antravel.booking.service.TicketService;
import com.antravel.booking.service.TicketView;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import jakarta.ejb.EJB;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;

/**
 * Trả ảnh QR cho booking đã thanh toán của khách đang đăng nhập.
 */
@WebServlet(name = "TicketQrServlet",
		urlPatterns = {"/booking/ticket-qr"})
public class TicketQrServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER =
			Logger.getLogger(TicketQrServlet.class.getName());
	private static final int QR_SIZE = 320;

	@EJB
	private TicketService ticketService;

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		response.setHeader("Cache-Control", "private, no-store");
		response.setHeader("X-Content-Type-Options", "nosniff");
		HttpSession session = request.getSession(false);
		Object userId = session == null ? null : session.getAttribute("userId");
		if (!(userId instanceof Number)
				|| !IConstants.ROLE_CUSTOMER.equals(
						session.getAttribute("roleName"))) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		Integer bookingId;
		String[] bookingIds = request.getParameterValues("bookingId");
		if (bookingIds == null || bookingIds.length != 1) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}
		try {
			bookingId = Integer.valueOf(bookingIds[0]);
		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		try {
			TicketView ticket = ticketService.findCustomerTicket(bookingId,
					((Number) userId).intValue());
			byte[] png = createPng(ticket.getVerificationUrl());
			response.setContentType("image/png");
			response.getOutputStream().write(png);
		} catch (BusinessException e) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
		} catch (WriterException e) {
			LOGGER.log(Level.SEVERE, "Không thể tạo ảnh vé QR.", e);
			response.sendError(
					HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
		} catch (RuntimeException e) {
			LOGGER.log(Level.SEVERE, "Lỗi xử lý yêu cầu vé QR.", e);
			response.sendError(
					HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
		}
	}

	private byte[] createPng(String value)
			throws WriterException, IOException {
		Map<EncodeHintType, Object> hints =
				new EnumMap<>(EncodeHintType.class);
		hints.put(EncodeHintType.CHARACTER_SET,
				StandardCharsets.UTF_8.name());
		hints.put(EncodeHintType.ERROR_CORRECTION,
				ErrorCorrectionLevel.M);
		hints.put(EncodeHintType.MARGIN, 2);
		BitMatrix matrix = new QRCodeWriter().encode(value,
				BarcodeFormat.QR_CODE, QR_SIZE, QR_SIZE, hints);
		BufferedImage image = new BufferedImage(QR_SIZE, QR_SIZE,
				BufferedImage.TYPE_INT_RGB);
		for (int y = 0; y < QR_SIZE; y++) {
			for (int x = 0; x < QR_SIZE; x++) {
				image.setRGB(x, y, matrix.get(x, y)
						? 0xFF000000 : 0xFFFFFFFF);
			}
		}
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		if (!ImageIO.write(image, "PNG", output)) {
			throw new IOException("Không thể mã hóa ảnh vé QR.");
		}
		return output.toByteArray();
	}
}
