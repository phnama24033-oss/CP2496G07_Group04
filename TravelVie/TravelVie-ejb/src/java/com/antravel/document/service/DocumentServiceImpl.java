//--------------------------- MAIN ---------------------------//
//  Filename	:	DocumentServiceImpl.java
//  Purpose		:	Cai dat DocumentService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.document.service;

import com.antravel.common.AbstractService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.AuditLog;
import com.antravel.entity.Booking;
import com.antravel.entity.BookingDocument;
import com.antravel.entity.FormTemplate;
import com.antravel.entity.CashEntry;
import com.antravel.entity.Departure;
import com.antravel.entity.DmVehicle;
import com.antravel.entity.Tour;
import com.antravel.entity.Passenger;
import com.antravel.entity.DmInsurance;
import com.antravel.entity.CancelPolicy;
import com.antravel.entity.EventPackage;
import com.antravel.entity.EventPackageRequest;
import com.antravel.entity.TaxDeclaration;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cài đặt DocumentService. Người phụ trách module document viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class DocumentServiceImpl extends AbstractService
		implements DocumentService {

	@EJB
	private TemplateService templateService;

	// [EMAIL-AUTO][LOAN] Sender SMTP được dùng chung cho các email từ mẫu nghiệp vụ.
	@EJB
	private SmtpMailSender smtpMailSender;

	private static final String SYSTEM_USER_ENV = "ANTRAVEL_SYSTEM_USER_ID";
	private static final String SYSTEM_USER_PROPERTY =
			"antravel.systemUserId";
	private static final String DEPARTURE_REMINDER_ACTION =
			"DEPARTURE_REMINDER_SENT";
	private static final long REMINDER_LEAD_HOURS = 72;
	private static final long REMINDER_RETRY_WINDOW_HOURS = 2;

	// Methods ---------------------------------------------------

	@Override
	public BookingDocument createContract(Integer bookingId) {
		return issueContract(bookingId);
	}

	@Override
	public BookingDocument issueContract(Integer bookingId) {
		Booking booking = bookingId == null ? null
				: em.find(Booking.class, bookingId,
						LockModeType.PESSIMISTIC_WRITE);
		check(booking != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		check(IConstants.BOOKING_CONFIRMED.equals(booking.getStatus()),
				"Chỉ tạo hợp đồng cho đơn đã xác nhận.");

		List<BookingDocument> existing = em.createQuery(
				"SELECT d FROM BookingDocument d WHERE d.bookingId = :bookingId "
				+ "AND d.documentType = :documentType "
				+ "AND d.status <> :cancelled "
				+ "ORDER BY d.issuedAt DESC",
				BookingDocument.class)
				.setParameter("bookingId", bookingId)
				.setParameter("documentType", IConstants.DOCUMENT_CONTRACT)
				.setParameter("cancelled", IConstants.DOCUMENT_STATUS_CANCELLED)
				.setMaxResults(1)
				.getResultList();
		if (!existing.isEmpty()) {
			return existing.get(0);
		}

		List<FormTemplate> templates = em.createQuery(
				"SELECT t FROM FormTemplate t WHERE t.templateType = :type "
				+ "AND t.isActive = TRUE",
				FormTemplate.class)
				.setParameter("type", IConstants.DOCUMENT_CONTRACT)
				.getResultList();
		check(!templates.isEmpty(),
				"Chưa có mẫu hợp đồng đang hoạt động. "
				+ "Vui lòng liên hệ quản trị viên.");
		check(templates.size() == 1,
				"Có nhiều hơn một mẫu hợp đồng đang hoạt động. "
				+ "Vui lòng chỉ bật một mẫu.");

		LocalDateTime issuedAt = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		FormTemplate template = templates.get(0);
		String documentCode = "HD-" + bookingId;
		Map<String, String> fields = buildDocumentFields(
				booking, issuedAt);
		String rendered = render(template.getContent(), fields);
		BookingDocument contract = new BookingDocument();
		contract.setBookingId(bookingId);
		contract.setTemplateId(template.getTemplateId());
		contract.setDocumentType(IConstants.DOCUMENT_CONTRACT);
		contract.setDocumentCode(documentCode);
		contract.setContent(rendered);
		contract.setStatus(IConstants.DOCUMENT_STATUS_ISSUED);
		contract.setIssuedAt(issuedAt);
		em.persist(contract);
		em.flush();

		AuditLog audit = new AuditLog();
		audit.setUserId(requireSystemUserId());
		audit.setModuleName("DOCUMENT");
		audit.setActionName(IConstants.ACTION_INSERT);
		audit.setRecordId(String.valueOf(contract.getDocumentId()));
		audit.setOldData("{}");
		audit.setNewData("{\"documentType\":\"CONTRACT\","
				+ "\"documentCode\":\"" + jsonEscape(documentCode)
				+ "\",\"bookingId\":" + bookingId + "}");
		audit.setCreatedAt(issuedAt);
		em.persist(audit);
		return contract;
	}

	@Override
	public BookingDocument createInvoice(Integer bookingId) {
		return issueInvoice(bookingId);
	}

	@Override
	public BookingDocument issueInvoice(Integer bookingId) {
		Booking booking = bookingId == null ? null
				: em.find(Booking.class, bookingId,
						LockModeType.PESSIMISTIC_WRITE);
		check(booking != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		check(booking.getTotalAmount() != null,
				"Không thể phát hành hóa đơn khi đơn chưa có tổng tiền.");

		BigDecimal paidAmount = calculatePaidAmount(bookingId);
		check(paidAmount.compareTo(booking.getTotalAmount()) >= 0,
				"Đơn #" + bookingId
				+ " chưa thanh toán nên chưa thể lập hóa đơn.");

		List<BookingDocument> existing = em.createQuery(
				"SELECT d FROM BookingDocument d WHERE d.bookingId = :bookingId "
				+ "AND d.documentType = :documentType "
				+ "AND d.status <> :cancelled ORDER BY d.issuedAt DESC",
				BookingDocument.class)
				.setParameter("bookingId", bookingId)
				.setParameter("documentType", IConstants.DOCUMENT_INVOICE)
				.setParameter("cancelled", IConstants.DOCUMENT_STATUS_CANCELLED)
				.setMaxResults(1)
				.getResultList();
		if (!existing.isEmpty()) {
			return existing.get(0);
		}
		LocalDateTime issuedAt = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		Long invoiceCount = em.createQuery(
				"SELECT COUNT(d) FROM BookingDocument d "
				+ "WHERE d.bookingId = :bookingId "
				+ "AND d.documentType = :documentType",
				Long.class)
				.setParameter("bookingId", bookingId)
				.setParameter("documentType", IConstants.DOCUMENT_INVOICE)
				.getSingleResult();
		int sequence = invoiceCount == null ? 1
				: invoiceCount.intValue() + 1;
		String documentCode = "HDDT-" + bookingId + "-" + sequence;
		Map<String, String> fields = buildDocumentFields(
				booking, issuedAt);
		fields.put("paidAmount",
				DocumentTextUtils.formatMoney(paidAmount));
		fields.put("amount",
				DocumentTextUtils.formatMoney(booking.getTotalAmount()));

		BigDecimal taxAmount = calculateTaxAmount(bookingId);
		BigDecimal grossPaidAmount = sumCashAmount(bookingId,
				IConstants.CASH_IN, IConstants.ENTRY_BOOKING,
				IConstants.CASH_STATUS_PAID);
		BigDecimal amountBeforeTax = grossPaidAmount
				.subtract(taxAmount).setScale(0, RoundingMode.HALF_UP);
		String invoiceHtml = buildInvoiceHtml(booking, documentCode,
				issuedAt, paidAmount, amountBeforeTax, taxAmount, fields);
		BookingDocument invoice = new BookingDocument();
		invoice.setBookingId(bookingId);
		invoice.setTemplateId(null);
		invoice.setDocumentType(IConstants.DOCUMENT_INVOICE);
		invoice.setDocumentCode(documentCode);
		invoice.setContent(invoiceHtml);
		invoice.setStatus(IConstants.DOCUMENT_STATUS_ISSUED);
		invoice.setIssuedAt(issuedAt);
		em.persist(invoice);
		em.flush();

		AuditLog audit = new AuditLog();
		audit.setUserId(requireSystemUserId());
		audit.setModuleName("DOCUMENT");
		audit.setActionName(IConstants.ACTION_INSERT);
		audit.setRecordId(String.valueOf(invoice.getDocumentId()));
		audit.setOldData("{}");
		audit.setNewData("{\"documentType\":\"INVOICE\","
				+ "\"documentCode\":\"" + jsonEscape(documentCode)
				+ "\",\"bookingId\":" + bookingId + "}");
		audit.setCreatedAt(issuedAt);
		em.persist(audit);
		return invoice;
	}

	@Override
	public List<BookingDocument> findDocuments(Integer bookingId) {
		if (bookingId == null) {
			return List.of();
		}
		return em.createQuery(
				"SELECT d FROM BookingDocument d WHERE d.bookingId = :bookingId "
				+ "ORDER BY d.issuedAt DESC", BookingDocument.class)
				.setParameter("bookingId", bookingId)
				.getResultList();
	}

	@Override
	public List<DocumentView.InvoiceRow> searchInvoices(
			Integer accountantId, String status, LocalDate fromDate,
			LocalDate toDate, String searchText) {
		requireAccountantOrAdmin(accountantId);
		if (fromDate != null && toDate != null
				&& fromDate.isAfter(toDate)) {
			throw new BusinessException(
					"Khoảng ngày không hợp lệ.");
	 }
	 StringBuilder jpql = new StringBuilder(
				"SELECT d FROM BookingDocument d "
				+ "WHERE d.documentType = :documentType");
	 if (status != null && !status.trim().isEmpty()) {
			jpql.append(" AND d.status = :status");
	 }
	 if (fromDate != null) {
			jpql.append(" AND d.issuedAt >= :fromTime");
	 }
	 if (toDate != null) {
			jpql.append(" AND d.issuedAt < :toTime");
	 }
	 jpql.append(" ORDER BY d.issuedAt DESC, d.documentId DESC");
	 jakarta.persistence.TypedQuery<BookingDocument> query =
				em.createQuery(jpql.toString(), BookingDocument.class)
					.setParameter("documentType",
							IConstants.DOCUMENT_INVOICE);
	 if (status != null && !status.trim().isEmpty()) {
			query.setParameter("status", status);
	 }
	 if (fromDate != null) {
			query.setParameter("fromTime", fromDate.atStartOfDay());
	 }
	 if (toDate != null) {
			query.setParameter("toTime", toDate.plusDays(1).atStartOfDay());
	 }
	 List<DocumentView.InvoiceRow> result = new java.util.ArrayList<>();
	 for (BookingDocument document : query.getResultList()) {
			Booking booking = document.getBookingId() == null ? null
					: em.find(Booking.class, document.getBookingId());
			if (searchText != null && !searchText.trim().isEmpty()) {
				String text = searchText.trim().toLowerCase(
						java.util.Locale.ROOT);
				String haystack = ((document.getDocumentCode() == null
						? "" : document.getDocumentCode()) + " "
						+ (document.getBookingId() == null ? ""
								: "#" + document.getBookingId()) + " "
						+ (booking == null ? ""
								: nullToEmpty(booking.getContactName())))
						.toLowerCase(java.util.Locale.ROOT);
				if (!haystack.contains(text)) {
					continue;
			 }
		 }
		 Integer bookingId = document.getBookingId();
		 BigDecimal paid = calculatePaidAmount(bookingId);
		 BigDecimal tax = calculateTaxAmount(bookingId);
		 BigDecimal gross = sumCashAmount(bookingId,
					IConstants.CASH_IN, IConstants.ENTRY_BOOKING,
					IConstants.CASH_STATUS_PAID);
		 BigDecimal beforeTax = gross.subtract(tax).setScale(
					0, RoundingMode.HALF_UP);
		 BigDecimal total = booking == null
					|| booking.getTotalAmount() == null
					? beforeTax.add(tax).setScale(0, RoundingMode.HALF_UP)
					: booking.getTotalAmount();
		 result.add(new DocumentView.InvoiceRow(
					document, bookingId,
					booking == null ? "-" : nullToEmpty(
							booking.getContactName()),
					booking == null ? "-" : nullToEmpty(
							booking.getContactPhone()),
					booking == null ? "-" : nullToEmpty(
							booking.getContactEmail()),
					beforeTax, tax, total, paid,
					paid.compareTo(total) != 0));
	 }
	 return result;
	}

	@Override
	public BookingDocument cancelInvoice(Integer documentId,
			Integer accountantId, String reason) {
		requireAccountantOrAdmin(accountantId);
		check(reason != null && reason.trim().length() >= 10,
				"Vui lòng nhập lý do hủy hóa đơn (ít nhất 10 ký tự).");
		BookingDocument document = documentId == null ? null
				: em.find(BookingDocument.class, documentId,
						LockModeType.PESSIMISTIC_WRITE);
		check(document != null
				&& IConstants.DOCUMENT_INVOICE.equals(
						document.getDocumentType()),
				"Hóa đơn không tồn tại.");
		check(!IConstants.DOCUMENT_STATUS_CANCELLED.equals(
				document.getStatus()),
				"Hóa đơn đã bị hủy trước đó.");
		checkClosedInvoiceMonth(document.getIssuedAt());
		LocalDateTime now = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		int changed = em.createQuery(
				"UPDATE BookingDocument d SET d.status = :cancelled "
				+ "WHERE d.documentId = :documentId "
				+ "AND d.status = :issued")
				.setParameter("cancelled",
						IConstants.DOCUMENT_STATUS_CANCELLED)
				.setParameter("documentId", documentId)
				.setParameter("issued", IConstants.DOCUMENT_STATUS_ISSUED)
				.executeUpdate();
		check(changed == 1,
				"Dữ liệu vừa được người khác thay đổi.");
		document.setStatus(IConstants.DOCUMENT_STATUS_CANCELLED);
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("DOCUMENT");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(documentId));
		audit.setOldData("{\"status\":\"ISSUED\"}");
		audit.setNewData("{\"status\":\"CANCELLED\",\"reason\":\""
				+ jsonEscape(reason.trim()) + "\"}");
		audit.setCreatedAt(now);
		em.persist(audit);
		return document;
	}

	@Override
	public BookingDocument reissueInvoice(Integer documentId,
			Integer accountantId) {
		requireAccountantOrAdmin(accountantId);
		BookingDocument oldInvoice = documentId == null ? null
				: em.find(BookingDocument.class, documentId,
						LockModeType.PESSIMISTIC_WRITE);
		check(oldInvoice != null
				&& IConstants.DOCUMENT_INVOICE.equals(
						oldInvoice.getDocumentType()),
				"Hóa đơn không tồn tại.");
		check(IConstants.DOCUMENT_STATUS_CANCELLED.equals(
				oldInvoice.getStatus()),
				"Chỉ lập lại được khi hóa đơn trước đã bị hủy.");
		checkClosedInvoiceMonth(oldInvoice.getIssuedAt());
		Booking booking = oldInvoice.getBookingId() == null ? null
				: em.find(Booking.class, oldInvoice.getBookingId(),
						LockModeType.PESSIMISTIC_WRITE);
		check(booking != null,
				"Không tìm thấy đơn đặt tour.");
		BigDecimal paidAmount = calculatePaidAmount(booking.getBookingId());
		check(paidAmount.compareTo(BigDecimal.ZERO) > 0
				&& paidAmount.compareTo(
						booking.getTotalAmount() == null
								? BigDecimal.ZERO
								: booking.getTotalAmount()) >= 0,
				"Đơn #" + booking.getBookingId()
				+ " không còn khoản thu hợp lệ để lập hóa đơn.");
		LocalDateTime issuedAt = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		checkClosedInvoiceMonth(issuedAt);
		Long invoiceCount = em.createQuery(
				"SELECT COUNT(d) FROM BookingDocument d "
				+ "WHERE d.bookingId = :bookingId "
				+ "AND d.documentType = :documentType",
				Long.class)
				.setParameter("bookingId", booking.getBookingId())
				.setParameter("documentType", IConstants.DOCUMENT_INVOICE)
				.getSingleResult();
		int sequence = invoiceCount == null ? 1
				: invoiceCount.intValue() + 1;
		String documentCode = "HDDT-" + booking.getBookingId()
				+ "-" + sequence;
		Map<String, String> fields = buildDocumentFields(
				booking, issuedAt);
		fields.put("paidAmount",
				DocumentTextUtils.formatMoney(paidAmount));
		fields.put("amount",
				DocumentTextUtils.formatMoney(
						booking.getTotalAmount()));
		BigDecimal taxAmount = calculateTaxAmount(booking.getBookingId());
		BigDecimal grossPaidAmount = sumCashAmount(
				booking.getBookingId(),
				IConstants.CASH_IN, IConstants.ENTRY_BOOKING,
				IConstants.CASH_STATUS_PAID);
		BigDecimal amountBeforeTax = grossPaidAmount.subtract(taxAmount)
				.setScale(0, RoundingMode.HALF_UP);
		BookingDocument invoice = new BookingDocument();
		invoice.setBookingId(booking.getBookingId());
		invoice.setTemplateId(null);
		invoice.setDocumentType(IConstants.DOCUMENT_INVOICE);
		invoice.setDocumentCode(documentCode);
		invoice.setContent(buildInvoiceHtml(booking, documentCode,
				issuedAt, paidAmount, amountBeforeTax, taxAmount, fields));
		invoice.setStatus(IConstants.DOCUMENT_STATUS_ISSUED);
		invoice.setIssuedAt(issuedAt);
		em.persist(invoice);
		em.flush();
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("DOCUMENT");
		audit.setActionName(IConstants.ACTION_INSERT);
		audit.setRecordId(String.valueOf(invoice.getDocumentId()));
		audit.setOldData("{\"reissueOf\":\""
				+ jsonEscape(oldInvoice.getDocumentCode()) + "\"}");
		audit.setNewData("{\"documentType\":\"INVOICE\","
				+ "\"documentCode\":\"" + jsonEscape(documentCode)
				+ "\",\"bookingId\":" + booking.getBookingId() + "}");
		audit.setCreatedAt(issuedAt);
		em.persist(audit);
		return invoice;
	}

	private void checkClosedInvoiceMonth(LocalDateTime issuedAt) {
		if (issuedAt == null) {
			return;
	 }
	 LocalDate month = issuedAt.toLocalDate().withDayOfMonth(1);
	 List<TaxDeclaration> closed = em.createQuery(
				"SELECT t FROM TaxDeclaration t "
				+ "WHERE t.periodMonth = :month "
				+ "AND t.status = :status",
				TaxDeclaration.class)
				.setParameter("month", month)
				.setParameter("status", IConstants.TAX_FILED)
				.setMaxResults(1)
				.getResultList();
	 check(closed.isEmpty(),
				"Không thể thay đổi hóa đơn thuộc tháng "
				+ String.format("%02d", month.getMonthValue())
				+ "/" + month.getYear()
				+ " vì đã chốt kê khai.");
	}

	@Override
	public void markSigned(Integer documentId, Integer accountantId) {
		requireAccountantOrAdmin(accountantId);
		BookingDocument document = documentId == null ? null
				: em.find(BookingDocument.class, documentId,
						LockModeType.PESSIMISTIC_WRITE);
		check(document != null,
				"Không tìm thấy hợp đồng. Có thể dữ liệu đã bị xóa.");
		check(IConstants.DOCUMENT_CONTRACT.equals(
				document.getDocumentType()),
				"Tài liệu không phải hợp đồng.");
		if (IConstants.DOCUMENT_STATUS_CANCELLED.equals(
				document.getStatus())) {
			throw new BusinessException("Hợp đồng đã bị hủy, không thể thay đổi.");
		}
		check(IConstants.DOCUMENT_STATUS_ISSUED.equals(document.getStatus()),
				"Hợp đồng " + document.getDocumentCode()
				+ " không ở trạng thái Đã phát hành nên không thể đánh dấu đã ký.");
		LocalDateTime now = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		int changed = em.createQuery(
				"UPDATE BookingDocument d SET d.status = :signed "
				+ "WHERE d.documentId = :documentId "
				+ "AND d.status = :issued")
				.setParameter("signed", IConstants.DOCUMENT_STATUS_SIGNED)
				.setParameter("documentId", documentId)
				.setParameter("issued", IConstants.DOCUMENT_STATUS_ISSUED)
				.executeUpdate();
		check(changed == 1,
				"Dữ liệu vừa được người khác thay đổi. "
				+ "Vui lòng tải lại trang và thử lại.");
		document.setStatus(IConstants.DOCUMENT_STATUS_SIGNED);
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("DOCUMENT");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(documentId));
		audit.setOldData("{\"status\":\"ISSUED\"}");
		audit.setNewData("{\"status\":\"SIGNED\"}");
		audit.setCreatedAt(now);
		em.persist(audit);
	}

	@Override
	public void cancelDocument(Integer documentId, Integer accountantId) {
		cancelContract(documentId, accountantId,
				"Hủy hợp đồng thủ công");
	}

	@Override
	public void cancelContract(Integer documentId, Integer accountantId,
			String reason) {
		requireAccountantOrAdmin(accountantId);
		check(reason != null && reason.trim().length() >= 10,
				"Vui lòng nhập lý do hủy hợp đồng (ít nhất 10 ký tự).");
		BookingDocument document = documentId == null ? null
				: em.find(BookingDocument.class, documentId,
						LockModeType.PESSIMISTIC_WRITE);
		check(document != null,
				"Không tìm thấy hợp đồng. Có thể dữ liệu đã bị xóa.");
		check(IConstants.DOCUMENT_CONTRACT.equals(
				document.getDocumentType()),
				"Tài liệu không phải hợp đồng.");
		if (IConstants.DOCUMENT_STATUS_CANCELLED.equals(
				document.getStatus())) {
			throw new BusinessException(
					"Hợp đồng đã bị hủy, không thể thay đổi.");
		}
		check(IConstants.DOCUMENT_STATUS_ISSUED.equals(document.getStatus()),
				"Hợp đồng đã ký chỉ bị hủy tự động khi đơn đặt tour bị hủy.");
		LocalDateTime now = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		int changed = em.createQuery(
				"UPDATE BookingDocument d SET d.status = :cancelled "
				+ "WHERE d.documentId = :documentId "
				+ "AND d.status = :issued")
				.setParameter("cancelled",
						IConstants.DOCUMENT_STATUS_CANCELLED)
				.setParameter("documentId", documentId)
				.setParameter("issued", IConstants.DOCUMENT_STATUS_ISSUED)
				.executeUpdate();
		check(changed == 1,
				"Dữ liệu vừa được người khác thay đổi. "
				+ "Vui lòng tải lại trang và thử lại.");
		document.setStatus(IConstants.DOCUMENT_STATUS_CANCELLED);
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("DOCUMENT");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(documentId));
		audit.setOldData("{\"status\":\"ISSUED\"}");
		audit.setNewData("{\"status\":\"CANCELLED\",\"reason\":\""
				+ jsonEscape(reason.trim()) + "\"}");
		audit.setCreatedAt(now);
		em.persist(audit);
	}

	@Override
	public void cancelDocumentsForBooking(Integer bookingId, Integer actorId,
			String reason) {
		if (bookingId == null) {
			return;
		}
		List<BookingDocument> documents = em.createQuery(
				"SELECT d FROM BookingDocument d "
				+ "WHERE d.bookingId = :bookingId "
				+ "AND d.status <> :cancelled",
				BookingDocument.class)
				.setParameter("bookingId", bookingId)
				.setParameter("cancelled", IConstants.DOCUMENT_STATUS_CANCELLED)
				.getResultList();
		LocalDateTime now = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		for (BookingDocument document : documents) {
			checkClosedInvoiceMonth(document.getIssuedAt());
			String oldStatus = document.getStatus();
			document.setStatus(IConstants.DOCUMENT_STATUS_CANCELLED);
			AuditLog audit = new AuditLog();
			audit.setUserId(actorId);
			audit.setModuleName("DOCUMENT");
			audit.setActionName(IConstants.ACTION_UPDATE);
			audit.setRecordId(String.valueOf(document.getDocumentId()));
			audit.setOldData("{\"status\":\""
					+ jsonEscape(oldStatus == null ? "" : oldStatus)
					+ "\"}");
			audit.setNewData("{\"status\":\"CANCELLED\",\"reason\":\""
					+ jsonEscape(reason == null ? "" : reason) + "\"}");
			audit.setCreatedAt(now);
			em.persist(audit);
		}
	}

	@Override
	public void sendMail(String templateType, Integer bookingId) {
		sendMail(templateType, bookingId, Map.of());
	}

	private void sendMail(String templateType, Integer bookingId,
			Map<String, String> fieldOverrides) {
		// [EMAIL-AUTO][LOAN] Lấy mẫu active theo loại, điền dữ liệu booking,
		// rồi gửi tới contactEmail hoặc email tài khoản khách.
		check(templateType != null && !templateType.trim().isEmpty(),
				"Thiếu loại biểu mẫu email.");
		Booking booking = bookingId == null ? null
				: em.find(Booking.class, bookingId);
		check(booking != null, "Không tìm thấy đơn đặt tour.");
		FormTemplate template = templateService
				.getActiveTemplateByType(templateType);
		check(template != null,
				"Chưa có mẫu email đang sử dụng cho loại " + templateType + ".");

		String recipient = booking.getContactEmail();
		if ((recipient == null || recipient.trim().isEmpty())
				&& booking.getCustomerId() != null) {
			UserAccount customer = em.find(UserAccount.class,
					booking.getCustomerId());
			if (customer != null) {
				recipient = customer.getEmail();
			}
		}
		check(recipient != null && !recipient.trim().isEmpty(),
				"Đơn đặt tour không có email người nhận.");

		Map<String, String> fields = buildDocumentFields(
				booking, LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")));
		fields.putAll(fieldOverrides);
		String subject = render(template.getSubject() == null
				? "" : template.getSubject(), fields);
		String body = render(template.getContent(), fields);
		check(smtpMailSender.send(recipient.trim(), subject, body),
				"Gửi email thất bại. Vui lòng kiểm tra cấu hình SMTP.");
	}

	@Override
	public boolean trySendMail(String templateType, Integer bookingId) {
		return trySendMail(templateType, bookingId, Map.of());
	}

	@Override
	public boolean trySendRefundMail(Integer bookingId,
			BigDecimal refundAmount) {
		if (refundAmount == null || refundAmount.signum() <= 0) {
			java.util.logging.Logger.getLogger(
					DocumentServiceImpl.class.getName()).log(
					java.util.logging.Level.WARNING,
					"Không gửi email hoàn tiền cho đơn #{0}: số tiền hoàn không hợp lệ.",
					bookingId);
			return false;
		}
		return trySendMail(IConstants.TEMPLATE_REFUND_MAIL, bookingId,
				Map.of("amount",
						DocumentTextUtils.formatMoney(refundAmount)));
	}

	@Override
	public boolean trySendEventPackageRequestMail(Integer requestId) {
		try {
			sendEventPackageRequestMail(requestId);
			return true;
		} catch (RuntimeException e) {
			java.util.logging.Logger.getLogger(
					DocumentServiceImpl.class.getName()).log(
					java.util.logging.Level.WARNING,
					"Không gửi được email cho yêu cầu sự kiện #" + requestId,
					e);
			return false;
		}
	}

	private void sendEventPackageRequestMail(Integer requestId) {
		EventPackageRequest request = requestId == null ? null
				: em.find(EventPackageRequest.class, requestId);
		check(request != null, "Không tìm thấy yêu cầu đặt gói sự kiện.");
		UserAccount customer = requireCustomer(request.getCustomerId());
		check(customer.getEmail() != null
				&& !customer.getEmail().trim().isEmpty(),
				"Tài khoản khách hàng chưa có email.");
		String status = request.getStatus();
		check("NEW".equals(status) || "CONSULTING".equals(status)
				|| "CONFIRMED".equals(status) || "CANCELLED".equals(status),
				"Trạng thái yêu cầu sự kiện không hợp lệ để gửi email.");
		String templateType = "NEW".equals(status)
				? TemplateService.EVENT_REQUEST_RECEIVED_MAIL
				: TemplateService.EVENT_REQUEST_STATUS_MAIL;
		FormTemplate template = templateService
				.getActiveTemplateByType(templateType);
		check(template != null,
				"Chưa có mẫu email sự kiện đang bật cho loại "
				+ templateType + ".");
		Map<String, String> fields = buildEventPackageFields(request,
				customer);
		String subject = render(template.getSubject(), fields)
				.replace('\r', ' ').replace('\n', ' ').trim();
		String body = render(template.getContent(), fields);
		check(smtpMailSender.send(customer.getEmail().trim(), subject, body),
				"Gửi email sự kiện thất bại. Vui lòng kiểm tra cấu hình SMTP.");
	}

	@Override
	public String previewEventPackageContract(Integer requestId,
			Integer customerId) {
		requireCustomer(customerId);
		EventPackageRequest request = requestId == null ? null
				: em.find(EventPackageRequest.class, requestId);
		check(request != null
				&& java.util.Objects.equals(request.getCustomerId(),
						customerId),
				"Không tìm thấy yêu cầu hoặc bạn không có quyền xem.");
		check("CONFIRMED".equals(request.getStatus()),
				"Chỉ xem dự thảo hợp đồng khi yêu cầu đã được xác nhận.");
		FormTemplate template = templateService.getActiveTemplateByType(
				TemplateService.EVENT_CUSTOMER_CONTRACT);
		check(template != null,
				"Chưa có mẫu hợp đồng sự kiện đang bật.");
		UserAccount customer = requireCustomer(customerId);
		String content = render(template.getContent(),
				buildEventPackageFields(request, customer));
		return "BẢN DỰ THẢO - KHÔNG LƯU VÀ CHƯA XÁC NHẬN KÝ KẾT\n"
				+ "Giá gói là giá niêm yết hiện tại, không phải giá đã thương lượng hoặc chốt.\n\n"
				+ content;
	}

	private Map<String, String> buildEventPackageFields(
			EventPackageRequest request, UserAccount customer) {
		EventPackage eventPackage = request.getPackageId() == null ? null
				: em.find(EventPackage.class, request.getPackageId());
		check(eventPackage != null, "Không tìm thấy gói sự kiện.");
		Map<String, String> fields = new HashMap<>();
		fields.put("customerName", nullToEmpty(customer.getFullName()));
		fields.put("customerEmail", nullToEmpty(customer.getEmail()));
		fields.put("customerPhone", nullToEmpty(customer.getPhone()));
		fields.put("requestCode", "YCG-" + request.getRequestId());
		fields.put("packageName", nullToEmpty(eventPackage.getPackageName()));
		fields.put("eventType", nullToEmpty(eventPackage.getEventType()));
		fields.put("eventDate", request.getStartAt() == null ? ""
				: request.getStartAt().format(
						DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
		fields.put("guestCount", request.getGuestCount() == null ? ""
				: String.valueOf(request.getGuestCount()));
		fields.put("locationName",
				nullToEmpty(eventPackage.getLocationName()));
		fields.put("packageDescription",
				nullToEmpty(eventPackage.getDescription()));
		fields.put("basePrice", eventPackage.getBasePrice() == null ? ""
				: DocumentTextUtils.formatMoney(eventPackage.getBasePrice()));
		fields.put("priceDisclaimer",
				"Giá niêm yết hiện tại của gói, không phải giá đã thương lượng hoặc chốt.");
		fields.put("customerNote", nullToEmpty(request.getNote()));
		fields.put("statusLabel", eventRequestStatusLabel(
				request.getStatus()));
		fields.put("generatedAt", LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh")).format(
						DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
		return fields;
	}

	private String eventRequestStatusLabel(String status) {
		switch (status == null ? "" : status) {
			case "NEW":
				return "Đã tiếp nhận";
			case "CONSULTING":
				return "Đang tư vấn";
			case "CONFIRMED":
				return "Đã xác nhận";
			case "CANCELLED":
				return "Đã hủy";
			default:
				return status;
		}
	}

	private boolean trySendMail(String templateType, Integer bookingId,
			Map<String, String> fieldOverrides) {
		try {
			sendMail(templateType, bookingId, fieldOverrides);
			return true;
		} catch (RuntimeException e) {
			java.util.logging.Logger.getLogger(
					DocumentServiceImpl.class.getName()).log(
					java.util.logging.Level.WARNING,
					"Không gửi được email " + templateType
					+ " cho đơn #" + bookingId, e);
			return false;
		}
	}

	@Override
	public List<Integer> findDepartureReminderBookingIds() {
		// Gửi lần đầu gần mốc 72 giờ; cửa sổ hai giờ cho phép timer thử lại
		// nếu SMTP tạm lỗi mà không cần thêm bảng/outbox trong cơ sở dữ liệu.
		LocalDateTime now = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		List<Integer> candidates = em.createQuery(
				"SELECT b.bookingId FROM Booking b, Departure d "
				+ "WHERE b.departureId = d.departureId "
				+ "AND b.status = :confirmed "
				+ "AND d.status = :scheduled "
				+ "AND d.startAt > :fromTime AND d.startAt <= :toTime "
				+ "ORDER BY d.startAt, b.bookingId",
				Integer.class)
				.setParameter("confirmed", IConstants.BOOKING_CONFIRMED)
				.setParameter("scheduled", IConstants.DEPARTURE_SCHEDULED)
				.setParameter("fromTime", now.plusHours(
						REMINDER_LEAD_HOURS - REMINDER_RETRY_WINDOW_HOURS))
				.setParameter("toTime", now.plusHours(REMINDER_LEAD_HOURS))
				.getResultList();
		List<Integer> unsent = new ArrayList<>();
		for (Integer bookingId : candidates) {
			Booking booking = em.find(Booking.class, bookingId);
			Departure departure = booking == null ? null
					: em.find(Departure.class, booking.getDepartureId());
			if (departure != null && !departureReminderWasSent(
					departure.getDepartureId(), bookingId)) {
				unsent.add(bookingId);
			}
		}
		return unsent;
	}

	@Override
	public void sendDepartureReminder(Integer bookingId) {
		// [LIÊN KẾT CHỨC NĂNG - LOAN] Dữ liệu mẫu lấy từ Booking/Departure/xe;
		// gửi qua TemplateService và SMTP, sau đó lưu dấu gửi trong AuditLog.
		Booking booking = bookingId == null ? null
				: em.find(Booking.class, bookingId,
						LockModeType.PESSIMISTIC_WRITE);
		check(booking != null
				&& IConstants.BOOKING_CONFIRMED.equals(booking.getStatus()),
				"Không tìm thấy đơn đã xác nhận để nhắc lịch.");
		Departure departure = booking.getDepartureId() == null ? null
				: em.find(Departure.class, booking.getDepartureId());
		LocalDateTime now = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		check(departure != null
				&& IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus())
				&& departure.getStartAt() != null
				&& departure.getStartAt().isAfter(now.plusHours(
						REMINDER_LEAD_HOURS - REMINDER_RETRY_WINDOW_HOURS))
				&& !departure.getStartAt().isAfter(
						now.plusHours(REMINDER_LEAD_HOURS)),
				"Chuyến không còn trong cửa sổ nhắc lịch trước khởi hành.");
		if (departureReminderWasSent(
				departure.getDepartureId(), bookingId)) {
			return;
		}
		Integer systemUserId = requireSystemUserId();
		sendMail(IConstants.TEMPLATE_REMIND_MAIL, bookingId);
		AuditLog audit = new AuditLog();
		audit.setUserId(systemUserId);
		audit.setModuleName("DOCUMENT");
		audit.setActionName(DEPARTURE_REMINDER_ACTION);
		audit.setRecordId(departure.getDepartureId() + ":" + bookingId);
		audit.setOldData("{}");
		audit.setNewData("{\"templateType\":\""
				+ IConstants.TEMPLATE_REMIND_MAIL + "\"}");
		audit.setCreatedAt(now);
		em.persist(audit);
		em.flush();
	}

	private boolean departureReminderWasSent(Integer departureId,
			Integer bookingId) {
		Long count = em.createQuery(
				"SELECT COUNT(a) FROM AuditLog a "
				+ "WHERE a.moduleName = :module "
				+ "AND a.actionName = :action "
				+ "AND a.recordId = :recordId",
				Long.class)
				.setParameter("module", "DOCUMENT")
				.setParameter("action", DEPARTURE_REMINDER_ACTION)
				.setParameter("recordId", departureId + ":" + bookingId)
				.getSingleResult();
		return count != null && count > 0;
	}

	@Override
	public String render(String template, Map<String, String> fields) {
		if (template == null) {
			throw new BusinessException(
					"Mẫu hợp đồng thiếu dữ liệu cho các trường: content.");
		}
		String rendered = template;
		Pattern placeholderPattern = Pattern.compile(
				"\\{\\{([A-Za-z][A-Za-z0-9]*)\\}\\}");
		if (fields != null) {
			for (Map.Entry<String, String> entry : fields.entrySet()) {
				rendered = rendered.replace(
						"{{" + entry.getKey() + "}}",
						entry.getValue() == null ? "" : entry.getValue());
			}
		}
		Set<String> missing = new LinkedHashSet<>();
		Matcher matcher = placeholderPattern.matcher(rendered);
		while (matcher.find()) {
			missing.add(matcher.group(1));
		}
		if (!missing.isEmpty()) {
			throw new BusinessException(
					"Mẫu hợp đồng thiếu dữ liệu cho các trường: "
					+ String.join(", ", missing) + ".");
		}
		return rendered;
	}

	@Override
	public List<DocumentView.CustomerContractRow> findContractsByCustomer(
			Integer customerId, String status, String searchText,
			int first, int pageSize) {
		requireCustomer(customerId);
		check(first >= 0 && pageSize > 0,
				"Tham số phân trang không hợp lệ.");
		StringBuilder jpql = new StringBuilder(
				"SELECT d FROM BookingDocument d, Booking b "
				+ "WHERE d.documentType = :documentType "
				+ "AND d.bookingId = b.bookingId "
				+ "AND b.customerId = :customerId");
		if (status != null && !status.trim().isEmpty()) {
			jpql.append(" AND d.status = :status");
		}
		jpql.append(" ORDER BY d.issuedAt DESC, d.documentId DESC");
		jakarta.persistence.TypedQuery<BookingDocument> query =
				em.createQuery(jpql.toString(), BookingDocument.class)
				.setParameter("documentType", IConstants.DOCUMENT_CONTRACT)
				.setParameter("customerId", customerId);
		bindContractFilter(query, status, searchText);
		List<BookingDocument> documents = query.getResultList();
		List<DocumentView.CustomerContractRow> rows = new ArrayList<>();
		for (BookingDocument document : documents) {
			Booking booking = em.find(Booking.class,
					document.getBookingId());
			Departure departure = booking == null ? null
					: em.find(Departure.class, booking.getDepartureId());
			Tour tour = departure == null ? null
					: em.find(Tour.class, departure.getTourId());
			if (!contractMatchesSearch(document, tour, searchText)) {
				continue;
			}
			rows.add(new DocumentView.CustomerContractRow(
					document,
					document.getBookingId(),
					tour == null ? null : tour.getTourId(),
					tour == null ? "" : tour.getTourName(),
					departure == null ? null : departure.getStartAt(),
					document.getIssuedAt()));
		}
		List<DocumentView.CustomerContractRow> page = new ArrayList<>();
		for (int index = first; index < rows.size()
				&& page.size() < pageSize; index++) {
			page.add(rows.get(index));
		}
		return page;
	}

	@Override
	public long countContractsByCustomer(Integer customerId, String status,
			String searchText) {
		requireCustomer(customerId);
		StringBuilder jpql = new StringBuilder(
				"SELECT COUNT(d) FROM BookingDocument d, Booking b "
				+ "WHERE d.documentType = :documentType "
				+ "AND d.bookingId = b.bookingId "
				+ "AND b.customerId = :customerId");
		if (status != null && !status.trim().isEmpty()) {
			jpql.append(" AND d.status = :status");
		}
		jakarta.persistence.TypedQuery<Long> query =
				em.createQuery(jpql.toString(), Long.class)
				.setParameter("documentType", IConstants.DOCUMENT_CONTRACT)
				.setParameter("customerId", customerId);
		bindContractFilter(query, status, searchText);
		Long total = query.getSingleResult();
		if (searchText == null || searchText.trim().isEmpty()) {
			return total;
		}
		List<BookingDocument> documents = em.createQuery(
				"SELECT d FROM BookingDocument d, Booking b "
				+ "WHERE d.documentType = :documentType "
				+ "AND d.bookingId = b.bookingId "
				+ "AND b.customerId = :customerId",
				BookingDocument.class)
				.setParameter("documentType", IConstants.DOCUMENT_CONTRACT)
				.setParameter("customerId", customerId)
				.getResultList();
		long count = 0;
		for (BookingDocument document : documents) {
			Booking booking = em.find(Booking.class, document.getBookingId());
			Departure departure = booking == null ? null
					: em.find(Departure.class, booking.getDepartureId());
			Tour tour = departure == null ? null
					: em.find(Tour.class, departure.getTourId());
			if (contractMatchesSearch(document, tour, searchText)
					&& (status == null || status.trim().isEmpty()
							|| status.equals(document.getStatus()))) {
				count++;
			}
		}
		return count;
	}

	@Override
	public DocumentView.CustomerContractDetail getContract(
			Integer documentId, Integer customerId) {
		requireCustomer(customerId);
		BookingDocument document = documentId == null ? null
				: em.find(BookingDocument.class, documentId);
		check(document != null
				&& IConstants.DOCUMENT_CONTRACT.equals(document.getDocumentType()),
				"Không tìm thấy hợp đồng hoặc bạn không có quyền xem hợp đồng này.");
		Booking booking = em.find(Booking.class, document.getBookingId());
		check(booking != null
				&& java.util.Objects.equals(
						booking.getCustomerId(), customerId),
				"Không tìm thấy hợp đồng hoặc bạn không có quyền xem hợp đồng này.");
		Departure departure = em.find(Departure.class,
				booking.getDepartureId());
		Tour tour = departure == null ? null
				: em.find(Tour.class, departure.getTourId());
		String sanitized = sanitizeContractHtml(document.getContent());
		return new DocumentView.CustomerContractDetail(
				document,
				document.getBookingId(),
				tour == null ? null : tour.getTourId(),
				tour == null ? "" : tour.getTourName(),
				departure == null ? null : departure.getStartAt(),
				sanitized);
	}

	@Override
	public List<DocumentView.ManagementContractRow> searchContracts(
			Integer userId, String status, LocalDate fromDate,
			LocalDate toDate, String searchText, int first, int pageSize,
			String sortField, boolean ascending) {
		requireAccountantOrAdmin(userId);
		check(first >= 0 && pageSize > 0,
				"Tham số phân trang không hợp lệ.");
		List<BookingDocument> documents = em.createQuery(
				"SELECT d FROM BookingDocument d "
				+ "WHERE d.documentType = :documentType "
				+ "ORDER BY d.issuedAt DESC, d.documentId DESC",
				BookingDocument.class)
				.setParameter("documentType", IConstants.DOCUMENT_CONTRACT)
				.getResultList();
		List<DocumentView.ManagementContractRow> rows = new ArrayList<>();
		LocalDateTime now = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		for (BookingDocument document : documents) {
			if (status != null && !status.trim().isEmpty()
					&& !status.equals(document.getStatus())) {
				continue;
			}
			if (fromDate != null && (document.getIssuedAt() == null
					|| document.getIssuedAt().toLocalDate()
							.isBefore(fromDate))) {
				continue;
			}
			if (toDate != null && (document.getIssuedAt() == null
					|| document.getIssuedAt().toLocalDate()
							.isAfter(toDate))) {
				continue;
			}
			Booking booking = em.find(Booking.class,
					document.getBookingId());
			if (booking == null) {
				continue;
			}
			Departure departure = em.find(Departure.class,
					booking.getDepartureId());
			Tour tour = departure == null ? null
					: em.find(Tour.class, departure.getTourId());
			String tourName = tour == null ? "" : tour.getTourName();
			String search = searchText == null ? ""
					: searchText.trim().toLowerCase(
							java.util.Locale.ROOT);
			if (!search.isEmpty()) {
				String code = document.getDocumentCode() == null ? ""
						: document.getDocumentCode().toLowerCase(
								java.util.Locale.ROOT);
				String bookingCode = String.valueOf(
						document.getBookingId());
				String customerName = booking.getContactName() == null
						? "" : booking.getContactName().toLowerCase(
								java.util.Locale.ROOT);
				String lowerTour = tourName.toLowerCase(
						java.util.Locale.ROOT);
				if (!code.contains(search)
						&& !bookingCode.contains(search)
						&& !customerName.contains(search)
						&& !lowerTour.contains(search)) {
					continue;
				}
			}
			boolean overdueUnsigned =
					IConstants.DOCUMENT_STATUS_ISSUED.equals(
							document.getStatus())
					&& document.getIssuedAt() != null
					&& document.getIssuedAt().isBefore(
							now.minusDays(7));
			rows.add(new DocumentView.ManagementContractRow(
					document, document.getBookingId(),
					booking.getContactName(), booking.getContactPhone(),
					tourName,
					departure == null ? null : departure.getStartAt(),
					booking.getTotalAmount(), overdueUnsigned));
		}
		rows.sort((left, right) -> compareManagementRows(
				left, right, sortField, ascending));
		int end = Math.min(rows.size(), first + pageSize);
		return first >= rows.size()
				? List.of() : new ArrayList<>(rows.subList(first, end));
	}

	@Override
	public long countContracts(Integer userId, String status,
			LocalDate fromDate, LocalDate toDate, String searchText) {
		requireAccountantOrAdmin(userId);
		return searchContracts(userId, status, fromDate, toDate, searchText,
				0, 10000, "issuedAt", false).size();
	}

	@Override
	public java.util.Map<String, Long> countContractsByStatus(
			Integer userId) {
		requireAccountantOrAdmin(userId);
		java.util.Map<String, Long> counts = new java.util.LinkedHashMap<>();
		for (String contractStatus : List.of(
				IConstants.DOCUMENT_STATUS_ISSUED,
				IConstants.DOCUMENT_STATUS_SIGNED,
				IConstants.DOCUMENT_STATUS_CANCELLED)) {
			counts.put(contractStatus, em.createQuery(
					"SELECT COUNT(d) FROM BookingDocument d "
					+ "WHERE d.documentType = :documentType "
					+ "AND d.status = :status",
					Long.class)
					.setParameter("documentType",
							IConstants.DOCUMENT_CONTRACT)
					.setParameter("status", contractStatus)
					.getSingleResult());
		}
		return counts;
	}

	@Override
	public DocumentView.ManagementContractDetail getManagementDetail(
			Integer documentId, Integer userId) {
		requireAccountantOrAdmin(userId);
		BookingDocument document = documentId == null ? null
				: em.find(BookingDocument.class, documentId);
		check(document != null
				&& IConstants.DOCUMENT_CONTRACT.equals(
						document.getDocumentType()),
				"Không tìm thấy hợp đồng. Có thể dữ liệu đã bị xóa.");
		Booking booking = em.find(Booking.class,
				document.getBookingId());
		check(booking != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		Departure departure = em.find(Departure.class,
				booking.getDepartureId());
		Tour tour = departure == null ? null
				: em.find(Tour.class, departure.getTourId());
		List<AuditLog> timeline = em.createQuery(
				"SELECT a FROM AuditLog a "
				+ "WHERE a.moduleName = :moduleName "
				+ "AND a.recordId = :recordId "
				+ "ORDER BY a.createdAt ASC, a.logId ASC",
				AuditLog.class)
				.setParameter("moduleName", "DOCUMENT")
				.setParameter("recordId", String.valueOf(documentId))
				.getResultList();
		return new DocumentView.ManagementContractDetail(
				document, document.getBookingId(),
				booking.getContactName(), booking.getContactPhone(),
				tour == null ? "" : tour.getTourName(),
				departure == null ? null : departure.getStartAt(),
				booking.getTotalAmount(),
				sanitizeContractHtml(document.getContent()),
				timeline);
	}

	private int compareManagementRows(
			DocumentView.ManagementContractRow left,
			DocumentView.ManagementContractRow right,
			String sortField, boolean ascending) {
		int result;
		if ("documentCode".equals(sortField)
				|| "documentCode".equals(sortField)) {
			result = compareNullableStrings(
					left.getDocument().getDocumentCode(),
					right.getDocument().getDocumentCode());
		} else if ("bookingId".equals(sortField)) {
			result = Integer.compare(
					left.getBookingId(), right.getBookingId());
		} else if ("contactName".equals(sortField)) {
			result = compareNullableStrings(
					left.getContactName(), right.getContactName());
		} else if ("totalAmount".equals(sortField)) {
			result = compareNullableBigDecimal(
					left.getTotalAmount(), right.getTotalAmount());
		} else if ("status".equals(sortField)) {
			result = compareNullableStrings(
					left.getDocument().getStatus(),
					right.getDocument().getStatus());
		} else {
			result = compareNullableDateTime(
					left.getDocument().getIssuedAt(),
					right.getDocument().getIssuedAt());
		}
		return ascending ? result : -result;
	}

	private int compareNullableStrings(String left, String right) {
		if (left == null && right == null) return 0;
		if (left == null) return -1;
		if (right == null) return 1;
		return left.compareToIgnoreCase(right);
	}

	private int compareNullableBigDecimal(BigDecimal left,
			BigDecimal right) {
		if (left == null && right == null) return 0;
		if (left == null) return -1;
		if (right == null) return 1;
		return left.compareTo(right);
	}

	private int compareNullableDateTime(LocalDateTime left,
			LocalDateTime right) {
		if (left == null && right == null) return 0;
		if (left == null) return -1;
		if (right == null) return 1;
		return left.compareTo(right);
	}

	private void requireAccountantOrAdmin(Integer userId) {
		UserAccount user = userId == null
				? null : em.find(UserAccount.class, userId);
		check(user != null && IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_ACCOUNTANT.equals(user.getRoleName())
				|| IConstants.ROLE_ADMIN.equals(user.getRoleName())),
				"Bạn không có quyền thực hiện thao tác này.");
	}

	private void bindContractFilter(jakarta.persistence.Query query,
			String status, String searchText) {
		if (status != null && !status.trim().isEmpty()) {
			query.setParameter("status", status);
		}
	}

	private boolean contractMatchesSearch(BookingDocument document,
			Tour tour, String searchText) {
		if (searchText == null || searchText.trim().isEmpty()) {
			return true;
		}
		String keyword = searchText.trim().toLowerCase(
				java.util.Locale.ROOT);
		String code = document.getDocumentCode() == null ? ""
				: document.getDocumentCode().toLowerCase(
						java.util.Locale.ROOT);
		String name = tour == null || tour.getTourName() == null ? ""
				: tour.getTourName().toLowerCase(java.util.Locale.ROOT);
		return code.contains(keyword) || name.contains(keyword);
	}

	private com.antravel.entity.UserAccount requireCustomer(Integer customerId) {
		com.antravel.entity.UserAccount customer = customerId == null
				? null : em.find(com.antravel.entity.UserAccount.class,
						customerId);
		check(customer != null
				&& IConstants.USER_ACTIVE.equals(customer.getStatus())
				&& IConstants.ROLE_CUSTOMER.equals(customer.getRoleName()),
				"Bạn không có quyền thực hiện thao tác này.");
		return customer;
	}

	private String sanitizeContractHtml(String content) {
		if (content == null || content.trim().isEmpty()) {
			return "";
		}
		String sanitized = content
				.replaceAll("(?is)<(script|style|iframe|object|embed)[^>]*>.*?</\\1>", "")
				.replaceAll("(?is)<(script|style|iframe|object|embed)[^>]*/?>", "")
				.replaceAll("(?i)\\s(on[a-z]+|style|class)\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]*)", "")
				.replaceAll("(?i)javascript\\s*:", "")
				.replaceAll("(?i)<a\\b[^>]*>", "<span>")
				.replaceAll("(?i)</a>", "</span>");
		return sanitized;
	}

	private Map<String, String> buildDocumentFields(Booking booking,
			LocalDateTime issuedAt) {
		Map<String, String> fields = new HashMap<>();
		Departure departure = booking.getDepartureId() == null ? null
				: em.find(Departure.class, booking.getDepartureId());
		Tour tour = departure == null || departure.getTourId() == null ? null
				: em.find(Tour.class, departure.getTourId());
		fields.put("customerName",
				DocumentTextUtils.escapeHtml(nullToEmpty(
						booking.getContactName())));
		fields.put("contactPhone",
				DocumentTextUtils.escapeHtml(nullToEmpty(
						booking.getContactPhone())));
		fields.put("contactEmail",
				DocumentTextUtils.escapeHtml(nullToEmpty(
						booking.getContactEmail())));
		fields.put("bookingCode", "HD-" + booking.getBookingId());
		fields.put("tourName",
				DocumentTextUtils.escapeHtml(tour == null ? ""
						: nullToEmpty(tour.getTourName())));
		fields.put("startDate", departure == null
				|| departure.getStartAt() == null ? ""
				: departure.getStartAt().format(
						DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
		fields.put("endDate", departure == null
				|| departure.getEndAt() == null ? ""
				: departure.getEndAt().format(
						DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
		fields.put("meetingPoint",
				DocumentTextUtils.escapeHtml(departure == null ? ""
						: nullToEmpty(departure.getMeetingPoint())));
		DmVehicle vehicle = departure == null
				|| departure.getVehicleId() == null ? null
				: em.find(DmVehicle.class, departure.getVehicleId());
		fields.put("vehicleName", DocumentTextUtils.escapeHtml(
				vehicle == null ? "" : nullToEmpty(vehicle.getVehicleName())));
		fields.put("plateNumber", DocumentTextUtils.escapeHtml(
				vehicle == null ? "" : nullToEmpty(vehicle.getPlateNumber())));
		fields.put("adultCount", String.valueOf(
				booking.getAdultCount() == null
						? 0 : booking.getAdultCount()));
		fields.put("childCount", String.valueOf(
				booking.getChildCount() == null
						? 0 : booking.getChildCount()));
		fields.put("passengerList",
				buildPassengerListHtml(booking.getBookingId()));

		DmInsurance insurance = booking.getInsuranceId() == null ? null
				: em.find(DmInsurance.class, booking.getInsuranceId());
		fields.put("insuranceName",
				DocumentTextUtils.escapeHtml(insurance == null ? ""
						: nullToEmpty(insurance.getPlanName())));
		fields.put("insuranceFee", DocumentTextUtils.formatMoney(
				booking.getInsuranceFee()));
		fields.put("amount", DocumentTextUtils.formatMoney(
				booking.getTotalAmount()));
		BigDecimal paidAmount = calculatePaidAmount(
				booking.getBookingId());
		fields.put("paidAmount",
				DocumentTextUtils.formatMoney(paidAmount));
		fields.put("paidDate", findPaidDate(booking.getBookingId()));
		fields.put("cancelPolicy",
				buildCancelPolicyHtml(tour == null ? null
						: tour.getTourId()));
		fields.put("issueDate", issuedAt.format(
				DateTimeFormatter.ofPattern("dd/MM/yyyy")));
		return fields;
	}

	private String buildPassengerListHtml(Integer bookingId) {
		List<Passenger> passengers = em.createQuery(
				"SELECT p FROM Passenger p WHERE p.bookingId = :bookingId "
				+ "ORDER BY p.passengerId",
				Passenger.class)
				.setParameter("bookingId", bookingId)
				.getResultList();
		StringBuilder html = new StringBuilder(
				"<table style=\"width:100%;border-collapse:collapse\">"
				+ "<thead><tr>"
				+ "<th style=\"border:1px solid #333;padding:6px\">STT</th>"
				+ "<th style=\"border:1px solid #333;padding:6px\">Họ tên</th>"
				+ "<th style=\"border:1px solid #333;padding:6px\">Ngày sinh</th>"
				+ "<th style=\"border:1px solid #333;padding:6px\">SĐT</th>"
				+ "</tr></thead><tbody>");
		for (int index = 0; index < passengers.size(); index++) {
			Passenger passenger = passengers.get(index);
			html.append("<tr>")
					.append("<td style=\"border:1px solid #333;padding:6px\">")
					.append(index + 1).append("</td>")
					.append("<td style=\"border:1px solid #333;padding:6px\">")
					.append(DocumentTextUtils.escapeHtml(
							passenger.getFullName())).append("</td>")
					.append("<td style=\"border:1px solid #333;padding:6px\">")
					.append(passenger.getBirthDate() == null ? ""
							: passenger.getBirthDate().format(
									DateTimeFormatter.ofPattern("dd/MM/yyyy")))
					.append("</td>")
					.append("<td style=\"border:1px solid #333;padding:6px\">")
					.append(DocumentTextUtils.escapeHtml(
							passenger.getPhone())).append("</td>")
					.append("</tr>");
		}
		return html.append("</tbody></table>").toString();
	}

	private String buildCancelPolicyHtml(Integer tourId) {
		if (tourId == null) {
			return "<p>Chính sách hoàn hủy áp dụng theo quy định của tour.</p>";
		}
		List<CancelPolicy> policies = em.createQuery(
				"SELECT p FROM CancelPolicy p "
				+ "WHERE p.tourId = :tourId OR p.tourId IS NULL "
				+ "ORDER BY p.minDays DESC",
				CancelPolicy.class)
				.setParameter("tourId", tourId)
				.getResultList();
		if (policies.isEmpty()) {
			return "<p>Chính sách hoàn hủy áp dụng theo quy định của tour.</p>";
		}
		StringBuilder html = new StringBuilder("<ul>");
		for (CancelPolicy policy : policies) {
			html.append("<li>Hủy trước ít nhất ")
					.append(policy.getMinDays() == null
							? 0 : policy.getMinDays())
					.append(" ngày: hoàn ")
					.append(policy.getRefundRate() == null
							? "0"
							: policy.getRefundRate().stripTrailingZeros()
									.toPlainString())
					.append("%.</li>");
		}
		return html.append("</ul>").toString();
	}

	private BigDecimal calculatePaidAmount(Integer bookingId) {
		BigDecimal paid = sumCashAmount(bookingId,
				IConstants.CASH_IN, IConstants.ENTRY_BOOKING,
				IConstants.CASH_STATUS_PAID);
		BigDecimal refunded = sumCashAmount(bookingId,
				IConstants.CASH_OUT, IConstants.ENTRY_REFUND,
				IConstants.CASH_STATUS_PAID);
		return paid.subtract(refunded).max(BigDecimal.ZERO)
				.setScale(0, RoundingMode.HALF_UP);
	}

	private BigDecimal sumCashAmount(Integer bookingId, String direction,
			String entryType, String status) {
		List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status",
				CashEntry.class)
				.setParameter("bookingId", bookingId)
				.setParameter("direction", direction)
				.setParameter("entryType", entryType)
				.setParameter("status", status)
				.getResultList();
		BigDecimal sum = BigDecimal.ZERO;
		for (CashEntry entry : entries) {
			if (entry.getAmount() != null) {
				sum = sum.add(entry.getAmount());
			}
		}
		return sum.setScale(0, RoundingMode.HALF_UP);
	}

	private BigDecimal calculateTaxAmount(Integer bookingId) {
		List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status",
				CashEntry.class)
				.setParameter("bookingId", bookingId)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.getResultList();
		BigDecimal tax = BigDecimal.ZERO;
		for (CashEntry entry : entries) {
			if (entry.getTaxAmount() != null) {
				tax = tax.add(entry.getTaxAmount());
			}
		}
		return tax.setScale(0, RoundingMode.HALF_UP);
	}

	private String findPaidDate(Integer bookingId) {
		List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status "
				+ "ORDER BY c.entryAt DESC",
				CashEntry.class)
				.setParameter("bookingId", bookingId)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.setMaxResults(1)
				.getResultList();
		return entries.isEmpty() || entries.get(0).getEntryAt() == null ? ""
				: entries.get(0).getEntryAt().format(
						DateTimeFormatter.ofPattern("dd/MM/yyyy"));
	}

	private String buildInvoiceHtml(Booking booking, String documentCode,
			LocalDateTime issuedAt, BigDecimal paidAmount,
			BigDecimal amountBeforeTax, BigDecimal taxAmount,
			Map<String, String> fields) {
		BigDecimal total = booking.getTotalAmount() == null
				? BigDecimal.ZERO : booking.getTotalAmount();
		Departure departure = booking.getDepartureId() == null ? null
				: em.find(Departure.class, booking.getDepartureId());
		BigDecimal adultUnit = departure == null
				|| departure.getAdultPrice() == null
						? BigDecimal.ZERO : departure.getAdultPrice();
		BigDecimal childRate = departure == null
				|| departure.getChildRate() == null
						? BigDecimal.valueOf(100)
						: departure.getChildRate();
		BigDecimal childUnit = adultUnit.multiply(childRate)
				.divide(BigDecimal.valueOf(100), 0,
						RoundingMode.HALF_UP);
		int adultCount = booking.getAdultCount() == null
				? 0 : booking.getAdultCount();
		int childCount = booking.getChildCount() == null
				? 0 : booking.getChildCount();
		BigDecimal adultTotal = adultUnit.multiply(
				BigDecimal.valueOf(adultCount))
				.setScale(0, RoundingMode.HALF_UP);
		BigDecimal childTotal = childUnit.multiply(
				BigDecimal.valueOf(childCount))
				.setScale(0, RoundingMode.HALF_UP);
		BigDecimal insuranceFee = booking.getInsuranceFee() == null
				? BigDecimal.ZERO : booking.getInsuranceFee();
		BigDecimal commonTaxRate = findCommonTaxRate(
				booking.getBookingId());
		return "<article class=\"invoice-a4\">"
				+ "<h1 style=\"text-align:center\">HÓA ĐƠN ĐIỆN TỬ</h1>"
				+ "<p style=\"text-align:center\"><strong>"
				+ DocumentTextUtils.escapeHtml(documentCode)
				+ "</strong></p>"
				+ "<table style=\"width:100%\">"
				+ "<tr><td><strong>Bên bán:</strong></td><td>"
				+ "AN TRAVEL AND EVENTS</td></tr>"
				+ "<tr><td><strong>Khách hàng:</strong></td><td>"
				+ fields.get("customerName") + "</td></tr>"
				+ "<tr><td><strong>Số điện thoại:</strong></td><td>"
				+ fields.get("contactPhone") + "</td></tr>"
				+ "<tr><td><strong>Email:</strong></td><td>"
				+ fields.get("contactEmail") + "</td></tr>"
				+ "<tr><td><strong>Mã số thuế người mua:</strong></td><td>"
				+ "Chưa có</td></tr>"
				+ "<tr><td><strong>Tour:</strong></td><td>"
				+ fields.get("tourName") + "</td></tr>"
				+ "<tr><td><strong>Khởi hành:</strong></td><td>"
				+ fields.get("startDate") + "</td></tr>"
				+ "<tr><td><strong>Mã đơn:</strong></td><td>"
				+ DocumentTextUtils.escapeHtml(fields.get("bookingCode"))
				+ "</td></tr>"
				+ "</table>"
				+ "<table style=\"width:100%;border-collapse:collapse;margin-top:16px\">"
				+ "<thead><tr><th style=\"border:1px solid #333;padding:8px\">Khoản mục</th>"
				+ "<th style=\"border:1px solid #333;padding:8px\">Số lượng</th>"
				+ "<th style=\"border:1px solid #333;padding:8px\">Đơn giá</th>"
				+ "<th style=\"border:1px solid #333;padding:8px\">Thành tiền</th></tr></thead>"
				+ "<tbody>"
				+ "<tr><td style=\"border:1px solid #333;padding:8px\">Vé người lớn</td>"
				+ "<td style=\"border:1px solid #333;padding:8px;text-align:center\">"
				+ adultCount + "</td>"
				+ "<td style=\"border:1px solid #333;padding:8px;text-align:right\">"
				+ DocumentTextUtils.formatMoney(adultUnit) + "</td>"
				+ "<td style=\"border:1px solid #333;padding:8px;text-align:right\">"
				+ DocumentTextUtils.formatMoney(adultTotal) + "</td></tr>"
				+ "<tr><td style=\"border:1px solid #333;padding:8px\">Vé trẻ em</td>"
				+ "<td style=\"border:1px solid #333;padding:8px;text-align:center\">"
				+ childCount + "</td>"
				+ "<td style=\"border:1px solid #333;padding:8px;text-align:right\">"
				+ DocumentTextUtils.formatMoney(childUnit) + "</td>"
				+ "<td style=\"border:1px solid #333;padding:8px;text-align:right\">"
				+ DocumentTextUtils.formatMoney(childTotal) + "</td></tr>"
				+ "<tr><td style=\"border:1px solid #333;padding:8px\">Bảo hiểm"
				+ (fields.get("insuranceName").isEmpty()
						? "" : " - " + fields.get("insuranceName"))
				+ "</td><td style=\"border:1px solid #333;padding:8px;text-align:center\">1</td>"
				+ "<td style=\"border:1px solid #333;padding:8px;text-align:right\">"
				+ DocumentTextUtils.formatMoney(insuranceFee) + "</td>"
				+ "<td style=\"border:1px solid #333;padding:8px;text-align:right\">"
				+ DocumentTextUtils.formatMoney(insuranceFee) + "</td></tr>"
				+ "<tr><td style=\"border:1px solid #333;padding:8px\" colspan=\"3\">Cộng tiền hàng</td>"
				+ "<td style=\"border:1px solid #333;padding:8px;text-align:right\">"
				+ DocumentTextUtils.formatMoney(amountBeforeTax) + "</td></tr>"
				+ "<tr><td style=\"border:1px solid #333;padding:8px\" colspan=\"3\">"
				+ "Thuế suất chung: " + commonTaxRate.stripTrailingZeros().toPlainString()
				+ "%</td>"
				+ "<td style=\"border:1px solid #333;padding:8px;text-align:right\">"
				+ DocumentTextUtils.formatMoney(taxAmount) + "</td></tr>"
				+ "<tr><td style=\"border:1px solid #333;padding:8px\" colspan=\"3\"><strong>Tổng thanh toán</strong></td>"
				+ "<td style=\"border:1px solid #333;padding:8px;text-align:right\"><strong>"
				+ DocumentTextUtils.formatMoney(total) + "</strong></td></tr>"
				+ "</tbody></table>"
				+ "<p><strong>Số tiền bằng chữ:</strong> "
				+ DocumentTextUtils.escapeHtml(
						DocumentTextUtils.numberToVietnameseText(total))
				+ ".</p>"
				+ "<p><strong>Ngày lập:</strong> "
				+ issuedAt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
				+ "</p></article>";
	}

	private BigDecimal findCommonTaxRate(Integer bookingId) {
		List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status "
				+ "ORDER BY c.entryAt ASC",
				CashEntry.class)
				.setParameter("bookingId", bookingId)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.setMaxResults(1)
				.getResultList();
		return entries.isEmpty() || entries.get(0).getTaxRate() == null
				? BigDecimal.ZERO
				: entries.get(0).getTaxRate();
	}

	private String nullToEmpty(String value) {
		return value == null ? "" : value;
	}

	private String jsonEscape(String value) {
		if (value == null) {
			return "";
		}
		return value.replace("\\", "\\\\").replace("\"", "\\\"")
				.replace("\r", "\\r").replace("\n", "\\n");
	}

	private String escapeHtml(String value) {
		return value.replace("&", "&amp;").replace("<", "&lt;")
				.replace(">", "&gt;").replace("\"", "&quot;")
				.replace("'", "&#x27;");
	}

	private Integer requireSystemUserId() {
		String value = System.getenv(SYSTEM_USER_ENV);
		if (value == null || value.trim().isEmpty()) {
			value = System.getProperty(SYSTEM_USER_PROPERTY);
		}
		try {
			Integer userId = value == null || value.trim().isEmpty()
					? null : Integer.valueOf(value.trim());
			check(userId != null
					&& em.find(com.antravel.entity.UserAccount.class,
							userId) != null,
					"Hệ thống chưa cấu hình tài khoản xử lý giao dịch.");
			return userId;
		} catch (NumberFormatException e) {
			throw new BusinessException(
					"Hệ thống chưa cấu hình tài khoản xử lý giao dịch.");
		}
	}
}
