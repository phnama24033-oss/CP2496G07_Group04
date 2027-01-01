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
import com.antravel.common.BusinessException;
import com.antravel.account.service.AccountService;
import com.antravel.entity.Booking;
import com.antravel.entity.Departure;
import com.antravel.entity.Notification;
import com.antravel.entity.Tour;
import com.antravel.entity.TourReview;
import com.antravel.entity.TripAssignment;
import com.antravel.entity.TripAssignmentPK;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.CustomerEventView;
import com.antravel.event.service.EventCustomerAccessService;
import com.antravel.event.service.EventCustomerAccessView;
import com.antravel.support.service.NoticeService;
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

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Dùng module thông báo sẵn có, không ghi trực tiếp bảng Notification.
	@EJB
	private NoticeService noticeService;

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Xác thực sự kiện/khách qua interface module event.
	@EJB
	private EventCustomerAccessService eventCustomerAccessService;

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
		check(findByBookingId(review.getBookingId()) == null,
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
		review.setReviewType(TourReview.TYPE_TOUR);
		review.setCustomerId(customerId);
		review.setEventId(null);
		review.setReviewId(null);
		review.setGuideId(guideKey == null ? null : guideKey.getUserId());
		review.setContent(content.isEmpty() ? null : content);
		review.setReply(null);
		review.setStatus(flagged
				? IConstants.REVIEW_FLAGGED : IConstants.REVIEW_VISIBLE);
		review.setCreatedAt(LocalDateTime.now());
		em.persist(review);
		boolean lowScore = hasLowScore(review);
		if (flagged) {
			notifyFlaggedReview(booking, departure, customerId, lowScore);
		}
		em.flush();
		// Nội dung bị gắn cờ đã tạo thông báo kiểm duyệt cho cùng người nhận.
		if (lowScore && !flagged) {
			notifyLowScoreReview(booking, departure, customerId);
		}
		return review;
	}

	@Override
	public TourReview submitEventReview(TourReview review, Integer eventId,
			Integer customerId) {
		check(isReviewEnabled(),
				"Chức năng đánh giá sau sự kiện hiện chưa được bật.");
		check(review != null, "Thiếu nội dung đánh giá.");
		check(customerId != null, "Hãy đăng nhập để đánh giá.");
		CustomerEventView customerEvent =
				eventCustomerAccessService.findCustomerEvent(eventId,
						customerId);
		check(IConstants.EVENT_COMPLETED.equals(customerEvent.getStatus()),
				"Chỉ đánh giá sau khi sự kiện hoàn thành.");
		check("OWNER".equals(customerEvent.getAccessRole()),
				"Chỉ khách đại diện đang có quyền truy cập được đánh giá.");
		check(!hasEventReview(eventId, customerId),
				"Sự kiện này đã được đánh giá.");
		checkRating(review.getVehicleRating(), "địa điểm");
		checkRating(review.getHotelRating(), "tổ chức chương trình");
		checkRating(review.getProgramRating(), "chất lượng dịch vụ");
		checkRating(review.getGuideRating(), "nhân sự điều phối");
		checkRating(review.getPriceRating(), "chi phí");
		String content = review.getContent() == null ? ""
				: review.getContent().trim();
		check(content.length() <= 2000,
				"Nội dung đánh giá không quá 2000 ký tự.");
		boolean flagged = filterService.containsBanned(content);

		review.setReviewType(TourReview.TYPE_EVENT);
		review.setBookingId(null);
		review.setEventId(eventId);
		review.setCustomerId(customerId);
		review.setReviewId(null);
		review.setGuideId(null);
		review.setContent(content.isEmpty() ? null : content);
		review.setReply(null);
		review.setStatus(flagged
				? IConstants.REVIEW_FLAGGED : IConstants.REVIEW_VISIBLE);
		review.setCreatedAt(LocalDateTime.now());
		em.persist(review);
		em.flush();
		boolean lowScore = hasLowScore(review);
		if (flagged || lowScore) {
			notifyEventReview(eventId, customerId, flagged, lowScore);
		}
		return review;
	}

	@Override
	public TourReview findByBookingId(Integer bookingId) {
		if (bookingId == null) {
			return null;
		}
		List<TourReview> reviews = em.createQuery(
				"SELECT r FROM TourReview r WHERE r.reviewType = :type "
				+ "AND r.bookingId = :bookingId", TourReview.class)
				.setParameter("type", TourReview.TYPE_TOUR)
				.setParameter("bookingId", bookingId)
				.setMaxResults(1).getResultList();
		return reviews.isEmpty() ? null : reviews.get(0);
	}

	@Override
	public boolean canReviewEvent(Integer eventId, Integer customerId) {
		if (!isReviewEnabled() || eventId == null || customerId == null) {
			return false;
		}
		try {
			CustomerEventView customerEvent =
					eventCustomerAccessService.findCustomerEvent(eventId,
							customerId);
			return IConstants.EVENT_COMPLETED.equals(
					customerEvent.getStatus())
					&& "OWNER".equals(customerEvent.getAccessRole())
					&& !hasEventReview(eventId, customerId);
		} catch (BusinessException e) {
			return false;
		}
	}

	@Override
	public boolean hasEventReview(Integer eventId, Integer customerId) {
		if (eventId == null || customerId == null) {
			return false;
		}
		return em.createQuery("SELECT COUNT(r) FROM TourReview r "
				+ "WHERE r.reviewType = :type AND r.eventId = :eventId "
				+ "AND r.customerId = :customerId", Long.class)
				.setParameter("type", TourReview.TYPE_EVENT)
				.setParameter("eventId", eventId)
				.setParameter("customerId", customerId)
				.getSingleResult() > 0;
	}

	@Override
	public void remindEventReview(Integer eventId, Integer operatorId) {
		if (!isReviewEnabled()) {
			return;
		}
		check(eventId != null, "Thiếu mã sự kiện.");
		check(operatorId != null, "Thiếu người điều hành phụ trách.");
		List<EventCustomerAccessView> accesses =
				eventCustomerAccessService.findAccessList(eventId,
						operatorId);
		for (EventCustomerAccessView access : accesses) {
			if (!"OWNER".equals(access.getAccessRole())
					|| !"ACTIVE".equals(access.getAccessStatus())) {
				continue;
			}
			CustomerEventView customerEvent;
			try {
				customerEvent = eventCustomerAccessService.findCustomerEvent(
						eventId, access.getUserId());
			} catch (BusinessException e) {
				continue;
			}
			check(IConstants.EVENT_COMPLETED.equals(customerEvent.getStatus()),
					"Chỉ nhắc đánh giá sau khi sự kiện hoàn thành.");
			if (!hasEventReview(eventId, access.getUserId())) {
				noticeService.notifyWithLink(access.getUserId(),
						IConstants.NOTICE_REVIEW_REMINDER,
						"Đánh giá sự kiện",
						"Hãy chia sẻ trải nghiệm về sự kiện vừa hoàn thành.",
						"/CUS_XemEvent.xhtml?eventId=" + eventId);
			}
		}
	}

	private void notifyEventReview(Integer eventId, Integer customerId,
			boolean flagged, boolean lowScore) {
		Set<Integer> recipients = new LinkedHashSet<>();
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
		String title = flagged ? "Đánh giá sự kiện cần kiểm duyệt"
				: "Đánh giá sự kiện điểm thấp";
		String content = "Đánh giá sự kiện #" + eventId
				+ (flagged ? " bị bộ lọc gắn cờ và cần được rà soát."
						: " có ít nhất một tiêu chí từ 1 đến 2 sao.");
		if (flagged && lowScore) {
			content += " Có ít nhất một tiêu chí từ 1 đến 2 sao.";
		}
		for (Integer recipientId : recipients) {
			noticeService.notifyWithLink(recipientId,
					IConstants.NOTICE_GENERAL, title, content,
					"/NT_QlyFAQ?tab=3");
		}
	}

	private boolean hasLowScore(TourReview review) {
		return review.getVehicleRating() <= 2
				|| review.getHotelRating() <= 2
				|| review.getProgramRating() <= 2
				|| review.getGuideRating() <= 2
				|| review.getPriceRating() <= 2;
	}

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Báo người tạo tour và Admin qua NoticeService.
	private void notifyLowScoreReview(Booking booking, Departure departure,
			Integer customerId) {
		Set<Integer> creatorIds = new LinkedHashSet<>();
		Tour tour = departure.getTourId() == null ? null
				: em.find(Tour.class, departure.getTourId());
		if (tour != null && tour.getCreatorId() != null
				&& !tour.getCreatorId().equals(customerId)) {
			creatorIds.add(tour.getCreatorId());
		}
		for (Integer creatorId : creatorIds) {
			noticeService.notifyWithLink(creatorId, IConstants.NOTICE_GENERAL,
					"Đánh giá sau tour điểm thấp",
					"Đánh giá đơn #" + booking.getBookingId()
					+ " có ít nhất một tiêu chí từ 1 đến 2 sao. "
					+ "Vui lòng xem và xử lý phản hồi.",
					"/TR_DSTour?lowReview=true");
		}
		List<UserAccount> admins = em.createQuery(
				"SELECT u FROM UserAccount u WHERE u.roleName = :role",
				UserAccount.class)
				.setParameter("role", IConstants.ROLE_ADMIN)
				.getResultList();
		for (UserAccount admin : admins) {
			if (admin.getUserId() != null
					&& !admin.getUserId().equals(customerId)
					&& !creatorIds.contains(admin.getUserId())) {
				noticeService.notifyWithLink(admin.getUserId(),
						IConstants.NOTICE_GENERAL,
						"Đánh giá sau tour điểm thấp",
						"Đánh giá đơn #" + booking.getBookingId()
						+ " có ít nhất một tiêu chí từ 1 đến 2 sao. "
						+ "Vui lòng xem và xử lý phản hồi.",
						"/NT_QlyFAQ?tab=3");
			}
		}
	}

	private void notifyFlaggedReview(Booking booking, Departure departure,
			Integer customerId, boolean lowScore) {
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
			notification.setTitle(lowScore
					? "Đánh giá cần kiểm duyệt - điểm thấp"
					: "Đánh giá cần kiểm duyệt");
			notification.setContent("Đánh giá của đơn #"
					+ booking.getBookingId()
					+ " bị bộ lọc gắn cờ và cần được rà soát."
					+ (lowScore ? " Có ít nhất một tiêu chí từ 1 đến 2 sao."
							: ""));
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
			if (findByBookingId(booking.getBookingId()) != null) continue;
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
				+ "post-tour and post-event reviews remain enabled.");
		return true;
	}

	@Override
	public List<TourReview> findByCreator(Integer creatorId) {
		return em.createQuery(
				"SELECT r FROM TourReview r, Booking b, Departure d, Tour t "
				+ "WHERE r.reviewType = :reviewType "
				+ "AND r.bookingId = b.bookingId "
				+ "AND b.departureId = d.departureId "
				+ "AND d.tourId = t.tourId "
				+ "AND t.creatorId = :creatorId "
				+ "ORDER BY r.createdAt DESC",
				TourReview.class)
				.setParameter("reviewType", TourReview.TYPE_TOUR)
				.setParameter("creatorId", creatorId)
				.getResultList();
	}

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Phân quyền danh sách theo vai trò quản lý.
	@Override
	public List<TourReview> findLowScoreReviews(Integer managerId) {
		UserAccount manager = managerId == null ? null
				: accountService.findUser(managerId);
		check(manager != null
				&& (IConstants.ROLE_ADMIN.equals(manager.getRoleName())
					|| IConstants.ROLE_OPERATOR.equals(manager.getRoleName())),
				"Chỉ người tạo tour hoặc quản trị viên được xem đánh giá điểm thấp.");
		String lowScore = "r.vehicleRating <= 2 OR r.hotelRating <= 2 "
				+ "OR r.programRating <= 2 OR r.guideRating <= 2 "
				+ "OR r.priceRating <= 2";
		if (IConstants.ROLE_ADMIN.equals(manager.getRoleName())) {
			return em.createQuery("SELECT r FROM TourReview r WHERE "
					+ lowScore
					+ " ORDER BY r.createdAt DESC, r.reviewId DESC",
					TourReview.class).getResultList();
		}
		return em.createQuery(
				"SELECT r FROM TourReview r, Booking b, Departure d, Tour t "
				+ "WHERE r.reviewType = :reviewType "
				+ "AND r.bookingId = b.bookingId "
				+ "AND b.departureId = d.departureId "
				+ "AND d.tourId = t.tourId "
				+ "AND t.creatorId = :creatorId AND (" + lowScore + ") "
				+ "ORDER BY r.createdAt DESC, r.reviewId DESC",
				TourReview.class)
				.setParameter("reviewType", TourReview.TYPE_TOUR)
				.setParameter("creatorId", managerId)
				.getResultList();
	}

	@Override
	public List<TourReview> findFlaggedReviews(Integer adminId) {
		requireReviewAdmin(adminId);
		return em.createQuery("SELECT r FROM TourReview r "
				+ "WHERE r.status = :status "
				+ "ORDER BY r.createdAt DESC, r.reviewId DESC",
				TourReview.class)
				.setParameter("status", IConstants.REVIEW_FLAGGED)
				.getResultList();
	}

	@Override
	public void resolveFlaggedReview(Integer reviewId, Integer adminId,
			String status) {
		requireReviewAdmin(adminId);
		check(IConstants.REVIEW_VISIBLE.equals(status)
				|| IConstants.REVIEW_HIDDEN.equals(status),
				"Trạng thái xử lý đánh giá không hợp lệ.");
		TourReview review = reviewId == null ? null
				: em.find(TourReview.class, reviewId,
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
				+ "WHERE r.reviewType = :reviewType "
				+ "AND r.guideId = :guideId "
				+ "ORDER BY r.createdAt DESC",
				TourReview.class)
				.setParameter("reviewType", TourReview.TYPE_TOUR)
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
		TourReview review = findByBookingId(bookingId);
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
