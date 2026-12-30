//--------------------------- MAIN ---------------------------//
//  Filename	:	DepartureStateWorker.java
//  Purpose		:	Chuyển trạng thái chuyến trong transaction riêng
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.account.service.AuditService;
import com.antravel.common.AbstractService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.content.service.ReviewService;
import com.antravel.entity.Departure;
import com.antravel.entity.Tour;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.ejb.EJB;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

/**
 * Ghi nhận các thay đổi trạng thái chuyến trong giao dịch riêng.
 * @author Project Team
 */
@Stateless
public class DepartureStateWorker extends AbstractService {

	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");
	private static final long AUTO_FINISH_GRACE_MINUTES = 30;
	private static final String SYSTEM_USER_ENV = "ANTRAVEL_SYSTEM_USER_ID";
	private static final String SYSTEM_USER_PROPERTY =
			"antravel.systemUserId";

	@EJB
	private AuditService auditService;

	@EJB
	private TripEventPublisher tripEventPublisher;

	@EJB
	private ReviewService reviewService;

	// Methods ---------------------------------------------------

	/**
	 * Tìm các chuyến đang chạy đã quá giờ kết thúc dự kiến ít nhất 30 phút.
	 * @return Mã chuyến cần kiểm tra để tự hoàn tất
	 */
	@TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
	public List<Integer> findExpiredRunningIds() {
		LocalDateTime cutoff = LocalDateTime.now(BUSINESS_ZONE)
				.minusMinutes(AUTO_FINISH_GRACE_MINUTES);
		return em.createQuery("SELECT d.departureId FROM Departure d "
				+ "WHERE d.status = :running AND d.endAt <= :cutoff "
				+ "ORDER BY d.endAt, d.departureId", Integer.class)
				.setParameter("running", IConstants.DEPARTURE_RUNNING)
				.setParameter("cutoff", cutoff)
				.setMaxResults(100)
				.getResultList();
	}

	/**
	 * Tự hoàn tất một chuyến đủ điều kiện trong giao dịch riêng.
	 * @param departureId Mã chuyến
	 * @return true nếu trạng thái được chuyển sang FINISHED
	 */
	@TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
	public boolean finishExpiredRunningDeparture(Integer departureId) {
		Departure departure = departureId == null ? null
				: em.find(Departure.class, departureId,
						LockModeType.PESSIMISTIC_WRITE);
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		LocalDateTime cutoff = now.minusMinutes(AUTO_FINISH_GRACE_MINUTES);
		if (departure == null
				|| !IConstants.DEPARTURE_RUNNING.equals(
						departure.getStatus())
				|| departure.getEndAt() == null
				|| departure.getEndAt().isAfter(cutoff)) {
			return false;
		}

		Integer systemUserId = requireSystemUserId();
		LocalDateTime endAt = departure.getEndAt();
		departure.setStatus(IConstants.DEPARTURE_FINISHED);
		departure.setFinishedAt(now);
		em.flush();
		auditService.writeLog(systemUserId, "TOUR",
				IConstants.ACTION_UPDATE, String.valueOf(departureId),
				"{\"status\":\"" + IConstants.DEPARTURE_RUNNING + "\"}",
				"{\"status\":\"" + IConstants.DEPARTURE_FINISHED
						+ "\",\"finishedAt\":\"" + now
						+ "\",\"automatic\":true,\"scheduledEndAt\":\""
						+ endAt + "\"}");
		reviewService.remindReviews(departureId);
		tripEventPublisher.publishAfterCommit(TripEvent.STATUS, departureId,
				"Tour đã kết thúc",
				"Chuyến đã được tự động hoàn tất sau giờ kết thúc dự kiến.");
		return true;
	}

	/**
	 * Chuyển chuyến đã lên lịch sang trạng thái hủy trong transaction riêng.
	 * @param departureId Mã chuyến
	 * @param creatorId Mã người tạo tour
	 * @param reason Lý do hủy
	 */
	@TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
	public void cancelScheduledDeparture(Integer departureId,
			Integer creatorId, String reason) {
		UserAccount actor = creatorId == null
				? null : em.find(UserAccount.class, creatorId);
		check(actor != null
				&& IConstants.USER_ACTIVE.equals(actor.getStatus())
				&& IConstants.ROLE_OPERATOR.equals(actor.getRoleName()),
				"Bạn không có quyền thực hiện thao tác này.");
		Departure departure = departureId == null ? null
				: em.find(Departure.class, departureId,
						LockModeType.PESSIMISTIC_WRITE);
		check(departure != null, "Không tìm thấy chuyến cần hủy.");
		Tour tour = departure.getTourId() == null ? null
				: em.find(Tour.class, departure.getTourId());
		check(tour != null
				&& Objects.equals(tour.getCreatorId(), actor.getUserId()),
				"Bạn không có quyền hủy chuyến này.");
		check(IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus()),
				"Chỉ chuyến đang lên lịch mới được hủy.");
		check(reason != null && !reason.trim().isEmpty(),
				"Vui lòng nhập lý do hủy chuyến.");

		markCancelled(departure, actor.getUserId(), reason);
	}

	/**
	 * Hủy các chuyến chưa có đơn khi xóa tour. Chạy chung giao dịch với việc
	 * xóa tour nên hoặc cả hai cùng thành công, hoặc cùng không thay đổi.
	 * @param departures Chuyến đang lên lịch đã được khóa
	 * @param actorId Người xóa tour, quyền đã được TourService kiểm tra
	 * @param reason Lý do hủy
	 */
	@TransactionAttribute(TransactionAttributeType.MANDATORY)
	public void cancelWithTour(List<Departure> departures, Integer actorId,
			String reason) {
		for (Departure departure : departures) {
			markCancelled(departure, actorId, reason);
			tripEventPublisher.publishAfterCommit(TripEvent.STATUS,
					departure.getDepartureId(),
					"Chuyến khởi hành đã bị hủy", "Lý do: " + reason);
		}
	}

	/**
	 * Đổi trạng thái chuyến sang đã hủy và ghi audit.
	 * @param departure Chuyến đang lên lịch
	 * @param actorId Người thực hiện
	 * @param reason Lý do hủy
	 */
	private void markCancelled(Departure departure, Integer actorId,
			String reason) {
		Integer departureId = departure.getDepartureId();
		String oldStatus = departure.getStatus();
		String oldReason = departure.getCancelReason();
		String normalizedReason = reason.trim();
		check(normalizedReason.length() <= 255,
				"Lý do hủy chuyến không được vượt quá 255 ký tự.");
		int updated = em.createQuery(
				"UPDATE Departure d SET d.status = :cancelled, "
				+ "d.cancelReason = :reason "
				+ "WHERE d.departureId = :departureId "
				+ "AND d.status = :oldStatus")
				.setParameter("cancelled", IConstants.DEPARTURE_CANCELLED)
				.setParameter("reason", normalizedReason)
				.setParameter("departureId", departureId)
				.setParameter("oldStatus", IConstants.DEPARTURE_SCHEDULED)
				.executeUpdate();
		check(updated == 1,
				"Chuyến vừa được người khác thay đổi. Vui lòng tải lại trang.");
		departure.setStatus(IConstants.DEPARTURE_CANCELLED);
		departure.setCancelReason(normalizedReason);
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		auditService.writeLog(actorId, "TOUR",
				IConstants.ACTION_UPDATE, String.valueOf(departureId),
				"{\"status\":\"" + oldStatus + "\",\"cancelReason\":"
						+ jsonString(oldReason) + "}",
				"{\"status\":\"" + IConstants.DEPARTURE_CANCELLED
						+ "\",\"cancelReason\":"
						+ jsonString(normalizedReason) + ",\"updatedAt\":\""
						+ now + "\"}");
	}

	private Integer requireSystemUserId() {
		String value = System.getenv(SYSTEM_USER_ENV);
		if (value == null || value.trim().isEmpty()) {
			value = System.getProperty(SYSTEM_USER_PROPERTY);
		}
		check(value != null && !value.trim().isEmpty(),
				"Hệ thống chưa cấu hình tài khoản xử lý chuyến.");
		Integer userId;
		try {
			userId = Integer.valueOf(value.trim());
		} catch (NumberFormatException e) {
			throw new BusinessException(
					"Mã tài khoản hệ thống xử lý chuyến không hợp lệ.");
		}
		check(em.find(UserAccount.class, userId) != null,
				"Không tìm thấy tài khoản hệ thống xử lý chuyến.");
		return userId;
	}

	/**
	 * Mã hóa chuỗi để ghi vào JSON audit.
	 * @param value Chuỗi cần mã hóa
	 * @return Giá trị JSON
	 */
	private String jsonString(String value) {
		if (value == null) {
			return "null";
		}
		return "\"" + value.replace("\\", "\\\\")
				.replace("\"", "\\\"")
				.replace("\r", "\\r").replace("\n", "\\n") + "\"";
	}
}
