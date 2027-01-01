//--------------------------- MAIN ---------------------------//
//  Filename	:	ArticleImageServlet.java
//  Purpose		:	Tải lên và đọc ảnh cho bài viết cẩm nang
//  Create date	:	21/12/2026
//  Author		:	Lê Nhựt Kim Loan
//--------------------------- EDIT ---------------------------//
//  Editor		:	Lê Nhựt Kim Loan
//  Edit date	:	21/12/2026
//  Content		:	Servlet lưu và đọc ảnh bền vững cho bài viết cẩm nang
//  ChangedSign	:	Thêm fallback đọc ảnh từ source/tmp khi Clean & Build;
//                  hỗ trợ cả pathInfo và query ?file=
package com.antravel.content.servlet;

import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@WebServlet(urlPatterns = {"/article-image", "/article-image/*"})
@MultipartConfig(maxFileSize = 5 * 1024 * 1024,
        maxRequestSize = 6 * 1024 * 1024)
public class ArticleImageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final long MAX_SIZE = 5 * 1024 * 1024;
    private static final String NAME_REGEX =
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.(jpg|jpeg|png|gif|webp)";

    public static String store(byte[] data) {
        return store(data, null);
    }

    public static String store(byte[] data, String directory) {
        if (data == null || data.length == 0) {
            throw new BusinessException("Vui lòng chọn hình ảnh.");
        }
        if (data.length > MAX_SIZE) {
            throw new BusinessException("Hình ảnh không được vượt quá 5 MB.");
        }
        String type = detectType(data);
        if (type == null) {
            throw new BusinessException(
                    "Chỉ hỗ trợ hình ảnh JPG, PNG, GIF hoặc WebP.");
        }
        String name = UUID.randomUUID().toString() + "." + type;
        try {
            Path fallbackTmp = Paths.get(System.getProperty("java.io.tmpdir"),
                    "travelvie-article-images").toAbsolutePath().normalize();
            Files.createDirectories(fallbackTmp);
            Files.write(fallbackTmp.resolve(name), data);

            if (directory != null && !directory.trim().isEmpty()) {
                Path targetDirectory = Paths.get(directory).toAbsolutePath().normalize();
                Files.createDirectories(targetDirectory);
                Files.write(targetDirectory.resolve(name), data);

                Path sourceDirectory = resolveSourceArticleImagesDir(targetDirectory);
                if (sourceDirectory != null) {
                    Files.createDirectories(sourceDirectory);
                    Files.write(sourceDirectory.resolve(name), data);
                }
            }
            return name;
        } catch (IOException e) {
            throw new BusinessException("Không thể lưu hình ảnh trên server.");
        }
    }

    public static byte[] readStoredImage(String fileName,
            String runtimeDirectory) throws IOException {
        if (fileName == null || !fileName.matches(NAME_REGEX)) {
            throw new IOException("Tên ảnh không hợp lệ.");
        }
        List<Path> directories = new ArrayList<>();
        if (runtimeDirectory != null && !runtimeDirectory.isBlank()) {
            Path runtime = Paths.get(runtimeDirectory)
                    .toAbsolutePath().normalize();
            directories.add(runtime);
            Path source = resolveSourceArticleImagesDir(runtime);
            if (source != null) {
                directories.add(source);
            }
        }
        directories.add(Paths.get(System.getProperty("java.io.tmpdir"),
                "travelvie-article-images").toAbsolutePath().normalize());
        for (Path directory : directories) {
            Path file = directory.resolve(fileName).normalize();
            if (file.startsWith(directory) && Files.isRegularFile(file)
                    && Files.size(file) <= MAX_SIZE) {
                return Files.readAllBytes(file);
            }
        }
        throw new IOException("Không tìm thấy ảnh đã tải lên.");
    }

    public static String contentType(String fileName) {
        if (fileName == null) {
            return null;
        }
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        return null;
    }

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
        try {
            var part = request.getPart("file");
            if (part == null) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }
            byte[] data;
            try (InputStream input = part.getInputStream()) {
                data = input.readAllBytes();
            }
            String realPath = getServletContext().getRealPath(
                    "/resources/article-images");
            String name = store(data, realPath);
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write(name);
        } catch (IllegalStateException e) {
            response.sendError(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
        } catch (BusinessException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    e.getMessage());
        } catch (Exception e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        String name = extractSafeFileName(request);
        if (name == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        Path file = resolveExistingImageFile(name);
        if (file == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            response.setContentType("image/png");
        } else if (lower.endsWith(".gif")) {
            response.setContentType("image/gif");
        } else if (lower.endsWith(".webp")) {
            response.setContentType("image/webp");
        } else {
            response.setContentType("image/jpeg");
        }
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Cache-Control", "public, max-age=86400");
        Files.copy(file, response.getOutputStream());
    }

    private String extractSafeFileName(HttpServletRequest request) {
        String candidate = null;
        String pathInfo = request.getPathInfo();
        if (pathInfo != null && pathInfo.length() > 1) {
            candidate = pathInfo.substring(1);
        } else {
            candidate = request.getParameter("file");
        }
        if (candidate == null || candidate.indexOf('/') >= 0
                || candidate.indexOf('\\') >= 0
                || !candidate.matches(NAME_REGEX)) {
            return null;
        }
        return candidate;
    }

    private Path resolveExistingImageFile(String name) {
        List<Path> candidateDirs = new ArrayList<>();
        String realPath = getServletContext().getRealPath("/resources/article-images");
        if (realPath != null && !realPath.isBlank()) {
            Path runtimeDir = Paths.get(realPath).toAbsolutePath().normalize();
            candidateDirs.add(runtimeDir);
            Path sourceDir = resolveSourceArticleImagesDir(runtimeDir);
            if (sourceDir != null) {
                candidateDirs.add(sourceDir);
            }
        }
        candidateDirs.add(Paths.get(System.getProperty("java.io.tmpdir"),
                "travelvie-article-images").toAbsolutePath().normalize());

        for (Path dir : candidateDirs) {
            Path file = dir.resolve(name).normalize();
            if (file.startsWith(dir) && Files.exists(file) && Files.isRegularFile(file)) {
                return file;
            }
        }
        return null;
    }

    private static Path resolveSourceArticleImagesDir(Path runtimeDir) {
        String runtime = runtimeDir.toString();
        String marker = java.io.File.separator + "build"
                + java.io.File.separator + "web"
                + java.io.File.separator + "resources"
                + java.io.File.separator + "article-images";
        int index = runtime.toLowerCase(Locale.ROOT).indexOf(
                marker.toLowerCase(Locale.ROOT));
        if (index < 0) {
            return null;
        }
        return Paths.get(runtime.substring(0, index)
                + java.io.File.separator + "web"
                + java.io.File.separator + "resources"
                + java.io.File.separator + "article-images")
                .toAbsolutePath().normalize();
    }

    private static String detectType(byte[] data) {
        if (data.length >= 3 && (data[0] & 0xff) == 0xFF
                && (data[1] & 0xff) == 0xD8
                && (data[2] & 0xff) == 0xFF) {
            return "jpg";
        }
        if (data.length >= 8
                && (data[0] & 0xff) == 0x89
                && data[1] == 'P' && data[2] == 'N' && data[3] == 'G') {
            return "png";
        }
        if (data.length >= 6 && data[0] == 'G' && data[1] == 'I'
                && data[2] == 'F' && data[3] == '8') {
            return "gif";
        }
        if (data.length >= 12 && data[0] == 'R' && data[1] == 'I'
                && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E'
                && data[10] == 'B' && data[11] == 'P') {
            return "webp";
        }
        return null;
    }
}