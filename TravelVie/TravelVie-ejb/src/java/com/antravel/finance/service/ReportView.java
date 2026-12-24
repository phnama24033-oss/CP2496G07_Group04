package com.antravel.finance.service;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

public final class ReportView {
	private ReportView() {}

	public static final class AmountRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final String label;
		private final String key;
		private final BigDecimal amount;
		private final BigDecimal inAmount;
		private final BigDecimal outAmount;

		public AmountRow(String label, String key, BigDecimal amount,
				BigDecimal inAmount, BigDecimal outAmount) {
			this.label = label;
			this.key = key;
			this.amount = amount;
			this.inAmount = inAmount;
			this.outAmount = outAmount;
	 }
		public String getLabel() { return label; }
		public String getKey() { return key; }
		public BigDecimal getAmount() { return amount; }
		public BigDecimal getInAmount() { return inAmount; }
		public BigDecimal getOutAmount() { return outAmount; }
	}

	public static final class DebtRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final String partnerName;
		private final String partnerType;
		private final BigDecimal debtAmount;
		private final BigDecimal paidAmount;
		private final BigDecimal remainingAmount;

		public DebtRow(String partnerName, String partnerType,
				BigDecimal debtAmount, BigDecimal paidAmount,
				BigDecimal remainingAmount) {
			this.partnerName = partnerName;
			this.partnerType = partnerType;
			this.debtAmount = debtAmount;
			this.paidAmount = paidAmount;
			this.remainingAmount = remainingAmount;
	 }
		public String getPartnerName() { return partnerName; }
		public String getPartnerType() { return partnerType; }
		public BigDecimal getDebtAmount() { return debtAmount; }
		public BigDecimal getPaidAmount() { return paidAmount; }
		public BigDecimal getRemainingAmount() { return remainingAmount; }
	}

	public static final class FinanceReport implements Serializable {
		private static final long serialVersionUID = 1L;
		private final BigDecimal totalIn;
		private final BigDecimal totalOut;
		private final BigDecimal difference;
		private final BigDecimal outputTax;
		private final BigDecimal inputTax;
		private final BigDecimal payableTax;
		private final BigDecimal debtRemaining;
		private final BigDecimal pendingRefund;
		private final List<AmountRow> periodRows;
		private final List<AmountRow> typeRows;
		private final List<DebtRow> debtRows;
		private final BigDecimal previousDifference;
		private final BigDecimal differencePercent;

		public FinanceReport(BigDecimal totalIn, BigDecimal totalOut,
				BigDecimal difference, BigDecimal outputTax,
				BigDecimal inputTax, BigDecimal payableTax,
				BigDecimal debtRemaining, BigDecimal pendingRefund,
				List<AmountRow> periodRows, List<AmountRow> typeRows,
				List<DebtRow> debtRows, BigDecimal previousDifference,
				BigDecimal differencePercent) {
			this.totalIn = totalIn;
			this.totalOut = totalOut;
			this.difference = difference;
			this.outputTax = outputTax;
			this.inputTax = inputTax;
			this.payableTax = payableTax;
			this.debtRemaining = debtRemaining;
			this.pendingRefund = pendingRefund;
			this.periodRows = List.copyOf(periodRows);
			this.typeRows = List.copyOf(typeRows);
			this.debtRows = List.copyOf(debtRows);
			this.previousDifference = previousDifference;
			this.differencePercent = differencePercent;
	 }
		public BigDecimal getTotalIn() { return totalIn; }
		public BigDecimal getTotalOut() { return totalOut; }
		public BigDecimal getDifference() { return difference; }
		public BigDecimal getOutputTax() { return outputTax; }
		public BigDecimal getInputTax() { return inputTax; }
		public BigDecimal getPayableTax() { return payableTax; }
		public BigDecimal getDebtRemaining() { return debtRemaining; }
		public BigDecimal getPendingRefund() { return pendingRefund; }
		public List<AmountRow> getPeriodRows() { return periodRows; }
		public List<AmountRow> getTypeRows() { return typeRows; }
		public List<DebtRow> getDebtRows() { return debtRows; }
		public BigDecimal getPreviousDifference() { return previousDifference; }
		public BigDecimal getDifferencePercent() { return differencePercent; }
	}

	public static final class RevenueReport implements Serializable {
		private static final long serialVersionUID = 1L;
		private final BigDecimal totalRevenue;
		private final BigDecimal insuranceRevenue;
		private final List<AmountRow> periodRows;
		private final List<AmountRow> tourRows;
		private final List<AmountRow> categoryRows;
		private final BigDecimal previousRevenue;
		private final BigDecimal differencePercent;

		public RevenueReport(BigDecimal totalRevenue,
				BigDecimal insuranceRevenue, List<AmountRow> periodRows,
				List<AmountRow> tourRows, List<AmountRow> categoryRows,
				BigDecimal previousRevenue, BigDecimal differencePercent) {
			this.totalRevenue = totalRevenue;
			this.insuranceRevenue = insuranceRevenue;
			this.periodRows = List.copyOf(periodRows);
			this.tourRows = List.copyOf(tourRows);
			this.categoryRows = List.copyOf(categoryRows);
			this.previousRevenue = previousRevenue;
			this.differencePercent = differencePercent;
	 }
		public BigDecimal getTotalRevenue() { return totalRevenue; }
		public BigDecimal getInsuranceRevenue() { return insuranceRevenue; }
		public List<AmountRow> getPeriodRows() { return periodRows; }
		public List<AmountRow> getTourRows() { return tourRows; }
		public List<AmountRow> getCategoryRows() { return categoryRows; }
		public BigDecimal getPreviousRevenue() { return previousRevenue; }
		public BigDecimal getDifferencePercent() { return differencePercent; }
	}

	public static final class BookingDetailRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Integer bookingId;
		private final String customerName;
		private final String tourName;
		private final String departureName;
		private final String status;
		private final BigDecimal totalAmount;
		private final BigDecimal paidAmount;
		private final java.time.LocalDateTime createdAt;

		public BookingDetailRow(Integer bookingId, String customerName,
				String tourName, String departureName, String status,
				BigDecimal totalAmount, BigDecimal paidAmount,
				java.time.LocalDateTime createdAt) {
			this.bookingId = bookingId;
			this.customerName = customerName;
			this.tourName = tourName;
			this.departureName = departureName;
			this.status = status;
			this.totalAmount = totalAmount;
			this.paidAmount = paidAmount;
			this.createdAt = createdAt;
	 }
		public Integer getBookingId() { return bookingId; }
		public String getCustomerName() { return customerName; }
		public String getTourName() { return tourName; }
		public String getDepartureName() { return departureName; }
		public String getStatus() { return status; }
		public BigDecimal getTotalAmount() { return totalAmount; }
		public BigDecimal getPaidAmount() { return paidAmount; }
		public java.time.LocalDateTime getCreatedAt() { return createdAt; }
	}

	public static final class BookingDetailPage implements Serializable {
		private static final long serialVersionUID = 1L;
		private final List<BookingDetailRow> rows;
		private final BigDecimal totalAmount;
		private final BigDecimal paidAmount;

		public BookingDetailPage(List<BookingDetailRow> rows,
				BigDecimal totalAmount, BigDecimal paidAmount) {
			this.rows = List.copyOf(rows);
			this.totalAmount = totalAmount;
			this.paidAmount = paidAmount;
	 }
		public List<BookingDetailRow> getRows() { return rows; }
		public BigDecimal getTotalAmount() { return totalAmount; }
		public BigDecimal getPaidAmount() { return paidAmount; }
	}

	public static final class PendingAdminRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final com.antravel.entity.Booking booking;
		private final String tourName;
		private final BigDecimal paidAmount;
		private final long waitingMinutes;
		private final boolean resent;

		public PendingAdminRow(com.antravel.entity.Booking booking,
				String tourName, BigDecimal paidAmount,
				long waitingMinutes, boolean resent) {
			this.booking = booking;
			this.tourName = tourName;
			this.paidAmount = paidAmount;
			this.waitingMinutes = waitingMinutes;
			this.resent = resent;
	 }
		public com.antravel.entity.Booking getBooking() { return booking; }
		public String getTourName() { return tourName; }
		public BigDecimal getPaidAmount() { return paidAmount; }
		public long getWaitingMinutes() { return waitingMinutes; }
		public boolean isResent() { return resent; }
	}

	public static final class AdminDashboard implements Serializable {
		private static final long serialVersionUID = 1L;
		private final java.util.Map<String, Long> bookingCounts;
		private final BigDecimal currentRevenue;
		private final BigDecimal previousRevenue;
		private final BigDecimal fillRate;
		private final long pendingCount;
		private final long openSosCount;
		private final List<AmountRow> periodRows;
		private final List<AmountRow> topTours;
		private final List<AmountRow> topNearFull;

		public AdminDashboard(java.util.Map<String, Long> bookingCounts,
				BigDecimal currentRevenue, BigDecimal previousRevenue,
				BigDecimal fillRate, long pendingCount, long openSosCount,
				List<AmountRow> periodRows, List<AmountRow> topTours,
				List<AmountRow> topNearFull) {
			this.bookingCounts = new java.util.LinkedHashMap<>(bookingCounts);
			this.currentRevenue = currentRevenue;
			this.previousRevenue = previousRevenue;
			this.fillRate = fillRate;
			this.pendingCount = pendingCount;
			this.openSosCount = openSosCount;
			this.periodRows = List.copyOf(periodRows);
			this.topTours = List.copyOf(topTours);
			this.topNearFull = List.copyOf(topNearFull);
	 }
		public java.util.Map<String, Long> getBookingCounts() { return bookingCounts; }
		public BigDecimal getCurrentRevenue() { return currentRevenue; }
		public BigDecimal getPreviousRevenue() { return previousRevenue; }
		public BigDecimal getFillRate() { return fillRate; }
		public long getPendingCount() { return pendingCount; }
		public long getOpenSosCount() { return openSosCount; }
		public List<AmountRow> getPeriodRows() { return periodRows; }
		public List<AmountRow> getTopTours() { return topTours; }
		public List<AmountRow> getTopNearFull() { return topNearFull; }
	}

	public static final class TourReportRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Integer tourId;
		private final String tourName;
		private final String tourType;
		private final long departureCount;
		private final long bookingCount;
		private final long passengerCount;
		private final BigDecimal revenue;
		private final BigDecimal cancellationRate;
		private final BigDecimal averageRating;

		public TourReportRow(Integer tourId, String tourName,
				String tourType, long departureCount, long bookingCount,
				long passengerCount, BigDecimal revenue,
				BigDecimal cancellationRate, BigDecimal averageRating) {
			this.tourId = tourId;
			this.tourName = tourName;
			this.tourType = tourType;
			this.departureCount = departureCount;
			this.bookingCount = bookingCount;
			this.passengerCount = passengerCount;
			this.revenue = revenue;
			this.cancellationRate = cancellationRate;
			this.averageRating = averageRating;
	 }
		public Integer getTourId() { return tourId; }
		public String getTourName() { return tourName; }
		public String getTourType() { return tourType; }
		public long getDepartureCount() { return departureCount; }
		public long getBookingCount() { return bookingCount; }
		public long getPassengerCount() { return passengerCount; }
		public BigDecimal getRevenue() { return revenue; }
		public BigDecimal getCancellationRate() { return cancellationRate; }
		public BigDecimal getAverageRating() { return averageRating; }
	}

	public static final class GuideReportRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Integer guideId;
		private final String guideName;
		private final long departureCount;
		private final long passengerCount;
		private final BigDecimal revenue;
		private final BigDecimal commissionPaid;
		private final BigDecimal averageRating;
		private final long delayCount;

		public GuideReportRow(Integer guideId, String guideName,
				long departureCount, long passengerCount,
				BigDecimal revenue, BigDecimal commissionPaid,
				BigDecimal averageRating, long delayCount) {
			this.guideId = guideId;
			this.guideName = guideName;
			this.departureCount = departureCount;
			this.passengerCount = passengerCount;
			this.revenue = revenue;
			this.commissionPaid = commissionPaid;
			this.averageRating = averageRating;
			this.delayCount = delayCount;
	 }
		public Integer getGuideId() { return guideId; }
		public String getGuideName() { return guideName; }
		public long getDepartureCount() { return departureCount; }
		public long getPassengerCount() { return passengerCount; }
		public BigDecimal getRevenue() { return revenue; }
		public BigDecimal getCommissionPaid() { return commissionPaid; }
		public BigDecimal getAverageRating() { return averageRating; }
		public long getDelayCount() { return delayCount; }
	}

	public static final class CategoryReportRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Integer categoryId;
		private final String categoryName;
		private final long bookingCount;
		private final BigDecimal revenue;
		private final BigDecimal sharePercent;

		public CategoryReportRow(Integer categoryId, String categoryName,
				long bookingCount, BigDecimal revenue,
				BigDecimal sharePercent) {
			this.categoryId = categoryId;
			this.categoryName = categoryName;
			this.bookingCount = bookingCount;
			this.revenue = revenue;
			this.sharePercent = sharePercent;
	 }
		public Integer getCategoryId() { return categoryId; }
		public String getCategoryName() { return categoryName; }
		public long getBookingCount() { return bookingCount; }
		public BigDecimal getRevenue() { return revenue; }
		public BigDecimal getSharePercent() { return sharePercent; }
	}

	public static final class DelayReportRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Integer departureId;
		private final String tourName;
		private final long checkinCount;
		private final long delayCount;
		private final BigDecimal maxDelayMinutes;
		private final BigDecimal delayRate;

		public DelayReportRow(Integer departureId, String tourName,
				long checkinCount, long delayCount,
				BigDecimal maxDelayMinutes, BigDecimal delayRate) {
			this.departureId = departureId;
			this.tourName = tourName;
			this.checkinCount = checkinCount;
			this.delayCount = delayCount;
			this.maxDelayMinutes = maxDelayMinutes;
			this.delayRate = delayRate;
	 }
		public Integer getDepartureId() { return departureId; }
		public String getTourName() { return tourName; }
		public long getCheckinCount() { return checkinCount; }
		public long getDelayCount() { return delayCount; }
		public BigDecimal getMaxDelayMinutes() { return maxDelayMinutes; }
		public BigDecimal getDelayRate() { return delayRate; }
	}

	public static final class CreatorTourRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Integer tourId;
		private final String tourName;
		private final long departureCount;
		private final long bookingCount;
		private final long passengerCount;
		private final BigDecimal revenue;
		private final BigDecimal averageRating;

		public CreatorTourRow(Integer tourId, String tourName,
				long departureCount, long bookingCount,
				long passengerCount, BigDecimal revenue,
				BigDecimal averageRating) {
			this.tourId = tourId;
			this.tourName = tourName;
			this.departureCount = departureCount;
			this.bookingCount = bookingCount;
			this.passengerCount = passengerCount;
			this.revenue = revenue;
			this.averageRating = averageRating;
	 }
		public Integer getTourId() { return tourId; }
		public String getTourName() { return tourName; }
		public long getDepartureCount() { return departureCount; }
		public long getBookingCount() { return bookingCount; }
		public long getPassengerCount() { return passengerCount; }
		public BigDecimal getRevenue() { return revenue; }
		public BigDecimal getAverageRating() { return averageRating; }
	}

	public static final class CreatorDepartureRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Integer departureId;
		private final java.time.LocalDateTime startAt;
		private final java.time.LocalDateTime endAt;
		private final long bookingCount;
		private final long passengerCount;
		private final BigDecimal revenue;

		public CreatorDepartureRow(Integer departureId,
				java.time.LocalDateTime startAt,
				java.time.LocalDateTime endAt,
				long bookingCount, long passengerCount,
				BigDecimal revenue) {
			this.departureId = departureId;
			this.startAt = startAt;
			this.endAt = endAt;
			this.bookingCount = bookingCount;
			this.passengerCount = passengerCount;
			this.revenue = revenue;
	 }
		public Integer getDepartureId() { return departureId; }
		public java.time.LocalDateTime getStartAt() { return startAt; }
		public java.time.LocalDateTime getEndAt() { return endAt; }
		public long getBookingCount() { return bookingCount; }
		public long getPassengerCount() { return passengerCount; }
		public BigDecimal getRevenue() { return revenue; }
	}

	public static final class CreatorRevenueReport implements Serializable {
		private static final long serialVersionUID = 1L;
		private final BigDecimal revenue;
		private final long bookingCount;
		private final long passengerCount;
		private final BigDecimal cancellationRate;
		private final BigDecimal previousRevenue;
		private final BigDecimal differencePercent;
		private final List<AmountRow> periodRows;
		private final List<CreatorTourRow> tourRows;
		private final List<CreatorDepartureRow> departureRows;

		public CreatorRevenueReport(BigDecimal revenue,
				long bookingCount, long passengerCount,
				BigDecimal cancellationRate, BigDecimal previousRevenue,
				BigDecimal differencePercent, List<AmountRow> periodRows,
				List<CreatorTourRow> tourRows,
				List<CreatorDepartureRow> departureRows) {
			this.revenue = revenue;
			this.bookingCount = bookingCount;
			this.passengerCount = passengerCount;
			this.cancellationRate = cancellationRate;
			this.previousRevenue = previousRevenue;
			this.differencePercent = differencePercent;
			this.periodRows = List.copyOf(periodRows);
			this.tourRows = List.copyOf(tourRows);
			this.departureRows = List.copyOf(departureRows);
	 }
		public BigDecimal getRevenue() { return revenue; }
		public long getBookingCount() { return bookingCount; }
		public long getPassengerCount() { return passengerCount; }
		public BigDecimal getCancellationRate() { return cancellationRate; }
		public BigDecimal getPreviousRevenue() { return previousRevenue; }
		public BigDecimal getDifferencePercent() { return differencePercent; }
		public List<AmountRow> getPeriodRows() { return periodRows; }
		public List<CreatorTourRow> getTourRows() { return tourRows; }
		public List<CreatorDepartureRow> getDepartureRows() {
			return departureRows;
	 }
	}
}
