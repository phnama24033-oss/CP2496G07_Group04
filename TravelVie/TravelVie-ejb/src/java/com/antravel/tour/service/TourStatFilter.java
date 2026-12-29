//--------------------------- MAIN ---------------------------//
//  Filename	:	TourStatFilter.java
//  Purpose		:	Điều kiện lọc chuyến cho thống kê và danh sách
//  Create date	:	26/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Điều kiện lọc chuyến. Thẻ số liệu và trang danh sách dùng chung lớp này
 * nên số trên hai bên luôn khớp nhau.
 * @author Project Team
 */
public final class TourStatFilter implements Serializable {

	private static final long serialVersionUID = 1L;

	/** Chuyến sắp khởi hành trong vài ngày tới. */
	public static final String VIEW_UPCOMING = "upcoming";
	/** Chuyến đã có điểm dừng được check-in. */
	public static final String VIEW_CHECKIN = "checkin";

	private final Integer tourId;
	private final LocalDateTime fromTime;
	private final LocalDateTime toTime;
	private final String status;
	private final boolean skipCancelled;
	private final boolean checkedOnly;

	private TourStatFilter(Integer tourId, LocalDateTime fromTime,
			LocalDateTime toTime, String status, boolean skipCancelled,
			boolean checkedOnly) {
		this.tourId = tourId;
		this.fromTime = fromTime;
		this.toTime = toTime;
		this.status = status;
		this.skipCancelled = skipCancelled;
		this.checkedOnly = checkedOnly;
	}

	/**
	 * @return Không lọc gì, lấy mọi chuyến người xem được phép xem
	 */
	public static TourStatFilter all() {
		return new TourStatFilter(null, null, null, null, false, false);
	}

	/**
	 * Lọc theo một trạng thái chuyến.
	 * @param status Trạng thái chuyến
	 * @return Điều kiện lọc
	 */
	public static TourStatFilter ofStatus(String status) {
		return new TourStatFilter(null, null, null, status, false, false);
	}

	/**
	 * Mọi chuyến chưa hủy của một tour.
	 * @param tourId Mã tour
	 * @return Điều kiện lọc
	 */
	public static TourStatFilter ofTour(Integer tourId) {
		return new TourStatFilter(tourId, null, null, null, true, false);
	}

	/**
	 * Chuyến khởi hành trong khoảng ngày, tính cả hai đầu.
	 * @param tourId Mã tour, null nếu lấy mọi tour
	 * @param fromDate Từ ngày
	 * @param toDate Đến ngày
	 * @return Điều kiện lọc
	 */
	public static TourStatFilter between(Integer tourId, LocalDate fromDate,
			LocalDate toDate) {
		if (fromDate == null || toDate == null) {
			throw new BusinessException(
					"Vui lòng chọn đủ từ ngày và đến ngày.");
		}
		if (toDate.isBefore(fromDate)) {
			throw new BusinessException(
					"Đến ngày không được trước từ ngày.");
		}
		if (fromDate.plusDays(TourRules.MAX_STAT_DAYS).isBefore(toDate)) {
			throw new BusinessException(
					"Khoảng ngày thống kê không được dài quá 2 năm.");
		}
		return new TourStatFilter(tourId, fromDate.atStartOfDay(),
				toDate.plusDays(1).atStartOfDay(), null, false, false);
	}

	/**
	 * Chuyến đang lên lịch, khởi hành trong vài ngày tới.
	 * @param tourId Mã tour, null nếu lấy mọi tour
	 * @return Điều kiện lọc
	 */
	public static TourStatFilter upcoming(Integer tourId) {
		LocalDateTime now = LocalDateTime.now(TourRules.BUSINESS_ZONE);
		return new TourStatFilter(tourId, now,
				now.plusDays(TourRules.UPCOMING_DAYS),
				IConstants.DEPARTURE_SCHEDULED, false, false);
	}

	/**
	 * Mọi chuyến đang lên lịch chưa tới giờ khởi hành.
	 * @param tourId Mã tour, null nếu lấy mọi tour
	 * @return Điều kiện lọc
	 */
	static TourStatFilter notStarted(Integer tourId) {
		return new TourStatFilter(tourId,
				LocalDateTime.now(TourRules.BUSINESS_ZONE), null,
				IConstants.DEPARTURE_SCHEDULED, false, false);
	}

	/**
	 * @return Điều kiện hiện tại, bỏ các chuyến đã hủy
	 */
	public TourStatFilter withoutCancelled() {
		return new TourStatFilter(tourId, fromTime, toTime, status, true,
				checkedOnly);
	}

	/**
	 * @return Điều kiện hiện tại, chỉ lấy chuyến đã có check-in
	 */
	public TourStatFilter withCheckin() {
		return new TourStatFilter(tourId, fromTime, toTime, status,
				skipCancelled, true);
	}

	/**
	 * Tạo điều kiện từ đường dẫn mở từ một thẻ số liệu.
	 * @param view Loại danh sách, giá trị khác thì lấy chuyến chưa hủy
	 * @param tourId Mã tour, null nếu lấy mọi tour
	 * @param fromDate Từ ngày
	 * @param toDate Đến ngày
	 * @return Điều kiện lọc
	 */
	public static TourStatFilter ofView(String view, Integer tourId,
			LocalDate fromDate, LocalDate toDate) {
		if (VIEW_UPCOMING.equals(view)) {
			return upcoming(tourId);
		}
		TourStatFilter filter = between(tourId, fromDate, toDate);
		return VIEW_CHECKIN.equals(view)
				? filter.withCheckin() : filter.withoutCancelled();
	}

	Integer getTourId() {
		return tourId;
	}

	LocalDateTime getFromTime() {
		return fromTime;
	}

	LocalDateTime getToTime() {
		return toTime;
	}

	String getStatus() {
		return status;
	}

	boolean isSkipCancelled() {
		return skipCancelled;
	}

	boolean isCheckedOnly() {
		return checkedOnly;
	}
}
