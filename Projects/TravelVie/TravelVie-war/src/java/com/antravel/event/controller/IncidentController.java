//--------------------------- MAIN ---------------------------//
//  Filename	:	IncidentController.java
//  Purpose		:	Backing bean cua sự cố phát sinh khi tổ chức sự
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	14/12/2026
//  Content		:	Ghi nhận sự cố và cách xử lý
//  ChangedSign	:	@event
package com.antravel.event.controller;

import com.antravel.account.service.AccountService;
import com.antravel.common.BaseController;
import com.antravel.entity.EventIncident;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.IncidentService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Backing bean: Sự cố phát sinh khi tổ chức sự kiện. Danh sách chỉ nạp khi
 * trang cần dùng (gọi invalidate() để nạp lại ở lần hiển thị kế tiếp).
 * @author Project Team
 */
@Named
@ViewScoped
public class IncidentController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private IncidentService incidentService;

	@EJB
	private AccountService accountService;

	@Inject
	private EventController eventController;

	private List<EventIncident> incidentList =
			new ArrayList<EventIncident>();
	private Map<Integer, String> reporterNameMap =
			new HashMap<Integer, String>();
	private EventIncident updateIncident = new EventIncident();
	private EventIncident resolveIncident;
	private String resolution;
	private boolean showEdit;
	private boolean showResolve;
	private boolean loaded;


	// Constructors -------------------------------------------------

	public IncidentController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	/**
	 * Khi người dùng nhấn nút Ghi nhận sự cố
	 * @author Project Team
	 */
	public void preAddIncident() {
		updateIncident = new EventIncident();
		updateIncident.setEventId(eventController.getEventId());
		showEdit = true;
	}

	/**
	 * Khi người dùng nhấn nút Lưu sự cố
	 * @author Project Team
	 */
	public void actionSaveIncident() {
		boolean saved = false;

		updateIncident.setReporterId(getCurrentUserId());
		saved = runAction(() -> incidentService.recordIncident(
				updateIncident), "Đã ghi nhận sự cố.");
		if (saved) {
			showEdit = false;
		}
		invalidate();
	}

	/**
	 * Khi người dùng nhấn nút Ghi cách xử lý
	 * @author Project Team
	 * @param incident Dòng được chọn
	 */
	public void preResolve(EventIncident incident) {
		resolveIncident = incident;
		resolution = incident.getResolution();
		showResolve = true;
	}

	/**
	 * Khi người dùng nhấn nút Lưu cách xử lý
	 * @author Project Team
	 */
	public void actionResolve() {
		boolean saved = runAction(() -> incidentService.resolveIncident(
				resolveIncident.getIncidentId(), resolution),
				"Đã ghi cách xử lý sự cố.");

		if (saved) {
			showResolve = false;
		}
		invalidate();
	}

	/**
	 * Khi người dùng nhấn nút Hủy ở các biểu mẫu
	 * @author Project Team
	 */
	public void actionCancel() {
		showEdit = false;
		showResolve = false;
	}


	// Methods ---------------------------------------------------

	/**
	 * Đánh dấu cần nạp lại danh sách ở lần hiển thị kế tiếp.
	 * @author Project Team
	 */
	public void invalidate() {
		loaded = false;
	}

	/**
	 * Họ tên người ghi nhận sự cố
	 * @author Project Team
	 * @param userId Mã người ghi nhận
	 * @return Họ tên, rỗng nếu không tìm thấy
	 */
	public String reporterName(Integer userId) {
		UserAccount user = null;

		if (userId == null) {
			return "";
		}
		if (!reporterNameMap.containsKey(userId)) {
			user = accountService.findUser(userId);
			reporterNameMap.put(userId, user == null ? "" : user.getFullName());
		}
		return reporterNameMap.get(userId);
	}

	private void ensureLoaded() {
		if (loaded) {
			return;
		}
		loaded = true;
		incidentList = eventController.getEventId() == null
				? new ArrayList<EventIncident>()
				: incidentService.findIncidents(eventController.getEventId());
	}


	// Getters and Setters ----------------------------------------

	/** @return true nếu đang chuẩn bị hoặc tổ chức: được ghi nhận sự cố */
	public boolean isCanRecord() {
		return eventController.isPreparing() || eventController.isRunning();
	}

	/** @return Số sự cố chưa ghi cách xử lý */
	public int getOpenCount() {
		int count = 0;

		for (EventIncident incident : getIncidentList()) {
			if (incident.getResolution() == null
					|| incident.getResolution().trim().isEmpty()) {
				count++;
			}
		}
		return count;
	}

	public List<EventIncident> getIncidentList() {
		ensureLoaded();
		return incidentList;
	}

	public EventIncident getUpdateIncident() {
		return updateIncident;
	}

	public String getResolution() {
		return resolution;
	}

	public void setResolution(String resolution) {
		this.resolution = resolution;
	}

	public boolean getShowEdit() {
		return showEdit;
	}

	public boolean getShowResolve() {
		return showResolve;
	}
}
