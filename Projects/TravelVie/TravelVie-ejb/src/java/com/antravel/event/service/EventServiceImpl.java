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
package com.antravel.event.service;

import com.antravel.account.service.AccountService;
import com.antravel.catalog.service.PlaceService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.DmPlace;
import com.antravel.entity.EventCost;
import com.antravel.entity.EventPlan;
import com.antravel.entity.EventTask;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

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
		return newPlan;
	}

	@Override
	public EventPlan updateEvent(EventPlan plan) {
		EventPlan current = null;
		LocalDateTime oldStart = null;
		LocalDateTime oldEnd = null;
		Integer oldGuest = null;

		check(plan != null, "Thiếu thông tin sự kiện.");
		current = requireEvent(plan.getEventId());
		checkStatus(current, PLANNING_STATUS_LIST,
				"Chỉ sửa được sự kiện đang soạn hoặc bị từ chối.");
		oldStart = current.getStartAt();
		oldEnd = current.getEndAt();
		oldGuest = current.getGuestCount();
		copyBasicInfo(plan, current);
		if (current.getPlaceId() != null
				&& (!oldStart.equals(current.getStartAt())
				|| !oldEnd.equals(current.getEndAt())
				|| !oldGuest.equals(current.getGuestCount()))
				&& !isVenueUsable(current)) {
			releaseVenue(current);
		}
		return current;
	}

	@Override
	public void deleteEvent(Integer eventId, Integer operatorId) {
		EventPlan plan = requireEvent(eventId);

		check(operatorId != null && operatorId.equals(plan.getOperatorId()),
				"Chỉ nhân viên điều hành của sự kiện được xóa.");
		checkStatus(plan, List.of(IConstants.EVENT_DRAFT,
				IConstants.EVENT_PENDING, IConstants.EVENT_REJECTED),
				"Chỉ xóa được sự kiện chưa được duyệt.");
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
	public void chooseVenue(Integer eventId, Integer placeId) {
		EventPlan plan = requireEvent(eventId);
		DmPlace place = null;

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
		check(countVenueConflicts(placeId, plan.getStartAt(),
				plan.getEndAt(), plan.getEventId()) == 0,
				"Địa điểm đã có sự kiện khác trong khoảng thời gian này.");
		if (plan.getPlaceId() != null && !plan.getPlaceId().equals(placeId)) {
			releaseVenue(plan);
		}
		plan.setPlaceId(placeId);
	}

	@Override
	public void submitPlan(Integer eventId, Integer operatorId) {
		EventPlan plan = requireEvent(eventId);
		BigDecimal estimate = null;

		check(operatorId != null && operatorId.equals(plan.getOperatorId()),
				"Chỉ nhân viên điều hành của sự kiện được gửi duyệt.");
		checkStatus(plan, PLANNING_STATUS_LIST,
				"Kế hoạch này đã được gửi duyệt.");
		check(plan.getPlaceId() != null, "Hãy chọn địa điểm trước.");
		check(isVenueUsable(plan),
				"Địa điểm không còn trống hoặc không đủ chỗ, hãy chọn lại.");
		estimate = eventCostService.estimateBudget(eventId);
		check(estimate.signum() > 0,
				"Hãy chọn báo giá của đối tác để lập dự toán.");
		// Ngân sách đề nghị duyệt chính là dự toán hiện tại
		plan.setBudgetLimit(estimate);
		plan.setStatus(IConstants.EVENT_PENDING);
		plan.setReviewerId(null);
		plan.setReviewNote(null);
	}

	@Override
	public void reviewPlan(Integer eventId, Integer reviewerId,
			boolean approved, String note) {
		EventPlan plan = requireEvent(eventId);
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
	}

	@Override
	public void reopenPlan(Integer eventId, String reason) {
		EventPlan plan = requireEvent(eventId);

		checkStatus(plan, List.of(IConstants.EVENT_APPROVED),
				"Chỉ đưa về soạn lại được kế hoạch đã duyệt.");
		check(reason != null && !reason.trim().isEmpty(),
				"Hãy ghi lý do quay lại soạn kế hoạch.");
		reopenForRework(plan, reason.trim());
	}

	@Override
	public void changeStatus(Integer eventId, String status) {
		EventPlan plan = requireEvent(eventId);

		check(status != null, "Thiếu trạng thái mới.");
		switch (status) {
		case IConstants.EVENT_PREPARING:
			checkStatus(plan, List.of(IConstants.EVENT_APPROVED),
					"Chỉ chuyển sang chuẩn bị khi kế hoạch đã được duyệt.");
			checkReadyToPrepare(plan);
			break;
		case IConstants.EVENT_RUNNING:
			checkStatus(plan, List.of(IConstants.EVENT_PREPARING),
					"Chỉ bắt đầu tổ chức khi đang chuẩn bị.");
			checkReadyToRun(plan);
			break;
		case IConstants.EVENT_CANCELLED:
			check(!IConstants.EVENT_COMPLETED.equals(plan.getStatus())
					&& !IConstants.EVENT_CANCELLED.equals(plan.getStatus()),
					"Sự kiện đã kết thúc, không hủy được.");
			break;
		default:
			throw new BusinessException(
					"Không thể chuyển sang trạng thái này.");
		}
		plan.setStatus(status);
	}

	@Override
	public void completeEvent(Integer eventId, String summaryNote) {
		EventPlan plan = requireEvent(eventId);
		String note = summaryNote == null ? "" : summaryNote.trim();
		long unfinishedCount = 0;
		long openIncidentCount = 0;

		checkStatus(plan, List.of(IConstants.EVENT_RUNNING),
				"Chỉ xác nhận hoàn thành khi sự kiện đang tổ chức.");
		check(!note.isEmpty(), "Hãy nhập nội dung tổng kết và đánh giá.");
		unfinishedCount = eventTaskService.findTasks(eventId).stream()
				.filter(t -> !IConstants.TASK_DONE.equals(t.getStatus()))
				.count();
		check(unfinishedCount == 0, "Còn " + unfinishedCount
				+ " công việc chưa hoàn thành.");
		openIncidentCount = incidentService.findIncidents(eventId).stream()
				.filter(i -> i.getResolution() == null
				|| i.getResolution().trim().isEmpty())
				.count();
		check(openIncidentCount == 0, "Còn " + openIncidentCount
				+ " sự cố chưa ghi cách xử lý.");
		plan.setSummaryNote(note);
		plan.setStatus(IConstants.EVENT_COMPLETED);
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
	public EventPlan findEvent(Integer eventId) {
		return requireEvent(eventId);
	}


	// Private methods -------------------------------------------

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
	 * Điều kiện sang bước chuẩn bị: mọi dòng đã chọn được đối tác xác nhận
	 * và địa điểm vẫn còn trống.
	 * @author Project Team
	 * @param plan Sự kiện đã duyệt
	 */
	private void checkReadyToPrepare(EventPlan plan) {
		List<EventCost> selectedList = em.createQuery(
				"SELECT c FROM EventCost c WHERE c.eventId = :eventId "
				+ "AND c.isSelected = true", EventCost.class)
				.setParameter("eventId", plan.getEventId()).getResultList();
		long unconfirmedCount = selectedList.stream()
				.filter(c -> c.getConfirmedAt() == null).count();

		check(!selectedList.isEmpty(), "Chưa có dịch vụ nào được chọn.");
		check(unconfirmedCount == 0, "Còn " + unconfirmedCount
				+ " dịch vụ chưa được đối tác xác nhận.");
		check(plan.getPlaceId() != null && isVenueUsable(plan),
				"Địa điểm không còn trống, hãy đưa kế hoạch về soạn lại "
				+ "và chọn địa điểm khác.");
	}

	/**
	 * Điều kiện bắt đầu tổ chức: có timeline và mọi việc đã có người phụ
	 * trách.
	 * @author Project Team
	 * @param plan Sự kiện đang chuẩn bị
	 */
	private void checkReadyToRun(EventPlan plan) {
		List<EventTask> taskList = eventTaskService.findTasks(plan.getEventId());
		long unassignedCount = taskList.stream()
				.filter(t -> t.getAssigneeId() == null).count();

		check(!taskList.isEmpty(), "Hãy lập timeline chương trình trước.");
		check(unassignedCount == 0, "Còn " + unassignedCount
				+ " công việc chưa phân công.");
	}
}
