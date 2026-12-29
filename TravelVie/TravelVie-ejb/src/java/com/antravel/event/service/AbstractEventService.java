//--------------------------- MAIN ---------------------------//
//  Filename	:	AbstractEventService.java
//  Purpose		:	Lop cha dung chung cua cac service su kien
//  Create date	:	14/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Thêm isParticipant: người được giao việc cũng được cập
//				nhật tiến độ và ghi nhận sự cố
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.account.service.AuditService;
import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.DmPlace;
import com.antravel.entity.EventPlan;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


/**
 * Các hàm dùng chung của module event: tìm sự kiện, kiểm tra trạng thái,
 * đếm sự kiện trùng lịch tại địa điểm, đưa sự kiện về bước soạn lại,
 * kiểm tra người tham gia sự kiện.
 * @author Project Team
 */
public abstract class AbstractEventService extends AbstractService {

	// Trạng thái đang giữ lịch của địa điểm
	protected static final List<String> HOLDING_STATUS_LIST = List.of(
			IConstants.EVENT_PENDING, IConstants.EVENT_APPROVED,
			IConstants.EVENT_PREPARING, IConstants.EVENT_RUNNING);

	// Trạng thái còn được sửa kế hoạch (chọn địa điểm, báo giá, dự toán)
	protected static final List<String> PLANNING_STATUS_LIST = List.of(
			IConstants.EVENT_DRAFT, IConstants.EVENT_REJECTED);

	// Trạng thái đã duyệt, đang chuẩn bị hoặc đang tổ chức
	protected static final List<String> EXECUTION_STATUS_LIST = List.of(
			IConstants.EVENT_APPROVED, IConstants.EVENT_PREPARING,
			IConstants.EVENT_RUNNING);

	// Trạng thái đang tổ chức thực tế (ghi sự cố, cập nhật tiến độ)
	protected static final List<String> LIVE_STATUS_LIST = List.of(
			IConstants.EVENT_PREPARING, IConstants.EVENT_RUNNING);


	// Tên module ghi trong nhật ký chung (bảng AuditLog có sẵn)
	public static final String AUDIT_MODULE = "EVENT";

	@EJB
	protected AuditService auditService;


	// Methods ---------------------------------------------------

	/**
	 * Lấy sự kiện và khóa dòng đó đến hết giao dịch. Mọi thao tác sửa sự
	 * kiện đi qua hàm này nên hai người thao tác cùng lúc sẽ lần lượt chứ
	 * không ghi đè lên nhau.
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return EventPlan đã khóa
	 */
	protected EventPlan requireEventForUpdate(Integer eventId) {
		EventPlan plan = null;

		check(eventId != null, "Thiếu mã sự kiện.");
		plan = em.find(EventPlan.class, eventId,
				LockModeType.PESSIMISTIC_WRITE);
		check(plan != null, "Không tìm thấy sự kiện.");
		return plan;
	}

	/**
	 * Khóa dòng địa điểm của sự kiện trước khi kiểm tra trùng lịch, để hai
	 * sự kiện cùng giữ một địa điểm không cùng qua được bước kiểm tra.
	 * Luôn khóa sự kiện trước rồi mới khóa địa điểm.
	 * @author Project Team
	 * @param placeId Mã địa điểm (null thì bỏ qua)
	 */
	protected void lockPlace(Integer placeId) {
		DmPlace place = null;

		if (placeId == null) {
			return;
		}
		place = em.find(DmPlace.class, placeId,
				LockModeType.PESSIMISTIC_WRITE);
		check(place != null, "Không tìm thấy địa điểm.");
	}

	/**
	 * Chỉ điều hành phụ trách sự kiện mới được thao tác.
	 * @author Project Team
	 * @param plan Sự kiện
	 * @param actorId Mã người thực hiện
	 * @param message Nội dung báo khi không đúng người
	 */
	protected void requireOperator(EventPlan plan, Integer actorId,
			String message) {
		check(actorId != null && actorId.equals(plan.getOperatorId()),
				message);
	}

	/**
	 * Người dùng có phải quản trị viên không.
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @return true nếu là quản trị viên
	 */
	protected boolean isAdminUser(Integer userId) {
		UserAccount user = userId == null ? null
				: em.find(UserAccount.class, userId);

		return user != null
				&& IConstants.ROLE_ADMIN.equals(user.getRoleName());
	}

	/**
	 * Ghi một dòng lịch sử cho sự kiện vào nhật ký chung. Ghi cùng giao
	 * dịch với thao tác chính: thao tác bị hủy thì dòng lịch sử cũng không
	 * còn. Mã hành động nằm trong JSON vì cột actionName của bảng chỉ cho
	 * INSERT, UPDATE, DELETE.
	 * @author Project Team
	 * @param actorId Mã người thực hiện
	 * @param eventId Mã sự kiện
	 * @param dbAction INSERT, UPDATE hoặc DELETE
	 * @param action Mã hành động, ví dụ SUBMIT, CANCEL
	 * @param detail Nội dung ngắn (lý do, tên địa điểm...), có thể rỗng
	 * @param extra Dữ liệu thêm (có thể null), ví dụ costId, kênh liên hệ
	 */
	protected void logEvent(Integer actorId, Integer eventId, String dbAction,
			String action, String detail, Map<String, Object> extra) {
		Map<String, Object> data = new LinkedHashMap<String, Object>();

		data.put("action", action);
		data.put("detail", detail == null ? "" : detail);
		if (extra != null) {
			data.putAll(extra);
		}
		auditService.writeLog(actorId, AUDIT_MODULE, dbAction,
				String.valueOf(eventId), null, AiJson.write(data));
	}

	/**
	 * Lấy sự kiện theo mã, không có thì báo lỗi.
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return EventPlan tương ứng
	 */
	protected EventPlan requireEvent(Integer eventId) {
		check(eventId != null, "Thiếu mã sự kiện.");
		return require(EventPlan.class, eventId,
				"Không tìm thấy sự kiện.");
	}

	/**
	 * Báo lỗi nếu trạng thái sự kiện không nằm trong danh sách cho phép.
	 * @author Project Team
	 * @param plan Sự kiện cần kiểm tra
	 * @param allowedList Các trạng thái được phép
	 * @param message Nội dung báo khi không được phép
	 */
	protected void checkStatus(EventPlan plan, List<String> allowedList,
			String message) {
		check(allowedList.contains(plan.getStatus()), message);
	}

	/**
	 * Người dùng có tham gia sự kiện không: là điều hành phụ trách, hoặc
	 * đang được giao ít nhất một công việc của sự kiện.
	 * @author Project Team
	 * @param plan Sự kiện cần kiểm tra
	 * @param userId Mã người dùng
	 * @return true nếu có tham gia
	 */
	protected boolean isParticipant(EventPlan plan, Integer userId) {
		long count = 0;

		if (plan == null || userId == null) {
			return false;
		}
		if (userId.equals(plan.getOperatorId())) {
			return true;
		}
		count = em.createQuery("SELECT COUNT(t) FROM EventTask t "
				+ "WHERE t.eventId = :eventId AND t.assigneeId = :userId",
				Long.class)
				.setParameter("eventId", plan.getEventId())
				.setParameter("userId", userId).getSingleResult();
		return count > 0;
	}

	/**
	 * Đếm sự kiện khác đang giữ lịch của địa điểm trong khoảng thời gian.
	 * @author Project Team
	 * @param placeId Mã địa điểm
	 * @param fromTime Từ thời điểm
	 * @param toTime Đến thời điểm
	 * @param excludeEventId Sự kiện không tính (null nếu tính tất cả)
	 * @return Số sự kiện trùng lịch
	 */
	protected long countVenueConflicts(Integer placeId,
			LocalDateTime fromTime, LocalDateTime toTime,
			Integer excludeEventId) {
		StringBuilder jpql = new StringBuilder("SELECT COUNT(e) FROM "
				+ "EventPlan e WHERE e.placeId = :placeId "
				+ "AND e.status IN :statusList "
				+ "AND e.startAt < :toTime AND e.endAt > :fromTime");
		TypedQuery<Long> query = null;

		if (excludeEventId != null) {
			jpql.append(" AND e.eventId <> :excludeId");
		}
		query = em.createQuery(jpql.toString(), Long.class)
				.setParameter("placeId", placeId)
				.setParameter("statusList", HOLDING_STATUS_LIST)
				.setParameter("fromTime", fromTime)
				.setParameter("toTime", toTime);
		if (excludeEventId != null) {
			query.setParameter("excludeId", excludeEventId);
		}
		return query.getSingleResult();
	}

	/**
	 * Đưa sự kiện đã duyệt về bước soạn lại (đổi địa điểm hoặc đối tác),
	 * sau đó phải gửi duyệt lại.
	 * @author Project Team
	 * @param plan Sự kiện đang ở trạng thái đã duyệt
	 * @param reason Lý do quay lại soạn kế hoạch
	 */
	protected void reopenForRework(EventPlan plan, String reason) {
		String note = "Quay lại soạn kế hoạch: " + reason;

		plan.setStatus(IConstants.EVENT_DRAFT);
		plan.setReviewerId(null);
		plan.setReviewNote(note.length() > 500 ? note.substring(0, 500)
				: note);
	}

	/**
	 * Như reopenForRework nhưng ghi lịch sử khi đối tác từ chối hoặc điều
	 * hành chủ động mở lại.
	 * @author Project Team
	 * @param plan Sự kiện đang ở trạng thái đã duyệt
	 * @param reason Lý do quay lại soạn kế hoạch
	 * @param actorId Mã người thực hiện
	 * @param action Mã hành động ghi vào lịch sử
	 */
	protected void reopenForRework(EventPlan plan, String reason,
			Integer actorId, String action) {
		reopenForRework(plan, reason);
		logEvent(actorId, plan.getEventId(), IConstants.ACTION_UPDATE, action,
				reason, null);
	}
}
