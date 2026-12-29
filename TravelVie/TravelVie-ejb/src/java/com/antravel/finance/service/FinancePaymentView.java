package com.antravel.finance.service;

import com.antravel.entity.Booking;
import com.antravel.entity.CashEntry;
import com.antravel.entity.BookingDocument;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class FinancePaymentView {

	private FinancePaymentView() {}

	public static final class BookingPaymentRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Booking booking;
		private final String tourName;
		private final LocalDateTime startAt;
		private final LocalDateTime endAt;
		private final BigDecimal paidAmount;
		private final BigDecimal missingAmount;
		private final String paymentStatus;
		private final String reconciliationStatus;
		private final boolean overdueUnreconciled;

		public BookingPaymentRow(Booking booking, String tourName,
				LocalDateTime startAt, LocalDateTime endAt,
				BigDecimal paidAmount, BigDecimal missingAmount,
				String paymentStatus, String reconciliationStatus,
				boolean overdueUnreconciled) {
			this.booking = booking;
			this.tourName = tourName;
			this.startAt = startAt;
			this.endAt = endAt;
			this.paidAmount = paidAmount;
			this.missingAmount = missingAmount;
			this.paymentStatus = paymentStatus;
			this.reconciliationStatus = reconciliationStatus;
			this.overdueUnreconciled = overdueUnreconciled;
		}

		public Booking getBooking() { return booking; }
		public String getTourName() { return tourName; }
		public LocalDateTime getStartAt() { return startAt; }
		public LocalDateTime getEndAt() { return endAt; }
		public BigDecimal getPaidAmount() { return paidAmount; }
		public BigDecimal getMissingAmount() { return missingAmount; }
		public String getPaymentStatus() { return paymentStatus; }
		public String getReconciliationStatus() { return reconciliationStatus; }
		public boolean isOverdueUnreconciled() { return overdueUnreconciled; }
	}

	public static final class PaymentTotals implements Serializable {
		private static final long serialVersionUID = 1L;
		private final BigDecimal totalAmount;
		private final BigDecimal paidAmount;
		private final BigDecimal missingAmount;

		public PaymentTotals(BigDecimal totalAmount, BigDecimal paidAmount,
				BigDecimal missingAmount) {
			this.totalAmount = totalAmount;
			this.paidAmount = paidAmount;
			this.missingAmount = missingAmount;
		}

		public BigDecimal getTotalAmount() { return totalAmount; }
		public BigDecimal getPaidAmount() { return paidAmount; }
		public BigDecimal getMissingAmount() { return missingAmount; }
	}

	public static final class BookingPaymentDetail implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Booking booking;
		private final String tourName;
		private final LocalDateTime startAt;
		private final LocalDateTime endAt;
		private final List<CashEntry> entries;
		private final List<BookingDocument> documents;

		public BookingPaymentDetail(Booking booking, String tourName,
				LocalDateTime startAt, LocalDateTime endAt,
				List<CashEntry> entries, List<BookingDocument> documents) {
			this.booking = booking;
			this.tourName = tourName;
			this.startAt = startAt;
			this.endAt = endAt;
			this.entries = List.copyOf(entries);
			this.documents = List.copyOf(documents);
		}

		public Booking getBooking() { return booking; }
		public String getTourName() { return tourName; }
		public LocalDateTime getStartAt() { return startAt; }
		public LocalDateTime getEndAt() { return endAt; }
		public List<CashEntry> getEntries() { return entries; }
		public List<BookingDocument> getDocuments() { return documents; }
	}
}
