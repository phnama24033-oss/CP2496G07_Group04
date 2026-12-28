package com.antravel.content.controller;

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.content.service.ContentReportService;
import com.antravel.content.service.ContentReportView;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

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
            loadError = "Chỉ quản trị viên được xem báo cáo cẩm nang.";
            return;
        }
        try {
            report = contentReportService.getReport();
        } catch (RuntimeException e) {
            report = null;
            loadError = "Không thể tải dữ liệu báo cáo. Vui lòng thử lại.";
        }
    }

    // [BỔ SUNG CỦA LOAN - BÁO CÁO CẨM NANG]
    public void exportPdf() {
        if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
            loadError = "Chỉ quản trị viên được xuất báo cáo.";
            return;
        }
        if (report == null) {
            loadError = "Chưa có dữ liệu báo cáo để xuất.";
            return;
        }
        try {
            byte[] content = com.antravel.content.util.ContentReportPdfWriter
                    .toPdf(report);
            String filename = "BaoCaoCamNang.pdf";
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
            loadError = "Không thể xuất file PDF.";
        } catch (RuntimeException e) {
            loadError = "Không thể tạo file PDF.";
        }
    }

    public ContentReportView getReport() { return report; }
    public String getLoadError() { return loadError; }
}
