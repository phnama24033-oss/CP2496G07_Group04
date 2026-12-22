package com.antravel.document.service;

import com.antravel.entity.BookingDocument;
import com.antravel.entity.AuditLog;
import java.math.BigDecimal;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

public final class DocumentView {

	private DocumentView() {
	}

	public static final class CustomerContractRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final BookingDocument document;
		private final Integer bookingId;
		private final Integer tourId;
		private final String tourName;
		private final LocalDateTime startAt;
		private final LocalDateTime issuedAt;

		public CustomerContractRow(BookingDocument document,
				Integer bookingId, Integer tourId, String tourName,
				LocalDateTime startAt, LocalDateTime issuedAt) {
			this.document = document;
			this.bookingId = bookingId;
			this.tourId = tourId;
			this.tourName = tourName;
			this.startAt = startAt;
			this.issuedAt = issuedAt;
		}

		public BookingDocument getDocument() { return document; }
		public Integer getBookingId() { return bookingId; }
		public Integer getTourId() { return tourId; }
		public String getTourName() { return tourName; }
		public LocalDateTime getStartAt() { return startAt; }
		public LocalDateTime getIssuedAt() { return issuedAt; }
	}

	public static final class CustomerContractDetail implements Serializable {
		private static final long serialVersionUID = 1L;
		private final BookingDocument document;
		private final Integer bookingId;
		private final Integer tourId;
		private final String tourName;
		private final LocalDateTime startAt;
		private final String sanitizedContent;

		public CustomerContractDetail(BookingDocument document,
				Integer bookingId, Integer tourId, String tourName,
				LocalDateTime startAt, String sanitizedContent) {
			this.document = document;
			this.bookingId = bookingId;
			this.tourId = tourId;
			this.tourName = tourName;
			this.startAt = startAt;
			this.sanitizedContent = sanitizedContent;
		}

		public BookingDocument getDocument() { return document; }
		public Integer getBookingId() { return bookingId; }
		public Integer getTourId() { return tourId; }
		public String getTourName() { return tourName; }
		public LocalDateTime getStartAt() { return startAt; }
		public String getSanitizedContent() { return sanitizedContent; }
	}

	public static final class ManagementContractRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final BookingDocument document;
		private final Integer bookingId;
		private final String contactName;
		private final String contactPhone;
		private final String tourName;
		private final LocalDateTime startAt;
		private final BigDecimal totalAmount;
		private final boolean overdueUnsigned;

		public ManagementContractRow(BookingDocument document,
				Integer bookingId, String contactName, String contactPhone,
				String tourName, LocalDateTime startAt,
				BigDecimal totalAmount, boolean overdueUnsigned) {
			this.document = document;
			this.bookingId = bookingId;
			this.contactName = contactName;
			this.contactPhone = contactPhone;
			this.tourName = tourName;
			this.startAt = startAt;
			this.totalAmount = totalAmount;
			this.overdueUnsigned = overdueUnsigned;
		}

		public BookingDocument getDocument() { return document; }
		public Integer getBookingId() { return bookingId; }
		public String getContactName() { return contactName; }
		public String getContactPhone() { return contactPhone; }
		public String getTourName() { return tourName; }
		public LocalDateTime getStartAt() { return startAt; }
		public BigDecimal getTotalAmount() { return totalAmount; }
		public boolean isOverdueUnsigned() { return overdueUnsigned; }
	}

	public static final class ManagementContractDetail implements Serializable {
		private static final long serialVersionUID = 1L;
		private final BookingDocument document;
		private final Integer bookingId;
		private final String contactName;
		private final String contactPhone;
		private final String tourName;
		private final LocalDateTime startAt;
		private final BigDecimal totalAmount;
		private final String sanitizedContent;
		private final List<AuditLog> timeline;

		public ManagementContractDetail(BookingDocument document,
				Integer bookingId, String contactName, String contactPhone,
				String tourName, LocalDateTime startAt,
				BigDecimal totalAmount, String sanitizedContent,
				List<AuditLog> timeline) {
			this.document = document;
			this.bookingId = bookingId;
			this.contactName = contactName;
			this.contactPhone = contactPhone;
			this.tourName = tourName;
			this.startAt = startAt;
			this.totalAmount = totalAmount;
			this.sanitizedContent = sanitizedContent;
			this.timeline = List.copyOf(timeline);
		}

		public BookingDocument getDocument() { return document; }
		public Integer getBookingId() { return bookingId; }
		public String getContactName() { return contactName; }
		public String getContactPhone() { return contactPhone; }
		public String getTourName() { return tourName; }
		public LocalDateTime getStartAt() { return startAt; }
		public BigDecimal getTotalAmount() { return totalAmount; }
		public String getSanitizedContent() { return sanitizedContent; }
		public List<AuditLog> getTimeline() { return timeline; }
	}

	public static final class InvoiceRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final BookingDocument document;
		private final Integer bookingId;
		private final String customerName;
		private final String contactPhone;
		private final String contactEmail;
		private final BigDecimal amountBeforeTax;
		private final BigDecimal taxAmount;
		private final BigDecimal totalAmount;
		private final BigDecimal paidAmount;
		private final boolean mismatch;

		public InvoiceRow(BookingDocument document, Integer bookingId,
				String customerName, String contactPhone, String contactEmail,
				BigDecimal amountBeforeTax, BigDecimal taxAmount,
				BigDecimal totalAmount, BigDecimal paidAmount,
				boolean mismatch) {
			this.document = document;
			this.bookingId = bookingId;
			this.customerName = customerName;
			this.contactPhone = contactPhone;
			this.contactEmail = contactEmail;
			this.amountBeforeTax = amountBeforeTax;
			this.taxAmount = taxAmount;
			this.totalAmount = totalAmount;
			this.paidAmount = paidAmount;
			this.mismatch = mismatch;
		}

		public BookingDocument getDocument() { return document; }
		public Integer getBookingId() { return bookingId; }
		public String getCustomerName() { return customerName; }
		public String getContactPhone() { return contactPhone; }
		public String getContactEmail() { return contactEmail; }
		public BigDecimal getAmountBeforeTax() { return amountBeforeTax; }
		public BigDecimal getTaxAmount() { return taxAmount; }
		public BigDecimal getTotalAmount() { return totalAmount; }
		public BigDecimal getPaidAmount() { return paidAmount; }
		public boolean isMismatch() { return mismatch; }
	}
}
