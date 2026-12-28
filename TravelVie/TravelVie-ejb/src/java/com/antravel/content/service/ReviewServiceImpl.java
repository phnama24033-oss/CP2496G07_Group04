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
// kết thúc chuyến. Chức năng đánh giá giữ feature flag mặc định tắt.

import com.antravel.common.IConstants;
import com.antravel.common.AbstractService;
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
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cài đặt ReviewService. Người phụ trách module content viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class ReviewServiceImpl extends AbstractService
		implements ReviewService {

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
		check(!filterService.containsBanned(content),
				"Nội dung đánh giá chứa từ khóa không phù hợp.");

		TripAssignmentPK guideKey = findGuideAssignment(departure.getDepartureId());
		review.setGuideId(guideKey == null ? null : guideKey.getUserId());
		review.setContent(content.isEmpty() ? null : content);
		review.setReply(null);
		review.setStatus(IConstants.REVIEW_VISIBLE);
		review.setCreatedAt(LocalDateTime.now());
		em.persist(review);
		em.flush();
		return review;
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
		return "true".equalsIgnoreCase(
				configured == null ? "" : configured.trim());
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
