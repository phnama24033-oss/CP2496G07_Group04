package com.antravel.content.servlet;

import com.antravel.content.service.CommentService;
import com.antravel.content.util.CommentImageStorage;
import jakarta.ejb.EJB;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

@WebServlet("/comment-image")
public class CommentImageServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	public static final String PENDING_SESSION_KEY =
			"pendingCommentImageNames";

	@EJB
	private CommentService commentService;

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		String fileName = request.getParameter("file");
		boolean preview = request.getParameter("preview") != null;
		if (!CommentImageStorage.isValidFileName(fileName)) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}

		HttpSession session = request.getSession(false);
		if (preview) {
			if (!isPendingForSession(session, fileName)) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
		} else {
			Integer viewerId = session == null ? null
					: (Integer) session.getAttribute("userId");
			if (!commentService.canViewImage(fileName, viewerId)) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
		}

		Path image = CommentImageStorage.resolveExisting(fileName);
		if (image == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		response.setContentType(CommentImageStorage.contentType(fileName));
		response.setContentLengthLong(Files.size(image));
		response.setHeader("X-Content-Type-Options", "nosniff");
		response.setHeader("Cache-Control", "no-store");
		Files.copy(image, response.getOutputStream());
	}

	private boolean isPendingForSession(HttpSession session, String fileName) {
		if (session == null) {
			return false;
		}
		Object pending = session.getAttribute(PENDING_SESSION_KEY);
		return pending instanceof Set<?> && ((Set<?>) pending).contains(fileName);
	}
}
