//--------------------------- MAIN ---------------------------//
//  Filename	:	AiController.java
//  Purpose		:	Backing bean của tab Trợ lý AI (UI_EV_CNAi.xhtml)
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	16/12/2026
//  Content		:	Cài đặt tab AI: tạo gợi ý, xem, chấp nhận, từ chối, lịch sử
//  ChangedSign	:	@event
package com.antravel.event.controller;

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.entity.AiSuggestion;
import com.antravel.event.service.AiConfig;
import com.antravel.event.service.AiFeature;
import com.antravel.event.service.AiResult;
import com.antravel.event.service.AiService;
import jakarta.ejb.EJB;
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
 * Backing bean: Trợ lý AI của một sự kiện. Mọi kết quả AI chỉ là bản nháp,
 * điều hành phụ trách đọc rồi mới chấp nhận để lưu vào bảng chính.
 * @author Project Team
 */
@Named
@ViewScoped
public class AiController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Chỉ số tab trong EV_XemEvent.xhtml
	private static final int SUMMARY_TAB = 5;
	private static final int AI_TAB = 6;

	// Private variables ---------------------------------------------

	@EJB
	private AiService aiService;

	@Inject
	private EventController eventController;

	private List<AiSuggestion> historyList = new ArrayList<AiSuggestion>();
	private Map<Integer, AiResult> resultMap =
			new HashMap<Integer, AiResult>();
	private AiSuggestion current;
	private AiResult currentResult;
	private AiFeature currentFeature;
	private String note;
	private boolean historyLoaded;


	// Constructors -------------------------------------------------

	public AiController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	/**
	 * Khi người dùng nhấn nút Tạo ở một tác vụ AI (kể cả nút nhanh ở các
	 * tab khác). Xong thì chuyển sang tab Trợ lý AI để xem kết quả.
	 * @author Project Team
	 * @param code Mã tác vụ, ví dụ BUDGET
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
		eventController.setActiveTab(AI_TAB);
		if (!done) {
			return;
		}
		currentFeature = feature;
		currentResult = aiService.readResult(current);
		invalidateHistory();
		addInfo("Gemini (" + AiConfig.modelLabel(current.getModelName())
				+ ") đã soạn xong \"" + feature.getLabel()
				+ "\". Hãy đọc rồi chấp nhận hoặc từ chối.");
	}

	/**
	 * Khi người dùng nhấn nút Xem ở lịch sử
	 * @author Project Team
	 * @param suggestion Đề xuất được chọn
	 */
	public void preViewSuggestion(AiSuggestion suggestion) {
		current = suggestion;
		currentResult = resultOf(suggestion);
		currentFeature = AiFeature.fromCode(currentResult.getFeatureCode());
	}

	/**
	 * Khi người dùng nhấn nút Chấp nhận: timeline và checklist thành công
	 * việc, phân loại thành nhóm ở tên việc, còn lại lưu làm tham khảo.
	 * @author Project Team
	 */
	public void actionAccept() {
		int[] applied = new int[1];
		boolean done = runAction(() -> applied[0] =
				aiService.acceptSuggestion(current.getSuggestionId(),
				getCurrentUserId()), null);

		if (done) {
			current.setStatus(IConstants.AI_ACCEPTED);
			if (currentFeature != null && currentFeature.isTaskProducer()) {
				addInfo("Đã thêm " + applied[0] + " công việc vào timeline. "
						+ "Hãy phân công người phụ trách.");
			} else if (currentFeature == AiFeature.CLASSIFY) {
				addInfo("Đã gắn nhóm cho " + applied[0] + " công việc.");
			} else {
				addInfo("Đã chấp nhận, nội dung được lưu làm tham khảo.");
			}
			eventController.refreshAll();
		}
		invalidateHistory();
	}

	/**
	 * Khi người dùng nhấn nút Từ chối
	 * @author Project Team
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
	 * Chép bản nháp tổng kết của AI sang ô Tổng kết để chỉnh sửa
	 * @author Project Team
	 */
	public void actionUseSummary() {
		eventController.setSummaryNote(currentResult.getSummary());
		eventController.setActiveTab(SUMMARY_TAB);
		addInfo("Đã chép bản nháp vào ô tổng kết. Hãy đọc lại, chỉnh sửa rồi "
				+ "xác nhận hoàn thành.");
	}

	/**
	 * Khi người dùng nhấn nút Đóng kết quả
	 * @author Project Team
	 */
	public void actionClose() {
		current = null;
		currentResult = null;
		currentFeature = null;
	}


	// Methods ---------------------------------------------------

	/**
	 * Tên đẹp của model đầu tiên phụ trách tác vụ
	 * @author Project Team
	 * @param feature Tác vụ AI
	 * @return Ví dụ "Gemini 3.8 Flash"
	 */
	public String primaryModel(AiFeature feature) {
		return AiConfig.modelLabel(AiConfig.getModelList(feature).get(0));
	}

	/**
	 * Tên đẹp của model theo mã
	 * @author Project Team
	 * @param modelId Mã model
	 * @return Tên hiển thị
	 */
	public String modelLabel(String modelId) {
		return AiConfig.modelLabel(modelId);
	}

	/**
	 * Tên tác vụ của một đề xuất trong lịch sử
	 * @author Project Team
	 * @param suggestion Đề xuất
	 * @return Tên tác vụ, "Yêu cầu tự do" nếu không có
	 */
	public String featureLabel(AiSuggestion suggestion) {
		AiFeature feature = AiFeature.fromCode(
				resultOf(suggestion).getFeatureCode());

		return feature == null ? "Yêu cầu tự do" : feature.getLabel();
	}

	/**
	 * Tên tiếng Việt của trạng thái đề xuất
	 * @author Project Team
	 * @param status AiSuggestion.status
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
	 * Mức ưu tiên dạng chữ
	 * @author Project Team
	 * @param priority Từ 1 đến 5
	 * @return Tên mức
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

	/** Đánh dấu cần nạp lại lịch sử ở lần hiển thị kế tiếp */
	public void invalidateHistory() {
		historyLoaded = false;
	}

	private AiResult resultOf(AiSuggestion suggestion) {
		AiResult result = resultMap.get(suggestion.getSuggestionId());

		if (result == null) {
			result = aiService.readResult(suggestion);
			resultMap.put(suggestion.getSuggestionId(), result);
		}
		return result;
	}


	// Getters and Setters ----------------------------------------

	/** @return true nếu máy chủ đã có khóa Gemini API */
	public boolean isConfigured() {
		return aiService.isConfigured();
	}

	/** @return true nếu người dùng được nhờ AI (điều hành phụ trách, quản trị) */
	public boolean isCanUse() {
		return eventController.getEvent() != null
				&& (eventController.isOwner() || eventController.isReviewer())
				&& !IConstants.EVENT_CANCELLED.equals(
						eventController.getEvent().getStatus());
	}

	/** @return true nếu được chấp nhận hoặc từ chối đề xuất đang xem */
	public boolean isCanDecide() {
		return current != null && eventController.isOwner()
				&& IConstants.AI_DRAFT.equals(current.getStatus());
	}

	/** @return true nếu model trả lời là model dự phòng, không phải model chính */
	public boolean isFallbackModel() {
		return current != null && currentFeature != null
				&& !current.getModelName().equals(
						AiConfig.getModelList(currentFeature).get(0));
	}

	/** @return Chữ trên nút Chấp nhận, tùy tác vụ */
	public String getAcceptLabel() {
		if (currentFeature != null && currentFeature.isTaskProducer()) {
			return "Chấp nhận và thêm vào timeline";
		}
		if (currentFeature == AiFeature.CLASSIFY) {
			return "Chấp nhận và gắn nhóm cho công việc";
		}
		return "Chấp nhận (lưu làm tham khảo)";
	}

	/** @return Lưu ý khi chưa thể chấp nhận đề xuất đang xem, rỗng nếu không có */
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

	/** @return Dự toán AI trừ dự toán hiện tại; null nếu không so được */
	public BigDecimal getEstimateGap() {
		if (currentFeature == null || currentResult == null
				|| !currentResult.isHasAmount()
				|| eventController.getEstimate().signum() <= 0
				|| currentFeature != AiFeature.BUDGET) {
			return null;
		}
		return currentResult.getTotalAmount()
				.subtract(eventController.getEstimate());
	}

	public boolean isSummaryResult() {
		return currentFeature == AiFeature.SUMMARY;
	}

	public boolean isNoticeResult() {
		return currentFeature == AiFeature.NOTICE;
	}

	public List<AiFeature> getFeatureList() {
		return List.of(AiFeature.values());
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

	public AiFeature getCurrentFeature() {
		return currentFeature;
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}
}
