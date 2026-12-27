//--------------------------- MAIN ---------------------------//
//  Filename	:	TourOverview.java
//  Purpose		:	Số liệu tổng quan cho người tạo tour và Admin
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

import java.io.Serializable;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Số liệu trang tổng quan, lấy trong một lần tải nên thẻ và biểu đồ khớp nhau.
 * @author Project Team
 */
public final class TourOverview implements Serializable {

	private static final long serialVersionUID = 1L;

	private final List<NameCount> toursByStatus;
	private final List<NameCount> topPlaces;
	private final List<TripStat> nextTrips;
	private final List<MonthCount> tripsByMonth;
	private final List<WeekDelay> weekDelays;
	private final long upcomingCount;
	private final long soldSeats;
	private final long totalSeats;
	private final long checkedTripCount;

	TourOverview(List<NameCount> toursByStatus, List<NameCount> topPlaces,
			List<TripStat> nextTrips, List<MonthCount> tripsByMonth,
			List<WeekDelay> weekDelays, long upcomingCount, long soldSeats,
			long totalSeats, long checkedTripCount) {
		this.toursByStatus = toursByStatus;
		this.topPlaces = topPlaces;
		this.nextTrips = nextTrips;
		this.tripsByMonth = tripsByMonth;
		this.weekDelays = weekDelays;
		this.upcomingCount = upcomingCount;
		this.soldSeats = soldSeats;
		this.totalSeats = totalSeats;
		this.checkedTripCount = checkedTripCount;
	}

	/**
	 * Số tour theo một trạng thái.
	 * @param status Trạng thái tour
	 * @return Số tour
	 */
	public long tourCount(String status) {
		return toursByStatus.stream()
				.filter(item -> item.getName().equals(status))
				.mapToLong(NameCount::getCount).sum();
	}

	/**
	 * Số chuyến của một tháng theo trạng thái.
	 * @param month Tháng khởi hành
	 * @param status Trạng thái chuyến
	 * @return Số chuyến
	 */
	public long tripCount(YearMonth month, String status) {
		return tripsByMonth.stream()
				.filter(item -> item.getMonth().equals(month)
						&& item.getStatus().equals(status))
				.mapToLong(MonthCount::getCount).sum();
	}

	/**
	 * @return Trạng thái tour và số tour, không gồm tour đã xóa
	 */
	public List<NameCount> getToursByStatus() {
		return toursByStatus;
	}

	/**
	 * @return Địa điểm được dùng nhiều nhất và số lần dùng
	 */
	public List<NameCount> getTopPlaces() {
		return topPlaces;
	}

	/**
	 * @return Các chuyến sắp tới kèm số chỗ
	 */
	public List<TripStat> getNextTrips() {
		return nextTrips;
	}

	public List<MonthCount> getTripsByMonth() {
		return tripsByMonth;
	}

	/**
	 * @return Độ trễ theo tuần, tuần cũ trước; tuần không check-in bị bỏ qua
	 */
	public List<WeekDelay> getWeekDelays() {
		return weekDelays;
	}

	public long getUpcomingCount() {
		return upcomingCount;
	}

	public long getSoldSeats() {
		return soldSeats;
	}

	public long getTotalSeats() {
		return totalSeats;
	}

	/**
	 * @return Số chuyến đã có ít nhất một check-in
	 */
	public long getCheckedTripCount() {
		return checkedTripCount;
	}

	/**
	 * @return Tỷ lệ lấp đầy phần trăm, null nếu chưa có chuyến
	 */
	public Long getFillPercent() {
		return percent(soldSeats, totalSeats);
	}

	public long getCheckinCount() {
		return weekDelays.stream().mapToLong(WeekDelay::getCheckinCount)
				.sum();
	}

	public long getOnTimeCount() {
		return weekDelays.stream().mapToLong(WeekDelay::getOnTimeCount)
				.sum();
	}

	/**
	 * @return Tỷ lệ check-in đúng giờ phần trăm, null nếu chưa có check-in
	 */
	public Long getOnTimePercent() {
		return percent(getOnTimeCount(), getCheckinCount());
	}

	private static Long percent(long part, long total) {
		return total <= 0 ? null : Math.round(part * 100.0 / total);
	}

	/**
	 * Một tên và số lượng tương ứng.
	 */
	public static final class NameCount implements Serializable {

		private static final long serialVersionUID = 1L;
		private final String name;
		private final long count;

		NameCount(String name, long count) {
			this.name = name;
			this.count = count;
		}

		public String getName() {
			return name;
		}

		public long getCount() {
			return count;
		}
	}

	/**
	 * Số chuyến khởi hành trong một tháng theo trạng thái.
	 */
	public static final class MonthCount implements Serializable {

		private static final long serialVersionUID = 1L;
		private final YearMonth month;
		private final String status;
		private final long count;

		MonthCount(YearMonth month, String status, long count) {
			this.month = month;
			this.status = status;
			this.count = count;
		}

		public YearMonth getMonth() {
			return month;
		}

		public String getStatus() {
			return status;
		}

		public long getCount() {
			return count;
		}
	}

	/**
	 * Tổng hợp check-in của một tuần, tuần bắt đầu từ thứ Hai.
	 */
	public static final class WeekDelay implements Serializable {

		private static final long serialVersionUID = 1L;
		private final LocalDate weekStart;
		private final long checkinCount;
		private final long onTimeCount;
		private final long delayMinutes;

		WeekDelay(LocalDate weekStart, long checkinCount, long onTimeCount,
				long delayMinutes) {
			this.weekStart = weekStart;
			this.checkinCount = checkinCount;
			this.onTimeCount = onTimeCount;
			this.delayMinutes = delayMinutes;
		}

		WeekDelay plus(WeekDelay other) {
			return new WeekDelay(weekStart,
					checkinCount + other.checkinCount,
					onTimeCount + other.onTimeCount,
					delayMinutes + other.delayMinutes);
		}

		public LocalDate getWeekStart() {
			return weekStart;
		}

		public long getCheckinCount() {
			return checkinCount;
		}

		public long getOnTimeCount() {
			return onTimeCount;
		}

		/**
		 * @return Độ trễ trung bình theo phút, làm tròn một chữ số
		 */
		public double getAverageMinutes() {
			return Math.round(delayMinutes * 10.0 / checkinCount) / 10.0;
		}
	}
}
