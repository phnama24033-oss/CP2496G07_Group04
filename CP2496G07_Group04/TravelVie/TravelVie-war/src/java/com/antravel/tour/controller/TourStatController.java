//--------------------------- MAIN ---------------------------//
//  Filename	:	TourStatController.java
//  Purpose		:	Backing bean của dashboard chuyến và tổng quan tour
//  Create date	:	26/12/2026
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
import com.antravel.tour.service.RunningTripStat;
import com.antravel.tour.service.TourOverview;
import com.antravel.tour.service.TourService;
import com.antravel.tour.service.TourStatService;
import com.antravel.tour.service.TripStat;
import com.antravel.tour.service.TripStop;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Backing bean: Dashboard chuyến đang chạy và tổng quan tour.
 * @author Project Team
 */
@Named
@ViewScoped
public class TourStatController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");
	private static final DateTimeFormatter DAY_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM");
	private static final DateTimeFormatter DATE_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final DateTimeFormatter MONTH_FORMAT =
			DateTimeFormatter.ofPattern("MM/yyyy");
	private static final int DEFAULT_PAST_MONTHS = 3;
	private static final int DEFAULT_NEXT_MONTHS = 2;

	// Private variables ---------------------------------------------

	@EJB
	private TourStatService tourStatService;

	@EJB
	private TourService tourService;

	private List<RunningTripStat> runningTrips =
			new ArrayList<RunningTripStat>();
	private List<Tour> tourOptions = new ArrayList<Tour>();
	private TourOverview overview;
	private Integer tourId;
	private LocalDate fromDate;
	private LocalDate toDate;
	// Bộ lọc của lần tải thành công gần nhất, dùng cho biểu đồ và liên kết
	private Integer shownTourId;
	private LocalDate shownFrom;
	private LocalDate shownTo;

	// Listeners -------------------------------------------------

	/**
	 * Tải dashboard chuyến đang chạy, cũng dùng khi làm mới.
	 */
	public void loadRunningTrips() {
		runAction(() -> runningTrips = tourStatService.findRunningTrips(
				getCurrentUserId()), null);
	}

	/**
	 * Mở trang tổng quan với khoảng ngày mặc định.
	 */
	public void initializeOverview() {
		YearMonth month = YearMonth.now(BUSINESS_ZONE);
		fromDate = month.minusMonths(DEFAULT_PAST_MONTHS).atDay(1);
		toDate = month.plusMonths(DEFAULT_NEXT_MONTHS).atEndOfMonth();
		runAction(this::loadTourOptions, null);
		loadOverview();
	}

	/**
	 * Tải số liệu theo bộ lọc. Bộ lọc sai thì giữ nguyên số liệu đang hiện.
	 */
	public void loadOverview() {
		runAction(() -> {
			overview = tourStatService.findOverview(getCurrentUserId(),
					tourId, fromDate, toDate);
			shownTourId = tourId;
			shownFrom = fromDate;
			shownTo = toDate;
		}, null);
	}

	// Methods ---------------------------------------------------

	private void loadTourOptions() {
		boolean admin = IConstants.ROLE_ADMIN.equals(getCurrentRole());
		tourOptions = new ArrayList<Tour>();
		for (Tour tour : admin
				? tourService.findAllToursForAdmin(getCurrentUserId())
				: tourService.findToursOf(getCurrentUserId())) {
			if (!IConstants.TOUR_DELETED.equals(tour.getStatus())) {
				tourOptions.add(tour);
			}
		}
	}

	private long countRunning(Predicate<RunningTripStat> condition) {
		return runningTrips.stream().filter(condition).count();
	}

	private static <T> List<Number> values(List<T> items,
			Function<T, Number> value) {
		List<Number> result = new ArrayList<Number>();
		for (T item : items) {
			result.add(value.apply(item));
		}
		return result;
	}

	/**
	 * Gắn tên từng chuyến đang chạy vào biểu đồ.
	 * @param chart Biểu đồ
	 * @return Biểu đồ đã có nhãn, không có hiệu ứng vì trang tự làm mới
	 */
	private TourChartJson labelTrips(TourChartJson chart) {
		for (RunningTripStat trip : runningTrips) {
			String id = "#" + trip.getDeparture().getDepartureId() + " · ";
			chart.label(id + TourText.shorten(trip.getTourName()),
					id + trip.getTourName());
		}
		return chart.keepZero();
	}

	private void labelWeek(TourChartJson chart, LocalDate weekStart) {
		chart.label(weekStart.format(DAY_FORMAT), TourText.get("stat.weekOf",
				weekStart.format(DATE_FORMAT)));
	}

	/**
	 * Dữ liệu bản đồ của một chuyến đang chạy.
	 * @param trip Chuyến
	 * @return Chuỗi JSON
	 */
	public String mapJson(RunningTripStat trip) {
		TourMapData map = new TourMapData();
		for (TripStop stop : trip.getItinerary().getStops()) {
			map.addStop(stop.getStop(), stop.getPlace(), stop.getCheckin());
		}
		return map.toJson(trip.getTrack());
	}

	/**
	 * Tọa độ mới nhất của một chuyến đang chạy.
	 * @param trip Chuyến
	 * @return Tọa độ, null nếu chưa có GPS
	 */
	public String latestLocation(RunningTripStat trip) {
		return TourMapData.latestLabel(trip.getTrack());
	}

	// Getters and Setters ----------------------------------------

	/**
	 * @return Chuyến đang chạy, chuyến cần xử lý đứng trước
	 */
	public List<RunningTripStat> getRunningTrips() {
		return runningTrips;
	}

	public long getLateTripCount() {
		return countRunning(trip -> trip.getDelayCount() > 0);
	}

	public long getOverdueTripCount() {
		return countRunning(RunningTripStat::isOverdue);
	}

	/**
	 * @return Số chuyến vừa có điểm trễ vừa quá giờ; biểu đồ tình trạng xếp
	 * các chuyến này vào nhóm quá giờ
	 */
	public long getLateAndOverdueCount() {
		return countRunning(trip -> trip.getDelayCount() > 0
				&& trip.isOverdue());
	}

	public long getGpsLostCount() {
		return countRunning(RunningTripStat::isGpsLost);
	}

	/**
	 * @return Trung bình phần trăm tiến độ của các chuyến
	 */
	public long getAverageProgress() {
		return Math.round(runningTrips.stream().mapToInt(trip ->
				trip.getItinerary().getProgressPercent())
				.average().orElse(0));
	}

	public TourChartJson getProgressChart() {
		return labelTrips(TourChartJson.bars(TourText.get("stat.trip")))
				.series(TourText.get("stat.progress"), values(runningTrips,
						trip -> trip.getItinerary().getProgressPercent()),
						TourChartJson.COLOR_MAIN)
				.unit("%").maximum(100);
	}

	public TourChartJson getConditionChart() {
		TourChartJson chart = TourChartJson.doughnut(
				TourText.get("stat.condition"));
		List<Long> counts = new ArrayList<Long>();
		for (String condition : List.of(RunningTripStat.CONDITION_ON_TIME,
				RunningTripStat.CONDITION_LATE,
				RunningTripStat.CONDITION_OVERDUE)) {
			String name = TourText.get("stat.condition." + condition);
			chart.label(name, name);
			counts.add(countRunning(trip -> condition.equals(
					trip.getCondition())));
		}
		return chart.series(TourText.get("stat.tripCount"), counts,
				TourChartJson.COLOR_GOOD, TourChartJson.COLOR_WARNING,
				TourChartJson.COLOR_DANGER)
				.measure(TourText.get("stat.unit.trip"));
	}

	public TourChartJson getMaxDelayChart() {
		return labelTrips(TourChartJson.columns(TourText.get("stat.trip")))
				.series(TourText.get("stat.maxDelay"), values(runningTrips,
						RunningTripStat::getMaxDelayMinutes),
						TourChartJson.COLOR_MAIN)
				.unit(" " + TourText.get("stat.minutes"))
				.threshold(IConstants.LATE_MINUTES, TourText.get(
						"stat.threshold", IConstants.LATE_MINUTES));
	}

	/**
	 * @return Số liệu tổng quan, null nếu chưa tải được
	 */
	public TourOverview getOverview() {
		return overview;
	}

	public long getApprovedCount() {
		return overview.tourCount(IConstants.TOUR_APPROVED);
	}

	public long getPendingCount() {
		return overview.tourCount(IConstants.TOUR_PENDING);
	}

	public TourChartJson getTourStatusChart() {
		TourChartJson chart = TourChartJson.bars(
				TourText.get("common.status"));
		for (String status : TourText.TOUR_STATUSES) {
			String name = TourText.get("tour.status." + status);
			chart.label(name, name);
		}
		return chart.series(TourText.get("stat.tourCount"), values(
				TourText.TOUR_STATUSES, overview::tourCount),
				TourChartJson.COLOR_MAIN)
				.measure(TourText.get("stat.unit.tour"));
	}

	public TourChartJson getMonthChart() {
		TourChartJson chart = TourChartJson.columns(
				TourText.get("schedule.month")).stacked()
				.measure(TourText.get("stat.unit.trip"));
		List<YearMonth> months = new ArrayList<YearMonth>();
		for (YearMonth month = YearMonth.from(shownFrom);
				!month.isAfter(YearMonth.from(shownTo));
				month = month.plusMonths(1)) {
			months.add(month);
			chart.label(month.format(MONTH_FORMAT),
					month.format(MONTH_FORMAT));
		}
		for (int i = 0; i < TourText.DEPARTURE_STATUSES.size(); i++) {
			String status = TourText.DEPARTURE_STATUSES.get(i);
			chart.series(TourText.get("departure.status." + status),
					values(months, month -> overview.tripCount(month,
							status)),
					TourChartJson.COLORS_DEPARTURE.get(i));
		}
		return chart;
	}

	public TourChartJson getOccupancyChart() {
		TourChartJson chart = TourChartJson.bars(TourText.get("stat.trip"))
				.stacked().measure(TourText.get("stat.unit.seat"));
		for (TripStat trip : overview.getNextTrips()) {
			String day = trip.getDeparture().getStartAt().format(DAY_FORMAT);
			chart.label(day + " · " + TourText.shorten(trip.getTourName()),
					"#" + trip.getDeparture().getDepartureId() + " · "
					+ day + " · " + trip.getTourName());
		}
		return chart.series(TourText.get("stat.sold"), values(
				overview.getNextTrips(), TripStat::getSoldCount),
				TourChartJson.COLOR_MAIN)
				.series(TourText.get("stat.free"), values(
						overview.getNextTrips(), TripStat::getFreeCount),
						TourChartJson.COLOR_REST);
	}

	public TourChartJson getDelayTrendChart() {
		TourChartJson chart = TourChartJson.line(TourText.get("stat.week"));
		List<Number> averages = new ArrayList<Number>();
		LocalDate next = null;
		for (TourOverview.WeekDelay week : overview.getWeekDelays()) {
			// Tuần không có check-in để trống, đường biểu đồ bị ngắt ở đó
			while (next != null && next.isBefore(week.getWeekStart())) {
				labelWeek(chart, next);
				averages.add(null);
				next = next.plusWeeks(1);
			}
			labelWeek(chart, week.getWeekStart());
			averages.add(week.getAverageMinutes());
			next = week.getWeekStart().plusWeeks(1);
		}
		return chart.series(TourText.get("stat.averageDelay"), averages,
				TourChartJson.COLOR_MAIN).keepZero()
				.unit(" " + TourText.get("stat.minutes"))
				.threshold(IConstants.LATE_MINUTES, TourText.get(
						"stat.threshold", IConstants.LATE_MINUTES));
	}

	public TourChartJson getTopPlaceChart() {
		TourChartJson chart = TourChartJson.bars(TourText.get("stat.place"));
		for (TourOverview.NameCount place : overview.getTopPlaces()) {
			chart.label(TourText.shorten(place.getName()), place.getName());
		}
		return chart.series(TourText.get("stat.usedCount"), values(
				overview.getTopPlaces(), TourOverview.NameCount::getCount),
				TourChartJson.COLOR_MAIN)
				.measure(TourText.get("stat.unit.stop"));
	}

	/**
	 * @return Các tour người xem được chọn để lọc
	 */
	public List<Tour> getTourOptions() {
		return tourOptions;
	}

	public Integer getTourId() {
		return tourId;
	}

	public void setTourId(Integer tourId) {
		this.tourId = tourId;
	}

	public LocalDate getFromDate() {
		return fromDate;
	}

	public void setFromDate(LocalDate fromDate) {
		this.fromDate = fromDate;
	}

	public LocalDate getToDate() {
		return toDate;
	}

	public void setToDate(LocalDate toDate) {
		this.toDate = toDate;
	}

	/**
	 * @return Khoảng ngày của số liệu đang hiện
	 */
	public String getShownPeriod() {
		return shownFrom.format(DATE_FORMAT) + " - "
				+ shownTo.format(DATE_FORMAT);
	}

	public Integer getShownTourId() {
		return shownTourId;
	}

	public LocalDate getShownFrom() {
		return shownFrom;
	}

	public LocalDate getShownTo() {
		return shownTo;
	}
}
