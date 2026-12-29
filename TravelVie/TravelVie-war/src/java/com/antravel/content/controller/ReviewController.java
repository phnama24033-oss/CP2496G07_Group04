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
import com.antravel.content.service.ReviewService;
import com.antravel.entity.TourReview;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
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


	// Constructors -------------------------------------------------

	public ReviewController() {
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
		TourReview review = new TourReview();
		review.setBookingId(bookingId);
		review.setVehicleRating(toShort(vehicleRating));
		review.setHotelRating(toShort(hotelRating));
		review.setProgramRating(toShort(programRating));
		review.setGuideRating(toShort(guideRating));
		review.setPriceRating(toShort(priceRating));
		review.setContent(content);
		if (runAction(() -> reviewService.submitReview(review, getCurrentUserId()),
				"Cảm ơn bạn, đánh giá đã được gửi.")) {
			bookingId = null;
		}
	}

	private Short toShort(Integer value) {
		return value == null ? null : value.shortValue();
	}

	// Enable after integration with -Dantravel.review.enabled=true
	// or ANTRAVEL_REVIEW_ENABLED=true; missing configuration stays disabled.
	public boolean isReviewEnabled() {
		if (reviewEnabled != null) {
			return reviewEnabled;
		}
		String configured = System.getProperty(REVIEW_ENABLED_PROPERTY);
		if (configured == null || configured.trim().isEmpty()) {
			configured = System.getenv(REVIEW_ENABLED_ENV);
		}
		if (configured == null || configured.trim().isEmpty()) {
			reviewEnabled = false;
		} else if ("true".equalsIgnoreCase(configured.trim())) {
			reviewEnabled = true;
		} else if ("false".equalsIgnoreCase(configured.trim())) {
			reviewEnabled = false;
		} else {
			LOGGER.log(Level.WARNING,
					"Invalid {0} value; post-tour review remains disabled.",
					REVIEW_ENABLED_PROPERTY);
			reviewEnabled = false;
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


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
