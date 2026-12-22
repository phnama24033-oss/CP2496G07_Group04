//--------------------------- MAIN ---------------------------//
//  Filename	:	TemplateController.java
//  Purpose		:	Backing bean cua biểu mẫu hợp đồng và email
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.1
//  Copyright	:	An Travel and Events
//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:	Bổ sung kiểm tra quyền ADMIN cho các thao tác ghi
//  ChangedSign	:
package com.antravel.document.controller;

import com.antravel.common.BaseController;
import com.antravel.account.controller.RoleBean;
import com.antravel.document.service.TemplateService;
import com.antravel.entity.FormTemplate;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.List;

/**
 * Backing bean: Biểu mẫu hợp đồng và email - Loan
 *
 * @author Project Team
 */
@Named
@ViewScoped
public class TemplateController extends BaseController
        implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private TemplateService templateService;

    @Inject
    private RoleBean roleBean;

    private List<FormTemplate> templateList;
    private FormTemplate current = new FormTemplate();
    private boolean showEdit;
    private String filterType;
    private String previewText;

    @PostConstruct
    public void init() {
        loadList();
    }

    public void loadList() {
        templateList = templateService.findTemplates(filterType);
    }

    private boolean isAdmin() {
        if (roleBean != null && roleBean.hasRole("ADMIN")) {
            return true;
        }
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR,
                        "Không có quyền",
                        "Chỉ quản trị viên (ADMIN) mới được thêm, sửa, xóa hoặc bật/tắt biểu mẫu."));
        return false;
    }

    public void preAdd() {
        if (!isAdmin()) {
            return;
        }
        current = new FormTemplate();
        current.setIsActive(true);
        showEdit = true;
        previewText = null;
    }

    public void preEdit(FormTemplate item) {
        if (!isAdmin() || item == null) {
            return;
        }
        current = new FormTemplate();
        current.setTemplateId(item.getTemplateId());
        current.setTemplateType(item.getTemplateType());
        current.setTemplateName(item.getTemplateName());
        current.setSubject(item.getSubject());
        current.setContent(item.getContent());
        current.setIsActive(item.getIsActive());
        showEdit = true;
        previewText = null;
    }

    public void actionSave() {
        if (!isAdmin()) {
            return;
        }
        if (runAction(() -> templateService.saveTemplate(current),
                "Đã lưu biểu mẫu.")) {
            showEdit = false;
            loadList();
        }
    }

    public void actionCancel() {
        showEdit = false;
    }

    public void actionToggle(FormTemplate item) {
        if (!isAdmin() || item == null) {
            loadList();
            return;
        }
        boolean newState = Boolean.TRUE.equals(item.getIsActive());
        runAction(() -> templateService.changeActive(item.getTemplateId(), newState),
                newState ? "Đã bật sử dụng biểu mẫu." : "Đã tắt sử dụng biểu mẫu.");
        loadList();
    }

    public void actionDelete(FormTemplate item) {
        if (!isAdmin() || item == null || item.getTemplateId() == null) {
            return;
        }
        if (runAction(() -> templateService.deleteTemplate(item.getTemplateId()),
                "Đã xóa biểu mẫu thành công.")) {
            if (current != null && item.getTemplateId().equals(current.getTemplateId())) {
                showEdit = false;
                current = new FormTemplate();
            }
            previewText = null;
            loadList();
        }
    }

    public void actionPreview(FormTemplate item) {
        runAction(() -> previewText
                = templateService.previewTemplate(item.getTemplateId()), null);
    }

    /**
     * Dùng cho rendered="#{templateController.partnerContract}" bên XHTML
     */
    public boolean isPartnerContract() {
        return current != null && "PARTNER_CONTRACT".equals(current.getTemplateType());
    }

    public String typeLabel(String type) {
        if (type == null) {
            return "";
        }
        switch (type) {
            case "CONTRACT":
                return "Hợp đồng du lịch (khách hàng)";
            case "PARTNER_CONTRACT":
                return "Hợp đồng đối tác";
            case "CONFIRM_MAIL":
                return "Email xác nhận đặt tour";
            case "REMIND_MAIL":
                return "Email nhắc lịch";
            case "CANCEL_MAIL":
                return "Email hủy tour";
            case "REFUND_MAIL":
                return "Email xác nhận hoàn tiền";
            default:
                return type;
        }
    }

    public List<FormTemplate> getTemplateList() {
        return templateList;
    }

    public FormTemplate getCurrent() {
        return current;
    }

    public boolean getShowEdit() {
        return showEdit;
    }

    public String getFilterType() {
        return filterType;
    }

    public void setFilterType(String filterType) {
        this.filterType = filterType;
    }

    public String getPreviewText() {
        return previewText;
    }
}