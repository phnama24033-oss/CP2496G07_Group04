//--------------------------- MAIN ---------------------------//
//  Filename	:	TourDetailController.java
//  Purpose		:	Hiển thị chi tiết tour cho khách
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.controller;

import com.antravel.catalog.service.CategoryService;
import com.antravel.catalog.service.PlaceService;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.DmCategory;
import com.antravel.entity.DmPlace;
import com.antravel.entity.Tour;
import com.antravel.entity.TourDay;
import com.antravel.entity.TourStop;
import com.antravel.tour.service.TourService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Backing bean cho chi tiết tour đã được duyệt.
 * @author Project Team
 */
@Named
@ViewScoped
public class TourDetailController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private TourService tourService;

	@EJB
	private CategoryService categoryService;

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Ghép TourStop với DmPlace để dựng chi tiết hành trình.
	@EJB
	private PlaceService placeService;

	private Integer tourId;
	private Tour current;
	private DmCategory category;
	private List<DayView> dayList = new ArrayList<DayView>();
	private boolean initialized;

	// Listeners -------------------------------------------------

	/**
	 * Tải thông tin chi tiết của tour đang mở.
	 */
	public void initialize() {
		if (initialized) {
			return;
		}
		initialized = true;
		runAction(() -> {
			Tour tour = tourService.findTour(tourId);
			if (tour == null
					|| !IConstants.TOUR_APPROVED.equals(tour.getStatus())) {
				throw new BusinessException(
						"Tour không tồn tại hoặc hiện chưa được mở bán.");
			}
			current = tour;
			current.setImageUrl(TourImageStorage.normalizeImageUrl(
					current.getImageUrl()));
			category = categoryService.find(tour.getCategoryId());
			dayList = buildDayViews(tourService.findDays(tourId),
					tourService.findStops(tourId), placeService::find);
		}, null);
	}

	/**
	 * Mở quy trình đặt tour đoàn.
	 * @return Outcome tới biểu mẫu đặt tour
	 */
	public String bookTour() {
		if (current == null
				|| !IConstants.TOUR_TYPE_GROUP.equals(current.getTourType())) {
			addError("Tour này chưa hỗ trợ đặt chuyến trực tuyến.");
			return null;
		}
		return "/BK_DatTour?faces-redirect=true&tourId="
				+ current.getTourId();
	}

	/**
	 * Quay lại trang tìm tour.
	 * @return Outcome trang tìm tour
	 */
	public String backToSearch() {
		return "TR_TimTour?faces-redirect=true";
	}

	// Methods ---------------------------------------------------

	/**
	 * Kết hợp ngày và điểm dừng thành dữ liệu hiển thị.
	 * @param days Các ngày trong lịch trình
	 * @param stops Các điểm dừng
	 * @param placeFinder Hàm tìm địa điểm theo mã
	 * @return Lịch trình theo ngày
	 */
	static List<DayView> buildDayViews(List<TourDay> days,
			List<TourStop> stops, Function<Integer, DmPlace> placeFinder) {
		List<DayView> result = new ArrayList<DayView>();
		for (TourDay day : days) {
			List<StopView> dayStops = new ArrayList<StopView>();
			for (TourStop stop : stops) {
				if (day.getDayNumber() != null
						&& day.getDayNumber().equals(stop.getDayNumber())) {
					DmPlace place = placeFinder.apply(
							stop.getPlaceId());
					dayStops.add(new StopView(stop, place));
				}
			}
			result.add(new DayView(day, dayStops));
		}
		return result;
	}

	/**
	 * @return Mã tour trong tham số trang
	 */
	public Integer getTourId() {
		return tourId;
	}

	/**
	 * Gán mã tour trong tham số trang.
	 * @param tourId Mã tour
	 */
	public void setTourId(Integer tourId) {
		this.tourId = tourId;
	}

	/**
	 * @return Tour đang xem
	 */
	public Tour getCurrent() {
		return current;
	}

	/**
	 * @return Danh mục của tour
	 */
	public DmCategory getCategory() {
		return category;
	}

	/**
	 * @return Lịch trình chia theo ngày
	 */
	public List<DayView> getDayList() {
		return dayList;
	}

	/**
	 * Ngày lịch trình và các điểm dừng.
	 */
	public static final class DayView implements Serializable {

		private static final long serialVersionUID = 1L;
		private final TourDay day;
		private final List<StopView> stops;

		/**
		 * Tạo dữ liệu hiển thị cho một ngày.
		 * @param day Ngày tour
		 * @param stops Các điểm dừng
		 */
		public DayView(TourDay day, List<StopView> stops) {
			this.day = day;
			this.stops = stops;
		}

		/**
		 * @return Ngày lịch trình
		 */
		public TourDay getDay() {
			return day;
		}

		/**
		 * @return Các điểm dừng trong ngày
		 */
		public List<StopView> getStops() {
			return stops;
		}
	}

	/**
	 * Điểm dừng cùng thông tin địa điểm.
	 */
	public static final class StopView implements Serializable {

		private static final long serialVersionUID = 1L;
		private final TourStop stop;
		private final DmPlace place;

		/**
		 * Tạo dữ liệu hiển thị cho điểm dừng.
		 * @param stop Điểm dừng
		 * @param place Địa điểm
		 */
		public StopView(TourStop stop, DmPlace place) {
			this.stop = stop;
			this.place = place;
		}

		/**
		 * @return Điểm dừng trong lịch trình
		 */
		public TourStop getStop() {
			return stop;
		}

		/**
		 * @return Thông tin địa điểm
		 */
		public DmPlace getPlace() {
			return place;
		}
	}
}
