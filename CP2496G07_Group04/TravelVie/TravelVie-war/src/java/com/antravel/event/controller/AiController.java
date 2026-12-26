//--------------------------- MAIN ---------------------------//
//  Filename	:	AiController.java
//  Purpose		:	Backing bean cua trợ lý AI cho sự kiện
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Rút còn 4 nhóm tác vụ, gợi ý nhanh từ trang khác, bản
//				nháp tổng kết ngay trong khung hoàn thành, bỏ chỉ số tab
//  ChangedSign	:	@event
package com.antravel.event.controller;

import com.antravel.account.service.AccountService;
import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.entity.AiSuggestion;
import com.antravel.entity.EventPlan;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.AiFeature;
import com.antravel.event.service.AiItem;
import com.antravel.event.service.AiResult;
import com.antravel.event.service.AiService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Backing bean của trang EV_XemAi.xhtml (trợ lý AI) và nút "AI soạn nháp"
 * trong khung hoàn thành sự kiện.
 * @author Nhóm event
 */
@Named
@ViewScoped
public class AiController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final String MODE_TIMELINE = "TIMELINE";
	private static final String MODE_CHECKLIST = "CHECKLIST";

	// Private variables ---------------------------------------------

	@EJB
	private AiService aiService;

	@EJB
	private AccountService accountService;

	@Inject
	private EventController eventController;

	private List<AiSuggestion> historyList = new ArrayList<AiSuggestion>();
	private Map<Integer, AiResult> resultMap =
			new HashMap<Integer, AiResult>();
	private List<UserAccount> assigneeList;
	private Map<Integer, String> assigneeNameMap =
			new HashMap<Integer, String>();
	private AiSuggestion current;
	private AiResult currentResult;
	private AiResult editResult;
	private AiFeature currentFeature;
	private String note;
	private String timelineMode = MODE_TIMELINE;
	private String focusCode;
	private boolean historyLoaded;


	// Constructors -------------------------------------------------

	public AiController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	/**
	 * Vào trang: tham số focus (do các trang khác gửi sang) làm nổi tác vụ
	 * gợi ý, ví dụ BUDGET, QUOTE, TIMELINE, CHECKLIST, RISK.
	 * @author Nhóm event
	 */
	@PostConstruct
	public void init() {
		String code = FacesContext.getCurrentInstance().getExternalContext()
				.getRequestParameterMap().get("focus");
		AiFeature feature = AiFeature.fromCode(code);

		if (feature != null && feature.isListed()) {
			focusCode = feature == AiFeature.CHECKLIST
					? MODE_TIMELINE : feature.getCode();
			if (feature.isTaskProducer()) {
				timelineMode = feature.getCode();
			}
		}
	}

	/**
	 * Khi người dùng nhấn nút Tạo gợi ý của một tác vụ
	 * @author Nhóm event
	 * @param code Mã tác vụ AI, ví dụ BUDGET
	 */
	public void actionGenerate(String code) {
		AiFeature feature = AiFeature.fromCode(code);
		boolean done = false;

		try {
			done = runAction(() -> current = aiService.generate(
					getCurrentUserId(), eventController.getEventId(),
					feature, note), null);
		} catch (RuntimeException e) {
			addError("Có lỗi khi gọi AI, hãy thử lại sau ít phút.");
		}
		if (!done) {
			return;
		}
		open(current, feature, aiService.readResult(current));
		invalidateHistory();
		addInfo(eventController.isOwner()
				? "AI đã soạn xong \"" + feature.getLabel() + "\". Bạn có thể "
				+ "sửa trực tiếp, rồi chấp nhận hoặc từ chối."
				: "AI đã soạn xong \"" + feature.getLabel() + "\".");
	}

	/**
	 * Khi người dùng nhấn nút AI soạn nháp trong khung hoàn thành: soạn
	 * bản tổng kết và điền vào ô tổng kết để người dùng đọc, sửa.
	 * @author Nhóm event
	 */
	public void actionDraftSummary() {
		AiSuggestion[] draft = new AiSuggestion[1];
		boolean done = false;

		try {
			done = runAction(() -> draft[0] = aiService.generate(
					getCurrentUserId(), eventController.getEventId(),
					AiFeature.SUMMARY, null), null);
		} catch (RuntimeException e) {
			addError("Có lỗi khi gọi AI, hãy thử lại sau ít phút.");
		}
		if (!done) {
			return;
		}
		eventController.setSummaryNote(
				aiService.readResult(draft[0]).getSummary());
		invalidateHistory();
		addInfo("AI đã soạn nháp tổng kết. Hãy đọc lại, chỉnh sửa rồi xác "
				+ "nhận hoàn thành.");
	}

	/**
	 * Khi người dùng nhấn nút Xem ở lịch sử
	 * @author Nhóm event
	 * @param suggestion Gợi ý được chọn
	 */
	public void preViewSuggestion(AiSuggestion suggestion) {
		AiResult result = resultOf(suggestion);

		open(suggestion, AiFeature.fromCode(result.getFeatureCode()), result);
	}

	/**
	 * Khi người dùng nhấn nút Chấp nhận
	 * @author Nhóm event
	 */
	public void actionAccept() {
		int[] applied = new int[1];
		// Chấp nhận đúng bản người dùng đang thấy trên màn hình (đã sửa)
		boolean done = runAction(() -> applied[0] =
				aiService.acceptSuggestion(current.getSuggestionId(),
				getCurrentUserId(), editResult), null);

		if (done) {
			current.setStatus(IConstants.AI_ACCEPTED);
			resultMap.remove(current.getSuggestionId());
			open(current, currentFeature, editResult);
			if (currentFeature != null && currentFeature.isTaskProducer()) {
				addInfo("Đã thêm " + applied[0] + " công việc vào timeline. "
						+ "Hãy phân công người phụ trách.");
			} else if (currentFeature == AiFeature.CLASSIFY) {
				addInfo("Đã gắn nhóm cho " + applied[0] + " công việc.");
			} else {
				addInfo("Đã chấp nhận, bản bạn vừa chỉnh được lưu làm tham khảo.");
			}
			eventController.refreshAll();
		}
		invalidateHistory();
	}

	/**
	 * Khi người dùng nhấn nút Từ chối
	 * @author Nhóm event
	 */
	public void actionReject() {
		boolean done = runAction(() -> aiService.rejectSuggestion(
				current.getSuggestionId(), getCurrentUserId()),
				"Đã từ chối đề xuất.");

		if (done) {
			current.setStatus(IConstants.AI_REJECTED);
		}
		invalidateHistory();
	}

	/**
	 * Khi người dùng nhấn nút Đóng ở khung kết quả
	 * @author Nhóm event
	 */
	public void actionClose() {
		current = null;
		currentResult = null;
		editResult = null;
		currentFeature = null;
	}

	/**
	 * Khi người dùng nhấn Thêm dòng ở khung kết quả: dòng mới nối tiếp dòng
	 * cuối (việc mới bắt đầu khi việc cuối kết thúc, dài một giờ).
	 * @author Nhóm event
	 */
	public void actionAddItem() {
		AiItem item = new AiItem();
		List<AiItem> itemList = editResult.getItemList();
		EventPlan plan = eventController.getEvent();
		LocalDateTime from = itemList.isEmpty() || plan == null ? null
				: itemList.get(itemList.size() - 1).getEndAt();

		if (currentFeature != null && currentFeature.isTaskProducer()
				&& plan != null) {
			item.setStartAt(from == null ? plan.getStartAt() : from);
			item.setEndAt(item.getStartAt().plusHours(1));
		}
		itemList.add(item);
	}

	/**
	 * Khi người dùng nhấn Bỏ dòng ở khung kết quả
	 * @author Nhóm event
	 * @param item Dòng cần bỏ
	 */
	public void actionRemoveItem(AiItem item) {
		editResult.getItemList().remove(item);
	}


	// Methods ---------------------------------------------------

	/**
	 * Tên tác vụ của một gợi ý trong lịch sử
	 * @author Nhóm event
	 * @param suggestion Gợi ý
	 * @return Tên tác vụ
	 */
	public String featureLabel(AiSuggestion suggestion) {
		AiFeature feature = AiFeature.fromCode(
				resultOf(suggestion).getFeatureCode());

		return feature == null ? "Yêu cầu tự do" : feature.getLabel();
	}

	/**
	 * Tên tiếng Việt của trạng thái gợi ý
	 * @author Nhóm event
	 * @param status Trạng thái AiSuggestion.status
	 * @return Tên hiển thị
	 */
	public String statusLabel(String status) {
		if (IConstants.AI_ACCEPTED.equals(status)) {
			return "Đã chấp nhận";
		}
		if (IConstants.AI_REJECTED.equals(status)) {
			return "Đã từ chối";
		}
		return "Chờ quyết định";
	}

	/**
	 * Mốc giờ của một việc so với sự kiện, để người dùng thấy ngay việc
	 * nằm ở giai đoạn nào, ví dụ "Trước sự kiện 2 giờ".
	 * @author Nhóm event
	 * @param item Dòng cần mô tả
	 * @return Chữ mô tả, rỗng nếu dòng chưa có giờ
	 */
	public String relativeLabel(AiItem item) {
		EventPlan plan = eventController.getEvent();
		long before = 0;
		long after = 0;

		if (item == null || item.getStartAt() == null || plan == null) {
			return "";
		}
		before = Duration.between(item.getStartAt(), plan.getStartAt())
				.toMinutes();
		after = Duration.between(plan.getEndAt(), item.getStartAt())
				.toMinutes();
		if (before > 0) {
			return "Trước sự kiện " + duration(before);
		}
		if (after >= 0) {
			return after == 0 ? "Ngay khi kết thúc"
					: "Sau sự kiện " + duration(after);
		}
		return before == 0 ? "Đúng giờ bắt đầu" : "Trong sự kiện (+"
				+ duration(-before) + ")";
	}

	/**
	 * Tên người phụ trách theo mã
	 * @author Nhóm event
	 * @param userId Mã người dùng
	 * @return Tên, rỗng nếu chưa phân công
	 */
	public String assigneeName(Integer userId) {
		String name = null;

		loadStaff();
		name = userId == null ? null : assigneeNameMap.get(userId);
		return name == null ? "" : name;
	}

	/**
	 * Tên mức ưu tiên
	 * @author Nhóm event
	 * @param priority Mức từ 1 đến 5
	 * @return Tên hiển thị
	 */
	public String priorityLabel(int priority) {
		if (priority >= 5) {
			return "Rất cao";
		}
		if (priority == 4) {
			return "Cao";
		}
		if (priority == 3) {
			return "Vừa";
		}
		return "Thấp";
	}

	/**
	 * Đánh dấu cần nạp lại lịch sử ở lần hiển thị kế tiếp.
	 * @author Nhóm event
	 */
	public void invalidateHistory() {
		historyLoaded = false;
	}

	/** Mở một đề xuất ở khung kết quả, kèm bản sao để người dùng sửa */
	private void open(AiSuggestion suggestion, AiFeature feature,
			AiResult result) {
		current = suggestion;
		currentFeature = feature;
		currentResult = result;
		editResult = copyOf(result);
	}

	private AiResult copyOf(AiResult source) {
		// Đi qua JSON để có bản sao hoàn toàn độc lập với bản gốc
		return com.antravel.event.service.AiParser.fromJson(
				com.antravel.event.service.AiParser.toJson(source));
	}

	private void loadStaff() {
		String[] roleArray = {IConstants.ROLE_OPERATOR, IConstants.ROLE_GUIDE,
			IConstants.ROLE_ACCOUNTANT};

		if (assigneeList != null) {
			return;
		}
		assigneeList = new ArrayList<UserAccount>();
		for (String role : roleArray) {
			for (UserAccount user : accountService.findUsers(role)) {
				assigneeNameMap.put(user.getUserId(), user.getFullName());
				if (IConstants.USER_ACTIVE.equals(user.getStatus())) {
					assigneeList.add(user);
				}
			}
		}
	}

	private String duration(long minutes) {
		long days = minutes / 1440;
		long hours = minutes % 1440 / 60;
		long rest = minutes % 60;
		StringBuilder text = new StringBuilder();

		if (days > 0) {
			text.append(days).append(" ngày ");
		}
		if (hours > 0) {
			text.append(hours).append(" giờ ");
		}
		if (rest > 0 && days == 0) {
			text.append(rest).append(" phút ");
		}
		return text.toString().trim();
	}

	private AiResult resultOf(AiSuggestion suggestion) {
		AiResult result = resultMap.get(suggestion.getSuggestionId());

		if (result == null) {
			result = aiService.readResult(suggestion);
			resultMap.put(suggestion.getSuggestionId(), result);
		}
		return result;
	}

	private AiCard card(AiFeature feature, String title, String text,
			boolean choice) {
		AiCard card = new AiCard();

		card.code = feature.getCode();
		card.title = title;
		card.text = text;
		card.icon = feature.getIcon();
		card.choice = choice;
		card.focus = feature.getCode().equals(focusCode)
				|| (choice && MODE_TIMELINE.equals(focusCode));
		return card;
	}


	// Getters and Setters ----------------------------------------

	/** @return true nếu đã cấu hình khóa Gemini */
	public boolean isConfigured() {
		return aiService.isConfigured();
	}

	/** @return true nếu người dùng được dùng AI cho sự kiện này */
	public boolean isCanUse() {
		return eventController.getEvent() != null
				&& (eventController.isOwner() || eventController.isReviewer())
				&& !IConstants.EVENT_CANCELLED.equals(
						eventController.getEvent().getStatus());
	}

	/** @return true nếu được chấp nhận hoặc từ chối gợi ý đang xem */
	public boolean isCanDecide() {
		return current != null && eventController.isOwner()
				&& IConstants.AI_DRAFT.equals(current.getStatus());
	}

	/** @return Chữ trên nút chấp nhận, tùy loại kết quả */
	public String getAcceptLabel() {
		if (currentFeature != null && currentFeature.isTaskProducer()) {
			return "Chấp nhận và thêm vào timeline";
		}
		if (currentFeature == AiFeature.CLASSIFY) {
			return "Chấp nhận và gắn nhóm cho công việc";
		}
		return "Chấp nhận (lưu làm tham khảo)";
	}

	/** @return Lời nhắn khi chưa chấp nhận được gợi ý đang xem */
	public String getAcceptNote() {
		if (current == null || !IConstants.AI_DRAFT.equals(
				current.getStatus())) {
			return "";
		}
		if (!eventController.isOwner()) {
			return "Chỉ điều hành phụ trách sự kiện được chấp nhận hoặc từ "
					+ "chối. Bạn vẫn xem được gợi ý để tham khảo.";
		}
		if (currentFeature != null && currentFeature.isTaskProducer()
				&& !(eventController.isApproved()
				|| eventController.isPreparing()
				|| eventController.isRunning())) {
			return "Chỉ chuyển thành công việc được sau khi kế hoạch được "
					+ "duyệt. Bây giờ bạn có thể giữ gợi ý để tham khảo.";
		}
		return "";
	}

	/** @return Chênh lệch giữa tổng AI đề xuất và dự toán hiện tại */
	public BigDecimal getEstimateGap() {
		AiResult shown = getShownResult();

		if (currentFeature == null || shown == null || !shown.isHasAmount()
				|| eventController.getEstimate().signum() <= 0
				|| currentFeature != AiFeature.BUDGET) {
			return null;
		}
		return shown.getTotalAmount()
				.subtract(eventController.getEstimate());
	}

	/** @return true nếu kết quả là bản tổng kết */
	public boolean isSummaryResult() {
		return currentFeature == AiFeature.SUMMARY;
	}

	/** @return true nếu kết quả là nội dung thông báo */
	public boolean isNoticeResult() {
		return currentFeature == AiFeature.NOTICE;
	}

	/** @return Bốn thẻ tác vụ AI của trang */
	public List<AiCard> getCardList() {
		AiFeature mode = AiFeature.fromCode(timelineMode);
		List<AiCard> cardList = new ArrayList<AiCard>();

		cardList.add(card(AiFeature.BUDGET, "Lập kế hoạch và dự toán",
				"Chia ngân sách theo hạng mục từ loại sự kiện, số khách, "
				+ "địa điểm.", false));
		cardList.add(card(AiFeature.QUOTE, "Phân tích báo giá",
				"So sánh báo giá các đối tác và gợi ý lựa chọn hợp lý.",
				false));
		cardList.add(card(mode == null ? AiFeature.TIMELINE : mode,
				"Timeline và checklist",
				"Đề xuất các mốc chương trình hoặc danh sách việc cần "
				+ "chuẩn bị, có nhóm và ưu tiên.", true));
		cardList.add(card(AiFeature.RISK, "Rủi ro và phương án",
				"Nhận diện rủi ro, cách phòng ngừa và phương án tổ chức "
				+ "nên chọn.", false));
		return cardList;
	}

	public List<AiSuggestion> getHistoryList() {
		if (!historyLoaded) {
			historyLoaded = true;
			historyList = eventController.getEventId() == null
					? new ArrayList<AiSuggestion>()
					: aiService.findHistory(eventController.getEventId());
		}
		return historyList;
	}

	public AiSuggestion getCurrent() {
		return current;
	}

	public AiResult getCurrentResult() {
		return currentResult;
	}

	/** @return Bản người dùng đang sửa (null khi chưa mở kết quả) */
	public AiResult getEditResult() {
		return editResult;
	}

	/** @return Bản đang hiển thị: bản đang sửa nếu sửa được, không thì bản gốc */
	public AiResult getShownResult() {
		return isEditable() ? editResult : currentResult;
	}

	/** @return true nếu người dùng sửa trực tiếp được kết quả đang xem */
	public boolean isEditable() {
		return isCanDecide() && editResult != null;
	}

	/** @return true nếu kết quả gốc có phần tóm tắt */
	public boolean isHasSummary() {
		return currentResult != null && currentResult.getSummary() != null
				&& !currentResult.getSummary().isEmpty();
	}

	/** @return true nếu kết quả có các dòng (không phải bản tổng kết) */
	public boolean isItemResult() {
		return currentFeature != AiFeature.SUMMARY;
	}

	/** @return true nếu mỗi dòng là một việc có giờ và người phụ trách */
	public boolean isTaskResult() {
		return currentFeature != null && currentFeature.isTaskProducer();
	}

	/** @return true nếu mỗi dòng có số tiền */
	public boolean isAmountResult() {
		return currentFeature == AiFeature.BUDGET
				|| currentFeature == AiFeature.QUOTE
				|| currentFeature == AiFeature.OPTIONS;
	}

	/** @return true nếu mỗi dòng có mức ưu tiên */
	public boolean isPriorityResult() {
		return currentFeature != null && currentFeature != AiFeature.BUDGET
				&& currentFeature != AiFeature.OPTIONS
				&& currentFeature != AiFeature.NOTICE;
	}

	/** @return true nếu mỗi dòng có nhóm */
	public boolean isGroupResult() {
		return currentFeature == AiFeature.BUDGET
				|| currentFeature == AiFeature.RISK
				|| currentFeature == AiFeature.CLASSIFY || isTaskResult();
	}

	/** @return true nếu người dùng thêm hoặc bỏ dòng được */
	public boolean isCanAddItem() {
		return currentFeature == AiFeature.BUDGET
				|| currentFeature == AiFeature.RISK || isTaskResult();
	}

	/** @return Nhân sự đang hoạt động có thể phân công */
	public List<UserAccount> getAssigneeList() {
		loadStaff();
		return assigneeList;
	}

	public AiFeature getCurrentFeature() {
		return currentFeature;
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}

	public String getTimelineMode() {
		return timelineMode;
	}

	public void setTimelineMode(String timelineMode) {
		this.timelineMode = timelineMode;
	}


	// Nested classes ---------------------------------------------

	/**
	 * Một thẻ tác vụ AI hiển thị trên trang trợ lý.
	 * @author Nhóm event
	 */
	public static class AiCard implements Serializable {

		private static final long serialVersionUID = 1L;

		private String code;
		private String title;
		private String text;
		private String icon;
		private boolean choice;
		private boolean focus;

		public String getCode() {
			return code;
		}

		public String getTitle() {
			return title;
		}

		public String getText() {
			return text;
		}

		public String getIcon() {
			return icon;
		}

		public boolean isChoice() {
			return choice;
		}

		public boolean isFocus() {
			return focus;
		}
	}
}
