package com.antravel.account.servlet;

import com.antravel.account.controller.AvatarStorage;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Trả ảnh đại diện cho người dùng đã đăng nhập. */
@WebServlet("/avatar-image/*")
public class AvatarImageServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		String info = request.getPathInfo();
		Path image = info == null ? null
				: AvatarStorage.find(info.substring(1));
		if (image == null || !Files.isRegularFile(image)) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		String name = image.getFileName().toString();
		response.setContentType(name.endsWith(".png") ? "image/png"
				: name.endsWith(".webp") ? "image/webp" : "image/jpeg");
		response.setHeader("X-Content-Type-Options", "nosniff");
		response.setHeader("Cache-Control", "private, max-age=3600");
		Files.copy(image, response.getOutputStream());
	}
}
