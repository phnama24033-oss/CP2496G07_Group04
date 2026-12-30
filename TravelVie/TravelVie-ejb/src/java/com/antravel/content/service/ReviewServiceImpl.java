//--------------------------- MAIN ---------------------------//
//  Filename	:	ReviewServiceImpl.java
//  Purpose		:	Cai dat ReviewService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.content.service;

// [BỔ SUNG CỦA LOAN - ĐÁNH GIÁ SAU TOUR]
// [LIÊN KẾT CHỨC NĂNG - LOAN] Booking/Departure xác thực điều kiện đánh giá;
// FilterService lọc nội dung và Notification nhận nhắc sau khi FieldService
// kết thúc chuyến. Chức năng đánh giá bật mặc định và có thể tắt cấu hình.

import com.antravel.common.IConstants;
import com.antravel.common.AbstractService;
import com.antravel.account.service.AccountService;
import com.antravel.entity.Booking;
import com.antravel.entity.Departure;
import com.antravel.entity.Notification;
import com.antravel.entity.Tour;
import com.antravel.entity.TourReview;
import com.antravel.entity.TripAssignment;
import com.antravel.entity.TripAssignmentPK;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Cài đặt ReviewService. Người phụ trách module content viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class ReviewServiceImpl extends AbstractService
		implements ReviewService {

	private static final Logger LOGGER =
			Logger.getLogger(ReviewServiceImpl.class.getName());

	@EJB
	private AccountService accountService;

	@EJB
	private FilterService filterService;

	// Methods ---------------------------------------------------

	@Override
	public TourReview submitReview(TourReview review, Integer customerId) {
		check(isReviewEnabled(),
				"Chức năng đánh giá sau tour hiện chưa được bật.");
		check(review != null && review.getBookingId() != null,
				"Thiếu mã đơn đặt tour.");
		check(customerId != null, "Hãy đăng nhập để đánh giá.");
		Booking booking = em.find(Booking.class, review.getBookingId());
		check(booking != null, "Không tìm thấy đơn đặt tour.");
		check(customerId.equals(booking.getCustomerId()),
				"Bạn không có quyền đánh giá đơn này.");
		check(IConstants.BOOKING_CONFIRMED.equals(booking.getStatus()),
				"Chỉ đơn đã xác nhận mới được đánh giá.");
		Departure departure = booking.getDepartureId() == null ? null
				: em.find(Departure.class, booking.getDepartureId());
		check(departure != null
				&& IConstants.DEPARTURE_FINISHED.equals(departure.getStatus()),
				"Chỉ đánh giá sau khi chuyến đã hoàn thành.");
		check(em.find(TourReview.class, review.getBookingId()) == null,
				"Đơn này đã được đánh giá.");
		checkRating(review.getVehicleRating(), "phương tiện");
		checkRating(review.getHotelRating(), "khách sạn");
		checkRating(review.getProgramRating(), "chương trình tour");
		checkRating(review.getGuideRating(), "hướng dẫn viên");
		checkRating(review.getPriceRating(), "giá cả");
		String content = review.getContent() == null ? ""
				: review.getContent().trim();
		check(content.length() <= 2000,
				"Nội dung đánh giá không quá 2000 ký tự.");
		boolean flagged = filterService.containsBanned(content);

		TripAssignmentPK guideKey = findGuideAssignment(departure.getDepartureId());
		review.setGuideId(guideKey == null ? null : guideKey.getUserId());
		review.setContent(content.isEmpty() ? null : content);
		review.setReply(null);
		review.setStatus(flagged
				? IConstants.REVIEW_FLAGGED : IConstants.REVIEW_VISIBLE);
		review.setCreatedAt(LocalDateTime.now());
		em.persist(review);
		if (flagged) {
			notifyFlaggedReview(booking, departure, customerId);
		}
		em.flush();
		return review;
	}

	private void notifyFlaggedReview(Booking booking, Departure departure,
			Integer customerId) {
		Set<Integer> recipients = new LinkedHashSet<>();
		Tour tour = departure.getTourId() == null ? null
				: em.find(Tour.class, departure.getTourId());
		if (tour != null && tour.getCreatorId() != null
				&& !tour.getCreatorId().equals(customerId)) {
			recipients.add(tour.getCreatorId());
		}
		List<UserAccount> admins = em.createQuery(
				"SELECT u FROM UserAccount u WHERE u.roleName = :role",
				UserAccount.class)
				.setParameter("role", IConstants.ROLE_ADMIN)
				.getResultList();
		for (UserAccount admin : admins) {
			if (admin.getUserId() != null
					&& !admin.getUserId().equals(customerId)) {
				recipients.add(admin.getUserId());
			}
		}

		for (Integer recipientId : recipients) {
			Notification notification = new Notification();
			notification.setDepartureId(departure.getDepartureId());
			notification.setUserId(recipientId);
			notification.setSenderId(customerId);
			notification.setNoticeType(IConstants.NOTICE_GENERAL);
			notification.setTitle("Đánh giá cần kiểm duyệt");
			notification.setContent("Đánh giá của đơn #"
					+ booking.getBookingId()
					+ " bị bộ lọc gắn cờ và cần được rà soát.");
			notification.setCreatedAt(LocalDateTime.now());
			em.persist(notification);
		}
	}

	private void checkRating(Short rating, String label) {
		check(rating != null && rating >= 1 && rating <= 5,
				"Hãy đánh giá " + label + " từ 1 đến 5 sao.");
	}

	private TripAssignmentPK findGuideAssignment(Integer departureId) {
		List<TripAssignment> assignments = em.createQuery(
				"SELECT a FROM TripAssignment a "
				+ "WHERE a.departureId = :departureId "
				+ "AND a.duty = :duty",
				TripAssignment.class)
				.setParameter("departureId", departureId)
				.setParameter("duty", IConstants.DUTY_GUIDE)
				.getResultList();
		if (assignments.isEmpty()) return null;
		TripAssignmentPK key = new TripAssignmentPK();
		key.setDepartureId(assignments.get(0).getDepartureId());
		key.setUserId(assignments.get(0).getUserId());
		return key;
	}

	@Override
	public void remindReviews(Integer departureId) {
		if (!isReviewEnabled()) {
			return;
		}
		Departure departure = departureId == null ? null
				: em.find(Departure.class, departureId);
		check(departure != null
				&& IConstants.DEPARTURE_FINISHED.equals(departure.getStatus()),
				"Chỉ nhắc đánh giá sau khi chuyến hoàn thành.");
		List<Booking> bookings = em.createQuery(
				"SELECT b FROM Booking b "
				+ "WHERE b.departureId = :departureId "
				+ "AND b.status = :confirmed "
				+ "AND b.customerId IS NOT NULL",
				Booking.class)
				.setParameter("departureId", departureId)
				.setParameter("confirmed", IConstants.BOOKING_CONFIRMED)
				.getResultList();
		for (Booking booking : bookings) {
			if (em.find(TourReview.class, booking.getBookingId()) != null) continue;
			Long exists = em.createQuery(
					"SELECT COUNT(n) FROM Notification n "
					+ "WHERE n.userId = :userId "
					+ "AND n.departureId = :departureId "
					+ "AND n.noticeType = :noticeType",
					Long.class)
					.setParameter("userId", booking.getCustomerId())
					.setParameter("departureId", departureId)
					.setParameter("noticeType", IConstants.NOTICE_REVIEW_REMINDER)
					.getSingleResult();
			if (exists != null && exists > 0) continue;
			Notification notice = new Notification();
			notice.setDepartureId(departureId);
			notice.setUserId(booking.getCustomerId());
			notice.setNoticeType(IConstants.NOTICE_REVIEW_REMINDER);
			notice.setTitle("Đánh giá chuyến đi");
			notice.setContent("Hãy chia sẻ trải nghiệm về chuyến vừa hoàn thành.");
			notice.setCreatedAt(LocalDateTime.now());
			em.persist(notice);
		}
		em.flush();
	}

	private boolean isReviewEnabled() {
		String configured = System.getProperty("antravel.review.enabled");
		if (configured == null || configured.trim().isEmpty()) {
			configured = System.getenv("ANTRAVEL_REVIEW_ENABLED");
		}
		if (configured == null || configured.trim().isEmpty()) {
			return true;
		}
		if ("true".equalsIgnoreCase(configured.trim())) {
			return true;
		}
		if ("false".equalsIgnoreCase(configured.trim())) {
			return false;
		}
		LOGGER.log(Level.WARNING,
				"Invalid antravel.review.enabled value; "
				+ "post-tour review remains enabled.");
		return true;
	}

	@Override
	public List<TourReview> findByCreator(Integer creatorId) {
		return em.createQuery(
				"SELECT r FROM TourReview r, Booking b, Departure d, Tour t "
				+ "WHERE r.bookingId = b.bookingId "
				+ "AND b.departureId = d.departureId "
				+ "AND d.tourId = t.tourId "
				+ "AND t.creatorId = :creatorId "
				+ "ORDER BY r.createdAt DESC",
				TourReview.class)
				.setParameter("creatorId", creatorId)
				.getResultList();
	}

	@Override
	public List<TourReview> findFlaggedReviews(Integer adminId) {
		requireReviewAdmin(adminId);
		return em.createQuery("SELECT r FROM TourReview r "
				+ "WHERE r.status = :status "
				+ "ORDER BY r.createdAt DESC, r.bookingId DESC",
				TourReview.class)
				.setParameter("status", IConstants.REVIEW_FLAGGED)
				.getResultList();
	}

	@Override
	public void resolveFlaggedReview(Integer bookingId, Integer adminId,
			String status) {
		requireReviewAdmin(adminId);
		check(IConstants.REVIEW_VISIBLE.equals(status)
				|| IConstants.REVIEW_HIDDEN.equals(status),
				"Trạng thái xử lý đánh giá không hợp lệ.");
		TourReview review = bookingId == null ? null
				: em.find(TourReview.class, bookingId,
						LockModeType.PESSIMISTIC_WRITE);
		check(review != null, "Không tìm thấy đánh giá.");
		check(IConstants.REVIEW_FLAGGED.equals(review.getStatus()),
				"Đánh giá không còn ở trạng thái chờ kiểm duyệt.");
		review.setStatus(status);
		em.flush();
	}

	private void requireReviewAdmin(Integer adminId) {
		UserAccount admin = adminId == null ? null
				: accountService.findUser(adminId);
		check(admin != null
				&& IConstants.ROLE_ADMIN.equals(admin.getRoleName()),
				"Chỉ quản trị viên được xử lý đánh giá bị gắn cờ.");
	}

	@Override
	public List<TourReview> findByGuide(Integer guideId) {
		return em.createQuery(
				"SELECT r FROM TourReview r "
				+ "WHERE r.guideId = :guideId "
				+ "ORDER BY r.createdAt DESC",
				TourReview.class)
				.setParameter("guideId", guideId)
				.getResultList();
	}

	@Override
	public void replyReview(Integer bookingId, Integer creatorId,
			String reply) {
		TourReview review = requireReviewOfCreator(bookingId, creatorId);
		check(reply != null && !reply.trim().isEmpty()
				&& reply.trim().length() <= 1000,
				"Phản hồi từ 1 đến 1000 ký tự.");
		review.setReply(reply.trim());
		em.flush();
	}

	@Override
	public void moderateReview(Integer bookingId, Integer creatorId,
			String status) {
		TourReview review = requireReviewOfCreator(bookingId, creatorId);
		check(IConstants.REVIEW_VISIBLE.equals(status)
				|| IConstants.REVIEW_HIDDEN.equals(status)
				|| IConstants.REVIEW_FLAGGED.equals(status),
				"Trạng thái đánh giá không hợp lệ.");
		review.setStatus(status);
		em.flush();
	}

	private TourReview requireReviewOfCreator(Integer bookingId,
			Integer creatorId) {
		TourReview review = bookingId == null ? null
				: em.find(TourReview.class, bookingId);
		check(review != null, "Không tìm thấy đánh giá.");
		Booking booking = em.find(Booking.class, bookingId);
		check(booking != null, "Không tìm thấy đơn đặt tour.");
		Departure departure = em.find(Departure.class,
				booking.getDepartureId());
		check(departure != null, "Không tìm thấy chuyến.");
		Tour tour = em.find(Tour.class, departure.getTourId());
		check(tour != null && creatorId != null
				&& creatorId.equals(tour.getCreatorId()),
				"Bạn không có quyền xử lý đánh giá này.");
		return review;
	}
}
