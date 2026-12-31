//--------------------------- MAIN ---------------------------//
//  Filename	:	TourPlan.java
//  Purpose		:	Một phương án tour: lịch trình, giá và cảnh báo
//  Create date	:	31/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.entity.TourDay;
import com.antravel.entity.TourStop;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Phương án do TourPlanner tính. Chưa lưu vào cơ sở dữ liệu cho đến khi người
 * dùng chọn và bấm lưu tour.
 * @author Project Team
 */
public final class TourPlan implements Serializable {

	private static final long serialVersionUID = 1L;

	final TourPlanTier tier;
	final List<TourDay> days;
	final List<TourStop> stops;
	final List<TourPlanLine> lines = new ArrayList<TourPlanLine>();
	final List<TourPlanWarning> warnings = new ArrayList<TourPlanWarning>();
	Map<Integer, String> placeNames = Map.of();
	String tourName;
	String description;
	String vehicleLabel;
	int guestCount;
	int breakEvenGuests;
	BigDecimal costPerGuest;
	BigDecimal price;
	BigDecimal commissionPerGuest;
	BigDecimal profitPerGuest;
	boolean overBudget;
	boolean recommended;

	TourPlan(TourPlanTier tier, List<TourDay> days, List<TourStop> stops) {
		this.tier = tier;
		this.days = days;
		this.stops = stops;
	}

	void warn(TourPlanWarning.Level level, String message) {
		warnings.add(new TourPlanWarning(level, message));
	}

	void sortWarnings() {
		warnings.sort(Comparator.comparing(TourPlanWarning::getLevel));
	}

	/**
	 * @return Số cảnh báo mức nặng nhất
	 */
	public long getDangerCount() {
		return warnings.stream().filter(warning ->
				warning.getLevel() == TourPlanWarning.Level.DANGER).count();
	}

	/**
	 * Các điểm dừng của một ngày.
	 * @param dayNumber Số ngày
	 * @return Điểm dừng theo thứ tự
	 */
	public List<TourStop> stopsOf(Integer dayNumber) {
		return stops.stream()
				.filter(stop -> stop.getDayNumber() != null
						&& stop.getDayNumber().equals(dayNumber))
				.sorted(Comparator.comparing(TourStop::getStopOrder))
				.toList();
	}

	/**
	 * Tên địa điểm của điểm dừng.
	 * @param stop Điểm dừng
	 * @return Tên địa điểm, rỗng nếu không còn trong danh mục
	 */
	public String placeName(TourStop stop) {
		return placeNames.getOrDefault(stop.getPlaceId(), "");
	}

	// Getters ----------------------------------------------------

	public TourPlanTier getTier() {
		return tier;
	}

	public List<TourDay> getDays() {
		return days;
	}

	public List<TourStop> getStops() {
		return stops;
	}

	public List<TourPlanLine> getLines() {
		return lines;
	}

	public List<TourPlanWarning> getWarnings() {
		return warnings;
	}

	public String getTourName() {
		return tourName;
	}

	public String getDescription() {
		return description;
	}

	public String getVehicleLabel() {
		return vehicleLabel;
	}

	public int getGuestCount() {
		return guestCount;
	}

	/**
	 * @return Số khách tối thiểu để không lỗ, 0 nếu đầy xe vẫn lỗ
	 */
	public int getBreakEvenGuests() {
		return breakEvenGuests;
	}

	public BigDecimal getCostPerGuest() {
		return costPerGuest;
	}

	/**
	 * @return Giá bán đề xuất mỗi khách
	 */
	public BigDecimal getPrice() {
		return price;
	}

	public BigDecimal getCommissionPerGuest() {
		return commissionPerGuest;
	}

	public BigDecimal getProfitPerGuest() {
		return profitPerGuest;
	}

	public boolean isOverBudget() {
		return overBudget;
	}

	/**
	 * @return true nếu là phương án hệ thống khuyên dùng
	 */
	public boolean isRecommended() {
		return recommended;
	}
}
