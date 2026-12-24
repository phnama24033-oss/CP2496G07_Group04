package com.antravel.booking.service;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class DepartureCancellationResult implements Serializable {

	private static final long serialVersionUID = 1L;
	private final int cancelledCount;
	private final int skippedCount;
	private final int errorCount;
	private final BigDecimal totalRefundAmount;
	private final List<BookingCancellationError> errors;

	public DepartureCancellationResult(int cancelledCount, int skippedCount,
			int errorCount, BigDecimal totalRefundAmount,
			List<BookingCancellationError> errors) {
		this.cancelledCount = cancelledCount;
		this.skippedCount = skippedCount;
		this.errorCount = errorCount;
		this.totalRefundAmount = totalRefundAmount == null
				? BigDecimal.ZERO : totalRefundAmount;
		this.errors = Collections.unmodifiableList(
				new ArrayList<>(errors == null
						? Collections.emptyList() : errors));
	}

	public int getCancelledCount() { return cancelledCount; }
	public int getSkippedCount() { return skippedCount; }
	public int getErrorCount() { return errorCount; }
	public BigDecimal getTotalRefundAmount() { return totalRefundAmount; }
	public List<BookingCancellationError> getErrors() { return errors; }

	public String getSummaryMessage() {
		return "Đã hủy " + cancelledCount + " đơn, bỏ qua "
				+ skippedCount + " đơn, " + errorCount
				+ " đơn lỗi. Tổng tiền cần hoàn: "
				+ totalRefundAmount.setScale(0,
						java.math.RoundingMode.HALF_UP).toPlainString()
				+ " ₫.";
	}

	public static final class BookingCancellationError
			implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Integer bookingId;
		private final String reason;

		public BookingCancellationError(Integer bookingId, String reason) {
			this.bookingId = bookingId;
			this.reason = reason;
		}

		public Integer getBookingId() { return bookingId; }
		public String getReason() { return reason; }
	}
}
