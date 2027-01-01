package com.antravel.content.util;

import com.antravel.content.service.ContentReportView;
import jakarta.faces.context.FacesContext;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// [BỔ SUNG CỦA LOAN - BÁO CÁO CẨM NANG]
// PDF không phụ thuộc thư viện ngoài, dùng nội dung PDF chuẩn cơ bản.
public final class ContentReportPdfWriter {
    private ContentReportPdfWriter() {}

    public static byte[] toPdf(ContentReportView report) {
        List<String> lines = new ArrayList<>();
        lines.add("TONG QUAN NOI DUNG");
        lines.add("");
        lines.add("Bieu mau hop dong/email dang bat: "
                + report.getActiveTemplates() + " / " + report.getTotalTemplates());
        lines.add("");
        lines.add("Tong noi dung: " + report.getTotalArticles());
        lines.add("Cam nang: nhap " + report.getDraftCount()
                + " | cho duyet " + report.getPendingCount()
                + " | da duyet " + report.getApprovedCount()
                + " | da xuat ban " + report.getPublishedCount()
                + " | tu choi " + report.getRejectedCount());
        lines.add("Cong dong: nhap " + report.getCommunityDraftCount()
                + " | cho duyet " + report.getCommunityPendingCount()
                + " | da duyet " + report.getCommunityApprovedCount()
                + " | da xuat ban " + report.getCommunityPublishedCount()
                + " | tu choi " + report.getCommunityRejectedCount()
                + " | dang an " + report.getCommunityHiddenCount());
        lines.add("");
        lines.add("Tong binh luan: " + report.getTotalComments()
                + " | Dang hien: " + report.getVisibleComments()
                + " | Dang an: " + report.getHiddenComments()
                + " | Gan co: " + report.getFlaggedComments());
        lines.add("Cau hoi goc: " + report.getRootQuestions());
        lines.add("Luot yeu thich: " + report.getTotalLikes()
                + " (Cam nang " + report.getGuideLikes()
                + ", Cong dong " + report.getCommunityLikes() + ")");
        lines.add("Binh luan: " + report.getTotalContentComments()
                + " (Cam nang " + report.getGuideComments()
                + ", Cong dong " + report.getCommunityComments() + ")");
        lines.add("");
        lines.add("KIEM DUYET ANH BINH LUAN");
        lines.add("Cho duyet: " + report.getPendingImageReviewCount()
                + " | Anh khach an danh: " + report.getStaffOnlyImageCount());
        lines.add("Da duyet: " + report.getApprovedImageCount()
                + " | Tu choi: " + report.getRejectedImageCount());
        lines.add("");
        lines.add("FAQ VA TU KHOA");
        lines.add("FAQ dang bat: " + report.getActiveFaqCount()
                + " | Tu khoa cam: " + report.getBannedWordCount());
        lines.add("");
        lines.add("PHAN HOI");
        lines.add("Auto-reply: " + report.getAutoReplies()
                + " | Tra loi thu cong: " + report.getManualReplies()
                + " | Ty le auto-reply: " + format(report.getAutoReplyRate()) + " %");
        lines.add("");
        lines.add("HIEU QUA BAI VIET");
        lines.add("Tong luot xem: " + report.getTotalArticleViews()
                + " (Cam nang " + report.getGuideArticleViews()
                + ", Cong dong " + report.getCommunityArticleViews() + ")");
        lines.add("Luot bam dat tour: " + report.getTotalTourClicks()
                + " (Cam nang " + report.getGuideTourClicks()
                + ", Cong dong " + report.getCommunityTourClicks() + ")");
        lines.add("Khong the tinh chinh xac chuyen doi bai viet -> don dat: "
                + "don hang hien khong luu nguon bai viet.");
        lines.add("");
        lines.add("DANH GIA SAU TOUR");
        lines.add("Don hoan thanh: " + report.getCompletedBookingCount()
                + " | Luot gui danh gia: " + report.getSubmittedReviewCount()
                + " | Ty le gui danh gia: "
                + format(report.getReviewSubmissionRate()) + " %");
        for (ContentReportView.ReviewRatingRow rating
                : report.getReviewRatings()) {
            lines.add(label(rating.getLabelKey()) + ": "
                    + format(rating.getAverage()) + " / 5 ("
                    + rating.getSampleCount() + " danh gia hien)");
        }
        lines.add("Trang thai danh gia tour: hien "
                + report.getVisibleTourReviewCount()
                + " | an " + report.getHiddenTourReviewCount()
                + " | cho duyet " + report.getFlaggedTourReviewCount());
        lines.add("");
        lines.add("DANH GIA SAU SU KIEN");
        lines.add("Su kien hoan thanh: " + report.getCompletedEventCount()
                + " | Luot gui danh gia: "
                + report.getSubmittedEventReviewCount()
                + " | Ty le gui danh gia: "
                + format(report.getEventReviewSubmissionRate()) + " %");
        for (ContentReportView.ReviewRatingRow rating
                : report.getEventReviewRatings()) {
            lines.add(label(rating.getLabelKey()) + ": "
                    + format(rating.getAverage()) + " / 5 ("
                    + rating.getSampleCount() + " danh gia hien)");
        }
        lines.add("Trang thai danh gia su kien: hien "
                + report.getVisibleEventReviewCount()
                + " | an " + report.getHiddenEventReviewCount()
                + " | cho duyet " + report.getFlaggedEventReviewCount());
        lines.add("");
        lines.add("TAI NGUYEN VA UU TIEN");
        for (ContentReportView.ResourceSummaryRow resource
                : report.getResourceSummaries()) {
            lines.add(label(resource.getLabelKey()) + ": Tong "
                    + resource.getTotal() + " | Hoat dong "
                    + resource.getActive() + " | Tam an "
                    + resource.getHidden());
        }
        for (ContentReportView.ResourcePriorityRow priority
                : report.getResourcePriorities()) {
            lines.add(label(priority.getLabelKey()) + " | Uu tien "
                    + (priority.getPriority() == null ? "chua dat"
                            : priority.getPriority())
                    + ": " + priority.getCount());
        }
        lines.add("");
        lines.add("HOP DONG THEO BIEU MAU");
        for (ContentReportView.ContractTemplateRow template
                : report.getContractTemplateCounts()) {
            lines.add(nullSafe(template.getTemplateName()) + ": "
                    + template.getIssuedCount() + " hop dong da phat hanh");
        }
        lines.add("");
        lines.add("10 NOI DUNG MOI TAO");
        for (ContentReportView.ArticleRow row : report.getArticles()) {
            String createdAt = row.getCreatedAt() == null ? ""
                    : DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                            .format(row.getCreatedAt());
            String articleType = "COMMUNITY".equals(row.getArticleType())
                    ? "Cong dong" : "Cam nang";
            lines.add(articleType + " | " + nullSafe(row.getTitle()) + " | "
                    + row.getStatus() + " | " + createdAt);
        }

        List<List<String>> pages = paginate(lines, 52);
        List<byte[]> objects = new ArrayList<>();
        objects.add(null);
        objects.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
        StringBuilder pageReferences = new StringBuilder();
        for (int i = 0; i < pages.size(); i++) {
            pageReferences.append(4 + i * 2).append(" 0 R ");
        }
        objects.add(ascii("<< /Type /Pages /Kids [" + pageReferences
                + "] /Count " + pages.size() + " >>"));
        objects.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica "
                + "/Encoding /WinAnsiEncoding >>"));
        for (int i = 0; i < pages.size(); i++) {
            int pageObjectId = 4 + i * 2;
            int streamObjectId = pageObjectId + 1;
            byte[] stream = buildPdfPage(pages.get(i));
            objects.add(ascii("<< /Type /Page /Parent 2 0 R "
                    + "/MediaBox [0 0 595 842] "
                    + "/Resources << /Font << /F1 3 0 R >> >> "
                    + "/Contents " + streamObjectId + " 0 R >>"));
            ByteArrayOutputStream streamObject = new ByteArrayOutputStream();
            try {
                streamObject.write(ascii("<< /Length " + stream.length
                        + " >>\nstream\n"));
                streamObject.write(stream);
                streamObject.write(ascii("\nendstream"));
            } catch (IOException e) {
                throw new IllegalStateException("Không thể tạo PDF.", e);
            }
            objects.add(streamObject.toByteArray());
        }
        return buildPdf(objects);
    }

    private static byte[] buildPdf(List<byte[]> objects) {
        ByteArrayOutputStream document = new ByteArrayOutputStream();
        try {
            document.write(ascii("%PDF-1.4\n"));
            int[] offsets = new int[objects.size()];
            for (int i = 1; i < objects.size(); i++) {
                offsets[i] = document.size();
                document.write(ascii(i + " 0 obj\n"));
                document.write(objects.get(i));
                document.write(ascii("\nendobj\n"));
            }
            int xrefOffset = document.size();
            document.write(ascii("xref\n0 " + objects.size() + "\n"));
            document.write(ascii("0000000000 65535 f \n"));
            for (int i = 1; i < objects.size(); i++) {
                document.write(ascii(String.format("%010d 00000 n \n", offsets[i])));
            }
            document.write(ascii("trailer\n<< /Size " + objects.size()
                    + " /Root 1 0 R >>\nstartxref\n"
                    + xrefOffset + "\n%%EOF\n"));
            return document.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Không thể tạo tệp PDF.", e);
        }
    }

    private static byte[] buildPdfPage(List<String> lines) {
        StringBuilder stream = new StringBuilder();
        stream.append("BT\n/F1 10 Tf\n50 790 Td\n14 TL\n");
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) stream.append("T*\n");
            stream.append("(").append(pdfEscape(toPdfText(lines.get(i))))
                    .append(") Tj\n");
        }
        stream.append("ET\n");
        return ascii(stream.toString());
    }

    private static List<List<String>> paginate(List<String> lines, int pageSize) {
        List<List<String>> pages = new ArrayList<>();
        for (int i = 0; i < lines.size(); i += pageSize) {
            pages.add(new ArrayList<>(lines.subList(i,
                    Math.min(i + pageSize, lines.size()))));
        }
        return pages.isEmpty() ? List.of(new ArrayList<>()) : pages;
    }

    private static String toPdfText(String value) {
        String normalized = Normalizer.normalize(nullSafe(value),
                Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replace('Đ', 'D').replace('đ', 'd');
        StringBuilder asciiText = new StringBuilder();
        for (char character : normalized.toCharArray()) {
            asciiText.append(character >= 32 && character <= 126
                    ? character : '?');
        }
        return asciiText.toString();
    }

    private static String pdfEscape(String value) {
        return value.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private static byte[] ascii(String value) {
        return value.getBytes(StandardCharsets.ISO_8859_1);
    }

    private static String format(double value) {
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    private static String nullSafe(String value) {
        return value == null ? "" : value;
    }

    private static String label(String key) {
        FacesContext context = FacesContext.getCurrentInstance();
        return context == null ? key
                : context.getApplication().getResourceBundle(context, "msg")
                        .getString(key);
    }
}
