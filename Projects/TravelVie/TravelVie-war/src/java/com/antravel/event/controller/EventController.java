//--------------------------- MAIN ---------------------------//
//  Filename	:	EventController.java
//  Purpose		:	Backing bean cua quy trình tổ chức sự kiện
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	16/12/2026
//  Content		:	Thêm thống kê danh sách, thanh tiến trình, gợi ý bước kế
//				tiếp (giao diện mới); danh sách đầy đủ để đếm theo trạng thái
//  ChangedSign	:	@event
package com.antravel.event.controller;

import com.antravel.catalog.service.PlaceService;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.DmPlace;
import com.antravel.entity.EventPlan;
import com.antravel.event.service.EventCostService;
import com.antravel.event.service.EventService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Backing bean của trang EV_DSEvent.xhtml (danh sách, tạo mới) và
 * EV_XemEvent.xhtml (quy trình một sự kiện: địa điểm, duyệt, trạng thái,
 * tổng kết). Báo giá, timeline và sự cố do EventCostController,
 * EventTaskController và IncidentController phụ trách.
 * @author Project Team
 */
@Named
@ViewScoped
public class EventController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Các bước của quy trình hiển thị ở thanh tiến trình
	private static final String[] STEP_LABELS = {"Tạo sự kiện",
		"Chọn địa điểm", "Báo giá đối tác", "Lập dự toán", "Gửi duyệt",
		"Phê duyệt", "Xác nhận đối tác", "Timeline & phân công",
		"Tổ chức & sự cố", "Hoàn thành"};

	// Private variables ---------------------------------------------

	@EJB
	private EventService eventService;

	@EJB
	private EventCostService eventCostService;

	@EJB
	private PlaceService placeService;

	@Inject
	private EventCostController costController;

	@Inject
	private EventTaskController taskController;

	@Inject
	private IncidentController incidentController;

	private List<EventPlan> eventList = new ArrayList<EventPlan>();
	private List<EventPlan> allEventList = new ArrayList<EventPlan>();
	private List<DmPlace> venueList = new ArrayList<DmPlace>();
	private Map<Integer, String> placeNameMap =
			new HashMap<Integer, String>();
	private EventPlan event;
	private EventPlan updateEvent = new EventPlan();
	private EventPlan savedEvent;
	private Integer eventId;
	private Integer selectedPlaceId;
	private String filterStatus;
	private String reviewNote;
	private String reopenReason;
	private String summaryNote;
	private BigDecimal estimate = BigDecimal.ZERO;
	private BigDecimal actualCost = BigDecimal.ZERO;
	private int activeTab;
	private boolean showEdit;


	// Constructors -------------------------------------------------

	public EventController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	/**
	 * Vào trang: có tham số eventId thì mở chi tiết, không có thì hiện
	 * danh sách.
	 * @author Project Team
	 */
	@PostConstruct
	public void init() {
		String idText = FacesContext.getCurrentInstance()
				.getExternalContext().getRequestParameterMap()
				.get("eventId");

		loadPlaces();
		if (idText == null || idText.trim().isEmpty()) {
			loadEventList();
			return;
		}
		try {
			eventId = Integer.valueOf(idText.trim());
		} catch (NumberFormatException e) {
			addError("Mã sự kiện không hợp lệ.");
			return;
		}
		refresh();
	}

	/**
	 * Khi người dùng nhấn nút Tạo sự kiện
	 * @author Project Team
	 */
	public void preAddEvent() {
		updateEvent = new EventPlan();
		showEdit = true;
	}

	/**
	 * Khi người dùng nhấn nút Sửa sự kiện (ở danh sách hoặc ở chi tiết)
	 * @author Project Team
	 * @param source Sự kiện được chọn
	 */
	public void preEditEvent(EventPlan source) {
		// Sửa trên bản sao để bấm Hủy thì thông tin đang xem không đổi
		EventPlan copy = new EventPlan();

		copy.setEventId(source.getEventId());
		copy.setEventName(source.getEventName());
		copy.setEventType(source.getEventType());
		copy.setStartAt(source.getStartAt());
		copy.setEndAt(source.getEndAt());
		copy.setGuestCount(source.getGuestCount());
		updateEvent = copy;
		showEdit = true;
	}

	/**
	 * Khi người dùng nhấn nút Xóa sự kiện chưa duyệt. Xóa ở trang chi
	 * tiết thì quay về danh sách.
	 * @author Project Team
	 * @param target Sự kiện được chọn
	 * @return Trang kế tiếp, null nếu ở lại trang hiện tại
	 */
	public String actionDeleteEvent(EventPlan target) {
		boolean deleted = runAction(() -> eventService.deleteEvent(
				target.getEventId(), getCurrentUserId()),
				"Đã xóa sự kiện.");

		if (!deleted) {
			return null;
		}
		if (eventId != null) {
			FacesContext.getCurrentInstance().getExternalContext()
					.getFlash().setKeepMessages(true);
			return "EV_DSEvent?faces-redirect=true";
		}
		showEdit = false;
		loadEventList();
		return null;
	}

	/**
	 * Khi người dùng nhấn nút Lưu (tạo mới hoặc sửa). Tạo xong thì mở
	 * trang chi tiết để chọn địa điểm.
	 * @author Project Team
	 * @return Trang kế tiếp, null nếu ở lại trang hiện tại
	 */
	public String actionSaveEvent() {
		boolean saved = false;

		if (updateEvent.getEventId() != null) {
			saved = runAction(() -> eventService.updateEvent(updateEvent),
					"Đã cập nhật thông tin sự kiện.");
			if (saved) {
				showEdit = false;
				if (eventId == null) {
					loadEventList();
				} else {
					refreshAll();
				}
			}
			return null;
		}
		updateEvent.setOperatorId(getCurrentUserId());
		saved = runAction(() -> savedEvent =
				eventService.createEvent(updateEvent),
				"Đã tạo sự kiện. Hãy chọn địa điểm và lập báo giá.");
		if (!saved) {
			return null;
		}
		FacesContext.getCurrentInstance().getExternalContext().getFlash()
				.setKeepMessages(true);
		return "EV_XemEvent?faces-redirect=true&eventId="
				+ savedEvent.getEventId();
	}

	/**
	 * Khi người dùng nhấn nút Hủy ở biểu mẫu
	 * @author Project Team
	 */
	public void actionCancelEdit() {
		showEdit = false;
	}

	/**
	 * Khi người dùng đổi bộ lọc trạng thái ở danh sách
	 * @author Project Team
	 */
	public void actionChangeFilter() {
		loadEventList();
	}

	/**
	 * Kiểm tra lịch trống của địa điểm đang chọn
	 * @author Project Team
	 */
	public void actionCheckVenue() {
		if (selectedPlaceId == null) {
			addError("Hãy chọn địa điểm cần kiểm tra.");
			return;
		}
		runAction(() -> {
			if (eventService.checkVenueFree(selectedPlaceId,
					event.getStartAt(), event.getEndAt())) {
				addInfo("Địa điểm còn trống trong thời gian sự kiện.");
			} else {
				addError("Địa điểm không còn trống hoặc đang ngừng sử dụng, "
						+ "hãy chọn địa điểm khác.");
			}
		}, null);
	}

	/**
	 * Khi người dùng nhấn nút Chọn địa điểm
	 * @author Project Team
	 */
	public void actionChooseVenue() {
		runAction(() -> eventService.chooseVenue(eventId, selectedPlaceId),
				"Đã chọn địa điểm.");
		refreshAll();
	}

	/**
	 * Điều hành gửi kế hoạch và ngân sách chờ duyệt
	 * @author Project Team
	 */
	public void actionSubmitPlan() {
		runAction(() -> eventService.submitPlan(eventId,
				getCurrentUserId()),
				"Đã gửi kế hoạch chờ duyệt.");
		refreshAll();
	}

	/**
	 * Người duyệt chấp thuận kế hoạch
	 * @author Project Team
	 */
	public void actionApprove() {
		runAction(() -> eventService.reviewPlan(eventId, getCurrentUserId(),
				true, reviewNote), "Đã chấp thuận kế hoạch.");
		reviewNote = null;
		refreshAll();
	}

	/**
	 * Người duyệt từ chối kế hoạch (phải ghi lý do)
	 * @author Project Team
	 */
	public void actionReject() {
		runAction(() -> eventService.reviewPlan(eventId, getCurrentUserId(),
				false, reviewNote), "Đã từ chối kế hoạch.");
		reviewNote = null;
		refreshAll();
	}

	/**
	 * Đưa kế hoạch đã duyệt về soạn lại, ví dụ địa điểm không còn trống
	 * @author Project Team
	 */
	public void actionReopenPlan() {
		boolean done = runAction(() -> eventService.reopenPlan(eventId,
				reopenReason),
				"Kế hoạch đã quay lại bước soạn, hãy chỉnh và gửi duyệt lại.");

		if (done) {
			reopenReason = null;
		}
		refreshAll();
	}

	/**
	 * Chuyển sang bước chuẩn bị (mọi dịch vụ đã được đối tác xác nhận)
	 * @author Project Team
	 */
	public void actionStartPreparing() {
		changeStatus(IConstants.EVENT_PREPARING,
				"Sự kiện chuyển sang giai đoạn chuẩn bị.");
	}

	/**
	 * Chuyển sang bước đang tổ chức
	 * @author Project Team
	 */
	public void actionStartRunning() {
		changeStatus(IConstants.EVENT_RUNNING, "Sự kiện bắt đầu diễn ra.");
	}

	/**
	 * Hủy sự kiện
	 * @author Project Team
	 */
	public void actionCancelEvent() {
		changeStatus(IConstants.EVENT_CANCELLED, "Đã hủy sự kiện.");
	}

	/**
	 * Xác nhận hoàn thành và lưu tổng kết
	 * @author Project Team
	 */
	public void actionComplete() {
		boolean done = runAction(() -> eventService.completeEvent(eventId,
				summaryNote), "Sự kiện đã hoàn thành.");

		if (done) {
			summaryNote = null;
		}
		refreshAll();
	}


	// Methods ---------------------------------------------------

	/**
	 * Nạp lại sự kiện và số liệu dự toán, thực tế (không nạp lại các tab
	 * báo giá, timeline, sự cố).
	 * @author Project Team
	 */
	public void refresh() {
		if (eventId == null) {
			return;
		}
		try {
			event = eventService.findEvent(eventId);
		} catch (BusinessException e) {
			event = null;
			addError(e.getMessage());
			return;
		}
		if (!canView(event)) {
			event = null;
			addError("Bạn không có quyền xem sự kiện này.");
			return;
		}
		selectedPlaceId = event.getPlaceId();
		estimate = eventCostService.estimateBudget(eventId);
		actualCost = eventCostService.actualCost(eventId);
	}

	/**
	 * Nạp lại sự kiện cùng các tab báo giá, timeline, sự cố.
	 * @author Project Team
	 */
	public void refreshAll() {
		refresh();
		costController.invalidate();
		taskController.invalidate();
		incidentController.invalidate();
	}

	/**
	 * Tên tiếng Việt của trạng thái sự kiện
	 * @author Project Team
	 * @param status Trạng thái EventPlan.status
	 * @return Tên hiển thị
	 */
	public String statusLabel(String status) {
		if (IConstants.EVENT_DRAFT.equals(status)) {
			return "Đang soạn";
		}
		if (IConstants.EVENT_PENDING.equals(status)) {
			return "Chờ duyệt";
		}
		if (IConstants.EVENT_APPROVED.equals(status)) {
			return "Đã duyệt";
		}
		if (IConstants.EVENT_REJECTED.equals(status)) {
			return "Bị từ chối";
		}
		if (IConstants.EVENT_PREPARING.equals(status)) {
			return "Đang chuẩn bị";
		}
		if (IConstants.EVENT_RUNNING.equals(status)) {
			return "Đang tổ chức";
		}
		if (IConstants.EVENT_COMPLETED.equals(status)) {
			return "Hoàn thành";
		}
		if (IConstants.EVENT_CANCELLED.equals(status)) {
			return "Đã hủy";
		}
		return "";
	}

	/**
	 * Tên địa điểm theo mã
	 * @author Project Team
	 * @param placeId Mã địa điểm
	 * @return Tên địa điểm, rỗng nếu chưa chọn
	 */
	public String placeName(Integer placeId) {
		String name = placeId == null ? null : placeNameMap.get(placeId);

		return name == null ? "" : name;
	}

	/**
	 * Số sự kiện (không tính bộ lọc) theo các trạng thái
	 * @author Project Team
	 * @param statusCsv Các trạng thái cách nhau dấu phẩy, rỗng là tất cả
	 * @return Số sự kiện
	 */
	public int countByStatus(String statusCsv) {
		int count = 0;
		List<String> statusList = statusCsv == null || statusCsv.isEmpty()
				? null : List.of(statusCsv.split(","));

		for (EventPlan plan : allEventList) {
			if (statusList == null || statusList.contains(plan.getStatus())) {
				count++;
			}
		}
		return count;
	}

	/**
	 * Lớp CSS của một bước trên thanh tiến trình: done, active hoặc todo
	 * @author Project Team
	 * @param index Chỉ số bước, từ 0
	 * @return Tên lớp CSS
	 */
	public String stepClass(int index) {
		int current = getStepIndex();

		if (index < current) {
			return "done";
		}
		if (index == current) {
			return hasStatus(IConstants.EVENT_REJECTED) ? "active bad"
					: "active";
		}
		return "todo";
	}

	/**
	 * Câu gợi ý việc cần làm tiếp theo, tùy trạng thái và vai trò
	 * @author Project Team
	 * @return Câu gợi ý, rỗng nếu không có
	 */
	public String getNextHint() {
		if (event == null) {
			return "";
		}
		if (isPlanning()) {
			return planningHint();
		}
		if (isPending()) {
			return isReviewer() ? "Xem kế hoạch, địa điểm và dự toán rồi "
					+ "chấp thuận hoặc từ chối ở khung phía trên."
					: "Kế hoạch đang chờ quản trị viên duyệt.";
		}
		if (isApproved()) {
			return "Xác nhận từng dịch vụ với đối tác ở tab 2, rồi chuyển "
					+ "sang chuẩn bị.";
		}
		if (isPreparing()) {
			return "Lập timeline, phân công người phụ trách ở tab 4 rồi "
					+ "bắt đầu tổ chức.";
		}
		if (isRunning()) {
			return "Cập nhật tiến độ, ghi sự cố nếu có. Xong việc thì xác "
					+ "nhận hoàn thành ở tab 6.";
		}
		if (isCompleted()) {
			return "Sự kiện đã hoàn thành. Xem báo cáo tổng kết ở tab 6.";
		}
		return "Sự kiện đã bị hủy.";
	}

	private String planningHint() {
		String prefix = hasStatus(IConstants.EVENT_REJECTED)
				? "Kế hoạch bị từ chối, hãy chỉnh lại. " : "";

		if (!isOwner()) {
			return "Kế hoạch đang được điều hành soạn.";
		}
		if (event.getPlaceId() == null) {
			return prefix + "Bước tiếp theo: chọn địa điểm ở tab 1.";
		}
		if (costController.getCostList().isEmpty()) {
			return prefix + "Bước tiếp theo: nhập báo giá của các đối tác ở "
					+ "tab 2 (có thể nhờ AI phân tích).";
		}
		if (estimate.signum() <= 0) {
			return prefix + "Bước tiếp theo: bấm Chọn ở báo giá phù hợp để "
					+ "đưa vào dự toán.";
		}
		return prefix + "Sẵn sàng: gửi kế hoạch và ngân sách chờ duyệt ở "
				+ "tab 3.";
	}

	private void changeStatus(String status, String success) {
		runAction(() -> eventService.changeStatus(eventId, status), success);
		refreshAll();
	}

	private void loadEventList() {
		allEventList = eventService.findEvents(isReviewer() ? null
				: getCurrentUserId());
		eventList = allEventList;
		if (filterStatus != null && !filterStatus.isEmpty()) {
			List<EventPlan> filteredList = new ArrayList<EventPlan>();

			for (EventPlan plan : allEventList) {
				if (filterStatus.equals(plan.getStatus())) {
					filteredList.add(plan);
				}
			}
			eventList = filteredList;
		}
	}

	private void loadPlaces() {
		venueList = new ArrayList<DmPlace>();
		for (DmPlace place : placeService.findAll(true)) {
			placeNameMap.put(place.getPlaceId(), place.getPlaceName());
			if (IConstants.PLACE_VENUE.equals(place.getPlaceType())
					&& !Boolean.TRUE.equals(place.getIsHidden())) {
				venueList.add(place);
			}
		}
	}

	/** Điều hành chỉ xem sự kiện của mình, quản trị viên xem tất cả */
	private boolean canView(EventPlan plan) {
		return isReviewer() || (getCurrentUserId() != null
				&& getCurrentUserId().equals(plan.getOperatorId()));
	}

	private boolean hasStatus(String status) {
		return event != null && status.equals(event.getStatus());
	}


	/**
	 * Điều hành phụ trách được sửa sự kiện đang soạn hoặc bị từ chối
	 * @author Project Team
	 * @param plan Sự kiện cần kiểm tra
	 * @return true nếu được sửa
	 */
	public boolean canEditEvent(EventPlan plan) {
		return isMine(plan) && (IConstants.EVENT_DRAFT.equals(plan.getStatus())
				|| IConstants.EVENT_REJECTED.equals(plan.getStatus()));
	}

	/**
	 * Điều hành phụ trách được xóa sự kiện chưa duyệt
	 * @author Project Team
	 * @param plan Sự kiện cần kiểm tra
	 * @return true nếu được xóa
	 */
	public boolean canDeleteEvent(EventPlan plan) {
		return isMine(plan) && (IConstants.EVENT_DRAFT.equals(plan.getStatus())
				|| IConstants.EVENT_PENDING.equals(plan.getStatus())
				|| IConstants.EVENT_REJECTED.equals(plan.getStatus()));
	}

	private boolean isMine(EventPlan plan) {
		return plan != null && getCurrentUserId() != null
				&& getCurrentUserId().equals(plan.getOperatorId());
	}


	// Getters and Setters ----------------------------------------

	/** @return true nếu là quản trị viên (người duyệt) */
	public boolean isReviewer() {
		return IConstants.ROLE_ADMIN.equals(getCurrentRole());
	}

	/** @return true nếu người dùng là điều hành phụ trách sự kiện */
	public boolean isOwner() {
		return event != null && getCurrentUserId() != null
				&& getCurrentUserId().equals(event.getOperatorId());
	}

	/** @return true nếu còn soạn kế hoạch (nháp hoặc bị từ chối) */
	public boolean isPlanning() {
		return hasStatus(IConstants.EVENT_DRAFT)
				|| hasStatus(IConstants.EVENT_REJECTED);
	}

	public boolean isPending() {
		return hasStatus(IConstants.EVENT_PENDING);
	}

	public boolean isApproved() {
		return hasStatus(IConstants.EVENT_APPROVED);
	}

	public boolean isPreparing() {
		return hasStatus(IConstants.EVENT_PREPARING);
	}

	public boolean isRunning() {
		return hasStatus(IConstants.EVENT_RUNNING);
	}

	public boolean isCompleted() {
		return hasStatus(IConstants.EVENT_COMPLETED);
	}

	/** @return true nếu còn hủy được (chưa hoàn thành, chưa hủy) */
	public boolean isCancellable() {
		return event != null && !isCompleted()
				&& !hasStatus(IConstants.EVENT_CANCELLED);
	}

	/** @return Dự toán trừ ngân sách; dương là vượt ngân sách */
	public BigDecimal getOverBudget() {
		return event == null || event.getBudgetLimit() == null ? null
				: actualCost.subtract(event.getBudgetLimit());
	}

	public List<EventPlan> getEventList() {
		return eventList;
	}

	/** @return Các bước của quy trình cho thanh tiến trình */
	public List<String> getStepLabelList() {
		return List.of(STEP_LABELS);
	}

	/**
	 * @return Chỉ số bước hiện tại (0 đến 9); 10 nếu đã hoàn thành, -1 nếu
	 * đã hủy
	 */
	public int getStepIndex() {
		if (event == null || hasStatus(IConstants.EVENT_CANCELLED)) {
			return -1;
		}
		if (isCompleted()) {
			return STEP_LABELS.length;
		}
		if (isPending()) {
			return 5;
		}
		if (isApproved()) {
			return 6;
		}
		if (isPreparing()) {
			return 7;
		}
		if (isRunning()) {
			return 8;
		}
		if (event.getPlaceId() == null) {
			return 1;
		}
		if (costController.getCostList().isEmpty()) {
			return 2;
		}
		return estimate.signum() <= 0 ? 3 : 4;
	}

	/** @return true nếu sự kiện đã hủy (thanh tiến trình mờ đi) */
	public boolean isCancelled() {
		return hasStatus(IConstants.EVENT_CANCELLED);
	}

	/** @return Tổng số sự kiện, không tính bộ lọc */
	public int getTotalCount() {
		return allEventList.size();
	}

	public List<DmPlace> getVenueList() {
		return venueList;
	}

	public EventPlan getEvent() {
		return event;
	}

	public EventPlan getUpdateEvent() {
		return updateEvent;
	}

	public Integer getEventId() {
		return eventId;
	}

	public Integer getSelectedPlaceId() {
		return selectedPlaceId;
	}

	public void setSelectedPlaceId(Integer selectedPlaceId) {
		this.selectedPlaceId = selectedPlaceId;
	}

	public String getFilterStatus() {
		return filterStatus;
	}

	public void setFilterStatus(String filterStatus) {
		this.filterStatus = filterStatus;
	}

	public String getReviewNote() {
		return reviewNote;
	}

	public void setReviewNote(String reviewNote) {
		this.reviewNote = reviewNote;
	}

	public String getReopenReason() {
		return reopenReason;
	}

	public void setReopenReason(String reopenReason) {
		this.reopenReason = reopenReason;
	}

	public String getSummaryNote() {
		return summaryNote;
	}

	public void setSummaryNote(String summaryNote) {
		this.summaryNote = summaryNote;
	}

	public BigDecimal getEstimate() {
		return estimate;
	}

	public BigDecimal getActualCost() {
		return actualCost;
	}

	public boolean getShowEdit() {
		return showEdit;
	}

	public int getActiveTab() {
		return activeTab;
	}

	public void setActiveTab(int activeTab) {
		this.activeTab = activeTab;
	}
}
