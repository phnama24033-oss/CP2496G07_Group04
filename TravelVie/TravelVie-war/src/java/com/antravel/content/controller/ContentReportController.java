package com.antravel.content.controller;

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.entity.Article;
import com.antravel.content.service.ContentReportService;
import com.antravel.content.service.ContentReportView;
import com.antravel.i18n.UiMessageLocalizer;
import com.antravel.tour.controller.TourChartJson;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

// [BỔ SUNG CỦA LOAN - BÁO CÁO CẨM NANG]
@Named
@ViewScoped
public class ContentReportController extends BaseController
        implements Serializable {
    private static final long serialVersionUID = 1L;

    @EJB
    private ContentReportService contentReportService;

    private ContentReportView report;
    private String loadError;

    @PostConstruct
    public void init() {
        refresh();
    }

    public void refresh() {
        loadError = null;
        if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
            loadError = UiMessageLocalizer.localize(
                    "Chỉ quản trị viên được xem tổng quan nội dung.");
            return;
        }
        try {
            report = contentReportService.getReport();
        } catch (RuntimeException e) {
            report = null;
            loadError = UiMessageLocalizer.localize(
                    "Không thể tải dữ liệu báo cáo. Vui lòng thử lại.");
        }
    }

    // [BỔ SUNG CỦA LOAN - BÁO CÁO CẨM NANG]
    public void exportPdf() {
        if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
            loadError = UiMessageLocalizer.localize(
                    "Chỉ quản trị viên được xuất báo cáo nội dung.");
            return;
        }
        if (report == null) {
            loadError = UiMessageLocalizer.localize(
                    "Chưa có dữ liệu báo cáo để xuất.");
            return;
        }
        try {
            byte[] content = com.antravel.content.util.ContentReportPdfWriter
                    .toPdf(report);
            String filename = "TongQuanNoiDung.pdf";
            String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8)
                    .replace("+", "%20");
            jakarta.faces.context.FacesContext context =
                    jakarta.faces.context.FacesContext.getCurrentInstance();
            context.getExternalContext().responseReset();
            context.getExternalContext().setResponseContentType("application/pdf");
            context.getExternalContext().setResponseHeader(
                    "Content-Disposition",
                    "attachment; filename=\"" + filename
                    + "\"; filename*=UTF-8''" + encoded);
            context.getExternalContext().setResponseContentLength(content.length);
            context.getExternalContext().getResponseOutputStream().write(content);
            context.responseComplete();
        } catch (java.io.IOException e) {
            loadError = UiMessageLocalizer.localize(
                    "Không thể xuất file PDF.");
        } catch (RuntimeException e) {
            loadError = UiMessageLocalizer.localize(
                    "Không thể tạo file PDF.");
        }
    }

    public ContentReportView getReport() { return report; }
    public String getLoadError() { return loadError; }

    public TourChartJson getArticleStatusChart() {
        TourChartJson chart = TourChartJson.columns(
                message("report.chart.category"));
        if (report == null) {
            return chart;
        }
        return chart
                .label(message("report.status.draft"),
                        message("report.status.draft"))
                .label(message("report.status.pending"),
                        message("report.status.pending"))
                .label(message("report.status.approved"),
                        message("report.status.approved"))
                .label(message("report.status.published"),
                        message("report.status.published"))
                .label(message("report.status.rejected"),
                        message("report.status.rejected"))
                .label(message("report.status.hidden"),
                        message("report.status.hidden"))
                .series(message("report.articleType.guide"),
                        List.of(report.getDraftCount(), report.getPendingCount(),
                                report.getApprovedCount(),
                                report.getPublishedCount(),
                                report.getRejectedCount(), 0L),
                        "#087c86")
                .series(message("report.articleType.community"),
                        List.of(report.getCommunityDraftCount(),
                                report.getCommunityPendingCount(),
                                report.getCommunityApprovedCount(),
                                report.getCommunityPublishedCount(),
                                report.getCommunityRejectedCount(),
                                report.getCommunityHiddenCount()),
                        "#8b5cf6")
                .measure(message("report.chart.measure"));
    }

    public TourChartJson getCommentModerationChart() {
        TourChartJson chart = TourChartJson.columns(
                message("report.chart.category"));
        if (report == null) {
            return chart;
        }
        return chart
                .label(message("report.comments.visible"),
                        message("report.comments.visible"))
                .label(message("report.comments.hidden"),
                        message("report.comments.hidden"))
                .label(message("report.comments.flagged"),
                        message("report.comments.flagged"))
                .label(message("report.comments.rootQuestions"),
                        message("report.comments.rootQuestions"))
                .series(message("report.chart.counts"),
                        List.of(report.getVisibleComments(),
                                report.getHiddenComments(),
                                report.getFlaggedComments(),
                                report.getRootQuestions()),
                        TourChartJson.COLOR_GOOD,
                        TourChartJson.COLOR_NEUTRAL,
                        TourChartJson.COLOR_DANGER,
                        TourChartJson.COLOR_MAIN)
                .measure(message("report.chart.measure"));
    }

    public TourChartJson getCommentImageModerationChart() {
        TourChartJson chart = TourChartJson.doughnut(
                message("report.chart.category"));
        if (report == null) {
            return chart;
        }
        return chart
                .label(message("report.images.pending"),
                        message("report.images.pending"))
                .label(message("report.images.staffOnly"),
                        message("report.images.staffOnly"))
                .label(message("report.images.approved"),
                        message("report.images.approved"))
                .label(message("report.images.rejected"),
                        message("report.images.rejected"))
                .series(message("report.chart.counts"),
                        List.of(report.getPendingImageReviewCount(),
                                report.getStaffOnlyImageCount(),
                                report.getApprovedImageCount(),
                                report.getRejectedImageCount()),
                        TourChartJson.COLOR_WARNING,
                        TourChartJson.COLOR_NEUTRAL,
                        TourChartJson.COLOR_GOOD,
                        TourChartJson.COLOR_DANGER)
                .measure(message("report.chart.measure"));
    }

    public TourChartJson getFaqAndRepliesChart() {
        TourChartJson chart = TourChartJson.columns(
                message("report.chart.category"));
        if (report == null) {
            return chart;
        }
        return chart
                .label(message("report.faq.active"),
                        message("report.faq.active"))
                .label(message("report.faq.blockedWords"),
                        message("report.faq.blockedWords"))
                .label(message("report.faq.autoReplies"),
                        message("report.faq.autoReplies"))
                .label(message("report.faq.manualReplies"),
                        message("report.faq.manualReplies"))
                .series(message("report.chart.counts"),
                        List.of(report.getActiveFaqCount(),
                                report.getBannedWordCount(),
                                report.getAutoReplies(),
                                report.getManualReplies()),
                        TourChartJson.COLOR_MAIN,
                        TourChartJson.COLOR_WARNING,
                        TourChartJson.COLOR_GOOD,
                        TourChartJson.COLOR_NEUTRAL)
                .measure(message("report.chart.measure"));
    }

    private String message(String key) {
        FacesContext context = FacesContext.getCurrentInstance();
        return context.getApplication().getResourceBundle(context, "msg")
                .getString(key);
    }

    public String statusLabel(String status) {
        if (status == null) {
            return "";
        }
        switch (status) {
            case "DRAFT":
                return UiMessageLocalizer.localize("Bản nháp");
            case "PENDING":
                return UiMessageLocalizer.localize("Chờ duyệt");
            case "APPROVED":
                return UiMessageLocalizer.localize("Đã duyệt");
            case "PUBLISHED":
                return UiMessageLocalizer.localize("Đã xuất bản");
            case "REJECTED":
                return UiMessageLocalizer.localize("Bị từ chối");
            case "HIDDEN":
                return message("report.status.hidden");
            default:
                return status;
        }
    }

    public String articleTypeLabel(String articleType) {
        if (Article.TYPE_GUIDE.equals(articleType)) {
            return message("report.articleType.guide");
        }
        if (Article.TYPE_COMMUNITY.equals(articleType)) {
            return message("report.articleType.community");
        }
        return articleType == null ? "" : articleType;
    }
}
