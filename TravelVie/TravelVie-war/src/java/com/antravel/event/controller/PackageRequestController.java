//  Filename	:	PackageRequestController.java
//  Purpose	:	Khach chon goi, dieu hanh xu ly
//  Create date	:	30/12/2026
//  Author	:	Project Team
//  Version	:	1.0
//  Copyright	:	An Travel and Events
//  ChangedSign	:	
package com.antravel.event.controller;

import com.antravel.account.service.AccountService;
import com.antravel.common.BaseController;
import com.antravel.document.service.DocumentService;
import com.antravel.entity.EventPackage;
import com.antravel.entity.EventPackageRequest;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.EventPackageRequestService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.util.List;

/** Dùng cho trang bài viết, trang đặt gói và trang xử lý yêu cầu. */
@Named
@ViewScoped
public class PackageRequestController extends BaseController {

	private static final long serialVersionUID = 1L;

	@EJB
	private EventPackageRequestService requestService;
	@EJB
	private AccountService accountService;
	// [LIÊN KẾT CHỨC NĂNG - LOAN] Email và bản xem trước dùng module document.
	@EJB
	private DocumentService documentService;

	private EventPackage chosen;
	private EventPackageRequest form = new EventPackageRequest();
	private String contractPreview;

	@PostConstruct
	public void init() {
		String id = FacesContext.getCurrentInstance().getExternalContext()
				.getRequestParameterMap().get("packageId");

		if (id != null && id.matches("\\d{1,9}")) {
			chosen = requestService.findOpen(Integer.valueOf(id));
		}
	}

	public void actionSend() {
		form.setPackageId(chosen == null ? null : chosen.getPackageId());
		if (runAction(() -> requestService.send(form, getCurrentUserId()),
				null)) {
			boolean emailSent = documentService
					.trySendEventPackageRequestMail(form.getRequestId());
			form = new EventPackageRequest();
			addInfo(emailSent
					? "Đã gửi yêu cầu và email xác nhận."
					: "Đã nhận yêu cầu nhưng chưa gửi được email xác nhận. Vui lòng kiểm tra cấu hình email.");
		}
	}

	public void actionPublish(Integer packageId, boolean publish) {
		runAction(() -> requestService.publish(packageId, publish,
				getCurrentUserId()),
				publish ? "Đã đăng bài." : "Đã gỡ bài.");
	}

	public void actionStatus(Integer requestId, String status) {
		if (runAction(() -> requestService.changeStatus(requestId, status,
				getCurrentUserId()), null)) {
			boolean emailSent = documentService
					.trySendEventPackageRequestMail(requestId);
			addInfo(emailSent
					? "Đã cập nhật yêu cầu và gửi email cho khách."
					: "Đã cập nhật yêu cầu nhưng chưa gửi được email cho khách. Vui lòng kiểm tra cấu hình email.");
		}
	}

	public void actionPreviewContract(Integer requestId) {
		contractPreview = null;
		runAction(() -> contractPreview = documentService
				.previewEventPackageContract(requestId, getCurrentUserId()),
				null);
	}

	public List<EventPackage> getPublished() {
		return requestService.findPublished();
	}

	public boolean isPublished(Integer id) {
		return requestService.isPublished(id);
	}

	public List<EventPackageRequest> getMine() {
		return requestService.findMine(getCurrentUserId());
	}

	public List<EventPackageRequest> getAll() {
		return requestService.findAll(getCurrentUserId());
	}

	public String packageName(Integer id) {
		return requestService.packageName(id);
	}

	public UserAccount customer(Integer id) {
		return accountService.findUser(id);
	}

	public String statusLabel(String status) {
		switch (status == null ? "" : status) {
			case "NEW":
				return "Mới gửi";
			case "CONSULTING":
				return "Đang tư vấn";
			case "CONFIRMED":
				return "Đã chốt";
			case "CANCELLED":
				return "Đã hủy";
			default:
				return status;
		}
	}

	public EventPackage getChosen() {
		return chosen;
	}

	public EventPackageRequest getForm() {
		return form;
	}

	public String getContractPreview() {
		return contractPreview;
	}

}
