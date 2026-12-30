package com.antravel.booking.service;

import com.antravel.entity.Booking;
import com.antravel.entity.BookingDocument;
import com.antravel.entity.AuditLog;
import com.antravel.entity.CashEntry;
import com.antravel.entity.DmInsurance;
import com.antravel.entity.Passenger;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// [BỔ SUNG CỦA LOAN - LIÊN KẾT CHỨC NĂNG]
// View model dùng chung trong lịch sử đặt tour; cung cấp dữ liệu trạng thái
// chuyến khởi hành để giao diện đánh giá sau tour kiểm tra điều kiện hiển thị.

/**
 * Các mô hình chỉ đọc dùng để hiển thị quy trình đặt tour.
 */
public final class BookingView {

	private BookingView() {
	}

	public static final class DepartureOption implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Integer departureId;
		private final String tourName;
		private final LocalDateTime startAt;
		private final LocalDateTime endAt;
		private final BigDecimal adultPrice;
		private final BigDecimal childPrice;
		private final BigDecimal childRate;
		private final int freeCount;
		private final int seatCount;
		private final boolean bookable;
		private final String unavailableReason;

		public DepartureOption(Integer departureId, String tourName,
				LocalDateTime startAt, LocalDateTime endAt,
				BigDecimal adultPrice, BigDecimal childPrice,
				BigDecimal childRate, int freeCount, int seatCount,
				boolean bookable, String unavailableReason) {
			this.departureId = departureId;
			this.tourName = tourName;
			this.startAt = startAt;
			this.endAt = endAt;
			this.adultPrice = adultPrice;
			this.childPrice = childPrice;
			this.childRate = childRate;
			this.freeCount = freeCount;
			this.seatCount = seatCount;
			this.bookable = bookable;
			this.unavailableReason = unavailableReason;
		}

		public Integer getDepartureId() {
			return departureId;
		}

		public String getTourName() {
			return tourName;
		}

		public String getDisplayLabel() {
			String date = startAt == null ? ""
					: startAt.format(DateTimeFormatter.ofPattern(
							"dd/MM/yyyy HH:mm"));
			return tourName + " · " + date + " · "
					+ (bookable ? "Còn " + freeCount + " chỗ"
							: unavailableReason);
		}

		public LocalDateTime getStartAt() {
			return startAt;
		}

		public LocalDateTime getEndAt() {
			return endAt;
		}

		public String getStartAtText() {
			return formatDateTime(startAt);
		}

		public String getEndAtText() {
			return formatDateTime(endAt);
		}

		private static String formatDateTime(LocalDateTime value) {
			return value == null ? "" : value.format(
					DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
		}

		public BigDecimal getAdultPrice() {
			return adultPrice;
		}

		public BigDecimal getChildPrice() {
			return childPrice;
		}

		public BigDecimal getChildRate() {
			return childRate;
		}

		public int getFreeCount() {
			return freeCount;
		}

		public int getSeatCount() {
			return seatCount;
		}

		public int getFreePercent() {
			return seatCount <= 0 ? 0
					: Math.max(0, Math.min(100,
							(int) Math.round(freeCount * 100.0 / seatCount)));
		}

		public boolean isBookable() {
			return bookable;
		}

		public String getUnavailableReason() {
			return unavailableReason;
		}

		public boolean isAlmostFull() {
			return freeCount > 0 && freeCount <= 5;
		}
	}

	public static final class InsuranceOption implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Integer insuranceId;
		private final String planName;
		private final String partnerName;
		private final String benefits;
		private final BigDecimal fee;
		private final boolean eligible;
		private final String reason;

		public InsuranceOption(Integer insuranceId, String planName,
				String partnerName, String benefits, BigDecimal fee,
				boolean eligible, String reason) {
			this.insuranceId = insuranceId;
			this.planName = planName;
			this.partnerName = partnerName;
			this.benefits = benefits;
			this.fee = fee;
			this.eligible = eligible;
			this.reason = reason;
		}

		public Integer getInsuranceId() {
			return insuranceId;
		}

		public String getPlanName() {
			return planName;
		}

		public String getPartnerName() {
			return partnerName;
		}

		public String getBenefits() {
			return benefits;
		}

		public BigDecimal getFee() {
			return fee;
		}

		public boolean isEligible() {
			return eligible;
		}

		public String getReason() {
			return reason;
		}
	}

	public static final class CustomerInfo implements Serializable {

		private static final long serialVersionUID = 1L;
		private final String fullName;
		private final String phone;
		private final String email;

		public CustomerInfo(String fullName, String phone, String email) {
			this.fullName = fullName;
			this.phone = phone;
			this.email = email;
		}

		public String getFullName() {
			return fullName;
		}

		public String getPhone() {
			return phone;
		}

		public String getEmail() {
			return email;
		}
	}

	public static final class GuestSuggestion implements Serializable {

		private static final long serialVersionUID = 1L;
		private final String contactName;
		private final String contactPhone;
		private final String contactEmail;

		public GuestSuggestion(String contactName, String contactPhone,
				String contactEmail) {
			this.contactName = contactName;
			this.contactPhone = contactPhone;
			this.contactEmail = contactEmail;
		}

		public String getContactName() {
			return contactName;
		}

		public String getContactPhone() {
			return contactPhone;
		}

		public String getContactEmail() {
			return contactEmail;
		}

		public String getDisplayName() {
			return contactName + " · " + contactPhone;
		}
	}

	public static final class OperatorReceipt implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Booking booking;
		private final String tourName;
		private final LocalDateTime startAt;
		private final LocalDateTime endAt;
		private final List<Passenger> passengers;

		public OperatorReceipt(Booking booking, String tourName,
				LocalDateTime startAt, LocalDateTime endAt,
				List<Passenger> passengers) {
			this.booking = booking;
			this.tourName = tourName;
			this.startAt = startAt;
			this.endAt = endAt;
			this.passengers = List.copyOf(passengers);
		}

		public Booking getBooking() {
			return booking;
		}

		public String getTourName() {
			return tourName;
		}

		public LocalDateTime getStartAt() {
			return startAt;
		}

		public LocalDateTime getEndAt() {
			return endAt;
		}

		public List<Passenger> getPassengers() {
			return passengers;
		}
	}

	public static final class Quote implements Serializable {

		private static final long serialVersionUID = 1L;
		private final BigDecimal adultFare;
		private final BigDecimal childFare;
		private final BigDecimal insuranceFee;
		private final BigDecimal total;
		private final String insuranceMessage;

		public Quote(BigDecimal adultFare, BigDecimal childFare,
				BigDecimal insuranceFee, BigDecimal total,
				String insuranceMessage) {
			this.adultFare = adultFare;
			this.childFare = childFare;
			this.insuranceFee = insuranceFee;
			this.total = total;
			this.insuranceMessage = insuranceMessage;
		}

		public BigDecimal getAdultFare() {
			return adultFare;
		}

		public BigDecimal getChildFare() {
			return childFare;
		}

		public BigDecimal getInsuranceFee() {
			return insuranceFee;
		}

		public BigDecimal getTotal() {
			return total;
		}

		public String getInsuranceMessage() {
			return insuranceMessage;
		}
	}

	public static final class DepartureSummary implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Integer departureId;
		private final String tourName;
		private final LocalDateTime startAt;
		private final LocalDateTime endAt;
		private final String vehicleName;
		private final String plateNumber;
		private final String driverName;
		private final String guideName;
		private final int seatCount;
		private final int soldCount;
		private final int freeCount;
		private final Map<String, Long> bookingCounts;

		public DepartureSummary(Integer departureId, String tourName,
				LocalDateTime startAt, LocalDateTime endAt,
				String vehicleName, String plateNumber, String driverName,
				String guideName, int seatCount, int soldCount, int freeCount,
				Map<String, Long> bookingCounts) {
			this.departureId = departureId;
			this.tourName = tourName;
			this.startAt = startAt;
			this.endAt = endAt;
			this.vehicleName = vehicleName;
			this.plateNumber = plateNumber;
			this.driverName = driverName;
			this.guideName = guideName;
			this.seatCount = seatCount;
			this.soldCount = soldCount;
			this.freeCount = freeCount;
			this.bookingCounts = Collections.unmodifiableMap(
					new LinkedHashMap<>(bookingCounts));
		}

		public Integer getDepartureId() { return departureId; }
		public String getTourName() { return tourName; }
		public LocalDateTime getStartAt() { return startAt; }
		public LocalDateTime getEndAt() { return endAt; }
		public String getVehicleName() { return vehicleName; }
		public String getPlateNumber() { return plateNumber; }
		public String getDriverName() { return driverName; }
		public String getGuideName() { return guideName; }
		public int getSeatCount() { return seatCount; }
		public int getSoldCount() { return soldCount; }
		public int getFreeCount() { return freeCount; }
		public Map<String, Long> getBookingCounts() { return bookingCounts; }

		public long getCountForStatus(String status) {
			return bookingCounts.getOrDefault(status, 0L);
		}

		public int getSoldPercent() {
			return seatCount <= 0 ? 0
					: Math.max(0, Math.min(100,
							(int) Math.round(soldCount * 100.0 / seatCount)));
		}
	}

	public static final class DepartureBookingRow implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Booking booking;
		private final String paymentLabel;

		public DepartureBookingRow(Booking booking, String paymentLabel) {
			this.booking = booking;
			this.paymentLabel = paymentLabel;
		}

		public Booking getBooking() { return booking; }
		public String getPaymentLabel() { return paymentLabel; }

		public long getHoldUntilEpochMillis() {
			return booking.getHoldUntil() == null ? 0L
					: booking.getHoldUntil().atZone(
							ZoneId.of("Asia/Ho_Chi_Minh"))
							.toInstant().toEpochMilli();
		}

		public String getPaymentStyleClass() {
			if ("Đã thu đủ".equals(paymentLabel)) {
				return "badge-success";
			}
			return "Chờ xác nhận".equals(paymentLabel)
					? "badge-processing" : "badge-muted";
		}
	}

	public static final class PassengerExportRow implements Serializable {

		private static final long serialVersionUID = 1L;
		private final String fullName;
		private final java.time.LocalDate birthDate;
		private final String phone;
		private final Integer bookingId;

		public PassengerExportRow(String fullName,
				java.time.LocalDate birthDate, String phone, Integer bookingId) {
			this.fullName = fullName;
			this.birthDate = birthDate;
			this.phone = phone;
			this.bookingId = bookingId;
		}

		public String getFullName() { return fullName; }
		public java.time.LocalDate getBirthDate() { return birthDate; }
		public String getPhone() { return phone; }
		public Integer getBookingId() { return bookingId; }
	}

	public static final class DepartureBookingDetail implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Booking booking;
		private final List<Passenger> passengers;
		private final DmInsurance insurance;
		private final List<CashEntry> transactions;
		private final List<BookingDocument> documents;
		private final List<AuditLog> statusHistory;

		public DepartureBookingDetail(Booking booking, List<Passenger> passengers,
				DmInsurance insurance, List<CashEntry> transactions,
				List<BookingDocument> documents, List<AuditLog> statusHistory) {
			this.booking = booking;
			this.passengers = List.copyOf(passengers);
			this.insurance = insurance;
			this.transactions = List.copyOf(transactions);
			this.documents = List.copyOf(documents);
			this.statusHistory = List.copyOf(statusHistory);
		}

		public Booking getBooking() { return booking; }
		public List<Passenger> getPassengers() { return passengers; }
		public DmInsurance getInsurance() { return insurance; }
		public List<CashEntry> getTransactions() { return transactions; }
		public List<BookingDocument> getDocuments() { return documents; }
		public List<AuditLog> getStatusHistory() { return statusHistory; }
	}

	public static final class PendingBookingRow implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Booking booking;
		private final String tourName;
		private final LocalDateTime departureStartAt;
		private final BigDecimal paidAmount;
		private final boolean resent;
		private final long waitingMinutes;

		public PendingBookingRow(Booking booking, String tourName,
				LocalDateTime departureStartAt, BigDecimal paidAmount,
				boolean resent, long waitingMinutes) {
			this.booking = booking;
			this.tourName = tourName;
			this.departureStartAt = departureStartAt;
			this.paidAmount = paidAmount;
			this.resent = resent;
			this.waitingMinutes = waitingMinutes;
		}

		public Booking getBooking() { return booking; }
		public String getTourName() { return tourName; }
		public LocalDateTime getDepartureStartAt() { return departureStartAt; }
		public BigDecimal getPaidAmount() { return paidAmount; }
		public boolean isResent() { return resent; }
		public long getWaitingMinutes() { return waitingMinutes; }
	}

	public static final class RefundPreviewPolicy implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Integer minDays;
		private final BigDecimal refundRate;
		private final boolean applied;

		public RefundPreviewPolicy(Integer minDays, BigDecimal refundRate,
				boolean applied) {
			this.minDays = minDays;
			this.refundRate = refundRate;
			this.applied = applied;
		}

		public Integer getMinDays() { return minDays; }
		public BigDecimal getRefundRate() { return refundRate; }
		public boolean isApplied() { return applied; }
	}

	public static final class RefundPreview implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Booking booking;
		private final BigDecimal paidAmount;
		private final int daysRemaining;
		private final BigDecimal refundRate;
		private final BigDecimal refundAmount;
		private final BigDecimal retainedAmount;
		private final List<RefundPreviewPolicy> policies;
		private final boolean holdingOnly;

		public RefundPreview(Booking booking, BigDecimal paidAmount,
				int daysRemaining, BigDecimal refundRate,
				BigDecimal refundAmount, BigDecimal retainedAmount,
				List<RefundPreviewPolicy> policies, boolean holdingOnly) {
			this.booking = booking;
			this.paidAmount = paidAmount;
			this.daysRemaining = daysRemaining;
			this.refundRate = refundRate;
			this.refundAmount = refundAmount;
			this.retainedAmount = retainedAmount;
			this.policies = List.copyOf(policies);
			this.holdingOnly = holdingOnly;
		}

		public Booking getBooking() { return booking; }
		public BigDecimal getPaidAmount() { return paidAmount; }
		public int getDaysRemaining() { return daysRemaining; }
		public BigDecimal getRefundRate() { return refundRate; }
		public BigDecimal getRefundAmount() { return refundAmount; }
		public BigDecimal getRetainedAmount() { return retainedAmount; }
		public List<RefundPreviewPolicy> getPolicies() { return policies; }
		public boolean isHoldingOnly() { return holdingOnly; }
	}

	public static final class CustomerHistoryRow implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Booking booking;
		private final Integer tourId;
		private final String tourName;
		private final String imageUrl;
		private final LocalDateTime startAt;
		private final LocalDateTime endAt;
		private final String vehicleName;
		private final String plateNumber;
		private final String departureStatus;
		private final boolean hasTransactions;
		private final LocalDateTime latestPaidAt;
		private final BigDecimal paidAmount;

		public CustomerHistoryRow(Booking booking, Integer tourId,
				String tourName, String imageUrl, LocalDateTime startAt,
				LocalDateTime endAt, String vehicleName, String plateNumber,
				String departureStatus,
				boolean hasTransactions,
				LocalDateTime latestPaidAt, BigDecimal paidAmount) {
			this.booking = booking;
			this.tourId = tourId;
			this.tourName = tourName;
			this.imageUrl = imageUrl;
			this.startAt = startAt;
			this.endAt = endAt;
			this.vehicleName = vehicleName;
			this.plateNumber = plateNumber;
			this.departureStatus = departureStatus;
			this.hasTransactions = hasTransactions;
			this.latestPaidAt = latestPaidAt;
			this.paidAmount = paidAmount == null ? BigDecimal.ZERO : paidAmount;
		}

		public Booking getBooking() { return booking; }
		public Integer getTourId() { return tourId; }
		public String getTourName() { return tourName; }
		public String getImageUrl() { return imageUrl; }
		public LocalDateTime getStartAt() { return startAt; }
		public LocalDateTime getEndAt() { return endAt; }
		public String getVehicleName() { return vehicleName; }
		public String getPlateNumber() { return plateNumber; }
		public String getDepartureStatus() { return departureStatus; }
		public boolean isHasTransactions() { return hasTransactions; }
		public LocalDateTime getLatestPaidAt() { return latestPaidAt; }
		public BigDecimal getPaidAmount() { return paidAmount; }

		public long getHoldUntilEpochMillis() {
			return booking.getHoldUntil() == null ? 0L
					: booking.getHoldUntil().atZone(
							ZoneId.of("Asia/Ho_Chi_Minh"))
							.toInstant().toEpochMilli();
		}
	}

	public static final class CustomerBookingDetail implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Booking booking;
		private final Integer tourId;
		private final String tourName;
		private final String imageUrl;
		private final LocalDateTime startAt;
		private final LocalDateTime endAt;
		private final String meetingPoint;
		private final String vehicleName;
		private final String plateNumber;
		private final List<Passenger> passengers;
		private final DmInsurance insurance;
		private final List<CashEntry> transactions;
		private final List<BookingDocument> documents;
		private final List<AuditLog> timeline;

		public CustomerBookingDetail(Booking booking, Integer tourId,
				String tourName, String imageUrl, LocalDateTime startAt,
				LocalDateTime endAt, String meetingPoint, String vehicleName,
				String plateNumber,
				List<Passenger> passengers, DmInsurance insurance,
				List<CashEntry> transactions, List<BookingDocument> documents,
				List<AuditLog> timeline) {
			this.booking = booking;
			this.tourId = tourId;
			this.tourName = tourName;
			this.imageUrl = imageUrl;
			this.startAt = startAt;
			this.endAt = endAt;
			this.meetingPoint = meetingPoint;
			this.vehicleName = vehicleName;
			this.plateNumber = plateNumber;
			this.passengers = List.copyOf(passengers);
			this.insurance = insurance;
			this.transactions = List.copyOf(transactions);
			this.documents = List.copyOf(documents);
			this.timeline = List.copyOf(timeline);
		}

		public Booking getBooking() { return booking; }
		public Integer getTourId() { return tourId; }
		public String getTourName() { return tourName; }
		public String getImageUrl() { return imageUrl; }
		public LocalDateTime getStartAt() { return startAt; }
		public LocalDateTime getEndAt() { return endAt; }
		public String getMeetingPoint() { return meetingPoint; }
		public String getVehicleName() { return vehicleName; }
		public String getPlateNumber() { return plateNumber; }
		public List<Passenger> getPassengers() { return passengers; }
		public DmInsurance getInsurance() { return insurance; }
		public List<CashEntry> getTransactions() { return transactions; }
		public List<BookingDocument> getDocuments() { return documents; }
		public List<AuditLog> getTimeline() { return timeline; }
	}

	public static final class BatchConfirmResult implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Integer bookingId;
		private final boolean success;
		private final String message;

		public BatchConfirmResult(Integer bookingId, boolean success,
				String message) {
			this.bookingId = bookingId;
			this.success = success;
			this.message = message;
		}

		public Integer getBookingId() { return bookingId; }
		public boolean isSuccess() { return success; }
		public String getMessage() { return message; }
	}

}
