package com.antravel.finance.service;

import com.antravel.common.BusinessRules;
import com.antravel.entity.BookingDocument;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Dữ liệu giao dịch được phép hiển thị cho khách hàng.
 */
public final class PaymentView {

	private PaymentView() {
	}

	public static final class ExceptionLists implements Serializable {
		private static final long serialVersionUID = 1L;
		private final java.util.List<com.antravel.entity.CashEntry> hanging;
		private final java.util.List<com.antravel.entity.CashEntry> failed;
		private final java.util.List<com.antravel.entity.CashEntry> lateMoney;
		private final java.util.List<com.antravel.entity.CashEntry> mismatched;

		public ExceptionLists(
				java.util.List<com.antravel.entity.CashEntry> hanging,
				java.util.List<com.antravel.entity.CashEntry> failed,
				java.util.List<com.antravel.entity.CashEntry> lateMoney,
				java.util.List<com.antravel.entity.CashEntry> mismatched) {
			this.hanging = hanging;
			this.failed = failed;
			this.lateMoney = lateMoney;
			this.mismatched = mismatched;
		}

		public java.util.List<com.antravel.entity.CashEntry> getHanging() {
			return hanging;
		}
		public java.util.List<com.antravel.entity.CashEntry> getFailed() {
			return failed;
		}
		public java.util.List<com.antravel.entity.CashEntry> getLateMoney() {
			return lateMoney;
		}
		public java.util.List<com.antravel.entity.CashEntry> getMismatched() {
			return mismatched;
		}
	}

	public static final class Transaction implements Serializable {

		private static final long serialVersionUID = 1L;

		private final Integer entryId;
		private final Integer bookingId;
		private final String referenceCode;
		private final String entryType;
		private final String status;
		private final String payMethod;
		private final BigDecimal amount;
		private final String note;
		private final LocalDateTime entryAt;
		private final LocalDateTime holdUntil;
		private final Integer createdBy;

		public Transaction(Integer entryId, Integer bookingId,
				String referenceCode, String entryType, String status,
				String payMethod, BigDecimal amount, String note,
				LocalDateTime entryAt, LocalDateTime holdUntil,
				Integer createdBy) {
			this.entryId = entryId;
			this.bookingId = bookingId;
			this.referenceCode = referenceCode;
			this.entryType = entryType;
			this.status = status;
			this.payMethod = payMethod;
			this.amount = amount;
			this.note = note;
			this.entryAt = entryAt;
			this.holdUntil = holdUntil;
			this.createdBy = createdBy;
		}

		public Integer getEntryId() {
			return entryId;
		}

		public Integer getBookingId() {
			return bookingId;
		}

		public String getReferenceCode() {
			return referenceCode;
		}

		public String getEntryType() {
			return entryType;
		}

		public String getStatus() {
			return status;
		}

		public String getPayMethod() {
			return payMethod;
		}

		public BigDecimal getAmount() {
			return amount;
		}

		public String getNote() {
			return note;
		}

		public LocalDateTime getEntryAt() {
			return entryAt;
		}

		public LocalDateTime getHoldUntil() {
			return holdUntil;
		}

		public Integer getCreatedBy() {
			return createdBy;
		}

		public long getGatewayDeadlineEpochMillis() {
			if (entryAt == null) {
				return 0L;
			}
			return entryAt.plusMinutes(
					BusinessRules.PAYMENT_GATEWAY_TIMEOUT_MINUTES)
					.atZone(ZoneId.of("Asia/Ho_Chi_Minh"))
					.toInstant().toEpochMilli();
		}
	}

	public static final class OfflineReceipt implements Serializable {

		private static final long serialVersionUID = 1L;

		private final Transaction transaction;
		private final BookingDocument invoice;
		private final String contactName;
		private final String contactPhone;
		private final String contactEmail;
		private final String recorderName;

		public OfflineReceipt(Transaction transaction, BookingDocument invoice,
				String contactName, String contactPhone, String contactEmail,
				String recorderName) {
			this.transaction = transaction;
			this.invoice = invoice;
			this.contactName = contactName;
			this.contactPhone = contactPhone;
			this.contactEmail = contactEmail;
			this.recorderName = recorderName;
		}

		public Transaction getTransaction() {
			return transaction;
		}

		public BookingDocument getInvoice() {
			return invoice;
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

		public String getRecorderName() {
			return recorderName;
		}
	}
}
