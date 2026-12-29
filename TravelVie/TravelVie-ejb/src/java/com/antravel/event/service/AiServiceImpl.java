//--------------------------- MAIN ---------------------------//
//  Filename	:	AiServiceImpl.java
//  Purpose		:	Cài đặt AiService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	16/12/2026
//  Content		:	Cài đặt AI Gemini: dự toán, timeline, báo giá, checklist...
//  ChangedSign	:	@event

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Việc tạo từ timeline, checklist tự gắn nhóm vào tên việc
//				(thay cho tác vụ phân loại riêng)
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.account.service.AccountService;
import com.antravel.catalog.service.PartnerService;
import com.antravel.catalog.service.PlaceService;
import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.AiSuggestion;
import com.antravel.entity.DmPartner;
import com.antravel.entity.DmPlace;
import com.antravel.entity.EventCost;
import com.antravel.entity.EventPlan;
import com.antravel.entity.EventTask;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cài đặt AiService. Gọi Gemini ngoài giao dịch (NOT_SUPPORTED) vì mỗi lần
 * chờ có thể mất vài chục giây; đọc dữ liệu và ghi kết quả đều đi qua các
 * service khác, mỗi nơi một giao dịch ngắn.
 * @author Project Team
 */
@Stateless
public class AiServiceImpl extends AbstractService
		implements AiService {

	private static final int MAX_NOTE_LENGTH = 500;
	private static final int MAX_PROMPT_LENGTH = 2000;
	private static final int MAX_HISTORY = 50;
	private static final int MAX_PER_MINUTE = 6;
	private static final int MAX_TASK_TITLE = 200;

	private final AiGateway gateway = new AiGateway();

	@EJB
	private EventService eventService;

	@EJB
	private EventCostService eventCostService;

	@EJB
	private EventTaskService eventTaskService;

	@EJB
	private IncidentService incidentService;

	@EJB
	private PlaceService placeService;

	@EJB
	private PartnerService partnerService;

	@EJB
	private AccountService accountService;

	@EJB
	private AiRecordService aiRecordService;


	// Methods ---------------------------------------------------

	@Override
	@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
	public AiSuggestion suggest(Integer userId, Integer eventId,
			String taskType, String prompt) {
		EventPlan plan = null;
		AiFeature feature = null;
		AiGateway.Reply reply = null;
		AiResult result = new AiResult();
		AiSuggestion suggestion = new AiSuggestion();
		String text = prompt == null ? "" : prompt.trim();

		check(!text.isEmpty(), "Hãy nhập yêu cầu gửi AI.");
		check(text.length() <= MAX_PROMPT_LENGTH,
				"Yêu cầu tối đa " + MAX_PROMPT_LENGTH + " ký tự.");
		if (eventId != null) {
			plan = eventService.findEvent(eventId);
		}
		requireUser(userId, plan, false);
		checkRate(userId);
		feature = featureOfTaskType(taskType);
		reply = gateway.generate(AiConfig.getModelList(feature),
				AiPrompt.systemText() + " Với yêu cầu tự do này, trả lời "
				+ "tự nhiên trong trường summary, items để rỗng.",
				text, false);
		result.setFeatureCode("FREE");
		result.setSummary(reply.getText().length() > 6000
				? reply.getText().substring(0, 6000) : reply.getText());
		suggestion.setUserId(userId);
		suggestion.setEventId(eventId);
		suggestion.setTaskType(feature.getTaskType());
		suggestion.setModelName(reply.getModelId());
		suggestion.setPrompt(text);
		suggestion.setResponse(AiParser.toJson(result));
		suggestion.setStatus(IConstants.AI_DRAFT);
		return aiRecordService.save(suggestion);
	}

	@Override
	@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
	public AiSuggestion generate(Integer userId, Integer eventId,
			AiFeature feature, String note) {
		EventPlan plan = null;
		AiPrompt.Context context = null;
		AiGateway.Reply reply = null;
		AiResult result = null;
		AiSuggestion suggestion = new AiSuggestion();
		String prompt = null;
		String noteText = note == null ? "" : note.trim();

		check(feature != null, "Hãy chọn tác vụ AI.");
		check(noteText.length() <= MAX_NOTE_LENGTH,
				"Ghi chú cho AI tối đa " + MAX_NOTE_LENGTH + " ký tự.");
		plan = eventService.findEvent(eventId);
		check(!IConstants.EVENT_CANCELLED.equals(plan.getStatus()),
				"Sự kiện đã hủy, không dùng AI được nữa.");
		requireUser(userId, plan, false);
		checkRate(userId);
		context = buildContext(plan, noteText);
		checkReady(feature, plan, context);
		prompt = AiPrompt.build(feature, context);
		reply = gateway.generate(AiConfig.getModelList(feature),
				AiPrompt.systemText(), prompt, true);
		result = AiParser.normalize(reply.getText(), feature,
				plan.getStartAt(), plan.getEndAt(), assigneeIdMap(context));
		suggestion.setUserId(userId);
		suggestion.setEventId(eventId);
		suggestion.setTaskType(feature.getTaskType());
		suggestion.setModelName(reply.getModelId());
		suggestion.setPrompt(prompt);
		suggestion.setResponse(AiParser.toJson(result));
		suggestion.setStatus(IConstants.AI_DRAFT);
		return aiRecordService.save(suggestion);
	}

	@Override
	public int acceptSuggestion(Integer suggestionId, Integer userId) {
		return acceptSuggestion(suggestionId, userId, null);
	}

	@Override
	public int acceptSuggestion(Integer suggestionId, Integer userId,
			AiResult edited) {
		AiSuggestion suggestion = requireSuggestion(suggestionId);
		EventPlan plan = suggestion.getEventId() == null ? null
				: eventService.findEvent(suggestion.getEventId());
		AiResult result = null;
		AiFeature feature = null;
		int applied = 0;

		check(IConstants.AI_DRAFT.equals(suggestion.getStatus()),
				"Đề xuất này đã được xử lý.");
		requireUser(userId, plan, true);
		result = AiParser.fromJson(suggestion.getResponse());
		feature = AiFeature.fromCode(result.getFeatureCode());
		if (edited != null) {
			// Lưu đúng bản người dùng đã chấp nhận, không phải bản gốc của AI
			result = AiParser.sanitize(edited, feature,
					plan == null ? null : plan.getStartAt(),
					plan == null ? null : plan.getEndAt());
			result.setFeatureCode(AiParser.fromJson(suggestion.getResponse())
					.getFeatureCode());
			suggestion.setResponse(AiParser.toJson(result));
		}
		applied = applyResult(feature, plan, result, userId);
		suggestion.setStatus(IConstants.AI_ACCEPTED);
		return applied;
	}

	@Override
	public void rejectSuggestion(Integer suggestionId, Integer userId) {
		AiSuggestion suggestion = requireSuggestion(suggestionId);
		EventPlan plan = suggestion.getEventId() == null ? null
				: eventService.findEvent(suggestion.getEventId());

		check(IConstants.AI_DRAFT.equals(suggestion.getStatus()),
				"Đề xuất này đã được xử lý.");
		requireUser(userId, plan, true);
		suggestion.setStatus(IConstants.AI_REJECTED);
	}

	@Override
	public List<AiSuggestion> findHistory(Integer eventId) {
		return em.createQuery("SELECT a FROM AiSuggestion a "
				+ "WHERE a.eventId = :eventId "
				+ "ORDER BY a.createdAt DESC, a.suggestionId DESC",
				AiSuggestion.class)
				.setParameter("eventId", eventId)
				.setMaxResults(MAX_HISTORY).getResultList();
	}

	@Override
	public AiResult readResult(AiSuggestion suggestion) {
		check(suggestion != null, "Thiếu đề xuất.");
		return AiParser.fromJson(suggestion.getResponse());
	}

	@Override
	public boolean isConfigured() {
		return AiConfig.isConfigured();
	}


	// Private methods -------------------------------------------

	private AiSuggestion requireSuggestion(Integer suggestionId) {
		check(suggestionId != null, "Thiếu mã đề xuất.");
		return require(AiSuggestion.class, suggestionId,
				"Không tìm thấy đề xuất.");
	}

	/**
	 * Người dùng phải là nhân viên đang hoạt động: điều hành phụ trách sự
	 * kiện, hoặc quản trị viên (chỉ để xem gợi ý, không chấp nhận).
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param plan Sự kiện (null nếu đề xuất không gắn sự kiện)
	 * @param ownerOnly true nếu chỉ điều hành phụ trách được làm
	 */
	private void requireUser(Integer userId, EventPlan plan,
			boolean ownerOnly) {
		UserAccount user = null;
		boolean owner = false;
		boolean admin = false;

		check(userId != null, "Thiếu người dùng.");
		user = accountService.findUser(userId);
		check(user != null && IConstants.USER_ACTIVE.equals(user.getStatus()),
				"Tài khoản không còn hoạt động.");
		owner = IConstants.ROLE_OPERATOR.equals(user.getRoleName())
				&& (plan == null || userId.equals(plan.getOperatorId()));
		admin = IConstants.ROLE_ADMIN.equals(user.getRoleName());
		check(owner || (admin && !ownerOnly),
				"Chỉ điều hành phụ trách sự kiện được dùng và chấp nhận "
				+ "đề xuất AI.");
	}

	private void checkRate(Integer userId) {
		check(aiRecordService.countRecent(userId,
				LocalDateTime.now().minusMinutes(1)) < MAX_PER_MINUTE,
				"Bạn gọi AI quá nhanh, hãy đợi một phút rồi thử lại.");
	}

	private AiFeature featureOfTaskType(String taskType) {
		if (IConstants.AI_TASK_PLANNING.equals(taskType)) {
			return AiFeature.BUDGET;
		}
		if (IConstants.AI_TASK_CHECKLIST.equals(taskType)) {
			return AiFeature.CHECKLIST;
		}
		if (IConstants.AI_TASK_RISK.equals(taskType)) {
			return AiFeature.RISK;
		}
		check(IConstants.AI_TASK_SIMPLE.equals(taskType),
				"Nhóm tác vụ AI không hợp lệ.");
		return AiFeature.SUMMARY;
	}

	/** Điều kiện dữ liệu tối thiểu để AI có gì mà làm */
	private void checkReady(AiFeature feature, EventPlan plan,
			AiPrompt.Context context) {
		boolean hasQuote = false;

		switch (feature) {
		case QUOTE:
			for (EventCost cost : context.getCostListForCheck()) {
				hasQuote = hasQuote || !isRejected(cost);
			}
			check(hasQuote, "Chưa có báo giá nào để phân tích, hãy nhập báo "
					+ "giá của đối tác trước.");
			break;
		case CLASSIFY:
			check(!context.getTaskListForCheck().isEmpty(),
					"Chưa có công việc nào để phân loại.");
			break;
		case SUMMARY:
			check(IConstants.EVENT_PREPARING.equals(plan.getStatus())
					|| IConstants.EVENT_RUNNING.equals(plan.getStatus())
					|| IConstants.EVENT_COMPLETED.equals(plan.getStatus()),
					"Chỉ soạn tổng kết khi sự kiện đã vào giai đoạn chuẩn "
					+ "bị.");
			break;
		default:
			break;
		}
	}

	private String roleLabel(String role) {
		if (IConstants.ROLE_GUIDE.equals(role)) {
			return "hướng dẫn viên";
		}
		if (IConstants.ROLE_ACCOUNTANT.equals(role)) {
			return "kế toán";
		}
		return "điều hành";
	}

	/**
	 * Mã người dùng theo tên viết thường để đổi tên AI chọn thành người phụ
	 * trách. Tên trùng nhau thì bỏ qua để không phân công nhầm người.
	 * @author Project Team
	 * @param context Dữ liệu sự kiện đã nạp
	 * @return Bản đồ tên viết thường sang mã người dùng
	 */
	private Map<String, Integer> assigneeIdMap(AiPrompt.Context context) {
		Map<String, Integer> idMap = new HashMap<String, Integer>();
		Set<String> duplicateSet = new HashSet<String>();

		for (Integer userId : context.getStaffRoleMap().keySet()) {
			String name = context.getStaffNameMap().get(userId);
			String key = name == null ? "" : name.trim().toLowerCase();

			if (key.isEmpty()) {
				continue;
			}
			if (idMap.containsKey(key)) {
				duplicateSet.add(key);
			}
			idMap.put(key, userId);
		}
		for (String key : duplicateSet) {
			idMap.remove(key);
		}
		return idMap;
	}

	private boolean isRejected(EventCost cost) {
		return cost.getNote() != null
				&& cost.getNote().startsWith(EventCostService.PARTNER_REJECTED);
	}

	private AiPrompt.Context buildContext(EventPlan plan, String note) {
		AiPrompt.Context context = new AiPrompt.Context();
		DmPlace place = null;
		Map<Integer, String> partnerMap = new HashMap<Integer, String>();
		Map<Integer, String> staffMap = new HashMap<Integer, String>();
		Map<Integer, String> roleMap =
				new java.util.LinkedHashMap<Integer, String>();

		context.setEvent(plan);
		context.setUserNote(note);
		if (plan.getPlaceId() != null) {
			place = placeService.find(plan.getPlaceId());
			if (place != null) {
				context.setVenueName(place.getPlaceName());
				context.setVenueCapacity(place.getCapacity());
			}
		}
		for (DmPartner partner : partnerService.findAll(true)) {
			partnerMap.put(partner.getPartnerId(), partner.getPartnerName());
		}
		for (String role : new String[] {IConstants.ROLE_OPERATOR,
				IConstants.ROLE_GUIDE, IConstants.ROLE_ACCOUNTANT}) {
			for (UserAccount user : accountService.findUsers(role)) {
				staffMap.put(user.getUserId(), user.getFullName());
				if (IConstants.USER_ACTIVE.equals(user.getStatus())) {
					roleMap.put(user.getUserId(), roleLabel(role));
				}
			}
		}
		context.setPartnerNameMap(partnerMap);
		context.setStaffNameMap(staffMap);
		context.setStaffRoleMap(roleMap);
		context.setCostList(eventCostService.findCosts(plan.getEventId()));
		context.setTaskList(eventTaskService.findTasks(plan.getEventId()));
		context.setIncidentList(incidentService
				.findIncidents(plan.getEventId()));
		context.setEstimate(eventCostService
				.estimateBudget(plan.getEventId()));
		context.setCommittedCost(eventCostService
				.committedCost(plan.getEventId()));
		return context;
	}

	/**
	 * Áp dụng đề xuất đã chấp nhận vào bảng chính.
	 * @author Project Team
	 * @param feature Tác vụ AI của đề xuất (null nếu là yêu cầu tự do)
	 * @param plan Sự kiện
	 * @param result Kết quả đã chuẩn hóa
	 * @return Số công việc tạo mới hoặc cập nhật
	 */
	private int applyResult(AiFeature feature, EventPlan plan,
			AiResult result, Integer userId) {
		if (feature == null || plan == null) {
			return 0;
		}
		if (feature.isTaskProducer()) {
			return createTasks(plan, result, userId);
		}
		if (feature == AiFeature.CLASSIFY) {
			return classifyTasks(plan, result, userId);
		}
		return 0;
	}

	private int createTasks(EventPlan plan, AiResult result,
			Integer userId) {
		Set<String> titleSet = new HashSet<String>();
		int created = 0;

		check(IConstants.EVENT_APPROVED.equals(plan.getStatus())
				|| IConstants.EVENT_PREPARING.equals(plan.getStatus())
				|| IConstants.EVENT_RUNNING.equals(plan.getStatus()),
				"Chỉ chuyển thành công việc sau khi kế hoạch được duyệt. "
				+ "Bây giờ bạn vẫn xem được gợi ý để tham khảo.");
		for (EventTask task : eventTaskService.findTasks(plan.getEventId())) {
			titleSet.add(plainTitle(task.getTitle()));
		}
		for (AiItem item : result.getItemList()) {
			EventTask task = new EventTask();

			if (item.getStartAt() == null || item.getEndAt() == null
					|| !titleSet.add(plainTitle(item.getTitle()))) {
				continue;
			}
			task.setEventId(plan.getEventId());
			task.setTitle(groupedTitle(item));
			task.setStartAt(item.getStartAt());
			task.setEndAt(item.getEndAt());
			task.setAssigneeId(item.getAssigneeId());
			eventTaskService.addTask(task, userId);
			created++;
		}
		check(created > 0, "Các việc này đã có trong timeline.");
		return created;
	}

	/**
	 * Bỏ tiền tố nhóm "[Nhóm] " và chuẩn hóa để so sánh trùng tên.
	 *
	 * @param title tên công việc
	 * @return tên rút gọn, chữ thường
	 */
	private String plainTitle(String title) {
		String text = title == null ? "" : title.trim();
		int close = text.indexOf("] ");

		if (text.startsWith("[") && close > 0) {
			text = text.substring(close + 2);
		}
		return text.trim().toLowerCase();
	}

	/**
	 * Ghép nhóm vào tên việc để timeline hiển thị theo nhóm.
	 *
	 * @param item dòng gợi ý của AI
	 * @return tên việc dạng "[Nhóm] tên", tối đa 200 ký tự
	 */
	private String groupedTitle(AiItem item) {
		String title = item.getTitle();

		if (!item.getGroupName().isEmpty() && !title.startsWith("[")) {
			title = "[" + item.getGroupName() + "] " + title;
		}
		return title.length() > MAX_TASK_TITLE
				? title.substring(0, MAX_TASK_TITLE) : title;
	}

	private int classifyTasks(EventPlan plan, AiResult result,
			Integer userId) {
		Map<String, String> groupMap = new HashMap<String, String>();
		int changed = 0;

		for (AiItem item : result.getItemList()) {
			if (!item.getGroupName().isEmpty()) {
				groupMap.put(item.getTitle().trim().toLowerCase(),
						item.getGroupName());
			}
		}
		for (EventTask task : eventTaskService.findTasks(plan.getEventId())) {
			String group = groupMap.get(task.getTitle().trim().toLowerCase());
			EventTask update = new EventTask();
			String title = null;

			if (group == null || task.getTitle().startsWith("[")
					|| IConstants.TASK_DONE.equals(task.getStatus())) {
				continue;
			}
			title = "[" + group + "] " + task.getTitle();
			update.setTaskId(task.getTaskId());
			update.setEventId(task.getEventId());
			update.setTitle(title.length() > MAX_TASK_TITLE
					? title.substring(0, MAX_TASK_TITLE) : title);
			update.setStartAt(task.getStartAt());
			update.setEndAt(task.getEndAt());
			update.setAssigneeId(task.getAssigneeId());
			eventTaskService.addTask(update, userId);
			changed++;
		}
		check(changed > 0, "Không có công việc nào cần gắn nhóm thêm.");
		return changed;
	}
}
