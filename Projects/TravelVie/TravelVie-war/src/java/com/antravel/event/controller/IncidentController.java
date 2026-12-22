//--------------------------- MAIN ---------------------------//
//  Filename	:	IncidentController.java
//  Purpose		:	Backing bean cua quản lý sự cố trong lúc tổ chức
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Sự cố mở xếp trước, biểu đồ đã xử lý / chưa xử lý, người
//				tham gia sự kiện (điều hành, người được giao việc) mới
//				ghi nhận và xử lý
//  ChangedSign	:	@event
package com.antravel.event.controller;

import com.antravel.account.service.AccountService;
import com.antravel.common.BaseController;
import com.antravel.entity.EventIncident;
import com.antravel.entity.EventTask;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.IncidentService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Backing bean: Sự cố của sự kiện. Danh sách chỉ nạp khi trang cần dùng
 * (gọi invalidate() để nạp lại ở lần hiển thị kế tiếp).
 * @author Nhóm event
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

	@Inject
	private EventTaskController taskController;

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
	 * @author Nhóm event
	 */
	public void preAddIncident() {
		updateIncident = new EventIncident();
		updateIncident.setEventId(eventController.getEventId());
		showEdit = true;
	}

	/**
	 * Khi người dùng nhấn nút Lưu sự cố
	 * @author Nhóm event
	 */
	public void actionSaveIncident() {
		boolean saved = false;

		updateIncident.setReporterId(getCurrentUserId());
		saved = runAction(() -> incidentService.recordIncident(
				updateIncident), "Đã ghi nhận sự cố.");
		if (saved) {
			showEdit = false;
		}
		afterChange();
	}

	/**
	 * Khi người dùng nhấn nút Xử lý ở một sự cố
	 * @author Nhóm event
	 * @param incident Sự cố được chọn
	 */
	public void preResolve(EventIncident incident) {
		resolveIncident = incident;
		resolution = incident.getResolution();
		showResolve = true;
	}

	/**
	 * Khi người dùng nhấn nút Lưu cách xử lý
	 * @author Nhóm event
	 */
	public void actionResolve() {
		boolean saved = runAction(() -> incidentService.resolveIncident(
				resolveIncident.getIncidentId(), resolution,
				getCurrentUserId()), "Đã ghi cách xử lý sự cố.");

		if (saved) {
			showResolve = false;
		}
		afterChange();
	}

	/**
	 * Khi người dùng nhấn nút Hủy ở một khung nổi
	 * @author Nhóm event
	 */
	public void actionCancel() {
		showEdit = false;
		showResolve = false;
	}


	// Methods ---------------------------------------------------

	/**
	 * Đánh dấu cần nạp lại danh sách ở lần hiển thị kế tiếp.
	 * @author Nhóm event
	 */
	public void invalidate() {
		loaded = false;
	}

	/**
	 * Sự cố chưa có cách xử lý
	 * @author Nhóm event
	 * @param incident Sự cố cần kiểm tra
	 * @return true nếu còn mở
	 */
	public boolean isOpen(EventIncident incident) {
		return incident.getResolution() == null
				|| incident.getResolution().trim().isEmpty();
	}

	/**
	 * Tên người ghi nhận theo mã
	 * @author Nhóm event
	 * @param userId Mã người dùng
	 * @return Tên người dùng, rỗng nếu không có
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

	private void afterChange() {
		invalidate();
		eventController.refresh();
	}

	private void ensureLoaded() {
		List<EventIncident> sortedList = null;

		if (loaded) {
			return;
		}
		loaded = true;
		if (eventController.getEventId() == null
				|| eventController.getEvent() == null) {
			incidentList = new ArrayList<EventIncident>();
			return;
		}
		// Sự cố chưa xử lý lên đầu, trong mỗi nhóm thì mới nhất trước
		sortedList = new ArrayList<EventIncident>(
				incidentService.findIncidents(eventController.getEventId()));
		sortedList.sort(Comparator
				.comparing((EventIncident item) -> !isOpen(item))
				.thenComparing(EventIncident::getCreatedAt,
				Comparator.reverseOrder()));
		incidentList = sortedList;
	}


	// Getters and Setters ----------------------------------------

	/** @return true nếu người dùng là điều hành hoặc được giao việc */
	public boolean isParticipant() {
		if (eventController.isOwner()) {
			return true;
		}
		for (EventTask task : taskController.getTaskList()) {
			if (getCurrentUserId() != null
					&& getCurrentUserId().equals(task.getAssigneeId())) {
				return true;
			}
		}
		return false;
	}

	/** @return true nếu được ghi nhận sự cố: đang chuẩn bị hoặc tổ chức */
	public boolean isCanRecord() {
		return (eventController.isPreparing() || eventController.isRunning())
				&& isParticipant();
	}

	/** @return true nếu được ghi cách xử lý sự cố */
	public boolean isCanResolve() {
		return (eventController.isPreparing() || eventController.isRunning())
				&& isParticipant();
	}

	/** @return Số sự cố chưa xử lý */
	public int getOpenCount() {
		int count = 0;

		for (EventIncident incident : getIncidentList()) {
			if (isOpen(incident)) {
				count++;
			}
		}
		return count;
	}

	/** @return Vòng tròn: chưa xử lý và đã xử lý */
	public List<ChartSlice> getStateSliceList() {
		int open = getOpenCount();
		List<ChartSlice> sliceList = new ArrayList<ChartSlice>();

		sliceList.add(new ChartSlice("Chưa xử lý", "open",
				BigDecimal.valueOf(open)));
		sliceList.add(new ChartSlice("Đã xử lý", "done",
				BigDecimal.valueOf(getIncidentList().size() - open)));
		ChartSlice.layoutDonut(sliceList);
		return sliceList;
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
