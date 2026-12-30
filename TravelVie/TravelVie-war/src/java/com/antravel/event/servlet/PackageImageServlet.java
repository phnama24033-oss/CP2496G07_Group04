//  Filename	:	PackageImageServlet.java
//  Purpose	:	Anh cong khai cua goi da dang
//  Create date	:	30/12/2026
//  Author	:	Project Team
//  Version	:	1.0
//  Copyright	:	An Travel and Events
//  ChangedSign	:	
package com.antravel.event.servlet;

import com.antravel.account.controller.AvatarStorage;
import com.antravel.entity.EventPackage;
import com.antravel.event.service.EventPackageRequestService;
import jakarta.ejb.EJB;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Chỉ trả ảnh của gói đang đăng, không lộ ảnh đại diện. */
@WebServlet("/package-image")
public class PackageImageServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	@EJB
	private EventPackageRequestService requestService;

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		String id = request.getParameter("id");
		EventPackage item = id != null && id.matches("\\d{1,9}")
				? requestService.findOpen(Integer.valueOf(id)) : null;
		String url = item == null ? null : item.getImageUrl();
		Path image = url == null ? null : AvatarStorage.find(
				url.substring(url.lastIndexOf('/') + 1));

		if (image == null || !Files.isRegularFile(image)) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		String name = image.getFileName().toString();
		response.setContentType(name.endsWith(".png") ? "image/png"
				: name.endsWith(".webp") ? "image/webp" : "image/jpeg");
		response.setHeader("X-Content-Type-Options", "nosniff");
		Files.copy(image, response.getOutputStream());
	}
}
