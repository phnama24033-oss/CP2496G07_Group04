//--------------------------- MAIN ---------------------------//
//  Filename	:	TourPlanController.java
//  Purpose		:	Backing bean của khối gợi ý tour tự động
//  Create date	:	31/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.controller;

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.entity.Tour;
import com.antravel.entity.TourDay;
import com.antravel.entity.TourStop;
import com.antravel.tour.service.TourPlan;
import com.antravel.tour.service.TourPlanRequest;
import com.antravel.tour.service.TourPlanService;
import com.antravel.tour.service.TourPlanTier;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Nhận tiêu chí, hiện các phương án và điền phương án được chọn vào form tour.
 * Chưa lưu gì cho đến khi người dùng bấm Lưu nháp.
 * @author Project Team
 */
@Named
@ViewScoped
public class TourPlanController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private TourPlanService tourPlanService;

	@Inject
	private TourController tourController;

	private final TourPlanRequest request = new TourPlanRequest();
	private List<String> provinceList = new ArrayList<String>();
	private List<TourPlan> plans = new ArrayList<TourPlan>();
	private TourPlan review;
	private TourPlan applied;

	// Listeners -------------------------------------------------

	/**
	 * Nạp tỉnh thành có điểm tham quan.
	 */
	@PostConstruct
	public void initialize() {
		runAction(() -> provinceList = tourPlanService.findProvinces(), null);
	}

	/**
	 * Tạo các phương án theo tiêu chí.
	 */
	public void actionSuggest() {
		plans = new ArrayList<TourPlan>();
		review = null;
		if (!isSuggestAllowed()) {
			addError(TourText.get("tour.plan.notAllowed"));
			return;
		}
		runAction(() -> plans = tourPlanService.suggest(getCurrentUserId(),
				request), null);
	}

	/**
	 * Tính lại giá vốn và cảnh báo cho lịch trình đang soạn trong form.
	 */
	public void actionReview() {
		review = null;
		runAction(() -> review = tourPlanService.review(getCurrentUserId(),
				request, applied == null ? TourPlanTier.STANDARD
						: applied.getTier(), tourController.getCurrent(),
				tourController.getDayList(), tourController.getStopList()),
				null);
	}

	/**
	 * Điền phương án vào form, giữ tên và mô tả người dùng đã tự viết.
	 * @param plan Phương án được chọn
	 */
	public void actionApply(TourPlan plan) {
		if (plan == null || !isSuggestAllowed()) {
			addError(TourText.get("tour.plan.notAllowed"));
			return;
		}
		Tour tour = tourController.getCurrent();
		if (isReplaceable(tour.getTourName(),
				applied == null ? null : applied.getTourName())) {
			tour.setTourName(plan.getTourName());
		}
		if (isReplaceable(tour.getDescription(),
				applied == null ? null : applied.getDescription())) {
			tour.setDescription(plan.getDescription());
		}
		tour.setTourType(request.getTourType());
		tour.setBasePrice(plan.getPrice());
		tour.setDurationDays(plan.getDays().size());
		fillItinerary(plan);
		applied = plan;
		review = null;
		addInfo(TourText.get("tour.plan.applied",
				plan.getTier().getLabel()));
	}

	/**
	 * Dùng giá đề xuất của lần kiểm tra gần nhất.
	 */
	public void actionUseReviewPrice() {
		if (review != null) {
			tourController.getCurrent().setBasePrice(review.getPrice());
			actionReview();
		}
	}

	// Methods ---------------------------------------------------

	/**
	 * Chép sang đối tượng mới để sửa form không làm đổi phương án đang hiện.
	 */
	private void fillItinerary(TourPlan plan) {
		List<TourDay> days = tourController.getDayList();
		List<TourStop> stops = tourController.getStopList();
		days.clear();
		stops.clear();
		for (TourDay source : plan.getDays()) {
			TourDay day = new TourDay();
			day.setDayNumber(source.getDayNumber());
			day.setTitle(source.getTitle());
			day.setContent(source.getContent());
			days.add(day);
		}
		for (TourStop source : plan.getStops()) {
			TourStop stop = new TourStop();
			stop.setDayNumber(source.getDayNumber());
			stop.setStopOrder(source.getStopOrder());
			stop.setPlaceId(source.getPlaceId());
			stop.setPlannedTime(source.getPlannedTime());
			stop.setActivity(source.getActivity());
			stops.add(stop);
		}
	}

	private static boolean isReplaceable(String value, String generated) {
		return value == null || value.trim().isEmpty()
				|| value.equals(generated);
	}

	/**
	 * Chỉ thay cả lịch trình khi tour chưa mở bán, vì tour đã bán còn chuyến
	 * và lịch sử check-in gắn với điểm dừng cũ.
	 * @return true nếu được dùng gợi ý
	 */
	public boolean isSuggestAllowed() {
		Tour tour = tourController.getCurrent();
		return tour != null && (tour.getTourId() == null
				|| IConstants.TOUR_DRAFT.equals(tour.getStatus())
				|| IConstants.TOUR_REJECTED.equals(tour.getStatus()));
	}

	// Getters ----------------------------------------------------

	public TourPlanRequest getRequest() {
		return request;
	}

	public List<String> getProvinceList() {
		return provinceList;
	}

	public List<TourPlan> getPlans() {
		return plans;
	}

	/**
	 * @return Kết quả kiểm tra lịch trình đang soạn, null nếu chưa kiểm tra
	 */
	public TourPlan getReview() {
		return review;
	}
}
