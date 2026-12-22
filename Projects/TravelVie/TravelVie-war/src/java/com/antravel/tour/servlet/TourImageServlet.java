package com.antravel.tour.servlet;

import com.antravel.tour.controller.TourImageStorage;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Cung cấp ảnh tour đã tải lên từ kho lưu trữ bên ngoài ứng dụng.
 */
@WebServlet("/tour-image/*")
public class TourImageServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		String pathInfo = request.getPathInfo();
		String fileName = pathInfo == null || pathInfo.length() < 2
				? null : pathInfo.substring(1);
		Path image = TourImageStorage.find(fileName);
		if (image == null || !Files.isRegularFile(image)) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}

		response.setContentType(TourImageStorage.contentType(fileName));
		response.setHeader("X-Content-Type-Options", "nosniff");
		response.setHeader("Cache-Control", "private, max-age=3600");
		Files.copy(image, response.getOutputStream());
	}
}
