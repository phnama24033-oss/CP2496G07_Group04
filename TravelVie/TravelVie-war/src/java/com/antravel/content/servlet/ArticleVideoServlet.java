package com.antravel.content.servlet;

import com.antravel.common.IConstants;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@WebServlet("/article-video")
@MultipartConfig(maxFileSize = 25 * 1024 * 1024,
		maxRequestSize = 26 * 1024 * 1024)
public class ArticleVideoServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final long MAX_SIZE = 25L * 1024L * 1024L;
	private static final String FILE_REGEX =
			"[0-9a-fA-F-]{36}\\.webm";

	@Override
	protected void doPost(HttpServletRequest request,
			HttpServletResponse response)
			throws ServletException, IOException {
		var session = request.getSession(false);
		if (session == null || session.getAttribute("userId") == null) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		String role = (String) session.getAttribute("roleName");
		if (!(IConstants.ROLE_OPERATOR.equals(role)
						|| IConstants.ROLE_ADMIN.equals(role))) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		Part part = request.getPart("file");
		if (part == null || part.getSize() <= 0
				|| part.getSize() > MAX_SIZE) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST,
					"Video không hợp lệ hoặc vượt quá 25 MB.");
			return;
		}
		byte[] data;
		try (InputStream input = part.getInputStream()) {
			data = input.readNBytes((int) MAX_SIZE + 1);
		}
		if (data.length < 4 || data.length > MAX_SIZE
				|| (data[0] & 0xff) != 0x1a
				|| (data[1] & 0xff) != 0x45
				|| (data[2] & 0xff) != 0xdf
				|| (data[3] & 0xff) != 0xa3) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST,
					"Tệp gửi lên không phải video WebM hợp lệ.");
			return;
		}
		String fileName = UUID.randomUUID().toString() + ".webm";
		try {
			Path directory = storageDirectory();
			Files.createDirectories(directory);
			Files.write(directory.resolve(fileName), data);
		} catch (IOException e) {
			throw new ServletException("Không thể lưu video bài viết.", e);
		}
		response.setContentType("text/plain;charset=UTF-8");
		response.setHeader("Cache-Control", "no-store");
		response.getWriter().write(fileName);
	}

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		String fileName = request.getParameter("file");
		if (fileName == null || !fileName.matches(FILE_REGEX)) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		Path directory = storageDirectory();
		Path file = directory.resolve(fileName).normalize();
		if (!file.startsWith(directory) || !Files.isRegularFile(file)) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		response.setContentType("video/webm");
		response.setHeader("X-Content-Type-Options", "nosniff");
		response.setHeader("Cache-Control", "public, max-age=86400");
		response.setContentLengthLong(Files.size(file));
		Files.copy(file, response.getOutputStream());
	}

	private Path storageDirectory() {
		String configured = System.getProperty(
				"travelvie.article.videos.dir");
		Path directory = configured == null || configured.isBlank()
				? Paths.get(System.getProperty("user.home"), "TravelVie",
						"article-videos")
				: Paths.get(configured);
		return directory.toAbsolutePath().normalize();
	}

	public static boolean isStoredVideo(String fileName) {
		if (fileName == null || !fileName.matches(FILE_REGEX)) {
			return false;
		}
		Path directory = new ArticleVideoServlet().storageDirectory();
		Path file = directory.resolve(fileName).normalize();
		return file.startsWith(directory) && Files.isRegularFile(file);
	}
}
