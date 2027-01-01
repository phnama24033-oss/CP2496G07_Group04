//--------------------------- MAIN ---------------------------//
//  Filename	:	EventServiceImpl.java
//  Purpose		:	Cai dat EventService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	14/12/2026
//  Content		:	Cài đặt quy trình tổ chức sự kiện
//  ChangedSign	:	@event

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Gom các điều kiện chuyển bước vào buildReadiness để
//				giao diện và service dùng chung một luật; thêm xem sự
//				kiện theo vai trò
//  ChangedSign	:	@event
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	26/12/2026
//  Content		:	Gửi thông báo khi sự kiện thay đổi trạng thái
//  ChangedSign	:	@webpush
package com.antravel.event.service;

import com.antravel.account.service.AccountService;
import com.antravel.catalog.service.PlaceService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.content.service.ReviewService;
import com.antravel.entity.DmPartner;
import com.antravel.entity.DmPlace;
import com.antravel.entity.EventCost;
import com.antravel.entity.EventPlan;
import com.antravel.entity.EventTask;
import com.antravel.entity.UserAccount;
import com.antravel.support.service.NoticeService;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;


/**
 * Cài đặt EventService. Luồng trạng thái: DRAFT -> PENDING -> APPROVED
 * (hoặc REJECTED, sửa rồi gửi lại) -> PREPARING -> RUNNING -> COMPLETED.
 * Có thể hủy (CANCELLED) khi chưa hoàn thành.
 * @author Project Team
 */
@Stateless
public class EventServiceImpl extends AbstractEventService
		implements EventService {

	private static final int MAX_TEXT_LENGTH = 500;
	private static final int MAX_CANCEL_LENGTH = 400;
	private static final BigDecimal MAX_DATABASE_AMOUNT =
			new BigDecimal("9999999999999999.99");

	// Kế toán xem sự kiện đã qua duyệt, kể cả sự kiện đã hủy
	private static final List<String> ACCOUNTANT_STATUS_LIST = List.of(
			IConstants.EVENT_APPROVED, IConstants.EVENT_PREPARING,
			IConstants.EVENT_RUNNING, IConstants.EVENT_COMPLETED,
			IConstants.EVENT_CANCELLED);

	@EJB
	private PlaceService placeService;

	@EJB
	private AccountService accountService;

	@EJB
	private EventCostService eventCostService;

	@EJB
	private EventTaskService eventTaskService;

	@EJB
	private IncidentService incidentService;

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Nhắc khách đại diện đánh giá sau sự kiện.
	@EJB
	private ReviewService reviewService;

	// @webpush
	@EJB
	private NoticeService noticeService;


	// Methods ---------------------------------------------------

	@Override
	public EventPlan createEvent(EventPlan plan) {
		EventPlan newPlan = new EventPlan();
		UserAccount creator = null;

		check(plan != null, "Thiếu thông tin sự kiện.");
		check(plan.getOperatorId() != null, "Thiếu nhân viên điều hành.");
		creator = accountService.findUser(plan.getOperatorId());
		check(creator != null
				&& IConstants.ROLE_OPERATOR.equals(creator.getRoleName()),
				"Chỉ nhân viên điều hành được tạo sự kiện.");
		copyBasicInfo(plan, newPlan);
		newPlan.setOperatorId(plan.getOperatorId());
		newPlan.setStatus(IConstants.EVENT_DRAFT);
		em.persist(newPlan);
		// Cần mã sự kiện để ghi lịch sử
		em.flush();
		logEvent(plan.getOperatorId(), newPlan.getEventId(),
				IConstants.ACTION_INSERT, "CREATE", newPlan.getEventName(), null);
		return newPlan;
	}

	@Override
	public EventPlan updateEvent(EventPlan plan, Integer actorId) {
		EventPlan current = null;
		String oldName = null;
		String oldType = null;
		LocalDateTime oldStart = null;
		LocalDateTime oldEnd = null;
		Integer oldGuest = null;
		List<String> changedList = new ArrayList<String>();
		boolean termsChanged = false;

		check(plan != null, "Thiếu thông tin sự kiện.");
		current = requireEventForUpdate(plan.getEventId());
		requireOperator(current, actorId,
				"Chỉ điều hành phụ trách được sửa sự kiện.");
		checkStatus(current, PLANNING_STATUS_LIST,
				"Chỉ sửa được sự kiện đang soạn hoặc bị từ chối.");
		oldName = current.getEventName();
		oldType = current.getEventType();
		oldStart = current.getStartAt();
		oldEnd = current.getEndAt();
		oldGuest = current.getGuestCount();
		copyBasicInfo(plan, current);
		if (!java.util.Objects.equals(oldName, current.getEventName())) {
			changedList.add("tên");
		}
		if (!java.util.Objects.equals(oldType, current.getEventType())) {
			changedList.add("loại");
		}
		if (!oldStart.equals(current.getStartAt())
				|| !oldEnd.equals(current.getEndAt())) {
			changedList.add("thời gian");
		}
		if (!oldGuest.equals(current.getGuestCount())) {
			changedList.add("số khách");
		}
		termsChanged = !java.util.Objects.equals(oldType,
				current.getEventType())
				|| !oldStart.equals(current.getStartAt())
				|| !oldEnd.equals(current.getEndAt())
				|| !oldGuest.equals(current.getGuestCount());
		if (current.getPlaceId() != null
				&& (!oldStart.equals(current.getStartAt())
				|| !oldEnd.equals(current.getEndAt())
				|| !oldGuest.equals(current.getGuestCount()))
				&& !isVenueUsable(current)) {
			releaseVenue(current);
			changedList.add("địa điểm bị gỡ vì không còn phù hợp");
		}
		if (termsChanged) {
			resetPartnerConfirmations(current, actorId,
					"thay đổi loại, thời gian hoặc số khách");
		}
		if (!changedList.isEmpty()) {
			logEvent(actorId, current.getEventId(), IConstants.ACTION_UPDATE,
					"UPDATE_INFO", "Đã sửa: " + String.join(", ", changedList),
					null);
		}
		return current;
	}

	@Override
	public void deleteEvent(Integer eventId, Integer operatorId) {
		EventPlan plan = requireEventForUpdate(eventId);

		check(operatorId != null && operatorId.equals(plan.getOperatorId()),
				"Chỉ nhân viên điều hành của sự kiện được xóa.");
		checkStatus(plan, List.of(IConstants.EVENT_DRAFT,
				IConstants.EVENT_PENDING, IConstants.EVENT_REJECTED),
				"Chỉ xóa được sự kiện chưa được duyệt.");
		// Công nợ, thu chi đã gắn vào sự kiện thì không được xóa mất dấu
		check(countFinanceLinks(eventId) == 0,
				"Sự kiện đã có công nợ hoặc phiếu thu chi gắn kèm, không xóa "
				+ "được. Hãy hủy sự kiện nếu không tổ chức nữa.");
		logEvent(operatorId, eventId, IConstants.ACTION_DELETE, "DELETE",
				plan.getEventName() + " (" + plan.getStatus() + ")", null);
		em.createQuery("DELETE FROM EventCost c WHERE c.eventId = :id")
				.setParameter("id", eventId).executeUpdate();
		em.createQuery("DELETE FROM EventTask t WHERE t.eventId = :id")
				.setParameter("id", eventId).executeUpdate();
		em.createQuery("DELETE FROM EventIncident i WHERE i.eventId = :id")
				.setParameter("id", eventId).executeUpdate();
		// Đề xuất AI chỉ gỡ liên kết, vẫn giữ lại
		em.createQuery("UPDATE AiSuggestion a SET a.eventId = NULL "
				+ "WHERE a.eventId = :id")
				.setParameter("id", eventId).executeUpdate();
		em.remove(plan);
	}

	@Override
	public boolean checkVenueFree(Integer placeId, LocalDateTime fromTime,
			LocalDateTime toTime) {
		DmPlace place = null;

		check(placeId != null, "Hãy chọn địa điểm.");
		check(fromTime != null && toTime != null && toTime.isAfter(fromTime),
				"Khoảng thời gian không hợp lệ.");
		place = placeService.find(placeId);
		if (place == null || Boolean.TRUE.equals(place.getIsHidden())) {
			return false;
		}
		return countVenueConflicts(placeId, fromTime, toTime, null) == 0;
	}

	@Override
	public List<LocalDate> findBusyVenueDates(Integer actorId,
			Integer placeId, LocalDate fromDate, LocalDate toDate,
			Integer excludeEventId) {
		UserAccount actor = actorId == null ? null
				: em.find(UserAccount.class, actorId);
		StringBuilder jpql = new StringBuilder(
				"SELECT e.startAt, e.endAt FROM EventPlan e "
				+ "WHERE e.placeId = :placeId "
				+ "AND e.status IN :statusList "
				+ "AND e.startAt < :toTime AND e.endAt > :fromTime");
		List<Object[]> reservationList = null;
		Set<LocalDate> busyDateSet = new LinkedHashSet<LocalDate>();

		check(actor != null && IConstants.USER_ACTIVE.equals(actor.getStatus())
				&& (IConstants.ROLE_ADMIN.equals(actor.getRoleName())
				|| IConstants.ROLE_OPERATOR.equals(actor.getRoleName())),
				"Chỉ quản trị viên hoặc điều hành được xem lịch địa điểm.");
		check(placeId != null && fromDate != null && toDate != null
				&& toDate.isAfter(fromDate),
				"Khoảng ngày xem lịch địa điểm không hợp lệ.");
		if (excludeEventId != null) {
			jpql.append(" AND e.eventId <> :excludeEventId");
		}
		jpql.append(" ORDER BY e.startAt");
		jakarta.persistence.TypedQuery<Object[]> query = em.createQuery(
				jpql.toString(), Object[].class)
				.setParameter("placeId", placeId)
				.setParameter("statusList", HOLDING_STATUS_LIST)
				.setParameter("fromTime", fromDate.atStartOfDay())
				.setParameter("toTime", toDate.atStartOfDay());
		if (excludeEventId != null) {
			query.setParameter("excludeEventId", excludeEventId);
		}
		reservationList = query.getResultList();
		for (Object[] reservation : reservationList) {
			LocalDateTime startAt = (LocalDateTime) reservation[0];
			LocalDateTime endAt = (LocalDateTime) reservation[1];
			LocalDate day = startAt.toLocalDate();
			LocalDate lastOccupiedDay = endAt.minusNanos(1).toLocalDate();

			while (!day.isAfter(lastOccupiedDay)) {
				if (!day.isBefore(fromDate) && day.isBefore(toDate)) {
					busyDateSet.add(day);
				}
				day = day.plusDays(1);
			}
		}
		return new ArrayList<LocalDate>(busyDateSet);
	}

	@Override
	public void chooseVenue(Integer eventId, Integer placeId,
			Integer actorId) {
		EventPlan plan = requireEventForUpdate(eventId);
		DmPlace place = null;
		boolean venueChanged = false;

		requireOperator(plan, actorId,
				"Chỉ điều hành phụ trách được chọn địa điểm.");
		checkStatus(plan, PLANNING_STATUS_LIST,
				"Chỉ chọn địa điểm khi đang soạn kế hoạch.");
		check(placeId != null, "Hãy chọn địa điểm.");
		place = placeService.find(placeId);
		check(place != null && !Boolean.TRUE.equals(place.getIsHidden()),
				"Địa điểm không còn trong danh mục.");
		check(place.getCapacity() == null
				|| place.getCapacity() >= plan.getGuestCount(),
				"Địa điểm chỉ chứa tối đa " + place.getCapacity()
				+ " khách, không đủ cho " + plan.getGuestCount() + " khách.");
		// Khóa địa điểm rồi mới kiểm tra, tránh hai sự kiện cùng giữ một chỗ
		lockPlace(placeId);
		check(countVenueConflicts(placeId, plan.getStartAt(),
				plan.getEndAt(), plan.getEventId()) == 0,
				"Địa điểm đã có sự kiện khác trong khoảng thời gian này.");
		venueChanged = !java.util.Objects.equals(plan.getPlaceId(), placeId);
		if (plan.getPlaceId() != null && !plan.getPlaceId().equals(placeId)) {
			releaseVenue(plan);
		}
		plan.setPlaceId(placeId);
		if (venueChanged) {
			resetPartnerConfirmations(plan, actorId, "thay đổi địa điểm");
		}
		logEvent(actorId, eventId, IConstants.ACTION_UPDATE, "CHOOSE_VENUE",
				place.getPlaceName(), null);
	}

	@Override
	public void submitPlan(Integer eventId, Integer operatorId) {
		EventPlan plan = requireEventForUpdate(eventId);
		BigDecimal estimate = null;

		check(operatorId != null && operatorId.equals(plan.getOperatorId()),
				"Chỉ nhân viên điều hành của sự kiện được gửi duyệt.");
		checkStatus(plan, PLANNING_STATUS_LIST,
				"Kế hoạch này đã được gửi duyệt.");
		// Khóa địa điểm trước khi kiểm tra trùng lịch ở requireReady
		lockPlace(plan.getPlaceId());
		requireReady(plan);
		// Ngân sách đề nghị duyệt chính là dự toán hiện tại
		estimate = eventCostService.estimateBudget(eventId);
		check(estimate.compareTo(MAX_DATABASE_AMOUNT) <= 0,
				"Tổng dự toán vượt giới hạn DECIMAL(18,2) của hệ thống.");
		plan.setBudgetLimit(estimate);
		plan.setStatus(IConstants.EVENT_PENDING);
		plan.setReviewerId(null);
		plan.setReviewNote(null);
		logEvent(operatorId, eventId, IConstants.ACTION_UPDATE, "SUBMIT",
				"Dự toán " + money(estimate), null);
	}

	@Override
	public void withdrawPlan(Integer eventId, Integer actorId) {
		EventPlan plan = requireEventForUpdate(eventId);

		requireOperator(plan, actorId,
				"Chỉ điều hành phụ trách được thu hồi kế hoạch.");
		checkStatus(plan, List.of(IConstants.EVENT_PENDING),
				"Chỉ thu hồi được kế hoạch đang chờ duyệt.");
		plan.setStatus(IConstants.EVENT_DRAFT);
		plan.setReviewerId(null);
		plan.setReviewNote("Điều hành đã thu hồi kế hoạch để chỉnh sửa.");
		logEvent(actorId, eventId, IConstants.ACTION_UPDATE, "WITHDRAW", "",
				null);
	}

	@Override
	public void reviewPlan(Integer eventId, Integer reviewerId,
			boolean approved, String note) {
		EventPlan plan = requireEventForUpdate(eventId);
		UserAccount reviewer = null;
		String reviewNote = note == null ? "" : note.trim();

		checkStatus(plan, List.of(IConstants.EVENT_PENDING),
				"Kế hoạch này không ở trạng thái chờ duyệt.");
		check(reviewerId != null, "Thiếu người duyệt.");
		reviewer = accountService.findUser(reviewerId);
		check(reviewer != null
				&& IConstants.ROLE_ADMIN.equals(reviewer.getRoleName()),
				"Chỉ quản trị viên được duyệt kế hoạch.");
		check(!reviewerId.equals(plan.getOperatorId()),
				"Người duyệt không được trùng người lập kế hoạch.");
		check(approved || !reviewNote.isEmpty(),
				"Hãy ghi lý do khi từ chối kế hoạch.");
		check(reviewNote.length() <= MAX_TEXT_LENGTH,
				"Ghi chú tối đa " + MAX_TEXT_LENGTH + " ký tự.");
		plan.setReviewerId(reviewerId);
		plan.setReviewNote(reviewNote.isEmpty() ? null : reviewNote);
		plan.setStatus(approved ? IConstants.EVENT_APPROVED
				: IConstants.EVENT_REJECTED);
		logEvent(reviewerId, eventId, IConstants.ACTION_UPDATE,
				approved ? "APPROVE" : "REJECT", reviewNote, null);
		// @webpush
		notifyEventChange(plan, reviewerId, approved
				? "Kế hoạch đã được duyệt" : "Kế hoạch bị từ chối");
	}

	@Override
	public void reopenPlan(Integer eventId, String reason, Integer actorId) {
		EventPlan plan = requireEventForUpdate(eventId);

		requireOperator(plan, actorId,
				"Chỉ điều hành phụ trách được đưa kế hoạch về soạn lại.");
		checkStatus(plan, List.of(IConstants.EVENT_APPROVED),
				"Chỉ đưa về soạn lại được kế hoạch đã duyệt.");
		check(reason != null && !reason.trim().isEmpty(),
				"Hãy ghi lý do quay lại soạn kế hoạch.");
		plan.setCustomerPublishedAt(null);
		reopenForRework(plan, reason.trim(), actorId, "REOPEN");
		resetPartnerConfirmations(plan, actorId,
				"kế hoạch được mở lại để chỉnh sửa");
	}

	@Override
	public void changeStatus(Integer eventId, String status,
			Integer actorId) {
		EventPlan plan = requireEventForUpdate(eventId);

		requireOperator(plan, actorId,
				"Chỉ điều hành phụ trách được chuyển bước sự kiện.");
		check(status != null, "Thiếu trạng thái mới.");
		switch (status) {
		case IConstants.EVENT_PREPARING:
			checkStatus(plan, List.of(IConstants.EVENT_APPROVED),
					"Chỉ chuyển sang chuẩn bị khi kế hoạch đã được duyệt.");
			lockPlace(plan.getPlaceId());
			requireReady(plan);
			break;
		case IConstants.EVENT_RUNNING:
			checkStatus(plan, List.of(IConstants.EVENT_PREPARING),
					"Chỉ bắt đầu tổ chức khi đang chuẩn bị.");
			lockPlace(plan.getPlaceId());
			requireReady(plan);
			break;
		default:
			// Hủy phải đi qua cancelEvent để có lý do
			throw new BusinessException(
					"Không thể chuyển sang trạng thái này.");
		}
		plan.setStatus(status);
		logEvent(actorId, eventId, IConstants.ACTION_UPDATE,
				IConstants.EVENT_PREPARING.equals(status) ? "PREPARE" : "RUN",
				"", null);
		// @webpush
		notifyEventChange(plan, actorId,
				IConstants.EVENT_PREPARING.equals(status)
						? "Sự kiện bắt đầu chuẩn bị" : "Sự kiện đang diễn ra");
	}

	@Override
	public void cancelEvent(Integer eventId, String reason,
			Integer actorId) {
		EventPlan plan = requireEventForUpdate(eventId);
		String text = reason == null ? "" : reason.trim();
		CancelImpact impact = null;
		java.util.Map<String, Object> extra =
				new java.util.LinkedHashMap<String, Object>();

		check(actorId != null && (actorId.equals(plan.getOperatorId())
				|| isAdminUser(actorId)),
				"Chỉ điều hành phụ trách hoặc quản trị viên được hủy sự kiện.");
		check(!IConstants.EVENT_COMPLETED.equals(plan.getStatus())
				&& !IConstants.EVENT_CANCELLED.equals(plan.getStatus()),
				"Sự kiện đã kết thúc, không hủy được.");
		check(!text.isEmpty(), "Hãy ghi lý do hủy sự kiện.");
		check(text.length() <= MAX_CANCEL_LENGTH,
				"Lý do tối đa " + MAX_CANCEL_LENGTH + " ký tự.");
		impact = findCancelImpact(eventId);
		plan.setStatus(IConstants.EVENT_CANCELLED);
		plan.setReviewNote("Đã hủy: " + text);
		extra.put("confirmedCount", impact.getConfirmedCount());
		extra.put("confirmedTotal", impact.getConfirmedTotal().toPlainString());
		logEvent(actorId, eventId, IConstants.ACTION_UPDATE, "CANCEL", text,
				extra);
		// @webpush
		notifyEventChange(plan, actorId, "Sự kiện đã bị hủy");
	}

	@Override
	public CancelImpact findCancelImpact(Integer eventId) {
		CancelImpact impact = new CancelImpact();
		DmPartner partner = null;

		for (EventCost cost : eventCostService.findCosts(eventId)) {
			if (!Boolean.TRUE.equals(cost.getIsSelected())
					|| cost.getConfirmedAt() == null) {
				continue;
			}
			partner = cost.getPartnerId() == null ? null
					: em.find(DmPartner.class, cost.getPartnerId());
			impact.add(cost.getItemName() + (partner == null ? ""
					: " - " + partner.getPartnerName()), cost.getAmount());
		}
		return impact;
	}

	@Override
	public void completeEvent(Integer eventId, String summaryNote,
			Integer actorId) {
		EventPlan plan = requireEventForUpdate(eventId);
		String note = summaryNote == null ? "" : summaryNote.trim();

		requireOperator(plan, actorId,
				"Chỉ điều hành phụ trách được xác nhận hoàn thành.");
		checkStatus(plan, List.of(IConstants.EVENT_RUNNING),
				"Chỉ xác nhận hoàn thành khi sự kiện đang tổ chức.");
		check(!note.isEmpty(), "Hãy nhập nội dung tổng kết và đánh giá.");
		requireReady(plan);
		plan.setSummaryNote(note);
		plan.setStatus(IConstants.EVENT_COMPLETED);
		logEvent(actorId, eventId, IConstants.ACTION_UPDATE, "COMPLETE", "",
				null);
		if (plan.getCustomerPublishedAt() != null) {
			reviewService.remindEventReview(eventId, actorId);
		}
	}

	@Override
	public List<EventHistoryRow> findHistory(Integer eventId) {
		List<EventHistoryRow> rowList = new ArrayList<EventHistoryRow>();
		java.util.Map<Integer, String> nameMap =
				new java.util.HashMap<Integer, String>();
		java.util.Map<String, Object> data = null;
		String action = null;
		UserAccount user = null;

		requireEvent(eventId);
		for (com.antravel.entity.AuditLog log : auditService.findLogsByRecord(
				AUDIT_MODULE, String.valueOf(eventId))) {
			if (!nameMap.containsKey(log.getUserId())) {
				user = accountService.findUser(log.getUserId());
				nameMap.put(log.getUserId(), user == null ? "Không rõ"
						: user.getFullName());
			}
			data = parseLog(log.getNewData());
			action = AiJson.text(data, "action");
			rowList.add(new EventHistoryRow(log.getCreatedAt(),
					nameMap.get(log.getUserId()), actionLabel(action),
					AiJson.text(data, "detail")));
		}
		return rowList;
	}

	@Override
	public List<ReadinessItem> findReadiness(Integer eventId) {
		return buildReadiness(requireEvent(eventId));
	}

	@Override
	public List<EventPlan> findEvents(Integer operatorId) {
		if (operatorId == null) {
			return em.createQuery("SELECT e FROM EventPlan e "
					+ "ORDER BY e.startAt DESC, e.eventId DESC",
					EventPlan.class).getResultList();
		}
		return em.createQuery("SELECT e FROM EventPlan e "
				+ "WHERE e.operatorId = :operatorId "
				+ "ORDER BY e.startAt DESC, e.eventId DESC",
				EventPlan.class)
				.setParameter("operatorId", operatorId).getResultList();
	}

	@Override
	public List<EventPlan> findEventsFor(Integer userId, String roleName) {
		if (userId == null || roleName == null) {
			return new ArrayList<EventPlan>();
		}
		switch (roleName) {
		case IConstants.ROLE_ADMIN:
			return findEvents(null);
		case IConstants.ROLE_OPERATOR:
			return findEvents(userId);
		case IConstants.ROLE_ACCOUNTANT:
			return em.createQuery("SELECT e FROM EventPlan e "
					+ "WHERE e.status IN :statusList "
					+ "ORDER BY e.startAt DESC, e.eventId DESC",
					EventPlan.class)
					.setParameter("statusList", ACCOUNTANT_STATUS_LIST)
					.getResultList();
		case IConstants.ROLE_GUIDE:
			return em.createQuery("SELECT e FROM EventPlan e WHERE e.eventId "
					+ "IN (SELECT t.eventId FROM EventTask t "
					+ "WHERE t.assigneeId = :userId) "
					+ "ORDER BY e.startAt DESC, e.eventId DESC",
					EventPlan.class)
					.setParameter("userId", userId).getResultList();
		default:
			return new ArrayList<EventPlan>();
		}
	}

	@Override
	public boolean isVisibleTo(EventPlan plan, Integer userId,
			String roleName) {
		if (plan == null || userId == null || roleName == null) {
			return false;
		}
		switch (roleName) {
		case IConstants.ROLE_ADMIN:
			return true;
		case IConstants.ROLE_OPERATOR:
			return userId.equals(plan.getOperatorId());
		case IConstants.ROLE_ACCOUNTANT:
			return ACCOUNTANT_STATUS_LIST.contains(plan.getStatus());
		case IConstants.ROLE_GUIDE:
			return isParticipant(plan, userId);
		default:
			return false;
		}
	}

	@Override
	public EventPlan findEvent(Integer eventId) {
		return requireEvent(eventId);
	}

	@Override
	public List<EventArticleOption> findEventsForArticle(Integer actorId) {
		requireArticleEditor(actorId);
		List<Object[]> rows = em.createQuery(
				"SELECT e.eventId, e.eventName, e.eventType, e.startAt, "
				+ "e.status FROM EventPlan e "
				+ "ORDER BY e.eventId DESC",
				Object[].class).getResultList();
		List<EventArticleOption> options =
				new ArrayList<EventArticleOption>();
		for (Object[] row : rows) {
			options.add(new EventArticleOption((Integer) row[0],
					(String) row[1], (String) row[2],
					(LocalDateTime) row[3], (String) row[4]));
		}
		return options;
	}

	@Override
	public EventArticleOption findEventForArticle(Integer eventId,
			Integer actorId) {
		requireArticleEditor(actorId);
		EventPlan event = requireEvent(eventId);
		return new EventArticleOption(event.getEventId(), event.getEventName(),
				event.getEventType(), event.getStartAt(), event.getStatus());
	}

	private void requireArticleEditor(Integer actorId) {
		UserAccount actor = actorId == null
				? null : accountService.findUser(actorId);
		check(actor != null
				&& (IConstants.ROLE_ADMIN.equals(actor.getRoleName())
						|| IConstants.ROLE_OPERATOR.equals(actor.getRoleName())
						|| IConstants.ROLE_GUIDE.equals(actor.getRoleName())),
				"Chỉ điều hành, hướng dẫn viên hoặc quản trị viên được gắn sự kiện vào bài viết.");
	}


	// Private methods -------------------------------------------

	/** Số công nợ và phiếu thu chi đã gắn với sự kiện */
	private long countFinanceLinks(Integer eventId) {
		long debts = em.createQuery("SELECT COUNT(d) FROM PartnerDebt d "
				+ "WHERE d.eventId = :id", Long.class)
				.setParameter("id", eventId).getSingleResult();
		long entries = em.createQuery("SELECT COUNT(c) FROM CashEntry c "
				+ "WHERE c.eventId = :id", Long.class)
				.setParameter("id", eventId).getSingleResult();

		return debts + entries;
	}

	private String money(BigDecimal amount) {
		return String.format(java.util.Locale.US, "%,.0f", amount)
				.replace(',', '.') + " đ";
	}

	private java.util.Map<String, Object> parseLog(String json) {
		try {
			return AiJson.asMap(AiJson.parse(json));
		} catch (RuntimeException e) {
			return new java.util.HashMap<String, Object>();
		}
	}

	private String actionLabel(String action) {
		switch (action) {
		case "CREATE":
			return "Tạo sự kiện";
		case "UPDATE_INFO":
			return "Sửa thông tin";
		case "CHOOSE_VENUE":
			return "Chọn địa điểm";
		case "SUBMIT":
			return "Gửi duyệt";
		case "WITHDRAW":
			return "Thu hồi về soạn";
		case "APPROVE":
			return "Chấp thuận kế hoạch";
		case "REJECT":
			return "Từ chối kế hoạch";
		case "REOPEN":
			return "Quay lại soạn kế hoạch";
		case "PARTNER_CONFIRM":
			return "Ghi nhận đối tác xác nhận";
		case "PARTNER_REJECT":
			return "Đối tác từ chối";
		case "CONFIRM_RESET":
			return "Hủy xác nhận đối tác";
		case "PARTNER_REJECT_REOPEN":
			return "Đối tác từ chối, về soạn lại";
		case "PREPARE":
			return "Bắt đầu chuẩn bị";
		case "RUN":
			return "Bắt đầu tổ chức";
		case "COMPLETE":
			return "Hoàn thành";
		case "CANCEL":
			return "Hủy sự kiện";
		case "DELETE":
			return "Xóa sự kiện";
		default:
			return action == null || action.isEmpty() ? "Thay đổi" : action;
		}
	}

	/**
	 * Kiểm tra và chép thông tin lúc tạo (loại, thời gian, số khách, tên
	 * tùy chọn) từ nguồn sang đích.
	 * @author Project Team
	 * @param source Thông tin người dùng nhập
	 * @param target Sự kiện được ghi
	 */
	private void copyBasicInfo(EventPlan source, EventPlan target) {
		String name = source.getEventName() == null ? ""
				: source.getEventName().trim();
		String type = source.getEventType() == null ? ""
				: source.getEventType().trim();

		check(!type.isEmpty() && type.length() <= 100,
				"Loại sự kiện không được trống và tối đa 100 ký tự.");
		check(name.length() <= 200, "Tên sự kiện tối đa 200 ký tự.");
		check(source.getStartAt() != null && source.getEndAt() != null,
				"Hãy nhập thời gian bắt đầu và kết thúc.");
		check(source.getEndAt().isAfter(source.getStartAt()),
				"Thời gian kết thúc phải sau thời gian bắt đầu.");
		check(source.getStartAt().isAfter(LocalDateTime.now()),
				"Thời gian bắt đầu phải ở tương lai.");
		check(source.getGuestCount() != null && source.getGuestCount() > 0,
				"Số lượng khách phải lớn hơn 0.");
		if (name.isEmpty()) {
			// Không nhập tên thì tự đặt theo loại và ngày bắt đầu
			name = type + " " + source.getStartAt().format(
					DateTimeFormatter.ofPattern("dd/MM/yyyy"));
		}
		target.setEventName(name);
		target.setEventType(type);
		target.setStartAt(source.getStartAt());
		target.setEndAt(source.getEndAt());
		target.setGuestCount(source.getGuestCount());
	}

	/**
	 * Địa điểm đang chọn có còn dùng được không (còn trong danh mục, đủ
	 * chỗ, không trùng sự kiện khác).
	 * @author Project Team
	 * @param plan Sự kiện đã chọn địa điểm
	 * @return true nếu còn dùng được
	 */
	private boolean isVenueUsable(EventPlan plan) {
		DmPlace place = placeService.find(plan.getPlaceId());

		if (place == null || Boolean.TRUE.equals(place.getIsHidden())) {
			return false;
		}
		if (place.getCapacity() != null
				&& place.getCapacity() < plan.getGuestCount()) {
			return false;
		}
		return countVenueConflicts(plan.getPlaceId(), plan.getStartAt(),
				plan.getEndAt(), plan.getEventId()) == 0;
	}

	/**
	 * Bỏ địa điểm của sự kiện, đồng thời bỏ chọn và hủy xác nhận các dòng
	 * chi phí thuộc địa điểm cũ.
	 * @author Project Team
	 * @param plan Sự kiện cần bỏ địa điểm
	 */
	private void releaseVenue(EventPlan plan) {
		List<EventCost> costList = em.createQuery(
				"SELECT c FROM EventCost c "
				+ "WHERE c.eventId = :eventId AND c.placeId = :placeId",
				EventCost.class)
				.setParameter("eventId", plan.getEventId())
				.setParameter("placeId", plan.getPlaceId()).getResultList();

		for (EventCost cost : costList) {
			cost.setIsSelected(false);
			cost.setConfirmedAt(null);
		}
		plan.setPlaceId(null);
	}

	/**
	 * Hủy các xác nhận nhà cung cấp đang được chọn khi điều khoản sự kiện
	 * thay đổi; xác nhận cũ vẫn được giữ trong nhật ký kiểm toán.
	 * @author Project Team
	 * @param plan Sự kiện có thay đổi
	 * @param actorId Mã người thực hiện
	 * @param reason Lý do hủy xác nhận
	 */
	private void resetPartnerConfirmations(EventPlan plan, Integer actorId,
			String reason) {
		List<EventCost> confirmedList = em.createQuery(
				"SELECT c FROM EventCost c WHERE c.eventId = :eventId "
				+ "AND c.isSelected = true AND c.confirmedAt IS NOT NULL",
				EventCost.class)
				.setParameter("eventId", plan.getEventId())
				.getResultList();

		if (confirmedList.isEmpty()) {
			return;
		}
		for (EventCost cost : confirmedList) {
			cost.setConfirmedAt(null);
		}
		logEvent(actorId, plan.getEventId(), IConstants.ACTION_UPDATE,
				"CONFIRM_RESET", "Đã hủy " + confirmedList.size()
				+ " xác nhận đối tác do " + reason + ".", null);
	}

	/**
	 * Báo lỗi bằng câu của điều kiện đầu tiên chưa đạt. Dùng chung danh
	 * sách với giao diện (findReadiness).
	 * @author Project Team
	 * @param plan Sự kiện sắp chuyển bước
	 */
	private void requireReady(EventPlan plan) {
		for (ReadinessItem item : buildReadiness(plan)) {
			check(item.isDone(), item.getMessage());
		}
	}

	/**
	 * Các điều kiện để sự kiện rời trạng thái hiện tại.
	 * @author Project Team
	 * @param plan Sự kiện cần xét
	 * @return Danh sách điều kiện, rỗng nếu đã hoàn thành hoặc đã hủy
	 */
	private List<ReadinessItem> buildReadiness(EventPlan plan) {
		List<ReadinessItem> itemList = new ArrayList<ReadinessItem>();
		String status = plan.getStatus();

		if (PLANNING_STATUS_LIST.contains(status)) {
			addPlanningItems(itemList, plan);
		} else if (IConstants.EVENT_PENDING.equals(status)) {
			itemList.add(new ReadinessItem(
					"Quản trị viên xem và duyệt kế hoạch", false,
					"Kế hoạch đang chờ quản trị viên duyệt."));
		} else if (IConstants.EVENT_APPROVED.equals(status)) {
			addApprovedItems(itemList, plan);
		} else if (IConstants.EVENT_PREPARING.equals(status)) {
			addPreparingItems(itemList, plan);
		} else if (IConstants.EVENT_RUNNING.equals(status)) {
			addRunningItems(itemList, plan);
		}
		return itemList;
	}

	/** Điều kiện gửi duyệt: địa điểm và dự toán */
	private void addPlanningItems(List<ReadinessItem> itemList,
			EventPlan plan) {
		boolean hasPlace = plan.getPlaceId() != null;
		boolean usable = hasPlace && isVenueUsable(plan);
		long selectedCount = em.createQuery(
				"SELECT COUNT(c) FROM EventCost c "
				+ "WHERE c.eventId = :eventId AND c.isSelected = true",
				Long.class)
				.setParameter("eventId", plan.getEventId())
				.getSingleResult();

		itemList.add(new ReadinessItem("Đã chọn địa điểm", hasPlace,
				"Hãy chọn địa điểm trước."));
		itemList.add(new ReadinessItem("Địa điểm còn trống và đủ chỗ",
				usable, "Địa điểm không còn trống hoặc không đủ chỗ, "
				+ "hãy chọn lại."));
		itemList.add(new ReadinessItem("Đã chọn báo giá vào dự toán",
				selectedCount > 0,
				"Hãy chọn báo giá của đối tác để lập dự toán."));
	}

	/** Điều kiện sang chuẩn bị: đã ghi nhận xác nhận, địa điểm còn trống */
	private void addApprovedItems(List<ReadinessItem> itemList,
			EventPlan plan) {
		List<EventCost> selectedList = em.createQuery(
				"SELECT c FROM EventCost c WHERE c.eventId = :eventId "
				+ "AND c.isSelected = true", EventCost.class)
				.setParameter("eventId", plan.getEventId()).getResultList();
		long unconfirmedCount = selectedList.stream()
				.filter(c -> c.getConfirmedAt() == null).count();
		boolean usable = plan.getPlaceId() != null && isVenueUsable(plan);
		String confirmMessage = selectedList.isEmpty()
				? "Chưa có dịch vụ nào được chọn."
				: "Còn " + unconfirmedCount
				+ " dịch vụ chưa được điều hành ghi nhận xác nhận.";

		itemList.add(new ReadinessItem(
				"Đã ghi nhận xác nhận từ đối tác cho mọi dịch vụ",
				!selectedList.isEmpty() && unconfirmedCount == 0,
				confirmMessage));
		itemList.add(new ReadinessItem("Địa điểm vẫn còn trống", usable,
				"Địa điểm không còn trống, hãy đưa kế hoạch về soạn lại "
				+ "và chọn địa điểm khác."));
	}

	/** Điều kiện bắt đầu tổ chức: có timeline, mọi việc có người phụ trách */
	private void addPreparingItems(List<ReadinessItem> itemList,
			EventPlan plan) {
		List<EventTask> taskList = eventTaskService
				.findTasks(plan.getEventId());
		long unassignedCount = taskList.stream()
				.filter(t -> t.getAssigneeId() == null).count();

		itemList.add(new ReadinessItem("Đã lập timeline chương trình",
				!taskList.isEmpty(), "Hãy lập timeline chương trình trước."));
		itemList.add(new ReadinessItem(
				"Mọi công việc đã có người phụ trách",
				!taskList.isEmpty() && unassignedCount == 0,
				"Còn " + unassignedCount + " công việc chưa phân công."));
	}

	/** Điều kiện hoàn thành: xong mọi việc và mọi sự cố đã có cách xử lý */
	private void addRunningItems(List<ReadinessItem> itemList,
			EventPlan plan) {
		long unfinishedCount = eventTaskService.findTasks(plan.getEventId())
				.stream()
				.filter(t -> !IConstants.TASK_DONE.equals(t.getStatus()))
				.count();
		long openIncidentCount = incidentService
				.findIncidents(plan.getEventId()).stream()
				.filter(i -> i.getResolution() == null
				|| i.getResolution().trim().isEmpty())
				.count();

		itemList.add(new ReadinessItem("Mọi công việc đã hoàn thành",
				unfinishedCount == 0, "Còn " + unfinishedCount
				+ " công việc chưa hoàn thành."));
		itemList.add(new ReadinessItem("Mọi sự cố đã có cách xử lý",
				openIncidentCount == 0, "Còn " + openIncidentCount
				+ " sự cố chưa ghi cách xử lý."));
	}

	/**
	 * @webpush: báo cho điều hành phụ trách, người được giao việc và khách
	 * đang có quyền xem. Người vừa thao tác không nhận.
	 * @author Project Team
	 * @param plan Sự kiện vừa thay đổi
	 * @param actorId Người thao tác
	 * @param title Tiêu đề thông báo
	 */
	private void notifyEventChange(EventPlan plan, Integer actorId,
			String title) {
		Set<Integer> staffSet = new LinkedHashSet<Integer>();
		List<Integer> customerList = em.createQuery(
				"SELECT a.userId FROM EventCustomerAccess a "
				+ "WHERE a.eventId = :eventId AND a.accessStatus = 'ACTIVE'",
				Integer.class)
				.setParameter("eventId", plan.getEventId())
				.getResultList();

		staffSet.add(plan.getOperatorId());
		staffSet.addAll(em.createQuery("SELECT t.assigneeId FROM EventTask t "
				+ "WHERE t.eventId = :eventId AND t.assigneeId IS NOT NULL",
				Integer.class)
				.setParameter("eventId", plan.getEventId())
				.getResultList());
		staffSet.remove(actorId);
		for (Integer userId : staffSet) {
			noticeService.notifyWithLink(userId, IConstants.NOTICE_EVENT,
					title, plan.getEventName(),
					"/EV_XemEvent.xhtml?eventId=" + plan.getEventId());
		}
		// Khách chỉ được báo khi sự kiện đã công bố cho khách
		if (plan.getCustomerPublishedAt() == null) {
			return;
		}
		for (Integer userId : new LinkedHashSet<Integer>(customerList)) {
			noticeService.notifyWithLink(userId, IConstants.NOTICE_EVENT,
					title, plan.getEventName(),
					"/CUS_XemEvent.xhtml?eventId=" + plan.getEventId());
		}
	}
}
