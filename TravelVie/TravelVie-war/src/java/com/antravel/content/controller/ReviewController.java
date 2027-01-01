//--------------------------- MAIN ---------------------------//
//  Filename	:	ReviewController.java
//  Purpose		:	Backing bean cua đánh giá dịch vụ sau tour
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.content.controller;

// [BỔ SUNG CỦA LOAN - ĐÁNH GIÁ SAU TOUR]
// Form đánh giá 5 tiêu chí cho đơn/chuyến đã hoàn thành.

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.content.service.ReviewService;
import com.antravel.entity.TourReview;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Backing bean: Đánh giá dịch vụ sau tour.
 * @author Project Team
 */
@Named
@ViewScoped
public class ReviewController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final String REVIEW_ENABLED_PROPERTY =
			"antravel.review.enabled";
	private static final String REVIEW_ENABLED_ENV =
			"ANTRAVEL_REVIEW_ENABLED";
	private static final Logger LOGGER =
			Logger.getLogger(ReviewController.class.getName());

	// Private variables ---------------------------------------------

	@EJB
	private ReviewService reviewService;

	private Integer bookingId;
	private Integer vehicleRating = 5;
	private Integer hotelRating = 5;
	private Integer programRating = 5;
	private Integer guideRating = 5;
	private Integer priceRating = 5;
	private String content = "";
	private Boolean reviewEnabled;
	private List<TourReview> flaggedReviews = new ArrayList<>();
	// [LIÊN KẾT CHỨC NĂNG - LOAN] Nháp phản hồi chỉ sống trong view, không lưu/gửi.
	private List<TourReview> lowScoreReviews = new ArrayList<>();
	private Map<Integer, String> replyDrafts = new HashMap<>();


	// Constructors -------------------------------------------------

	public ReviewController() {
	}

	@PostConstruct
	public void init() {
		if (IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			refreshFlaggedReviews();
		}
		if (IConstants.ROLE_ADMIN.equals(getCurrentRole())
				|| IConstants.ROLE_OPERATOR.equals(getCurrentRole())) {
			refreshLowScoreReviews();
		}
	}

	public void openReview(Integer id) {
		if (!isReviewEnabled()) {
			addError("Chức năng đánh giá sau tour hiện chưa được bật.");
			return;
		}
		bookingId = id;
		vehicleRating = 5;
		hotelRating = 5;
		programRating = 5;
		guideRating = 5;
		priceRating = 5;
		content = "";
	}

	public void submit() {
		if (!isReviewEnabled()) {
			addError("Chức năng đánh giá sau tour hiện chưa được bật.");
			return;
		}
		if (bookingId == null) {
			addError("Hãy chọn đơn đặt tour cần đánh giá.");
			return;
		}
		TourReview review = createReview();
		review.setBookingId(bookingId);
		TourReview[] submitted = new TourReview[1];
		if (runAction(() -> submitted[0] = reviewService.submitReview(
				review, getCurrentUserId()), null)) {
			boolean flagged = submitted[0] != null
					&& IConstants.REVIEW_FLAGGED.equals(
							submitted[0].getStatus());
			addInfo(flagged
					? "Đánh giá đã được ghi nhận và chuyển Admin rà soát."
					: "Cảm ơn bạn, đánh giá đã được gửi.");
			bookingId = null;
		}
	}

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Cùng biểu mẫu đánh giá, liên kết theo sự kiện.
	public boolean isEventReviewAvailable(Integer eventId) {
		return isReviewEnabled()
				&& IConstants.ROLE_CUSTOMER.equals(getCurrentRole())
				&& reviewService.canReviewEvent(eventId, getCurrentUserId());
	}

	public boolean hasEventReview(Integer eventId) {
		return IConstants.ROLE_CUSTOMER.equals(getCurrentRole())
				&& reviewService.hasEventReview(eventId, getCurrentUserId());
	}

	public void submitEventReview(Integer eventId) {
		if (!isReviewEnabled()) {
			addError("Chức năng đánh giá sau sự kiện hiện chưa được bật.");
			return;
		}
		TourReview review = createReview();
		TourReview[] submitted = new TourReview[1];
		if (runAction(() -> submitted[0] = reviewService.submitEventReview(
				review, eventId, getCurrentUserId()), null)) {
			boolean flagged = submitted[0] != null
					&& IConstants.REVIEW_FLAGGED.equals(
							submitted[0].getStatus());
			addInfo(flagged
					? "Đánh giá đã được ghi nhận và chuyển Admin rà soát."
					: "Cảm ơn bạn, đánh giá sự kiện đã được gửi.");
			content = "";
			vehicleRating = 5;
			hotelRating = 5;
			programRating = 5;
			guideRating = 5;
			priceRating = 5;
		}
	}

	private TourReview createReview() {
		TourReview review = new TourReview();
		review.setVehicleRating(toShort(vehicleRating));
		review.setHotelRating(toShort(hotelRating));
		review.setProgramRating(toShort(programRating));
		review.setGuideRating(toShort(guideRating));
		review.setPriceRating(toShort(priceRating));
		review.setContent(content);
		return review;
	}

	public void refreshFlaggedReviews() {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			flaggedReviews = new ArrayList<>();
			return;
		}
		Integer adminId = getCurrentUserId();
		if (adminId == null) {
			addError("Không xác định được tài khoản quản trị.");
			return;
		}
		if (!runAction(() -> flaggedReviews =
				reviewService.findFlaggedReviews(adminId), null)) {
			flaggedReviews = new ArrayList<>();
		}
	}

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Nạp đánh giá thấp cho Admin/người tạo tour.
	public void refreshLowScoreReviews() {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())
				&& !IConstants.ROLE_OPERATOR.equals(getCurrentRole())) {
			lowScoreReviews = new ArrayList<>();
			replyDrafts.clear();
			return;
		}
		Integer managerId = getCurrentUserId();
		if (managerId == null) {
			addError("Không xác định được tài khoản quản lý đánh giá.");
			return;
		}
		if (runAction(() -> lowScoreReviews =
				reviewService.findLowScoreReviews(managerId), null)) {
			for (TourReview review : lowScoreReviews) {
				replyDrafts.putIfAbsent(review.getReviewId(),
						createReplyDraft(review));
			}
		} else {
			lowScoreReviews = new ArrayList<>();
		}
	}

	private String createReplyDraft(TourReview review) {
		List<String> areas = new ArrayList<>();
		boolean eventReview = TourReview.TYPE_EVENT.equals(
				review.getReviewType());
		if (review.getVehicleRating() <= 2) {
			areas.add(eventReview ? "địa điểm" : "phương tiện");
		}
		if (review.getHotelRating() <= 2) {
			areas.add(eventReview ? "tổ chức chương trình" : "khách sạn");
		}
		if (review.getProgramRating() <= 2) {
			areas.add(eventReview ? "chất lượng dịch vụ" : "chương trình tour");
		}
		if (review.getGuideRating() <= 2) {
			areas.add(eventReview ? "nhân sự điều phối" : "hướng dẫn viên");
		}
		if (review.getPriceRating() <= 2) {
			areas.add(eventReview ? "chi phí" : "giá cả");
		}
		String draft = "Chào anh/chị, chúng tôi rất tiếc vì trải nghiệm của anh/chị "
				+ "chưa đáp ứng kỳ vọng. Cảm ơn anh/chị đã góp ý về "
				+ String.join(", ", areas)
				+ (review.getContent() == null || review.getContent().isBlank()
						? ". Chúng tôi xin ghi nhận phản hồi này và sẽ rà soát "
								+ "để cải thiện chất lượng dịch vụ."
						: ", đồng thời chia sẻ cụ thể: \"" + review.getContent()
								+ "\". Chúng tôi xin ghi nhận phản hồi này và "
								+ "sẽ rà soát để cải thiện chất lượng dịch vụ.")
				+ " Mong anh/chị cho chúng tôi cơ hội phục vụ tốt hơn.";
		return draft.length() <= 1000 ? draft : draft.substring(0, 1000);
	}

	public void approveFlagged(Integer reviewId) {
		resolveFlagged(reviewId, IConstants.REVIEW_VISIBLE,
				"Đánh giá đã được duyệt và công khai.");
	}

	public void hideFlagged(Integer reviewId) {
		resolveFlagged(reviewId, IConstants.REVIEW_HIDDEN,
				"Đánh giá đã được ẩn.");
	}

	private void resolveFlagged(Integer reviewId, String status,
			String successMessage) {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Chỉ quản trị viên được xử lý đánh giá.");
			return;
		}
		Integer adminId = getCurrentUserId();
		if (adminId == null) {
			addError("Không xác định được tài khoản quản trị.");
			return;
		}
		if (runAction(() -> reviewService.resolveFlaggedReview(
				reviewId, adminId, status), successMessage)) {
			refreshFlaggedReviews();
		}
	}

	private Short toShort(Integer value) {
		return value == null ? null : value.shortValue();
	}

	// Reviews are enabled by default; either configuration can explicitly
	// disable them with false.
	public boolean isReviewEnabled() {
		if (reviewEnabled != null) {
			return reviewEnabled;
		}
		String configured = System.getProperty(REVIEW_ENABLED_PROPERTY);
		if (configured == null || configured.trim().isEmpty()) {
			configured = System.getenv(REVIEW_ENABLED_ENV);
		}
		if (configured == null || configured.trim().isEmpty()) {
			reviewEnabled = true;
		} else if ("true".equalsIgnoreCase(configured.trim())) {
			reviewEnabled = true;
		} else if ("false".equalsIgnoreCase(configured.trim())) {
			reviewEnabled = false;
		} else {
			LOGGER.log(Level.WARNING,
					"Invalid {0} value; post-tour and post-event "
							+ "reviews remain enabled.",
					REVIEW_ENABLED_PROPERTY);
			reviewEnabled = true;
		}
		return reviewEnabled;
	}

	public Integer getBookingId() { return bookingId; }
	public void setBookingId(Integer bookingId) { this.bookingId = bookingId; }
	public Integer getVehicleRating() { return vehicleRating; }
	public void setVehicleRating(Integer vehicleRating) { this.vehicleRating = vehicleRating; }
	public Integer getHotelRating() { return hotelRating; }
	public void setHotelRating(Integer hotelRating) { this.hotelRating = hotelRating; }
	public Integer getProgramRating() { return programRating; }
	public void setProgramRating(Integer programRating) { this.programRating = programRating; }
	public Integer getGuideRating() { return guideRating; }
	public void setGuideRating(Integer guideRating) { this.guideRating = guideRating; }
	public Integer getPriceRating() { return priceRating; }
	public void setPriceRating(Integer priceRating) { this.priceRating = priceRating; }
	public String getContent() { return content; }
	public void setContent(String content) { this.content = content; }
	public List<TourReview> getFlaggedReviews() { return flaggedReviews; }
	public List<TourReview> getLowScoreReviews() { return lowScoreReviews; }
	public Map<Integer, String> getReplyDrafts() { return replyDrafts; }


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
