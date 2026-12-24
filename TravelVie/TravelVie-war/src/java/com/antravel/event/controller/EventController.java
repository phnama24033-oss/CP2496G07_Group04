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

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Thiết kế lại: 6 bước, một nút hành động chính, biểu đồ
//				thay số liệu, danh sách theo vai trò, bỏ tab
//  ChangedSign	:	@event
package com.antravel.event.controller;

import com.antravel.account.service.AccountService;
import com.antravel.catalog.service.LocationSuggestion;
import com.antravel.catalog.service.PlaceGeocodingService;
import com.antravel.catalog.service.PlaceService;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.DmPlace;
import com.antravel.entity.EventPlan;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.CancelImpact;
import com.antravel.event.service.EventCostService;
import com.antravel.event.service.EventCustomerAccessService;
import com.antravel.event.service.EventCustomerAccessView;
import com.antravel.event.service.EventHistoryRow;
import com.antravel.event.service.EventService;
import com.antravel.event.service.ReadinessItem;
import com.antravel.finance.service.CashService;
import com.antravel.i18n.UiMessageLocalizer;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.application.Resource;
import jakarta.faces.context.FacesContext;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.text.MessageFormat;
import java.text.Normalizer;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

/**
 * Backing bean của trang danh sách (EV_DSEvent.xhtml) và phần đầu dùng chung
 * của các trang một sự kiện: tổng quan, báo giá, timeline, sự cố, AI.
 * Báo giá, timeline và sự cố do EventCostController, EventTaskController
 * và IncidentController phụ trách.
 * @author Nhóm event
 */
@Named
@ViewScoped
public class EventController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Mã nhóm lọc ở danh sách
	public static final String GROUP_ALL = "";
	public static final String GROUP_ACTION = "ACTION";
	public static final String GROUP_PLAN = "PLAN";
	public static final String GROUP_ACTIVE = "ACTIVE";
	public static final String GROUP_DONE = "DONE";
	public static final String GROUP_CANCEL = "CANCEL";

	// Các bước của quy trình hiển thị ở thanh tiến trình
	private static final String[] STEP_LABEL_KEYS = {
		"event.dashboard.step.plan", "event.dashboard.step.pending",
		"event.dashboard.step.approved", "event.dashboard.step.preparation",
		"event.dashboard.step.event", "event.dashboard.step.completed"};
	private static final Map<String, String> READINESS_LABEL_KEYS =
			Map.ofEntries(
			Map.entry("Đã chọn địa điểm",
					"event.readiness.label.placeSelected"),
			Map.entry("Địa điểm còn trống và đủ chỗ",
					"event.readiness.label.venueUsable"),
			Map.entry("Đã chọn báo giá vào dự toán",
					"event.readiness.label.quoteSelected"),
			Map.entry("Quản trị viên xem và duyệt kế hoạch",
					"event.readiness.label.approval"),
			Map.entry("Đã ghi nhận xác nhận từ đối tác cho mọi dịch vụ",
					"event.readiness.label.partnersConfirmed"),
			Map.entry("Địa điểm vẫn còn trống",
					"event.readiness.label.venueStillUsable"),
			Map.entry("Đã lập timeline chương trình",
					"event.readiness.label.timeline"),
			Map.entry("Mọi công việc đã có người phụ trách",
					"event.readiness.label.tasksAssigned"),
			Map.entry("Mọi công việc đã hoàn thành",
					"event.readiness.label.tasksDone"),
			Map.entry("Mọi sự cố đã có cách xử lý",
					"event.readiness.label.incidentsResolved"));
	private static final Map<String, String> READINESS_MESSAGE_KEYS =
			Map.ofEntries(
			Map.entry("Hãy chọn địa điểm trước.",
					"event.readiness.message.selectVenue"),
			Map.entry("Địa điểm không còn trống hoặc không đủ chỗ, "
					+ "hãy chọn lại.",
					"event.readiness.message.chooseUsableVenue"),
			Map.entry("Hãy chọn báo giá của đối tác để lập dự toán.",
					"event.readiness.message.selectQuote"),
			Map.entry("Kế hoạch đang chờ quản trị viên duyệt.",
					"event.readiness.message.awaitApproval"),
			Map.entry("Chưa có dịch vụ nào được chọn.",
					"event.readiness.message.noServices"),
			Map.entry("Địa điểm không còn trống, hãy đưa kế hoạch về soạn lại "
					+ "và chọn địa điểm khác.",
					"event.readiness.message.venueUnavailable"),
			Map.entry("Hãy lập timeline chương trình trước.",
					"event.readiness.message.createTimeline"));
	private static final Map<String, String> HISTORY_TITLE_KEYS =
			Map.ofEntries(
			Map.entry("Tạo sự kiện", "event.overview.history.create"),
			Map.entry("Sửa thông tin", "event.overview.history.update"),
			Map.entry("Chọn địa điểm", "event.overview.history.chooseVenue"),
			Map.entry("Gửi duyệt", "event.overview.history.submit"),
			Map.entry("Thu hồi về soạn", "event.overview.history.withdraw"),
			Map.entry("Chấp thuận kế hoạch",
					"event.overview.history.approve"),
			Map.entry("Từ chối kế hoạch", "event.overview.history.reject"),
			Map.entry("Quay lại soạn kế hoạch",
					"event.overview.history.reopen"),
			Map.entry("Ghi nhận đối tác xác nhận",
					"event.overview.history.partnerConfirm"),
			Map.entry("Đối tác từ chối",
					"event.overview.history.partnerReject"),
			Map.entry("Hủy xác nhận đối tác",
					"event.overview.history.confirmReset"),
			Map.entry("Đối tác từ chối, về soạn lại",
					"event.overview.history.partnerRejectReopen"),
			Map.entry("Bắt đầu chuẩn bị", "event.overview.history.prepare"),
			Map.entry("Bắt đầu tổ chức", "event.overview.history.run"),
			Map.entry("Hoàn thành", "event.overview.history.complete"),
			Map.entry("Hủy sự kiện", "event.overview.history.cancel"),
			Map.entry("Xóa sự kiện", "event.overview.history.delete"));
	private static final int STEP_COUNT = STEP_LABEL_KEYS.length;
	private static final int MONTH_COUNT = 6;

	// Private variables ---------------------------------------------

	@EJB
	private EventService eventService;

	@EJB
	private EventCostService eventCostService;

	@EJB
	private PlaceService placeService;

	@EJB
	private PlaceGeocodingService placeGeocodingService;

	@EJB
	private AccountService accountService;

	@EJB
	private EventCustomerAccessService eventCustomerAccessService;

	@EJB
	private CashService cashService;

	@Inject
	private EventCostController costController;

	@Inject
	private EventTaskController taskController;

	@Inject
	private IncidentController incidentController;

	private List<EventPlan> eventList = new ArrayList<EventPlan>();
	private List<EventPlan> allEventList = new ArrayList<EventPlan>();
	private List<DmPlace> venueList = new ArrayList<DmPlace>();
	private List<LocationSuggestion> eventMapResultList =
			new ArrayList<LocationSuggestion>();
	private List<ReadinessItem> readinessList =
			new ArrayList<ReadinessItem>();
	private List<EventCustomerAccessView> customerAccessList =
			new ArrayList<EventCustomerAccessView>();
	private List<VenueCalendarDay> venueCalendarDayList =
			new ArrayList<VenueCalendarDay>();
	private List<SelectItem> customerOptionList;
	private Map<Integer, DmPlace> placeMap = new HashMap<Integer, DmPlace>();
	private EventPlan event;
	private EventPlan updateEvent = new EventPlan();
	private EventPlan savedEvent;
	private Integer eventId;
	private Integer selectedPlaceId;
	private Integer selectedCustomerId;
	private Boolean venueFree;
	private String filterGroup = GROUP_ALL;
	private String keyword;
	private String selectedCustomerRole = "VIEWER";
	private String reviewNote;
	private String reopenReason;
	private String cancelReason;
	private CancelImpact cancelImpact;
	private List<EventHistoryRow> historyRowList;
	private String summaryNote;
	private BigDecimal estimate = BigDecimal.ZERO;
	private BigDecimal committedCost = BigDecimal.ZERO;
	private BigDecimal eventMapLatitude;
	private BigDecimal eventMapLongitude;
	private String eventMapMessageKey = "event.overview.map.initial";
	private String eventMapMessage;
	private String venueCalendarTitle;
	private BigDecimal actualEventExpense = BigDecimal.ZERO;
	private Map<Integer, BigDecimal> paidEventExpenseTotals;
	private boolean eventActualTotalsLoaded;
	private boolean readinessLoaded;
	private boolean showEdit;
	private boolean showReject;
	private boolean showComplete;
	private boolean showReopen;
	private boolean showCancel;


	// Constructors -------------------------------------------------

	public EventController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	/**
	 * Vào trang: có tham số eventId thì mở sự kiện, không có thì hiện
	 * danh sách.
	 * @author Nhóm event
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
	 * @author Nhóm event
	 */
	public void preAddEvent() {
		updateEvent = new EventPlan();
		showEdit = true;
	}

	/**
	 * Khi người dùng nhấn nút Sửa sự kiện (ở danh sách hoặc ở chi tiết)
	 * @author Nhóm event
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
	 * @author Nhóm event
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
	 * trang tổng quan để chọn địa điểm.
	 * @author Nhóm event
	 * @return Trang kế tiếp, null nếu ở lại trang hiện tại
	 */
	public String actionSaveEvent() {
		boolean saved = false;

		if (updateEvent.getEventId() != null) {
			saved = runAction(() -> eventService.updateEvent(updateEvent,
					getCurrentUserId()),
					"Đã cập nhật thông tin sự kiện.");
			if (saved) {
				showEdit = false;
				if (eventId == null) {
					loadEventList();
				} else {
					refreshAll();
				}
			} else {
				FacesContext.getCurrentInstance().validationFailed();
			}
			return null;
		}
		updateEvent.setOperatorId(getCurrentUserId());
		saved = runAction(() -> savedEvent =
				eventService.createEvent(updateEvent),
				"Đã tạo sự kiện. Hãy chọn địa điểm và lập báo giá.");
		if (!saved) {
			FacesContext.getCurrentInstance().validationFailed();
			return null;
		}
		FacesContext.getCurrentInstance().getExternalContext().getFlash()
				.setKeepMessages(true);
		return "EV_XemEvent?faces-redirect=true&eventId="
				+ savedEvent.getEventId();
	}

	/**
	 * Khi người dùng nhấn nút Hủy ở một khung nổi bất kỳ
	 * @author Nhóm event
	 */
	public void actionCancelDialog() {
		showEdit = false;
		showReject = false;
		showComplete = false;
		showReopen = false;
		showCancel = false;
	}

	/**
	 * Khi người dùng chọn một nhóm lọc ở danh sách
	 * @author Nhóm event
	 * @param group Mã nhóm lọc
	 */
	public void actionFilter(String group) {
		filterGroup = group == null ? GROUP_ALL : group;
		loadEventList();
	}

	/**
	 * Khi người dùng gõ từ khóa tìm kiếm ở danh sách
	 * @author Nhóm event
	 */
	public void actionSearch() {
		loadEventList();
	}

	/**
	 * Khi người dùng chọn địa điểm khác trong danh sách: kiểm tra luôn
	 * lịch trống để hiện kết quả ngay bên cạnh.
	 * @author Nhóm event
	 */
	public void actionPickVenue() {
		venueFree = null;
		if (selectedPlaceId == null || event == null
				|| selectedPlaceId.equals(event.getPlaceId())) {
			return;
		}
		runAction(() -> venueFree = eventService.checkVenueFree(
				selectedPlaceId, event.getStartAt(), event.getEndAt()),
				null);
	}

	/**
	 * Khi người dùng nhấn nút Lưu địa điểm
	 * @author Nhóm event
	 */
	public void actionChooseVenue() {
		boolean done = runAction(() -> eventService.chooseVenue(eventId,
				selectedPlaceId, getCurrentUserId()), "Đã chọn địa điểm.");

		if (done) {
			venueFree = null;
		}
		refreshAll();
	}

	/** Nạp lịch tháng của địa điểm đang chọn. */
	public void actionShowVenueCalendar() {
		if (event == null || selectedPlaceId == null
				|| event.getStartAt() == null) {
			addError("Hãy chọn địa điểm trước khi xem lịch.");
			return;
		}
		runAction(() -> buildVenueCalendar(), null);
	}

	private void buildVenueCalendar() {
		LocalDate monthStart = event.getStartAt().toLocalDate()
				.withDayOfMonth(1);
		LocalDate monthEnd = monthStart.plusMonths(1);
		List<LocalDate> busyDates = eventService.findBusyVenueDates(
				getCurrentUserId(), selectedPlaceId, monthStart, monthEnd,
				eventId);
		LocalDate gridStart = monthStart.minusDays(
				monthStart.getDayOfWeek().getValue() - 1);
		List<VenueCalendarDay> days = new ArrayList<VenueCalendarDay>();

		venueCalendarTitle = String.format(Locale.ROOT, "%02d/%d · %s",
				monthStart.getMonthValue(), monthStart.getYear(),
				placeName(selectedPlaceId));
		for (int index = 0; index < 42; index++) {
			LocalDate date = gridStart.plusDays(index);
			boolean currentEventDay = selectedPlaceId.equals(event.getPlaceId())
					&& event.getStartAt() != null && event.getEndAt() != null
					&& !date.isAfter(event.getEndAt().minusNanos(1).toLocalDate())
					&& !date.isBefore(event.getStartAt().toLocalDate());
			days.add(new VenueCalendarDay(date,
					date.getMonthValue() == monthStart.getMonthValue(),
					busyDates.contains(date), currentEventDay));
		}
		venueCalendarDayList = days;
	}

	/**
	 * Nút hành động chính ở đầu trang: tùy trạng thái và vai trò mà gửi
	 * duyệt, chấp thuận, bắt đầu chuẩn bị, bắt đầu tổ chức hoặc mở khung
	 * hoàn thành.
	 * @author Nhóm event
	 */
	public String actionPrimary() {
		if (isPlanning() && isOwner()) {
			runAction(() -> eventService.submitPlan(eventId,
					getCurrentUserId()), "Đã gửi kế hoạch chờ duyệt.");
		} else if (isPending() && isReviewer()) {
			runAction(() -> eventService.reviewPlan(eventId,
					getCurrentUserId(), true, reviewNote),
					"Đã chấp thuận kế hoạch.");
			reviewNote = null;
		} else if (isApproved() && isOwner()) {
			runAction(() -> eventService.changeStatus(eventId,
					IConstants.EVENT_PREPARING, getCurrentUserId()),
					"Sự kiện chuyển sang giai đoạn chuẩn bị.");
		} else if (isPreparing() && isOwner()) {
			boolean started = runAction(() -> eventService.changeStatus(eventId,
					IConstants.EVENT_RUNNING, getCurrentUserId()),
					"Sự kiện bắt đầu diễn ra.");
			if (started) {
				refreshAll();
				return "EV_NgayDienRa?faces-redirect=true&eventId="
						+ eventId;
			}
		} else if (isRunning() && isOwner()) {
			showComplete = true;
		}
		refreshAll();
		return null;
	}

	/**
	 * Khi người dùng nhấn nút Từ chối (mở khung nhập lý do)
	 * @author Nhóm event
	 */
	public void preReject() {
		reviewNote = null;
		showReject = true;
	}

	/**
	 * Người duyệt từ chối kế hoạch (phải ghi lý do)
	 * @author Nhóm event
	 */
	public void actionReject() {
		boolean done = runAction(() -> eventService.reviewPlan(eventId,
				getCurrentUserId(), false, reviewNote),
				"Đã từ chối kế hoạch.");

		if (done) {
			reviewNote = null;
			showReject = false;
		}
		refreshAll();
	}

	/**
	 * Khi người dùng chọn Quay lại soạn kế hoạch (mở khung nhập lý do)
	 * @author Nhóm event
	 */
	public void preReopen() {
		reopenReason = null;
		showReopen = true;
	}

	/**
	 * Đưa kế hoạch đã duyệt về soạn lại, ví dụ địa điểm không còn trống
	 * @author Nhóm event
	 */
	public void actionReopenPlan() {
		boolean done = runAction(() -> eventService.reopenPlan(eventId,
				reopenReason, getCurrentUserId()),
				"Kế hoạch đã quay lại bước soạn, hãy chỉnh và gửi duyệt lại.");

		if (done) {
			reopenReason = null;
			showReopen = false;
		}
		refreshAll();
	}

	/**
	 * Khi người dùng chọn Hủy sự kiện (mở khung nhập lý do, kèm cảnh báo các
	 * dịch vụ đã xác nhận với đối tác)
	 * @author Nhóm event
	 */
	public void preCancelEvent() {
		cancelReason = null;
		cancelImpact = null;
		runAction(() -> cancelImpact = eventService.findCancelImpact(eventId),
				null);
		showCancel = true;
	}

	/**
	 * Hủy sự kiện, bắt buộc có lý do
	 * @author Nhóm event
	 */
	public void actionCancelEvent() {
		boolean done = runAction(() -> eventService.cancelEvent(eventId,
				cancelReason, getCurrentUserId()), "Đã hủy sự kiện.");

		if (done) {
			cancelReason = null;
			showCancel = false;
		}
		refreshAll();
	}

	/**
	 * Thu hồi kế hoạch đang chờ duyệt về bước soạn để sửa tiếp
	 * @author Nhóm event
	 */
	public void actionWithdraw() {
		boolean done = runAction(() -> eventService.withdrawPlan(eventId,
				getCurrentUserId()),
				"Đã thu hồi kế hoạch, bạn có thể chỉnh sửa rồi gửi duyệt lại.");

		if (done) {
			refreshAll();
		}
	}

	/**
	 * Xác nhận hoàn thành và lưu tổng kết
	 * @author Nhóm event
	 */
	public void actionComplete() {
		boolean done = runAction(() -> eventService.completeEvent(eventId,
				summaryNote, getCurrentUserId()), "Sự kiện đã hoàn thành.");

		if (done) {
			summaryNote = null;
			showComplete = false;
		}
		refreshAll();
	}

	/**
	 * Mời một tài khoản khách hàng xem sự kiện.
	 * @author Project Team
	 */
	public void actionInviteCustomer() {
		boolean done = runAction(() -> eventCustomerAccessService.invite(
				eventId, selectedCustomerId, selectedCustomerRole,
				getCurrentUserId()),
				"Đã tạo lời mời. Khách hàng sẽ thấy lời mời sau khi sự kiện "
				+ "được công bố.");

		if (done) {
			selectedCustomerId = null;
			selectedCustomerRole = "VIEWER";
			refreshCustomerAccessList();
		}
	}

	/**
	 * Thu hồi quyền xem của một khách hàng.
	 * @author Project Team
	 * @param accessId Mã quyền truy cập
	 */
	public void actionRevokeCustomer(Integer accessId) {
		boolean done = runAction(() -> eventCustomerAccessService.revoke(
				eventId, accessId, getCurrentUserId()),
				"Đã thu hồi quyền xem.");

		if (done) {
			refreshCustomerAccessList();
		}
	}

	/** Công bố thông tin sự kiện cho khách hàng được mời. */
	public void actionPublishToCustomers() {
		boolean done = runAction(() ->
				eventCustomerAccessService.publishToCustomers(eventId,
						getCurrentUserId()),
				"Đã công bố sự kiện cho khách hàng.");

		if (done) {
			refresh();
		}
	}

	/** Ẩn sự kiện khỏi trang khách hàng. */
	public void actionUnpublishFromCustomers() {
		boolean done = runAction(() ->
				eventCustomerAccessService.unpublishFromCustomers(eventId,
						getCurrentUserId()),
				"Đã ẩn sự kiện khỏi trang khách hàng.");

		if (done) {
			refresh();
		}
	}


	// Methods ---------------------------------------------------

	/**
	 * Nạp lại sự kiện, dự toán và chi phí thực tế.
	 * @author Nhóm event
	 */
	public void refresh() {
		if (eventId == null) {
			return;
		}
		readinessLoaded = false;
		historyRowList = null;
		try {
			event = eventService.findEvent(eventId);
		} catch (BusinessException e) {
			event = null;
			addError(e.getMessage());
			return;
		}
		if (!eventService.isVisibleTo(event, getCurrentUserId(),
				getCurrentRole())) {
			event = null;
			addError("Bạn không có quyền xem sự kiện này.");
			return;
		}
		selectedPlaceId = event.getPlaceId();
		estimate = eventCostService.estimateBudget(eventId);
		committedCost = eventCostService.committedCost(eventId);
		actualEventExpense = BigDecimal.ZERO;
		if (isCanViewActualExpenses()) {
			runAction(() -> actualEventExpense =
					cashService.sumPaidEventExpenses(getCurrentUserId(),
							eventId), null);
		}
		refreshCustomerAccessList();
	}

	/**
	 * Nạp lại sự kiện cùng báo giá, timeline, sự cố.
	 * @author Nhóm event
	 */
	public void refreshAll() {
		refresh();
		costController.invalidate();
		taskController.invalidate();
		incidentController.invalidate();
	}

	/**
	 * Tên tiếng Việt của trạng thái sự kiện
	 * @author Nhóm event
	 * @param status Trạng thái EventPlan.status
	 * @return Tên hiển thị
	 */
	public String statusLabel(String status) {
		if (IConstants.EVENT_DRAFT.equals(status)) {
			return localized("event.dashboard.status.draft");
		}
		if (IConstants.EVENT_PENDING.equals(status)) {
			return localized("event.dashboard.status.pending");
		}
		if (IConstants.EVENT_APPROVED.equals(status)) {
			return localized("event.dashboard.status.approved");
		}
		if (IConstants.EVENT_REJECTED.equals(status)) {
			return localized("event.dashboard.status.rejected");
		}
		if (IConstants.EVENT_PREPARING.equals(status)) {
			return localized("event.dashboard.status.preparing");
		}
		if (IConstants.EVENT_RUNNING.equals(status)) {
			return localized("event.dashboard.status.running");
		}
		if (IConstants.EVENT_COMPLETED.equals(status)) {
			return localized("event.dashboard.status.completed");
		}
		if (IConstants.EVENT_CANCELLED.equals(status)) {
			return localized("event.dashboard.status.cancelled");
		}
		return "";
	}

	public String eventCoverUrl(String eventType) {
		String key = eventCoverKey(eventType);
		Resource resource = FacesContext.getCurrentInstance()
				.getApplication().getResourceHandler()
				.createResource("images/event-cover-" + key + ".svg");

		return resource == null ? "" : resource.getRequestPath();
	}

	public String eventCoverKey(String eventType) {
		String normalized = Normalizer.normalize(eventType == null ? ""
				: eventType, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
				.toLowerCase(Locale.ROOT);

		if (normalized.contains("team") || normalized.contains("ngoai khoa")
				|| normalized.contains("outdoor")) {
			return "team";
		}
		if (normalized.contains("hoi nghi") || normalized.contains("conference")
				|| normalized.contains("seminar")) {
			return "business";
		}
		if (normalized.contains("gala") || normalized.contains("tiec")
				|| normalized.contains("party")) {
			return "gala";
		}
		return "default";
	}

	public String daysUntil(EventPlan plan) {
		if (plan == null || plan.getStartAt() == null
				|| IConstants.EVENT_COMPLETED.equals(plan.getStatus())
				|| IConstants.EVENT_CANCELLED.equals(plan.getStatus())
				|| plan.getStartAt().toLocalDate().isBefore(LocalDate.now())) {
			return "";
		}
		long days = java.time.temporal.ChronoUnit.DAYS.between(
				LocalDate.now(), plan.getStartAt().toLocalDate());
		return days == 0 ? localized("event.dashboard.days.today")
				: localized("event.dashboard.days.remaining", (int) days);
	}

	private String localized(String key) {
		FacesContext context = FacesContext.getCurrentInstance();
		ResourceBundle bundle = context.getApplication()
				.getResourceBundle(context, "msg");

		return bundle.getString(key);
	}

	private String localized(String key, int value) {
		FacesContext context = FacesContext.getCurrentInstance();
		return new MessageFormat(localized(key),
				context.getViewRoot().getLocale())
				.format(new Object[] {value});
	}

	/**
	 * Tên địa điểm theo mã
	 * @author Nhóm event
	 * @param placeId Mã địa điểm
	 * @return Tên địa điểm, rỗng nếu chưa chọn
	 */
	public String placeName(Integer placeId) {
		DmPlace place = placeId == null ? null : placeMap.get(placeId);

		return place == null ? "" : place.getPlaceName();
	}

	/**
	 * Lớp CSS của một bước trên thanh tiến trình: done, active hoặc todo
	 * @author Nhóm event
	 * @param index Chỉ số bước, từ 0
	 * @return Tên lớp CSS
	 */
	public String stepClass(int index) {
		return stepClassOf(event, index);
	}

	/**
	 * Lớp CSS của một chấm tiến trình ở danh sách
	 * @author Nhóm event
	 * @param plan Sự kiện của dòng
	 * @param index Chỉ số bước, từ 0
	 * @return Tên lớp CSS
	 */
	public String dotClass(EventPlan plan, int index) {
		return stepClassOf(plan, index);
	}

	/**
	 * Sự kiện đang chờ chính người dùng này xử lý (để làm nổi ở danh sách)
	 * @author Nhóm event
	 * @param plan Sự kiện cần kiểm tra
	 * @return true nếu người dùng cần làm gì đó
	 */
	public boolean needsAction(EventPlan plan) {
		if (isReviewer()) {
			return IConstants.EVENT_PENDING.equals(plan.getStatus());
		}
		return isMine(plan) && (IConstants.EVENT_REJECTED
				.equals(plan.getStatus())
				|| IConstants.EVENT_APPROVED.equals(plan.getStatus()));
	}

	/**
	 * Điều hành phụ trách được sửa sự kiện đang soạn hoặc bị từ chối
	 * @author Nhóm event
	 * @param plan Sự kiện cần kiểm tra
	 * @return true nếu được sửa
	 */
	public boolean canEditEvent(EventPlan plan) {
		return isMine(plan) && (IConstants.EVENT_DRAFT.equals(plan.getStatus())
				|| IConstants.EVENT_REJECTED.equals(plan.getStatus()));
	}

	/**
	 * Điều hành phụ trách được xóa sự kiện chưa duyệt
	 * @author Nhóm event
	 * @param plan Sự kiện cần kiểm tra
	 * @return true nếu được xóa
	 */
	public boolean canDeleteEvent(EventPlan plan) {
		return isMine(plan) && (IConstants.EVENT_DRAFT.equals(plan.getStatus())
				|| IConstants.EVENT_PENDING.equals(plan.getStatus())
				|| IConstants.EVENT_REJECTED.equals(plan.getStatus()));
	}

	private String stepClassOf(EventPlan plan, int index) {
		int current = stepIndexOf(plan);

		if (current < 0) {
			return "off";
		}
		if (index < current) {
			return "done";
		}
		if (index == current) {
			return plan != null && IConstants.EVENT_REJECTED
					.equals(plan.getStatus()) ? "active bad" : "active";
		}
		return "todo";
	}

	private int stepIndexOf(EventPlan plan) {
		String status = plan == null ? null : plan.getStatus();

		if (status == null || IConstants.EVENT_CANCELLED.equals(status)) {
			return -1;
		}
		if (IConstants.EVENT_COMPLETED.equals(status)) {
			return STEP_COUNT;
		}
		if (IConstants.EVENT_PENDING.equals(status)) {
			return 1;
		}
		if (IConstants.EVENT_APPROVED.equals(status)) {
			return 2;
		}
		if (IConstants.EVENT_PREPARING.equals(status)) {
			return 3;
		}
		return IConstants.EVENT_RUNNING.equals(status) ? 4 : 0;
	}

	private String groupOf(EventPlan plan) {
		String status = plan.getStatus();

		if (IConstants.EVENT_COMPLETED.equals(status)) {
			return GROUP_DONE;
		}
		if (IConstants.EVENT_CANCELLED.equals(status)) {
			return GROUP_CANCEL;
		}
		if (IConstants.EVENT_APPROVED.equals(status)
				|| IConstants.EVENT_PREPARING.equals(status)
				|| IConstants.EVENT_RUNNING.equals(status)) {
			return GROUP_ACTIVE;
		}
		return GROUP_PLAN;
	}

	private void loadEventList() {
		String key = normalize(keyword);
		List<EventPlan> filteredList = new ArrayList<EventPlan>();

		eventActualTotalsLoaded = false;
		paidEventExpenseTotals = null;
		allEventList = eventService.findEventsFor(getCurrentUserId(),
				getCurrentRole());
		for (EventPlan plan : allEventList) {
			boolean groupOk = GROUP_ALL.equals(filterGroup)
					|| (GROUP_ACTION.equals(filterGroup) && needsAction(plan))
					|| filterGroup.equals(groupOf(plan));
			boolean keyOk = key.isEmpty()
					|| normalize(plan.getEventName() + " "
					+ plan.getEventType() + " "
					+ placeName(plan.getPlaceId())).contains(key);

			if (groupOk && keyOk) {
				filteredList.add(plan);
			}
		}
		eventList = filteredList;
	}

	/** Chữ thường, bỏ dấu để tìm "hoi nghi" ra "Hội nghị" */
	private String normalize(String text) {
		String plain = null;

		if (text == null) {
			return "";
		}
		plain = Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "").replace('đ', 'd')
				.replace('Đ', 'D');
		return plain.toLowerCase(Locale.ROOT);
	}

	private void loadPlaces() {
		venueList = new ArrayList<DmPlace>();
		for (DmPlace place : placeService.findAll(true)) {
			placeMap.put(place.getPlaceId(), place);
			if (IConstants.PLACE_VENUE.equals(place.getPlaceType())
					&& !Boolean.TRUE.equals(place.getIsHidden())) {
				venueList.add(place);
			}
		}
	}

	private void refreshCustomerAccessList() {
		customerOptionList = null;
		if (!isCanManageCustomerAccess() || eventId == null) {
			customerAccessList = new ArrayList<EventCustomerAccessView>();
			return;
		}
		runAction(() -> customerAccessList =
				eventCustomerAccessService.findAccessList(eventId,
						getCurrentUserId()), null);
	}

	private List<SelectItem> loadCustomerOptions() {
		List<SelectItem> optionList = new ArrayList<SelectItem>();
		String label = null;

		for (UserAccount user : accountService.findUsers(
				IConstants.ROLE_CUSTOMER)) {
			if (!IConstants.USER_ACTIVE.equals(user.getStatus())) {
				continue;
			}
			label = user.getFullName();
			if (user.getEmail() != null && !user.getEmail().trim().isEmpty()) {
				label += " — " + user.getEmail();
			}
			optionList.add(new SelectItem(user.getUserId(), label));
		}
		return optionList;
	}

	private ChartSlice chip(String label, String code, int count) {
		ChartSlice slice = new ChartSlice(label, "", BigDecimal.valueOf(count));

		slice.setFilterCode(code);
		return slice;
	}

	private boolean hasStatus(String status) {
		return event != null && status.equals(event.getStatus());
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
		return isMine(event);
	}

	/** @return true nếu được tạo sự kiện mới (nhân viên điều hành) */
	public boolean isCanCreate() {
		return IConstants.ROLE_OPERATOR.equals(getCurrentRole());
	}

	/** @return true nếu được xem báo giá và ngân sách */
	public boolean isCanViewBudget() {
		return isReviewer() || isOwner()
				|| IConstants.ROLE_ACCOUNTANT.equals(getCurrentRole());
	}

	/** @return true nếu được xem timeline và sự cố */
	public boolean isCanViewTimeline() {
		return isReviewer() || isOwner()
				|| IConstants.ROLE_GUIDE.equals(getCurrentRole());
	}

	/** @return true nếu timeline đã mở hoặc có dữ liệu lịch sử để xem */
	public boolean isTaskSectionVisible() {
		return isApproved() || isPreparing() || isRunning()
				|| isCompleted() || isCancelled();
	}

	/** @return true nếu sự cố đã mở hoặc có dữ liệu lịch sử để xem */
	public boolean isIncidentSectionVisible() {
		return isPreparing() || isRunning() || isCompleted()
				|| isCancelled();
	}

	/** @return true nếu được xem trợ lý AI */
	public boolean isCanViewAi() {
		return isReviewer() || isOwner();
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

	/** @return Thời gian còn lại đến giờ kết thúc dự kiến, tính bằng giây */
	public long getEndCountdownSeconds() {
		return event == null || event.getEndAt() == null
				? 0 : Math.max(0, Duration.between(LocalDateTime.now(),
						event.getEndAt()).getSeconds());
	}

	public boolean isCompleted() {
		return hasStatus(IConstants.EVENT_COMPLETED);
	}

	/** @return true nếu sự kiện đã hủy (thanh tiến trình mờ đi) */
	public boolean isCancelled() {
		return hasStatus(IConstants.EVENT_CANCELLED);
	}

	/** @return true nếu còn hủy được (chưa hoàn thành, chưa hủy) */
	public boolean isCancellable() {
		return event != null && !isCompleted() && !isCancelled()
				&& (isOwner() || isReviewer());
	}

	/** @return true nếu có nút hành động chính cho người dùng */
	public boolean isHasPrimary() {
		return (isPlanning() && isOwner()) || (isPending() && isReviewer())
				|| ((isApproved() || isPreparing() || isRunning())
				&& isOwner());
	}

	/** @return Chữ trên nút hành động chính */
	public String getPrimaryLabel() {
		if (isPlanning()) {
			return localized("event.overview.primary.submit");
		}
		if (isPending()) {
			return localized("event.overview.primary.approve");
		}
		if (isApproved()) {
			return localized("event.overview.primary.prepare");
		}
		if (isPreparing()) {
			return localized("event.overview.primary.start");
		}
		return localized("event.overview.primary.complete");
	}

	/** @return Biểu tượng của nút hành động chính */
	public String getPrimaryIcon() {
		if (isPlanning()) {
			return "pi pi-send";
		}
		if (isPending()) {
			return "pi pi-check";
		}
		return isRunning() ? "pi pi-flag" : "pi pi-play";
	}

	/** @return true nếu có mục nào trong menu thao tác khác */
	public boolean isHasMoreMenu() {
		return canEditEvent(event) || canDeleteEvent(event)
				|| ((isApproved() || isPending()) && isOwner())
				|| isCancellable();
	}

	/** @return true nếu đang mở một khung nổi (ẩn thông báo của trang) */
	public boolean isDialogOpen() {
		return showEdit || showReject || showComplete || showReopen
				|| showCancel;
	}

	/** @return Các mục cần xong trước khi sang bước tiếp theo */
	public List<ReadinessItem> getReadinessList() {
		if (!readinessLoaded && eventId != null && event != null) {
			readinessLoaded = true;
			readinessList = eventService.findReadiness(eventId);
		}
		return readinessList;
	}

	public String readinessLabel(ReadinessItem item) {
		if (item == null) {
			return "";
		}
		String key = READINESS_LABEL_KEYS.get(item.getLabel());

		return key == null ? item.getLabel() : localized(key);
	}

	public String customerAccessRoleLabel(String role) {
		if ("OWNER".equals(role)) {
			return localized("event.customerAccess.role.owner");
		}
		if ("VIEWER".equals(role)) {
			return localized("event.customerAccess.role.viewer");
		}
		return "";
	}

	public String customerAccessStatusLabel(String status) {
		if ("INVITED".equals(status)) {
			return localized("event.customerAccess.status.invited");
		}
		if ("ACTIVE".equals(status)) {
			return localized("event.customerAccess.status.active");
		}
		if ("REVOKED".equals(status)) {
			return localized("event.customerAccess.status.revoked");
		}
		return localized("event.customerAccess.status.unknown");
	}

	public String historyTitle(String title) {
		String key = HISTORY_TITLE_KEYS.get(title);

		if (key != null) {
			return localized(key);
		}
		return title == null || title.isEmpty()
				? localized("event.overview.history.changed") : title;
	}

	public String readinessMessage(ReadinessItem item) {
		if (item == null || item.getMessage() == null) {
			return "";
		}
		String message = item.getMessage();
		String key = READINESS_MESSAGE_KEYS.get(message);

		if (key != null) {
			return localized(key);
		}
		key = readinessCountMessageKey(message);
		return key == null ? message : readinessCountMessage(key, message);
	}

	private String readinessCountMessageKey(String message) {
		if (message.startsWith("Còn ")
				&& message.endsWith(
						" dịch vụ chưa được điều hành ghi nhận xác nhận.")) {
			return "event.readiness.message.confirmServices";
		}
		if (message.startsWith("Còn ")
				&& message.endsWith(" công việc chưa phân công.")) {
			return "event.readiness.message.unassignedTasks";
		}
		if (message.startsWith("Còn ")
				&& message.endsWith(" công việc chưa hoàn thành.")) {
			return "event.readiness.message.incompleteTasks";
		}
		if (message.startsWith("Còn ")
				&& message.endsWith(" sự cố chưa ghi cách xử lý.")) {
			return "event.readiness.message.unresolvedIncidents";
		}
		return null;
	}

	private String readinessCountMessage(String key, String message) {
		String count = message.substring(4, message.indexOf(' ', 4));
		FacesContext context = FacesContext.getCurrentInstance();

		return new MessageFormat(localized(key),
				context.getViewRoot().getLocale()).format(
						new Object[] {count});
	}

	/** @return true nếu mọi mục của bước hiện tại đã xong */
	public boolean isAllReady() {
		for (ReadinessItem item : getReadinessList()) {
			if (!item.isDone()) {
				return false;
			}
		}
		return true;
	}

	/** @return Chiều rộng thanh mức sẵn sàng, ví dụ "50.0%" */
	public String getReadyWidth() {
		int done = 0;
		int total = getReadinessList().size();

		for (ReadinessItem item : getReadinessList()) {
			if (item.isDone()) {
				done++;
			}
		}
		return String.format(Locale.ROOT, "%.1f%%", total == 0 ? 100.0
				: done * 100.0 / total);
	}

	/** @return Địa điểm đã chọn của sự kiện, null nếu chưa chọn */
	public DmPlace getEventPlace() {
		return event == null || event.getPlaceId() == null ? null
				: placeMap.get(event.getPlaceId());
	}

	/** Dùng tọa độ đã lưu; chỉ tra cứu ngoài khi địa điểm chưa có tọa độ. */
	public void openEventMap() {
		DmPlace place = getEventPlace();

		eventMapResultList = new ArrayList<LocationSuggestion>();
		if (place == null) {
			eventMapLatitude = null;
			eventMapLongitude = null;
			setEventMapMessageKey("event.overview.map.noVenue");
			return;
		}
		if (isValidCoordinates(place.getLatitude(), place.getLongitude())) {
			eventMapLatitude = place.getLatitude();
			eventMapLongitude = place.getLongitude();
			setEventMapMessageKey("event.overview.map.savedCoordinates");
			return;
		}
		eventMapLatitude = null;
		eventMapLongitude = null;
		searchEventMapLocation();
	}

	/** Tra cứu địa điểm trên OpenStreetMap, không lưu tọa độ vào database. */
	public void searchEventMapLocation() {
		DmPlace place = getEventPlace();
		String query = null;

		if (place == null) {
			setEventMapMessageKey("event.overview.map.noVenue");
			return;
		}
		eventMapResultList = new ArrayList<LocationSuggestion>();
		setEventMapMessageKey("event.overview.map.searching");
		query = buildEventMapQuery(place);
		try {
			eventMapResultList =
					placeGeocodingService.searchLocations(query);
		} catch (BusinessException e) {
			setEventMapError(e.getMessage());
			return;
		}
		if (eventMapResultList.isEmpty()) {
			setEventMapMessageKey("event.overview.map.notFound");
			return;
		}
		if (eventMapResultList.size() == 1) {
			selectEventMapLocation(eventMapResultList.get(0));
			return;
		}
		setEventMapMessageKey("event.overview.map.multiple");
	}

	/** Chọn một kết quả tìm kiếm tạm thời cho bản đồ. */
	public void selectEventMapLocation(LocationSuggestion suggestion) {
		if (suggestion == null || eventMapResultList == null
				|| !eventMapResultList.contains(suggestion)) {
			setEventMapMessageKey("event.overview.map.invalidResult");
			return;
		}
		eventMapLatitude = suggestion.getLatitude();
		eventMapLongitude = suggestion.getLongitude();
		setEventMapMessageKey("event.overview.map.temporary");
	}

	/** @return true nếu địa điểm có tọa độ hợp lệ để hiển thị bản đồ */
	public boolean isEventCoordinatesAvailable() {
		DmPlace place = getEventPlace();

		return place != null && isValidCoordinates(place.getLatitude(),
				place.getLongitude());
	}

	public boolean isEventMapLocationAvailable() {
		return isValidCoordinates(eventMapLatitude, eventMapLongitude);
	}

	public boolean isEventMapNeedsSelection() {
		return eventMapResultList.size() > 1;
	}

	public List<LocationSuggestion> getEventMapResultList() {
		return eventMapResultList;
	}

	public BigDecimal getEventMapLatitude() {
		return eventMapLatitude;
	}

	public BigDecimal getEventMapLongitude() {
		return eventMapLongitude;
	}

	public String getEventMapMessage() {
		return eventMapMessageKey == null
				? UiMessageLocalizer.localize(eventMapMessage)
				: localized(eventMapMessageKey);
	}

	private void setEventMapMessageKey(String key) {
		eventMapMessageKey = key;
		eventMapMessage = null;
	}

	private void setEventMapError(String message) {
		eventMapMessageKey = null;
		eventMapMessage = message;
	}

	private String buildEventMapQuery(DmPlace place) {
		List<String> queryParts = new ArrayList<String>();

		addQueryPart(queryParts, place.getPlaceName());
		addQueryPart(queryParts, place.getAddress());
		addQueryPart(queryParts, place.getProvince());
		addQueryPart(queryParts, place.getCountry());
		return String.join(", ", queryParts);
	}

	private void addQueryPart(List<String> queryParts, String value) {
		if (value != null && !value.trim().isEmpty()) {
			queryParts.add(value.trim());
		}
	}

	private boolean isValidCoordinates(BigDecimal latitude,
			BigDecimal longitude) {
		return latitude != null && longitude != null
				&& latitude.abs().compareTo(BigDecimal.valueOf(90)) <= 0
				&& longitude.abs()
						.compareTo(BigDecimal.valueOf(180)) <= 0;
	}

	/** @return Độ lấp đầy địa điểm của số khách, ví dụ "80.0%" */
	public String getCapacityWidth() {
		DmPlace place = getEventPlace();
		double rate = 0;

		if (place != null && place.getCapacity() != null
				&& place.getCapacity() > 0) {
			rate = Math.min(100.0, event.getGuestCount() * 100.0
					/ place.getCapacity());
		}
		return String.format(Locale.ROOT, "%.1f%%", rate);
	}

	/** @return true nếu số khách vượt sức chứa địa điểm */
	public boolean isOverCapacity() {
		DmPlace place = getEventPlace();

		return place != null && place.getCapacity() != null
				&& event.getGuestCount() > place.getCapacity();
	}

	/** @return Ba thanh: ngân sách, dự toán và chi phí cam kết */
	public List<ChartSlice> getBudgetBarList() {
		List<ChartSlice> barList = new ArrayList<ChartSlice>();
		BigDecimal limit = event == null ? null : event.getBudgetLimit();

		barList.add(new ChartSlice(
				localized("event.overview.budget.approved"), "limit",
				limit == null ? BigDecimal.ZERO : limit));
		barList.add(new ChartSlice(
				localized("event.overview.budget.estimate"), "plan", estimate));
		barList.add(new ChartSlice(
				localized("event.overview.budget.committed"), "real",
				committedCost));
		barList.add(new ChartSlice(
				localized("event.overview.budget.actual"), "actual",
				actualEventExpense));
		ChartSlice.layoutBars(barList);
		return barList;
	}

	/** @return OK, OVER hoặc NONE (chưa lập dự toán, chưa có ngân sách) */
	public String getBudgetState() {
		BigDecimal limit = event == null ? null : event.getBudgetLimit();
		BigDecimal top = estimate.max(committedCost).max(actualEventExpense);

		if (limit == null) {
			return "NONE";
		}
		return top.compareTo(limit) > 0 ? "OVER" : "OK";
	}

	/** @return Chữ mô tả tình trạng ngân sách */
	public String getBudgetStateLabel() {
		String state = getBudgetState();

		if ("OVER".equals(state)) {
			return localized("event.overview.budget.over");
		}
		return "OK".equals(state)
				? localized("event.overview.budget.within")
				: localized("event.overview.budget.incomplete");
	}

	/** Vị trí ngưỡng ngân sách trong biểu đồ, tính theo tỷ lệ chiều cao. */
	public String getBudgetThresholdPosition() {
		BigDecimal limit = event == null ? null : event.getBudgetLimit();
		BigDecimal max = BigDecimal.ZERO;

		max = max.max(estimate).max(committedCost).max(actualEventExpense);
		if (limit == null || limit.signum() <= 0 || max.signum() <= 0) {
			return "0%";
		}
		return String.format(Locale.ROOT, "%.1f%%",
				Math.min(100, limit.multiply(BigDecimal.valueOf(100))
						.divide(max, 2, java.math.RoundingMode.HALF_UP)
						.doubleValue()));
	}

	public boolean isCanViewActualExpenses() {
		return event != null && (isReviewer()
				|| IConstants.ROLE_ACCOUNTANT.equals(getCurrentRole())
				|| isOwner());
	}

	public boolean isCanViewBudgetAnalytics() {
		return IConstants.ROLE_ADMIN.equals(getCurrentRole())
				|| IConstants.ROLE_ACCOUNTANT.equals(getCurrentRole());
	}

	/** Tỷ lệ sự kiện đã duyệt/triển khai/hoàn thành có chi vượt ngân sách. */
	public String getOverBudgetSummary() {
		int measured = 0;
		int over = 0;

		if (!isCanViewBudgetAnalytics()) {
			return "";
		}
		if (!eventActualTotalsLoaded) {
			eventActualTotalsLoaded = true;
			if (!runAction(() -> paidEventExpenseTotals =
					cashService.findPaidEventExpenseTotals(
							getCurrentUserId()), null)) {
				paidEventExpenseTotals = new HashMap<Integer, BigDecimal>();
			}
		}
		if (paidEventExpenseTotals == null) {
			paidEventExpenseTotals = new HashMap<Integer, BigDecimal>();
		}
		for (EventPlan plan : allEventList) {
			boolean countedStatus = IConstants.EVENT_APPROVED.equals(
					plan.getStatus()) || IConstants.EVENT_PREPARING.equals(
					plan.getStatus()) || IConstants.EVENT_RUNNING.equals(
					plan.getStatus()) || IConstants.EVENT_COMPLETED.equals(
					plan.getStatus());
			if (!countedStatus || plan.getBudgetLimit() == null
					|| plan.getBudgetLimit().signum() <= 0) {
				continue;
			}
			BigDecimal actual = paidEventExpenseTotals.get(plan.getEventId());
			if (actual == null) {
				continue;
			}
			measured++;
			if (actual.compareTo(plan.getBudgetLimit()) > 0) {
				over++;
			}
		}
		return measured == 0 ? localized("event.dashboard.overBudget.noData")
				: String.format(Locale.ROOT, "%d/%d · %.1f%%", over,
						measured, over * 100.0 / measured);
	}

	/** @return Các nút lọc ở danh sách kèm số sự kiện (giá trị của phần) */
	public List<ChartSlice> getFilterChipList() {
		List<ChartSlice> chipList = new ArrayList<ChartSlice>();
		int action = 0;

		for (EventPlan plan : allEventList) {
			if (needsAction(plan)) {
				action++;
			}
		}
		chipList.add(chip(localized("event.dashboard.filter.all"),
				GROUP_ALL, allEventList.size()));
		if (action > 0) {
			chipList.add(chip(localized("event.dashboard.filter.needsAction"),
					GROUP_ACTION, action));
		}
		for (ChartSlice slice : getStatusSliceList()) {
			chipList.add(chip(slice.getLabel(), slice.getFilterCode(),
					slice.getValue().intValue()));
		}
		return chipList;
	}

	/** @return Các phần của biểu tròn: theo nhóm trạng thái */
	public List<ChartSlice> getStatusSliceList() {
		int[] countArray = new int[4];
		List<ChartSlice> sliceList = new ArrayList<ChartSlice>();
		String[] codeArray = {GROUP_PLAN, GROUP_ACTIVE, GROUP_DONE,
			GROUP_CANCEL};
		String[] labelArray = {
			localized("event.dashboard.filter.draft"),
			localized("event.dashboard.filter.active"),
			localized("event.dashboard.filter.completed"),
			localized("event.dashboard.filter.cancelled")};
		String[] styleArray = {"plan", "active", "done", "cancel"};

		for (EventPlan plan : allEventList) {
			for (int i = 0; i < codeArray.length; i++) {
				if (codeArray[i].equals(groupOf(plan))) {
					countArray[i]++;
				}
			}
		}
		for (int i = 0; i < codeArray.length; i++) {
			ChartSlice slice = new ChartSlice(labelArray[i], styleArray[i],
					BigDecimal.valueOf(countArray[i]));

			slice.setFilterCode(codeArray[i]);
			sliceList.add(slice);
		}
		ChartSlice.layoutDonut(sliceList);
		return sliceList;
	}

	/** @return Số sự kiện bắt đầu trong 6 tháng tới (cột), tháng này đầu */
	public List<ChartSlice> getMonthBarList() {
		List<ChartSlice> barList = new ArrayList<ChartSlice>();
		LocalDate first = LocalDate.now().withDayOfMonth(1);

		for (int i = 0; i < MONTH_COUNT; i++) {
			LocalDate month = first.plusMonths(i);
			int count = 0;

			for (EventPlan plan : allEventList) {
				if (!IConstants.EVENT_CANCELLED.equals(plan.getStatus())
						&& plan.getStartAt().getYear() == month.getYear()
						&& plan.getStartAt().getMonthValue()
						== month.getMonthValue()) {
					count++;
				}
			}
			barList.add(new ChartSlice(localized("event.dashboard.month",
					month.getMonthValue()),
					i == 0 ? "now" : "next", BigDecimal.valueOf(count)));
		}
		ChartSlice.layoutBars(barList);
		return barList;
	}

	/** @return Các bước của quy trình cho thanh tiến trình */
	public List<String> getStepLabelList() {
		List<String> labels = new ArrayList<String>();
		for (String key : STEP_LABEL_KEYS) {
			labels.add(localized(key));
		}
		return labels;
	}

	public String monthTooltip(int count) {
		return localized("event.dashboard.monthTooltip", count);
	}

	public List<EventPlan> getEventList() {
		return eventList;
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

	public boolean isCanManageCustomerAccess() {
		return event != null && (isOwner() || isReviewer());
	}

	public boolean isCustomerShareable() {
		return event != null && (IConstants.EVENT_APPROVED.equals(
				event.getStatus()) || IConstants.EVENT_PREPARING.equals(
				event.getStatus()) || IConstants.EVENT_RUNNING.equals(
				event.getStatus()) || IConstants.EVENT_COMPLETED.equals(
				event.getStatus()) || IConstants.EVENT_CANCELLED.equals(
				event.getStatus()));
	}

	public boolean isCustomerPublished() {
		return event != null && event.getCustomerPublishedAt() != null;
	}

	public List<EventCustomerAccessView> getCustomerAccessList() {
		return customerAccessList;
	}

	public List<SelectItem> getCustomerOptionList() {
		if (customerOptionList == null && isCanManageCustomerAccess()) {
			customerOptionList = loadCustomerOptions();
		}
		return customerOptionList;
	}

	public Integer getSelectedCustomerId() {
		return selectedCustomerId;
	}

	public void setSelectedCustomerId(Integer selectedCustomerId) {
		this.selectedCustomerId = selectedCustomerId;
	}

	public String getSelectedCustomerRole() {
		return selectedCustomerRole;
	}

	public void setSelectedCustomerRole(String selectedCustomerRole) {
		this.selectedCustomerRole = selectedCustomerRole;
	}

	public Integer getSelectedPlaceId() {
		return selectedPlaceId;
	}

	public void setSelectedPlaceId(Integer selectedPlaceId) {
		this.selectedPlaceId = selectedPlaceId;
	}

	public List<VenueCalendarDay> getVenueCalendarDayList() {
		return venueCalendarDayList;
	}

	public String getVenueCalendarTitle() {
		return venueCalendarTitle;
	}

	public Boolean getVenueFree() {
		return venueFree;
	}

	public String getFilterGroup() {
		return filterGroup;
	}

	public String getKeyword() {
		return keyword;
	}

	public void setKeyword(String keyword) {
		this.keyword = keyword;
	}

	public String getReviewNote() {
		return reviewNote;
	}

	public void setReviewNote(String reviewNote) {
		this.reviewNote = reviewNote;
	}

	public String getCancelReason() {
		return cancelReason;
	}

	public void setCancelReason(String cancelReason) {
		this.cancelReason = cancelReason;
	}

	public boolean isShowCancel() {
		return showCancel;
	}

	/** @return Các dịch vụ đã xác nhận với đối tác, cần báo lại khi hủy */
	public CancelImpact getCancelImpact() {
		return cancelImpact;
	}

	/** @return Lịch sử thay đổi của sự kiện, mới nhất trước */
	public List<EventHistoryRow> getHistoryRowList() {
		if (historyRowList == null) {
			historyRowList = new ArrayList<EventHistoryRow>();
			if (eventId != null && event != null) {
				runAction(() -> historyRowList = eventService
						.findHistory(eventId), null);
			}
		}
		return historyRowList;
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

	public BigDecimal getCommittedCost() {
		return committedCost;
	}

	public BigDecimal getActualEventExpense() {
		return actualEventExpense;
	}

	public String historyIcon(String title) {
		String normalized = Normalizer.normalize(title == null ? ""
				: title, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
				.toLowerCase(Locale.ROOT);

		if (normalized.contains("duyet") || normalized.contains("chap thuan")
				|| normalized.contains("hoan thanh")) {
			return "pi pi-check-circle";
		}
		if (normalized.contains("huy") || normalized.contains("tu choi")) {
			return "pi pi-ban";
		}
		if (normalized.contains("doi tac") || normalized.contains("xac nhan")) {
			return "pi pi-users";
		}
		if (normalized.contains("bat dau")) {
			return "pi pi-play-circle";
		}
		if (normalized.contains("tao") || normalized.contains("sua")) {
			return "pi pi-pencil";
		}
		return "pi pi-history";
	}

	public boolean getShowEdit() {
		return showEdit;
	}

	public boolean getShowReject() {
		return showReject;
	}

	public boolean getShowComplete() {
		return showComplete;
	}

	public boolean getShowReopen() {
		return showReopen;
	}

	/** Một ô trong lịch địa điểm theo tuần. */
	public static class VenueCalendarDay implements Serializable {

		private static final long serialVersionUID = 1L;
		private final LocalDate date;
		private final boolean inMonth;
		private final boolean busy;
		private final boolean currentEvent;

		public VenueCalendarDay(LocalDate date, boolean inMonth,
				boolean busy, boolean currentEvent) {
			this.date = date;
			this.inMonth = inMonth;
			this.busy = busy;
			this.currentEvent = currentEvent;
		}

		public int getDayNumber() {
			return date.getDayOfMonth();
		}

		public boolean isInMonth() {
			return inMonth;
		}

		public boolean isBusy() {
			return busy;
		}

		public boolean isCurrentEvent() {
			return currentEvent;
		}
	}
}
