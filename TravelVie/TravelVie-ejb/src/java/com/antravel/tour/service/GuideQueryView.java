package com.antravel.tour.service;

import com.antravel.entity.Departure;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class GuideQueryView {
	private GuideQueryView() {}

	public static final class CommissionRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Departure departure;
		private final String tourName;
		private final BigDecimal commission;
		private final String status;
		private final LocalDateTime paidAt;
		private final String referenceCode;
		private final boolean newCommission;

		public CommissionRow(Departure departure, String tourName,
				BigDecimal commission, String status,
				LocalDateTime paidAt, String referenceCode,
				boolean newCommission) {
			this.departure = departure;
			this.tourName = tourName;
			this.commission = commission;
			this.status = status;
			this.paidAt = paidAt;
			this.referenceCode = referenceCode;
			this.newCommission = newCommission;
	 }
		public Departure getDeparture() { return departure; }
		public String getTourName() { return tourName; }
		public BigDecimal getCommission() { return commission; }
		public String getStatus() { return status; }
		public LocalDateTime getPaidAt() { return paidAt; }
		public String getReferenceCode() { return referenceCode; }
		public boolean isNewCommission() { return newCommission; }
	}

	public static final class CommissionSummary implements Serializable {
		private static final long serialVersionUID = 1L;
		private final BigDecimal received;
		private final BigDecimal pending;
		private final BigDecimal thisMonth;

		public CommissionSummary(BigDecimal received,
				BigDecimal pending, BigDecimal thisMonth) {
			this.received = received;
			this.pending = pending;
			this.thisMonth = thisMonth;
	 }
		public BigDecimal getReceived() { return received; }
		public BigDecimal getPending() { return pending; }
		public BigDecimal getThisMonth() { return thisMonth; }
	}

	public static final class MonthCommission implements Serializable {
		private static final long serialVersionUID = 1L;
		private final String month;
		private final BigDecimal amount;

		public MonthCommission(String month, BigDecimal amount) {
			this.month = month;
			this.amount = amount;
	 }
		public String getMonth() { return month; }
		public BigDecimal getAmount() { return amount; }
	}

	public static final class HistoryRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Departure departure;
		private final String tourName;
		private final long passengerCount;
		private final long checkinCount;
		private final long delayCount;
		private final BigDecimal averageGuideRating;

		public HistoryRow(Departure departure, String tourName,
				long passengerCount, long checkinCount, long delayCount,
				BigDecimal averageGuideRating) {
			this.departure = departure;
			this.tourName = tourName;
			this.passengerCount = passengerCount;
			this.checkinCount = checkinCount;
			this.delayCount = delayCount;
			this.averageGuideRating = averageGuideRating;
	 }
		public Departure getDeparture() { return departure; }
		public String getTourName() { return tourName; }
		public long getPassengerCount() { return passengerCount; }
		public long getCheckinCount() { return checkinCount; }
		public long getDelayCount() { return delayCount; }
		public BigDecimal getAverageGuideRating() { return averageGuideRating; }
	}

	public static final class HistoryDetail implements Serializable {
		private static final long serialVersionUID = 1L;
		private final HistoryRow row;
		private final String meetingPoint;

		public HistoryDetail(HistoryRow row, String meetingPoint) {
			this.row = row;
			this.meetingPoint = meetingPoint;
	 }
		public HistoryRow getRow() { return row; }
		public String getMeetingPoint() { return meetingPoint; }
	}
}
