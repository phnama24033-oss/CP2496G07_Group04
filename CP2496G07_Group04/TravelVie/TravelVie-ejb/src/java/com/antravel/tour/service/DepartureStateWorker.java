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
import com.antravel.common.IConstants;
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
 * Ghi nhận trạng thái hủy chuyến độc lập trước khi hủy từng đơn đặt.
 * @author Project Team
 */
@Stateless
public class DepartureStateWorker extends AbstractService {

	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	@EJB
	private AuditService auditService;

	@EJB
	private TripEventPublisher tripEventPublisher;

	// Methods ---------------------------------------------------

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
				&& (IConstants.ROLE_TOUR_CREATOR.equals(actor.getRoleName())
				|| IConstants.ROLE_OPERATOR.equals(actor.getRoleName())),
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
