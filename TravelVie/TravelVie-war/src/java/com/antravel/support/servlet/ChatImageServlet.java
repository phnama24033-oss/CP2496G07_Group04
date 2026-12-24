//--------------------------- MAIN ---------------------------//
//  Filename	:	ChatImageServlet.java
//  Purpose		:	Tải lên và xem ảnh trong chat
//  Create date	:	14/12/2026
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
import com.antravel.entity.SupportMessage;
import com.antravel.support.service.SupportService;
import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * POST lưu ảnh và trả về tên file; GET trả ảnh cho người trong cuộc chat.
 * @author Project Team
 */
@WebServlet("/chat-image")
@MultipartConfig(maxFileSize = 5 * 1024 * 1024,
		maxRequestSize = 6 * 1024 * 1024)
public class ChatImageServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	// Ngoài thư mục deploy để không mất ảnh khi deploy lại
	private static final Path FOLDER = Paths.get(
			System.getProperty("user.home"), "travelvie", "chat");

	@EJB
	private SupportService supportService;

	public static boolean isUploaded(int requestId, String name) {
		return name.matches(requestId + "-[0-9a-f-]{36}\\.(jpg|png)")
				&& Files.exists(FOLDER.resolve(name));
	}

	@Override
	protected void doPost(HttpServletRequest request,
			HttpServletResponse response)
			throws ServletException, IOException {
		// Trang khác nguồn không gửi được header riêng này
		if (request.getHeader("X-Chat") == null) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		Integer userId = (Integer) request.getSession().getAttribute("userId");
		try {
			int requestId = Integer.parseInt(request.getParameter("requestId"));
			supportService.findMessages(requestId, userId, 1);
			byte[] data;
			try (InputStream in = request.getPart("file").getInputStream()) {
				data = in.readAllBytes();
			}
			// Kiểm tra byte đầu file, không tin phần mở rộng
			String type = data.length < 4 ? null
					: data[0] == (byte) 0xFF && data[1] == (byte) 0xD8 ? "jpg"
					: data[0] == (byte) 0x89 && data[1] == 'P' ? "png" : null;
			if (type == null) {
				response.sendError(HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE);
				return;
			}
			String name = requestId + "-" + UUID.randomUUID() + "." + type;
			Files.createDirectories(FOLDER);
			Files.write(FOLDER.resolve(name), data);
			response.setContentType("text/plain;charset=UTF-8");
			response.getWriter().write(name);
		} catch (BusinessException | NumberFormatException
				| IllegalStateException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
		}
	}

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		Integer userId = (Integer) request.getSession().getAttribute("userId");
		try {
			SupportMessage message = supportService.findMessage(
					Long.valueOf(request.getParameter("id")), userId);
			Path file = FOLDER.resolve(message.getContent());
			if (!IConstants.MESSAGE_IMAGE.equals(message.getMessageType())
					|| !Files.exists(file)) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			response.setContentType(message.getContent().endsWith(".png")
					? "image/png" : "image/jpeg");
			response.setHeader("X-Content-Type-Options", "nosniff");
			Files.copy(file, response.getOutputStream());
		} catch (BusinessException | NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
		}
	}
}
