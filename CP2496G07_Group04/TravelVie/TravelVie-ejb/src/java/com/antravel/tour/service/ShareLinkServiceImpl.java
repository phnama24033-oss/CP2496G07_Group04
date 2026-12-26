//--------------------------- MAIN ---------------------------//
//  Filename	:	ShareLinkServiceImpl.java
//  Purpose		:	Cai dat ShareLinkService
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
import com.antravel.booking.service.BookingService;
import com.antravel.common.AbstractService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.Notification;
import com.antravel.entity.ShareLink;
import com.antravel.entity.StopCheckin;
import com.antravel.entity.TripLocation;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;
import java.util.Objects;

/**
 * Cài đặt ShareLinkService. Người phụ trách module tour viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class ShareLinkServiceImpl extends AbstractService
		implements ShareLinkService {

	private static final int MAX_VALID_HOURS = 720;
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");
	private static final int MAX_NOTICES = 20;
	// Chỉ thông báo về hành trình; không lộ đơn đặt, thanh toán hay SOS
	private static final List<String> SHARED_NOTICE_TYPES = List.of(
			IConstants.NOTICE_GENERAL, IConstants.NOTICE_DELAY,
			IConstants.NOTICE_SCHEDULE_CHANGE, IConstants.NOTICE_WEATHER,
			IConstants.NOTICE_EMERGENCY);
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	@EJB
	private BookingService bookingService;

	@EJB
	private AuditService auditService;

	@EJB
	private TripEventPublisher tripEventPublisher;

	// Methods ---------------------------------------------------

	@Override
	public ShareLink createLink(Integer customerId, Integer departureId,
			String recipientLabel, int validHours) {
		UserAccount customer = requireCustomer(customerId);
		check(departureId != null, "Vui lòng chọn chuyến cần chia sẻ.");
		check(validHours >= 1 && validHours <= MAX_VALID_HOURS,
				"Thời hạn link phải từ 1 đến 720 giờ.");
		String label = normalize(recipientLabel);
		check(label != null && label.length() <= 100,
				"Nhãn người nhận không được để trống và tối đa 100 ký tự.");
		Departure departure = require(Departure.class, departureId,
				"Không tìm thấy chuyến.");
		check(IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus())
				|| IConstants.DEPARTURE_RUNNING.equals(
						departure.getStatus()),
				"Chỉ có thể chia sẻ chuyến đang lên lịch hoặc đang chạy.");
		check(bookingService.hasConfirmedBooking(customerId, departureId),
				"Bạn không có đơn đã xác nhận cho chuyến này.");

		ShareLink link = new ShareLink();
		link.setDepartureId(departureId);
		link.setUserId(customer.getUserId());
		link.setRecipientLabel(label);
		link.setSecretCode(generateUniqueCode());
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		link.setCreatedAt(now);
		link.setExpiresAt(now.plusHours(validHours));
		em.persist(link);
		em.flush();
		auditService.writeLog(customerId, "TOUR", IConstants.ACTION_INSERT,
				String.valueOf(link.getLinkId()), null, linkAuditJson(link));
		return link;
	}

	@Override
	public List<ShareLink> findLinks(Integer customerId) {
		requireCustomer(customerId);
		return em.createQuery("SELECT s FROM ShareLink s "
				+ "WHERE s.userId = :customerId "
				+ "ORDER BY s.createdAt DESC, s.linkId DESC",
				ShareLink.class)
				.setParameter("customerId", customerId)
				.getResultList();
	}

	@Override
	public void revokeLink(Integer customerId, Integer linkId) {
		requireCustomer(customerId);
		ShareLink link = require(ShareLink.class, linkId,
				"Không tìm thấy link cần thu hồi.");
		check(Objects.equals(link.getUserId(), customerId),
				"Bạn không có quyền thu hồi link này.");
		check(link.getRevokedAt() == null,
				"Link này đã được thu hồi.");
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		int updated = em.createQuery("UPDATE ShareLink s "
				+ "SET s.revokedAt = :revokedAt "
				+ "WHERE s.linkId = :linkId AND s.userId = :customerId "
				+ "AND s.revokedAt IS NULL")
				.setParameter("revokedAt", now)
				.setParameter("linkId", linkId)
				.setParameter("customerId", customerId)
				.executeUpdate();
		check(updated == 1, "Link đã thay đổi. Vui lòng tải lại.");
		auditService.writeLog(customerId, "TOUR", IConstants.ACTION_UPDATE,
				String.valueOf(linkId), linkAuditJson(link),
				"{\"linkId\":" + linkId + ",\"revoked\":true}");
		tripEventPublisher.publishAfterCommit(TripEvent.LINK,
				link.getDepartureId(), null, null);
	}

	@Override
	public Departure findByCode(String secretCode) {
		ShareLink link = requireActiveLinkByCode(secretCode);
		return require(Departure.class, link.getDepartureId(),
				"Không tìm thấy chuyến của link.");
	}

	@Override
	public List<TripLocation> findTrackByCode(String secretCode) {
		ShareLink link = requireActiveLinkByCode(secretCode);
		return em.createQuery("SELECT l FROM TripLocation l "
				+ "WHERE l.departureId = :departureId "
				+ "ORDER BY l.recordedAt ASC, l.locationId ASC",
				TripLocation.class)
				.setParameter("departureId", link.getDepartureId())
				.getResultList();
	}

	@Override
	public List<StopCheckin> findCheckinsByCode(String secretCode) {
		ShareLink link = requireActiveLinkByCode(secretCode);
		return em.createQuery("SELECT c FROM StopCheckin c "
				+ "WHERE c.departureId = :departureId "
				+ "ORDER BY c.checkedAt ASC, c.stopId ASC",
				StopCheckin.class)
				.setParameter("departureId", link.getDepartureId())
				.getResultList();
	}

	@Override
	public List<Notification> findNotificationsByCode(String secretCode) {
		ShareLink link = requireActiveLinkByCode(secretCode);
		return em.createQuery("SELECT n FROM Notification n "
				+ "WHERE n.userId = :customerId "
				+ "AND n.departureId = :departureId "
				+ "AND n.noticeType IN :types "
				+ "ORDER BY n.createdAt DESC, n.notificationId DESC",
				Notification.class)
				.setParameter("customerId", link.getUserId())
				.setParameter("departureId", link.getDepartureId())
				.setParameter("types", SHARED_NOTICE_TYPES)
				.setMaxResults(MAX_NOTICES)
				.getResultList();
	}

	/**
	 * Xác thực tài khoản khách hàng đang hoạt động.
	 * @param customerId Mã khách
	 * @return Tài khoản hợp lệ
	 */
	private UserAccount requireCustomer(Integer customerId) {
		UserAccount customer = customerId == null
				? null : em.find(UserAccount.class, customerId);
		check(customer != null
				&& IConstants.USER_ACTIVE.equals(customer.getStatus())
				&& IConstants.ROLE_CUSTOMER.equals(customer.getRoleName()),
				"Bạn không có quyền quản lý link theo dõi.");
		return customer;
	}

	/**
	 * Tìm và xác thực mã link ở mọi lần truy cập.
	 * @param secretCode Mã bảo mật
	 * @return Link đang hiệu lực
	 */
	private ShareLink requireActiveLinkByCode(String secretCode) {
		check(secretCode != null
				&& secretCode.matches("[A-Za-z0-9_-]{43}"),
				"Link theo dõi không hợp lệ hoặc đã hết hạn.");
		List<ShareLink> links = em.createQuery("SELECT s FROM ShareLink s "
				+ "WHERE s.secretCode = :secretCode",
				ShareLink.class)
				.setParameter("secretCode", secretCode)
				.setMaxResults(1).getResultList();
		ShareLink link = links.isEmpty() ? null : links.get(0);
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		check(link != null && link.getRevokedAt() == null
				&& link.getExpiresAt() != null
				&& link.getExpiresAt().isAfter(now),
				"Link theo dõi không hợp lệ, đã bị thu hồi hoặc hết hạn.");
		requireCustomer(link.getUserId());
		Departure departure = require(Departure.class, link.getDepartureId(),
				"Không tìm thấy chuyến của link.");
		check(IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus())
				|| IConstants.DEPARTURE_RUNNING.equals(
						departure.getStatus()),
				"Chuyến đã kết thúc hoặc bị hủy; link theo dõi không còn hiệu lực.");
		check(bookingService.hasConfirmedBooking(
				link.getUserId(), departure.getDepartureId()),
				"Đơn đặt chuyến đã thay đổi; link theo dõi không còn hiệu lực.");
		return link;
	}

	/**
	 * Tạo mã URL-safe 256-bit và kiểm tra va chạm trước khi lưu.
	 * @return Mã bảo mật duy nhất
	 */
	private String generateUniqueCode() {
		for (int attempt = 0; attempt < 5; attempt++) {
			byte[] bytes = new byte[32];
			SECURE_RANDOM.nextBytes(bytes);
			String code = Base64.getUrlEncoder().withoutPadding()
					.encodeToString(bytes);
			Long count = em.createQuery("SELECT COUNT(s) FROM ShareLink s "
					+ "WHERE s.secretCode = :secretCode", Long.class)
					.setParameter("secretCode", code)
					.getSingleResult();
			if (count == 0) {
				return code;
			}
		}
		throw new BusinessException(
				"Không thể tạo mã link duy nhất. Vui lòng thử lại.");
	}

	/**
	 * Chuẩn hóa nhãn người nhận.
	 * @param value Nội dung
	 * @return Chuỗi đã bỏ khoảng trắng thừa hoặc null
	 */
	private String normalize(String value) {
		return value == null || value.trim().isEmpty()
				? null : value.trim();
	}

	/**
	 * Tạo JSON audit không chứa mã bảo mật.
	 * @param link Link được ghi nhận
	 * @return JSON mô tả link
	 */
	private String linkAuditJson(ShareLink link) {
		return "{\"linkId\":" + link.getLinkId()
				+ ",\"departureId\":" + link.getDepartureId()
				+ ",\"expiresAt\":\"" + link.getExpiresAt() + "\"}";
	}
}
