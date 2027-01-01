//--------------------------- MAIN ---------------------------//
//  Filename	:	CustomerEventController.java
//  Purpose		:	Trang su kien danh rieng cho tai khoan khach hang
//  Create date	:	22/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events
package com.antravel.event.controller;

import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.event.service.CustomerEventView;
import com.antravel.event.service.EventCustomerAccessService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Điều khiển danh sách, lời mời và chi tiết công khai của sự kiện.
 * @author Project Team
 */
@Named
@ViewScoped
public class CustomerEventController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	@EJB
	private EventCustomerAccessService eventCustomerAccessService;

	private List<CustomerEventView> eventList =
			new ArrayList<CustomerEventView>();
	private List<CustomerEventView> invitationList =
			new ArrayList<CustomerEventView>();
	private CustomerEventView event;
	private Integer eventId;
	private String pageMessage;


	// Listeners -------------------------------------------------

	@PostConstruct
	public void initialize() {
		String idText = FacesContext.getCurrentInstance()
				.getExternalContext().getRequestParameterMap()
				.get("eventId");

		if (!IConstants.ROLE_CUSTOMER.equals(getCurrentRole())
				|| getCurrentUserId() == null) {
			pageMessage = "Trang chi tiết sự kiện này chỉ dành cho khách hàng. "
					+ "Nhân viên hãy mở sự kiện từ mục Quản lý sự kiện.";
			return;
		}
		if (idText == null || idText.trim().isEmpty()) {
			pageMessage = "Chưa có mã sự kiện. Hãy chọn sự kiện từ danh sách "
					+ "Sự kiện của tôi.";
			return;
		}
		try {
			eventId = Integer.valueOf(idText.trim());
			event = eventCustomerAccessService.findCustomerEvent(eventId,
					getCurrentUserId());
		} catch (NumberFormatException e) {
			pageMessage = "Mã sự kiện không hợp lệ.";
		} catch (BusinessException e) {
			pageMessage = e.getMessage();
		}
	}

	public void accept(Integer accessId) {
		boolean accepted = runAction(() ->
				eventCustomerAccessService.acceptInvitation(accessId,
						getCurrentUserId()),
				"Bạn đã xác nhận lời mời tham gia xem sự kiện.");

		if (accepted) {
			refreshLists();
		}
	}

	public String statusLabel(String status) {
		if ("APPROVED".equals(status)) {
			return localized("customer.events.status.approved");
		}
		if ("PREPARING".equals(status)) {
			return localized("customer.events.status.preparing");
		}
		if ("RUNNING".equals(status)) {
			return localized("customer.events.status.running");
		}
		if ("COMPLETED".equals(status)) {
			return localized("customer.events.status.completed");
		}
		if ("CANCELLED".equals(status)) {
			return localized("customer.events.status.cancelled");
		}
		return localized("customer.events.status.updating");
	}

	private String localized(String key) {
		FacesContext context = FacesContext.getCurrentInstance();
		ResourceBundle bundle = context.getApplication()
				.getResourceBundle(context, "msg");

		return bundle.getString(key);
	}


	// Methods ---------------------------------------------------

	private void refreshLists() {
		eventList = new ArrayList<CustomerEventView>();
		invitationList = new ArrayList<CustomerEventView>();
		try {
			eventList = eventCustomerAccessService.findCustomerEvents(
					getCurrentUserId());
			invitationList = eventCustomerAccessService.findInvitations(
					getCurrentUserId());
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public List<CustomerEventView> getEventList() {
		return eventList;
	}

	public List<CustomerEventView> getInvitationList() {
		return invitationList;
	}

	public CustomerEventView getEvent() {
		return event;
	}

	public Integer getEventId() {
		return eventId;
	}

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Hiển thị lý do thay vì để trang chi tiết trắng.
	public String getPageMessage() {
		return pageMessage;
	}
}
