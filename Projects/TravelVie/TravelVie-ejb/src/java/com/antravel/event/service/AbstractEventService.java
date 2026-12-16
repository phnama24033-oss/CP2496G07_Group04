//--------------------------- MAIN ---------------------------//
//  Filename	:	AbstractEventService.java
//  Purpose		:	Lop cha dung chung cua cac service su kien
//  Create date	:	14/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.event.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.EventPlan;
import jakarta.persistence.TypedQuery;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Các hàm dùng chung của module event: tìm sự kiện, kiểm tra trạng thái,
 * đếm sự kiện trùng lịch tại địa điểm, đưa sự kiện về bước soạn lại.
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


	// Methods ---------------------------------------------------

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
}
