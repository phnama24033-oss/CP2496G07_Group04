//--------------------------- MAIN ---------------------------//
//  Filename	:	TourPlanTier.java
//  Purpose		:	Ba mức dịch vụ dùng để tạo phương án tour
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

import java.math.BigDecimal;

/**
 * Mức dịch vụ của một phương án: số điểm tham quan, bữa ăn, hạng phòng.
 * @author Project Team
 */
public enum TourPlanTier {

	/** Hai điểm mỗi ngày, chỉ gồm bữa trưa, phòng rẻ. */
	ECONOMY("Tiết kiệm", 2, 120, false, "0.8"),
	/** Ba điểm mỗi ngày, trưa và tối, phòng theo đơn giá đã nhập. */
	STANDARD("Tiêu chuẩn", 3, 120, true, "1"),
	/** Hai điểm mỗi ngày ở lâu hơn, trưa và tối, phòng hạng cao. */
	PREMIUM("Cao cấp", 2, 180, true, "1.8");

	private final String label;
	private final int attractionsPerDay;
	private final int visitMinutes;
	private final boolean dinnerIncluded;
	private final BigDecimal hotelFactor;

	TourPlanTier(String label, int attractionsPerDay, int visitMinutes,
			boolean dinnerIncluded, String hotelFactor) {
		this.label = label;
		this.attractionsPerDay = attractionsPerDay;
		this.visitMinutes = visitMinutes;
		this.dinnerIncluded = dinnerIncluded;
		this.hotelFactor = new BigDecimal(hotelFactor);
	}

	public String getLabel() {
		return label;
	}

	public int getAttractionsPerDay() {
		return attractionsPerDay;
	}

	public int getVisitMinutes() {
		return visitMinutes;
	}

	public boolean isDinnerIncluded() {
		return dinnerIncluded;
	}

	public BigDecimal getHotelFactor() {
		return hotelFactor;
	}
}
