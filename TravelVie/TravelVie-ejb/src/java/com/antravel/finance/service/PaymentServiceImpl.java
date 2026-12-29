package com.antravel.finance.service;

import com.antravel.common.AbstractService;
import com.antravel.common.BusinessException;
import com.antravel.common.BusinessRules;
import com.antravel.common.IConstants;
import com.antravel.document.service.DocumentService;
import com.antravel.entity.AuditLog;
import com.antravel.entity.Booking;
import com.antravel.entity.BookingDocument;
import com.antravel.entity.CashEntry;
import com.antravel.entity.Notification;
import com.antravel.entity.TaxRate;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import jakarta.persistence.NoResultException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.logging.Logger;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Giao dịch online/offline, callback có chữ ký và lịch sử giao dịch.
 */
@Stateless
public class PaymentServiceImpl extends AbstractService
		implements PaymentService {

	private static final Logger LOGGER =
			Logger.getLogger(PaymentServiceImpl.class.getName());
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");
	private static final DateTimeFormatter REFERENCE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
	private static final String SECRET_ENV = "ANTRAVEL_PAYMENT_SECRET";
	private static final String SECRET_PROPERTY = "antravel.payment.secret";
	private static final String DEMO_ENV = "ANTRAVEL_PAYMENT_DEMO";
	private static final String DEMO_PROPERTY = "antravel.payment.demo";
	private static final String VNPAY_TMN_ENV = "ANTRAVEL_VNPAY_TMN_CODE";
	private static final String VNPAY_TMN_PROPERTY = "antravel.vnpay.tmnCode";
	private static final String VNPAY_SECRET_ENV = "ANTRAVEL_VNPAY_SECRET";
	private static final String VNPAY_SECRET_PROPERTY = "antravel.vnpay.secret";
	private static final String VNPAY_PAY_URL_ENV = "ANTRAVEL_VNPAY_PAY_URL";
	private static final String VNPAY_PAY_URL_PROPERTY =
			"antravel.vnpay.payUrl";
	private static final String VNPAY_RETURN_URL_ENV =
			"ANTRAVEL_VNPAY_RETURN_URL";
	private static final String VNPAY_RETURN_URL_PROPERTY =
			"antravel.vnpay.returnUrl";
	private static final String VNPAY_SANDBOX_PAY_URL =
			"https://sandbox.vnpaytest.vn/paymentv2/vpcpay.html";
	private static final String SYSTEM_USER_ENV = "ANTRAVEL_SYSTEM_USER_ID";
	private static final String SYSTEM_USER_PROPERTY =
			"antravel.systemUserId";
	private static final SecureRandom RANDOM = new SecureRandom();
	private static final DateTimeFormatter VNPAY_DATE_FORMAT =
			DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	@EJB
	private DocumentService documentService;

	@Override
	public PaymentView.Transaction startPayment(Integer bookingId,
			Integer customerId, String payMethod) {
		return createPendingPayment(bookingId, customerId, payMethod, false);
	}

	@Override
	public String startVnPayPayment(Integer bookingId, Integer customerId,
			String ipAddress) {
		check(isVnPayEnabled(),
				"Cổng thanh toán VNPay chưa được cấu hình.");
		check(ipAddress != null && !ipAddress.trim().isEmpty()
				&& ipAddress.length() <= 45,
				"Không thể xác định địa chỉ IP để thanh toán.");
		PaymentView.Transaction transaction = createPendingPayment(
				bookingId, customerId, "VNPAY", true);
		return createVnPayUrl(transaction, ipAddress.trim());
	}

	private PaymentView.Transaction createPendingPayment(Integer bookingId,
			Integer customerId, String payMethod, boolean vnPay) {
		requireCustomer(customerId);
		check(vnPay || "CARD".equals(payMethod) || "EWALLET".equals(payMethod),
				"Vui lòng chọn phương thức thanh toán hợp lệ.");

		Booking booking = bookingId == null ? null
				: em.find(Booking.class, bookingId,
						LockModeType.PESSIMISTIC_WRITE);
		check(booking != null
				&& Objects.equals(booking.getCustomerId(), customerId),
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		List<CashEntry> existingEntries = em.createQuery(
				"SELECT c FROM CashEntry c WHERE c.bookingId = :bookingId "
				+ "AND c.entryType = :entryType", CashEntry.class)
				.setParameter("bookingId", bookingId)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.getResultList();
		check(existingEntries.stream().noneMatch(entry ->
				IConstants.CASH_STATUS_PAID.equals(entry.getStatus())),
				"Đơn này đã được thanh toán.");
		check(existingEntries.stream().noneMatch(entry ->
				IConstants.CASH_STATUS_PENDING.equals(entry.getStatus())),
				"Đơn đang có một giao dịch chờ xử lý. "
				+ "Vui lòng đợi kết quả hoặc làm mới trang.");
		check(booking.getHoldUntil() != null
				&& booking.getHoldUntil().isAfter(now),
				"Đơn đã hết hạn giữ chỗ. Vui lòng đặt lại.");
		check(IConstants.BOOKING_HOLDING.equals(booking.getStatus()),
				"Đơn này không ở trạng thái có thể thanh toán.");
		check(booking.getTotalAmount() != null
				&& booking.getTotalAmount().signum() > 0,
				"Số tiền đơn đặt tour không hợp lệ.");
		check(vnPay ? isVnPayEnabled() : isDemoEnabled(),
				vnPay ? "Cổng thanh toán VNPay chưa được cấu hình."
						: "Cổng thanh toán giả lập hiện chưa được bật.");
		requireSystemUserId();

		TaxRate activeTaxRate = findActiveTaxRate();
		CashEntry entry = new CashEntry();
		entry.setDirection(IConstants.CASH_IN);
		entry.setEntryType(IConstants.ENTRY_BOOKING);
		entry.setStatus(IConstants.CASH_STATUS_PENDING);
		entry.setAmount(booking.getTotalAmount());
		entry.setTaxRate(activeTaxRate.getRate());
		entry.setPayMethod(payMethod);
		entry.setReferenceCode(generateReferenceCode(bookingId, now));
		entry.setBookingId(bookingId);
		entry.setDepartureId(booking.getDepartureId());
		entry.setCreatedBy(customerId);
		entry.setEntryAt(now);
		entry.setNote(null);
		em.persist(entry);
		em.flush();

		writeAudit(customerId, "PAYMENT_START", entry,
				"{\"status\":\"PENDING\",\"payMethod\":\"" + payMethod
				+ "\",\"referenceCode\":\""
				+ jsonEscape(entry.getReferenceCode())
				+ "\",\"bookingId\":" + bookingId
				+ ",\"amount\":" + entry.getAmount().toPlainString()
				+ ",\"taxRate\":"
				+ entry.getTaxRate().toPlainString()
				+ "}", now);
		return toView(entry, booking);
	}

	@Override
	public PaymentView.OfflineReceipt recordOfflinePayment(Integer bookingId,
			Integer operatorId, String payMethod, BigDecimal receivedAmount,
			String referenceCode, LocalDateTime receivedAt, String note) {
		UserAccount operator = requireOperator(operatorId);
		check(BusinessRules.PAYMENT_METHOD_CASH.equals(payMethod)
				|| BusinessRules.PAYMENT_METHOD_BANK_TRANSFER.equals(payMethod),
				"Bạn chỉ được ghi nhận thanh toán tiền mặt hoặc chuyển khoản.");

		String normalizedReference = referenceCode == null
				? "" : referenceCode.trim();
		if (BusinessRules.PAYMENT_METHOD_BANK_TRANSFER.equals(payMethod)) {
			check(!normalizedReference.isEmpty(),
					"Vui lòng nhập mã chuyển khoản.");
		} else {
			check(!normalizedReference.isEmpty(),
					"Vui lòng nhập số phiếu thu.");
		}
		check(normalizedReference.length() <= 100,
				"Mã tham chiếu không hợp lệ.");
		String normalizedNote = note == null ? null : note.trim();
		check(normalizedNote == null || normalizedNote.length() <= 500,
				"Ghi chú không được vượt quá 500 ký tự.");

		Booking booking = bookingId == null ? null
				: em.find(Booking.class, bookingId,
						LockModeType.PESSIMISTIC_WRITE);
		check(booking != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		List<CashEntry> existingEntries = em.createQuery(
				"SELECT c FROM CashEntry c WHERE c.bookingId = :bookingId "
				+ "AND c.entryType = :entryType", CashEntry.class)
				.setParameter("bookingId", bookingId)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.getResultList();
		check(existingEntries.stream().noneMatch(entry ->
				IConstants.CASH_STATUS_PAID.equals(entry.getStatus())),
				"Đơn này đã được thanh toán.");
		check(booking.getHoldUntil() != null
				&& booking.getHoldUntil().isAfter(now)
				&& !IConstants.BOOKING_EXPIRED.equals(booking.getStatus()),
				"Đơn đã hết hạn giữ chỗ. Vui lòng tạo đơn mới hoặc liên hệ "
				+ "Kế toán nếu đã nhận tiền.");
		check(IConstants.BOOKING_HOLDING.equals(booking.getStatus()),
				"Đơn không ở trạng thái có thể ghi nhận thanh toán.");
		check(existingEntries.stream().noneMatch(entry ->
				IConstants.CASH_STATUS_PENDING.equals(entry.getStatus())),
				"Đơn đang có một giao dịch chờ xử lý. "
				+ "Vui lòng đợi kết quả hoặc làm mới trang.");
		check(booking.getTotalAmount() != null
				&& booking.getTotalAmount().signum() > 0,
				"Số tiền đơn đặt tour không hợp lệ.");
		check(receivedAmount != null
				&& receivedAmount.compareTo(booking.getTotalAmount()) == 0,
				"Số tiền thu phải bằng đúng tổng tiền của đơn ("
				+ formatMoney(booking.getTotalAmount())
				+ "). Hệ thống không hỗ trợ thu thiếu.");
		check(receivedAt != null,
				"Vui lòng nhập thời điểm nhận tiền.");
		check(!receivedAt.isAfter(now),
				"Thời điểm nhận tiền không được ở tương lai.");

		TaxRate activeTaxRate = findActiveTaxRateForUpdate();
		Long duplicateCount = em.createQuery(
				"SELECT COUNT(c) FROM CashEntry c "
				+ "WHERE c.referenceCode = :referenceCode", Long.class)
				.setParameter("referenceCode", normalizedReference)
				.getSingleResult();
		check(duplicateCount == null || duplicateCount == 0,
				"Mã tham chiếu " + normalizedReference
				+ " đã tồn tại trong hệ thống.");
		CashEntry entry = new CashEntry();
		entry.setDirection(IConstants.CASH_IN);
		entry.setEntryType(IConstants.ENTRY_BOOKING);
		entry.setStatus(IConstants.CASH_STATUS_PAID);
		entry.setAmount(booking.getTotalAmount());
		entry.setTaxRate(activeTaxRate.getRate());
		entry.setPayMethod(payMethod);
		entry.setReferenceCode(normalizedReference);
		entry.setBookingId(bookingId);
		entry.setDepartureId(booking.getDepartureId());
		entry.setCreatedBy(operatorId);
		entry.setEntryAt(receivedAt);
		entry.setReconciledAt(null);
		entry.setNote(normalizedNote == null || normalizedNote.isEmpty()
				? null : normalizedNote);
		em.persist(entry);
		em.flush();

		int updated = em.createQuery(
				"UPDATE Booking b SET b.status = :pending "
				+ "WHERE b.bookingId = :bookingId "
				+ "AND b.status = :holding AND b.holdUntil > :now")
				.setParameter("pending", IConstants.BOOKING_PENDING)
				.setParameter("bookingId", bookingId)
				.setParameter("holding", IConstants.BOOKING_HOLDING)
				.setParameter("now", now)
				.executeUpdate();
		check(updated == 1,
				"Dữ liệu vừa được người khác thay đổi. "
				+ "Vui lòng tải lại trang và thử lại.");
		em.refresh(booking);

		BookingDocument invoice = documentService.issueInvoice(bookingId);
		if (booking.getCustomerId() != null) {
			Notification notification = new Notification();
			notification.setDepartureId(booking.getDepartureId());
			notification.setUserId(booking.getCustomerId());
			notification.setSenderId(operatorId);
			notification.setNoticeType(IConstants.NOTICE_BOOKING_INFO);
			notification.setTitle("Thanh toán thành công");
			notification.setContent("Đơn đặt tour #" + bookingId
					+ " đã thanh toán và đang chờ Điều hành xác nhận.");
			notification.setCreatedAt(now);
			em.persist(notification);
		}
		List<UserAccount> accountants = em.createQuery(
				"SELECT u FROM UserAccount u "
				+ "WHERE u.roleName = :roleName AND u.status = :status",
				UserAccount.class)
				.setParameter("roleName", IConstants.ROLE_ACCOUNTANT)
				.setParameter("status", IConstants.USER_ACTIVE)
				.getResultList();
		for (UserAccount accountant : accountants) {
			Notification notification = new Notification();
			notification.setDepartureId(booking.getDepartureId());
			notification.setUserId(accountant.getUserId());
			notification.setSenderId(operatorId);
			notification.setNoticeType(
					BusinessRules.NOTICE_PAYMENT_RECONCILIATION);
			notification.setTitle("Khoản thu chờ đối chiếu");
			notification.setContent("Có khoản thu mới chờ đối chiếu: đơn #"
					+ bookingId + ", mã " + normalizedReference + ".");
			notification.setCreatedAt(now);
			em.persist(notification);
		}
		writeAudit(operatorId, "PAYMENT_OFFLINE_RECORDED", entry,
				"{\"status\":\"PAID\",\"bookingStatus\":\"PENDING\","
				+ "\"payMethod\":\"" + payMethod + "\",\"amount\":"
				+ entry.getAmount().toPlainString()
				+ ",\"referenceCode\":\""
				+ jsonEscape(normalizedReference)
				+ "\",\"receivedAt\":\"" + receivedAt
				+ "\",\"note\":\"" + jsonEscape(
						normalizedNote == null ? "" : normalizedNote)
				+ "\"}", now,
				"{\"bookingStatus\":\"HOLDING\"}");
		return new PaymentView.OfflineReceipt(toView(entry, booking),
				invoice, booking.getContactName(), booking.getContactPhone(),
				booking.getContactEmail(), operator.getFullName());
	}

	@Override
	public String suggestCashReceiptReference(Integer operatorId) {
		requireOperator(operatorId);
		findActiveTaxRateForUpdate();
		return nextCashReceiptReference(
				LocalDate.now(BUSINESS_ZONE));
	}

	@Override
	public PaymentView.OfflineReceipt findOperatorOfflineReceipt(
			Integer bookingId, Integer operatorId) {
		UserAccount operator = requireOperator(operatorId);
		Booking booking = bookingId == null ? null
				: em.find(Booking.class, bookingId);
		check(booking != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c WHERE c.bookingId = :bookingId "
				+ "AND c.createdBy = :operatorId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status "
				+ "AND c.payMethod IN (:cash, :bankTransfer) "
				+ "ORDER BY c.entryAt DESC", CashEntry.class)
				.setParameter("bookingId", bookingId)
				.setParameter("operatorId", operatorId)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.setParameter("cash", BusinessRules.PAYMENT_METHOD_CASH)
				.setParameter("bankTransfer",
						BusinessRules.PAYMENT_METHOD_BANK_TRANSFER)
				.setMaxResults(1)
				.getResultList();
		check(!entries.isEmpty(),
				"Không tìm thấy phiếu thanh toán. Có thể dữ liệu đã bị xóa.");
		BookingDocument invoice = documentService.findDocuments(bookingId)
				.stream()
				.filter(document ->
						IConstants.DOCUMENT_INVOICE.equals(
								document.getDocumentType())
						&& !IConstants.DOCUMENT_STATUS_CANCELLED.equals(
								document.getStatus()))
				.findFirst()
				.orElse(null);
		check(invoice != null, "Chưa có hóa đơn cho đơn đặt tour này.");
		return new PaymentView.OfflineReceipt(toView(entries.get(0), booking),
				invoice, booking.getContactName(), booking.getContactPhone(),
				booking.getContactEmail(), operator.getFullName());
	}

	@Override
	public PaymentView.Transaction findCustomerTransaction(
			String referenceCode, Integer customerId) {
		requireCustomer(customerId);
		check(referenceCode != null && !referenceCode.trim().isEmpty(),
				"Không tìm thấy giao dịch. Có thể dữ liệu đã bị xóa.");
		try {
			CashEntry entry = em.createQuery(
					"SELECT c FROM CashEntry c, Booking b "
					+ "WHERE c.bookingId = b.bookingId "
					+ "AND b.customerId = :customerId "
					+ "AND c.referenceCode = :referenceCode",
					CashEntry.class)
					.setParameter("customerId", customerId)
					.setParameter("referenceCode", referenceCode)
					.getSingleResult();
			Booking booking = em.find(Booking.class, entry.getBookingId());
			return toView(entry, booking);
		} catch (NoResultException e) {
			throw new BusinessException(
					"Không tìm thấy giao dịch. Có thể dữ liệu đã bị xóa.");
		}
	}

	@Override
	public PaymentView.Transaction findCustomerTransaction(Integer entryId,
			Integer customerId) {
		requireCustomer(customerId);
		CashEntry entry = entryId == null ? null
				: em.find(CashEntry.class, entryId);
		check(entry != null,
				"Không tìm thấy giao dịch. Có thể dữ liệu đã bị xóa.");
		Booking booking = entry.getBookingId() == null ? null
				: em.find(Booking.class, entry.getBookingId());
		check(booking != null
				&& Objects.equals(booking.getCustomerId(), customerId),
				"Không tìm thấy giao dịch. Có thể dữ liệu đã bị xóa.");
		return toView(entry, booking);
	}

	@Override
	public PaymentView.Transaction findDemoTransaction(String referenceCode,
			Integer customerId) {
		requireDemoEnabled();
		PaymentView.Transaction transaction = findCustomerTransaction(
				referenceCode, customerId);
		check(IConstants.ENTRY_BOOKING.equals(transaction.getEntryType()),
				"Không tìm thấy giao dịch. Có thể dữ liệu đã bị xóa.");
		return transaction;
	}

	@Override
	public List<PaymentView.Transaction> findCustomerTransactions(
			Integer customerId, String entryType, String status,
			LocalDate fromDate, LocalDate toDate) {
		requireCustomer(customerId);
		check(entryType == null || entryType.isEmpty()
				|| IConstants.ENTRY_BOOKING.equals(entryType)
				|| IConstants.ENTRY_REFUND.equals(entryType),
				"Loại giao dịch không hợp lệ.");
		check(status == null || status.isEmpty()
				|| IConstants.CASH_STATUS_PENDING.equals(status)
				|| IConstants.CASH_STATUS_PAID.equals(status)
				|| IConstants.CASH_STATUS_FAILED.equals(status),
				"Trạng thái giao dịch không hợp lệ.");
		check(fromDate == null || toDate == null
				|| !fromDate.isAfter(toDate),
				"Khoảng ngày giao dịch không hợp lệ.");

		StringBuilder queryText = new StringBuilder(
				"SELECT c FROM CashEntry c, Booking b "
				+ "WHERE c.bookingId = b.bookingId "
				+ "AND b.customerId = :customerId "
				+ "AND c.entryType IN (:bookingType, :refundType)");
		if (entryType != null && !entryType.isEmpty()) {
			queryText.append(" AND c.entryType = :entryType");
		}
		if (status != null && !status.isEmpty()) {
			queryText.append(" AND c.status = :status");
		}
		if (fromDate != null) {
			queryText.append(" AND c.entryAt >= :fromTime");
		}
		if (toDate != null) {
			queryText.append(" AND c.entryAt < :untilTime");
		}
		queryText.append(" ORDER BY c.entryAt DESC");

		jakarta.persistence.TypedQuery<CashEntry> query = em.createQuery(
				queryText.toString(), CashEntry.class)
				.setParameter("customerId", customerId)
				.setParameter("bookingType", IConstants.ENTRY_BOOKING)
				.setParameter("refundType", IConstants.ENTRY_REFUND);
		if (entryType != null && !entryType.isEmpty()) {
			query.setParameter("entryType", entryType);
		}
		if (status != null && !status.isEmpty()) {
			query.setParameter("status", status);
		}
		if (fromDate != null) {
			query.setParameter("fromTime", fromDate.atStartOfDay());
		}
		if (toDate != null) {
			query.setParameter("untilTime", toDate.plusDays(1).atStartOfDay());
		}

		List<PaymentView.Transaction> transactions = new ArrayList<>();
		for (CashEntry entry : query.getResultList()) {
			Booking booking = em.find(Booking.class, entry.getBookingId());
			transactions.add(toView(entry, booking));
		}
		return transactions;
	}

	@Override
	public BookingDocument findCustomerInvoice(Integer bookingId,
			Integer customerId) {
		requireCustomer(customerId);
		Booking booking = bookingId == null ? null
				: em.find(Booking.class, bookingId);
		check(booking != null
				&& Objects.equals(booking.getCustomerId(), customerId),
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		return documentService.findDocuments(bookingId).stream()
				.filter(document ->
						IConstants.DOCUMENT_INVOICE.equals(
								document.getDocumentType())
						&& !IConstants.DOCUMENT_STATUS_CANCELLED.equals(
								document.getStatus()))
				.findFirst().orElse(null);
	}

	@Override
	public String handleCallback(String referenceCode, String status,
			String amount, String timestamp, String signature) {
		if (!isDemoEnabled()
				|| !isValidCallback(referenceCode, status, amount, timestamp,
				signature)) {
			rejectCallback("callback không hợp lệ hoặc cổng demo chưa bật");
		}

		BigDecimal reportedAmount;
		try {
			reportedAmount = new BigDecimal(amount);
		} catch (NumberFormatException e) {
			rejectCallback("callback có dữ liệu số không hợp lệ");
			return "REJECTED";
		}
		if (reportedAmount.signum() < 0) {
			rejectCallback("callback có số tiền âm");
		}

		return recordVerifiedCallback(referenceCode, status, reportedAmount,
				null);
	}

	@Override
	public String handleVnPayCallback(Map<String, String> parameters) {
		if (!isVnPayEnabled() || !isValidVnPayCallback(parameters)) {
			rejectCallback("callback VNPay không hợp lệ");
		}
		String referenceCode = parameters.get("vnp_TxnRef");
		String gatewayAmount = parameters.get("vnp_Amount");
		BigDecimal reportedAmount;
		try {
			reportedAmount = new BigDecimal(gatewayAmount)
					.movePointLeft(2);
		} catch (NumberFormatException e) {
			rejectCallback("callback VNPay có số tiền không hợp lệ");
			return "REJECTED";
		}
		String status = "00".equals(parameters.get("vnp_ResponseCode"))
				&& "00".equals(parameters.get("vnp_TransactionStatus"))
				? "SUCCESS" : "FAILED";
		return recordVerifiedCallback(referenceCode, status, reportedAmount,
				"VNPAY");
	}

	private String recordVerifiedCallback(String referenceCode, String status,
			BigDecimal reportedAmount, String requiredPayMethod) {
		CashEntry entry;
		try {
			entry = em.createQuery(
					"SELECT c FROM CashEntry c "
					+ "WHERE c.referenceCode = :referenceCode",
					CashEntry.class)
					.setParameter("referenceCode", referenceCode)
					.setLockMode(LockModeType.PESSIMISTIC_WRITE)
					.getSingleResult();
		} catch (NoResultException e) {
			rejectCallback("không tìm thấy mã giao dịch");
			return "REJECTED";
		}
		if (!IConstants.CASH_IN.equals(entry.getDirection())
				|| !IConstants.ENTRY_BOOKING.equals(entry.getEntryType())
				|| entry.getBookingId() == null
				|| requiredPayMethod != null
				&& !requiredPayMethod.equals(entry.getPayMethod())) {
			rejectCallback("mã giao dịch không phải khoản thu đặt tour");
		}

		if (IConstants.CASH_STATUS_PAID.equals(entry.getStatus())
				|| IConstants.CASH_STATUS_FAILED.equals(entry.getStatus())) {
			return "ALREADY_RECORDED";
		}

		if (entry.getAmount() == null
				|| entry.getAmount().compareTo(reportedAmount) != 0) {
			if (IConstants.CASH_STATUS_PENDING.equals(entry.getStatus())) {
				String oldNote = entry.getNote();
				Integer systemUserId = requireSystemUserId();
				entry.setNote("Lệch số tiền: cổng báo "
						+ reportedAmount.toPlainString());
				em.merge(entry);
				writeAudit(systemUserId, "PAYMENT_AMOUNT_MISMATCH",
						entry, "{\"status\":\"PENDING\",\"note\":\""
						+ jsonEscape(entry.getNote()) + "\"}",
						LocalDateTime.now(BUSINESS_ZONE), oldNote == null
								? "{}" : "{\"note\":\""
								+ jsonEscape(oldNote) + "\"}");
			}
			return "AMOUNT_MISMATCH";
		}
		check(IConstants.CASH_STATUS_PENDING.equals(entry.getStatus()),
				"Giao dịch không ở trạng thái chờ xử lý.");

		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		if ("FAILED".equals(status)) {
			Integer systemUserId = requireSystemUserId();
			transitionCashEntry(entry, IConstants.CASH_STATUS_FAILED);
			writeAudit(systemUserId, "PAYMENT_CALLBACK_FAILED",
					entry, "{\"status\":\"FAILED\"}", now,
					"{\"status\":\"PENDING\"}");
			return "RECORDED";
		}
		Integer systemUserId = requireSystemUserId();

		Booking booking = entry.getBookingId() == null ? null
				: em.find(Booking.class, entry.getBookingId(),
						LockModeType.PESSIMISTIC_WRITE);
		check(booking != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		int updated = em.createQuery(
				"UPDATE Booking b SET b.status = :pending "
				+ "WHERE b.bookingId = :bookingId "
				+ "AND b.status = :holding AND b.holdUntil > :now")
				.setParameter("pending", IConstants.BOOKING_PENDING)
				.setParameter("bookingId", booking.getBookingId())
				.setParameter("holding", IConstants.BOOKING_HOLDING)
				.setParameter("now", now)
				.executeUpdate();
		check(updated == 1,
				"Đơn đã hết hạn giữ chỗ hoặc không còn ở trạng thái thanh toán.");

		em.refresh(booking);
		entry.setNote(null);
		transitionCashEntry(entry, IConstants.CASH_STATUS_PAID);
		documentService.issueInvoice(booking.getBookingId());

		Notification notification = new Notification();
		notification.setDepartureId(booking.getDepartureId());
		notification.setUserId(booking.getCustomerId());
		notification.setSenderId(systemUserId);
		notification.setNoticeType(IConstants.NOTICE_BOOKING_INFO);
		notification.setTitle("Thanh toán thành công");
		notification.setContent("Đơn đặt tour #" + booking.getBookingId()
				+ " đã thanh toán và đang chờ Điều hành xác nhận.");
		notification.setCreatedAt(now);
		em.persist(notification);

		writeAudit(systemUserId, "PAYMENT_CALLBACK_SUCCESS",
				entry, "{\"status\":\"PAID\",\"bookingStatus\":\"PENDING\","
				+ "\"amount\":" + entry.getAmount().toPlainString() + "}",
				now, "{\"status\":\"PENDING\","
				+ "\"bookingStatus\":\"HOLDING\"}");
		return "RECORDED";
	}

	@Override
	public PaymentView.Transaction simulateDemoCallback(String referenceCode,
			String status, Integer customerId) {
		requireDemoEnabled();
		PaymentView.Transaction transaction =
				findDemoTransaction(referenceCode, customerId);
		if (!IConstants.CASH_STATUS_PENDING.equals(
				transaction.getStatus())) {
			return transaction;
		}
		if ("PENDING".equals(status)) {
			return transaction;
		}
		check("SUCCESS".equals(status) || "FAILED".equals(status),
				"Trạng thái mô phỏng không hợp lệ.");
		check(transaction.getEntryAt() != null
				&& transaction.getEntryAt().plusMinutes(
						BusinessRules.PAYMENT_GATEWAY_TIMEOUT_MINUTES)
						.isAfter(LocalDateTime.now(BUSINESS_ZONE)),
				"Phiên giao dịch đã hết hạn. Vui lòng làm mới trạng thái.");
		String amount = transaction.getAmount().toPlainString();
		String timestamp = String.valueOf(
				java.time.Instant.now().getEpochSecond());
		String signature = sign(referenceCode + "|" + status + "|"
				+ amount + "|" + timestamp, requireGatewaySecret());
		handleCallback(referenceCode, status, amount, timestamp, signature);
		return findCustomerTransaction(referenceCode, customerId);
	}

	@Override
	public boolean isDemoEnabled() {
		String configured = getConfiguration(DEMO_ENV, DEMO_PROPERTY);
		String systemUserId = getConfiguration(SYSTEM_USER_ENV,
				SYSTEM_USER_PROPERTY);
		return "true".equalsIgnoreCase(configured)
				&& getGatewaySecret() != null
				&& systemUserId != null && !systemUserId.isEmpty();
	}

	@Override
	public boolean isVnPayEnabled() {
		String tmnCode = getVnPayTmnCode();
		String secret = getVnPaySecret();
		String returnUrl = getVnPayReturnUrl();
		return tmnCode != null && !tmnCode.isEmpty()
				&& secret != null && !secret.isEmpty()
				&& returnUrl != null && !returnUrl.isEmpty();
	}

	private void requireAccountant(Integer accountantId) {
		UserAccount user = accountantId == null
				? null : em.find(UserAccount.class, accountantId);
		check(user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_ACCOUNTANT.equals(user.getRoleName())
					|| IConstants.ROLE_ADMIN.equals(user.getRoleName())),
				"Bạn không có quyền thực hiện thao tác này.");
	}

	private boolean hasRefundRequest(Integer bookingId) {
		if (bookingId == null) {
			return false;
		}
		List<CashEntry> refunds = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status IN (:pending,:paid)",
				CashEntry.class)
				.setParameter("bookingId", bookingId)
				.setParameter("direction", IConstants.CASH_OUT)
				.setParameter("entryType", IConstants.ENTRY_REFUND)
				.setParameter("pending", IConstants.CASH_STATUS_PENDING)
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.setMaxResults(1)
				.getResultList();
		return !refunds.isEmpty();
	}

	private CashEntry createRefundEntry(Integer accountantId,
			CashEntry paidEntry, LocalDateTime now, String note) {
		check(!hasRefundRequest(paidEntry.getBookingId()),
				"Khoản này đã có yêu cầu hoàn tiền.");
		CashEntry refund = new CashEntry();
		refund.setDirection(IConstants.CASH_OUT);
		refund.setEntryType(IConstants.ENTRY_REFUND);
		refund.setStatus(IConstants.CASH_STATUS_PENDING);
		refund.setAmount(paidEntry.getAmount());
		refund.setTaxRate(BigDecimal.ZERO);
		refund.setPayMethod(paidEntry.getPayMethod());
		refund.setReferenceCode("TV-RFD-" + paidEntry.getEntryId()
				+ "-" + java.util.UUID.randomUUID().toString()
						.substring(0, 8).toUpperCase());
		refund.setBookingId(paidEntry.getBookingId());
		refund.setDepartureId(paidEntry.getDepartureId());
		refund.setCreatedBy(accountantId);
		refund.setNote(note);
		refund.setEntryAt(now);
		em.persist(refund);
		em.flush();
		return refund;
	}

	private void notifyCustomer(Integer accountantId, CashEntry entry,
			String title, String content) {
		if (entry.getBookingId() == null) {
			return;
		}
		Booking booking = em.find(Booking.class, entry.getBookingId());
		if (booking == null || booking.getCustomerId() == null) {
			return;
		}
		Notification notification = new Notification();
		notification.setDepartureId(booking.getDepartureId());
		notification.setUserId(booking.getCustomerId());
		notification.setSenderId(accountantId);
		notification.setNoticeType(IConstants.NOTICE_BOOKING_INFO);
		notification.setTitle(title);
		notification.setContent(content);
		notification.setCreatedAt(LocalDateTime.now(BUSINESS_ZONE));
		em.persist(notification);
	}

	@Override
	public PaymentView.ExceptionLists findExceptionTransactions(
			Integer accountantId) {
		requireAccountant(accountantId);
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		List<CashEntry> candidates = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status IN (:pending,:paid,:failed) "
				+ "ORDER BY c.entryAt DESC, c.entryId DESC",
				CashEntry.class)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.setParameter("pending", IConstants.CASH_STATUS_PENDING)
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.setParameter("failed", IConstants.CASH_STATUS_FAILED)
				.getResultList();
		List<CashEntry> hanging = new ArrayList<>();
		List<CashEntry> failed = new ArrayList<>();
		List<CashEntry> lateMoney = new ArrayList<>();
		List<CashEntry> mismatched = new ArrayList<>();
		for (CashEntry entry : candidates) {
			Booking booking = entry.getBookingId() == null ? null
					: em.find(Booking.class, entry.getBookingId());
			if (IConstants.CASH_STATUS_PENDING.equals(entry.getStatus())) {
				if (entry.getNote() != null
						&& entry.getNote().contains("Lệch số tiền")) {
					mismatched.add(entry);
				}
				LocalDateTime entryAt = entry.getEntryAt();
				boolean online = "CARD".equals(entry.getPayMethod())
						|| "EWALLET".equals(entry.getPayMethod());
				boolean stale = entryAt != null
						&& (online
								? entryAt.plusMinutes(
										BusinessRules.PENDING_GRACE_MINUTES)
										.isBefore(now)
								: entryAt.plusHours(
										BusinessRules.OFFLINE_PENDING_HOURS)
										.isBefore(now));
				if (stale) {
					hanging.add(entry);
				}
			} else if (IConstants.CASH_STATUS_FAILED.equals(entry.getStatus())
					&& booking != null
					&& (IConstants.BOOKING_PENDING.equals(booking.getStatus())
							|| (IConstants.BOOKING_HOLDING.equals(
									booking.getStatus())
								&& booking.getHoldUntil() != null
								&& booking.getHoldUntil().isAfter(now)))) {
				failed.add(entry);
			} else if (IConstants.CASH_STATUS_PAID.equals(entry.getStatus())
					&& booking != null
					&& (IConstants.BOOKING_EXPIRED.equals(booking.getStatus())
							|| IConstants.BOOKING_CANCELLED.equals(
									booking.getStatus())
							|| IConstants.BOOKING_REJECTED.equals(
									booking.getStatus()))
					&& !hasRefundRequest(entry.getBookingId())) {
				lateMoney.add(entry);
			}
		}
		return new PaymentView.ExceptionLists(
				hanging, failed, lateMoney, mismatched);
	}

	@Override
	public void resolvePending(Integer accountantId, Integer entryId,
			BigDecimal actualAmount) {
		requireAccountant(accountantId);
		CashEntry entry = entryId == null ? null
				: em.find(CashEntry.class, entryId,
						LockModeType.PESSIMISTIC_WRITE);
		check(entry != null
				&& IConstants.CASH_STATUS_PENDING.equals(entry.getStatus()),
				"Giao dịch đã được xử lý bởi người khác. "
				+ "Vui lòng tải lại danh sách.");
		check(actualAmount != null,
				"Số tiền thực nhận không được để trống.");
		check(entry.getAmount() != null
				&& entry.getAmount().compareTo(actualAmount) == 0,
				"Số tiền thực nhận (" + formatMoney(actualAmount)
				+ ") khác số tiền giao dịch (" + formatMoney(entry.getAmount())
				+ "). Vui lòng đối chiếu trước khi xác nhận.");
		Booking booking = entry.getBookingId() == null ? null
				: em.find(Booking.class, entry.getBookingId(),
						LockModeType.PESSIMISTIC_WRITE);
		check(booking != null, "Không tìm thấy đơn đặt tour.");
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		boolean canContinue = IConstants.BOOKING_HOLDING.equals(
				booking.getStatus())
				&& booking.getHoldUntil() != null
				&& booking.getHoldUntil().isAfter(now);
		int updated = em.createQuery(
				"UPDATE CashEntry c SET c.status = :paid, c.note = null "
				+ "WHERE c.entryId = :entryId "
				+ "AND c.status = :pending")
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.setParameter("entryId", entryId)
				.setParameter("pending", IConstants.CASH_STATUS_PENDING)
				.executeUpdate();
		check(updated == 1,
				"Giao dịch đã được xử lý bởi người khác. "
				+ "Vui lòng tải lại danh sách.");
		entry.setStatus(IConstants.CASH_STATUS_PAID);
		entry.setNote(null);
		if (canContinue) {
			int bookingUpdated = em.createQuery(
					"UPDATE Booking b SET b.status = :pending "
					+ "WHERE b.bookingId = :bookingId "
					+ "AND b.status = :holding "
					+ "AND b.holdUntil > :now")
					.setParameter("pending", IConstants.BOOKING_PENDING)
					.setParameter("bookingId", booking.getBookingId())
					.setParameter("holding", IConstants.BOOKING_HOLDING)
					.setParameter("now", now)
					.executeUpdate();
			check(bookingUpdated == 1,
					"Giao dịch đã được xử lý bởi người khác. "
					+ "Vui lòng tải lại danh sách.");
			booking.setStatus(IConstants.BOOKING_PENDING);
			documentService.issueInvoice(booking.getBookingId());
		} else {
			createRefundEntry(accountantId, entry, now,
					"Tiền về muộn sau khi đơn hết hạn hoặc bị hủy");
		}
		notifyCustomer(accountantId, entry,
				canContinue ? "Thanh toán thành công"
						: "Tiền về muộn đã được ghi nhận",
				canContinue
						? "Giao dịch " + entry.getReferenceCode()
								+ " đã được xác nhận."
						: "Giao dịch " + entry.getReferenceCode()
								+ " đã được xác nhận và yêu cầu hoàn tiền được tạo.");
		writeAudit(accountantId, "PAYMENT_PENDING_RESOLVED", entry,
				"{\"status\":\"PAID\",\"bookingStatus\":\""
				+ booking.getStatus() + "\"}",
				now, "{\"status\":\"PENDING\"}");
	}

	@Override
	public void markFailed(Integer accountantId, Integer entryId,
			String reason) {
		requireAccountant(accountantId);
		check(reason != null && reason.trim().length() >= 10,
				"Vui lòng nhập lý do đánh dấu lỗi (ít nhất 10 ký tự).");
		CashEntry entry = entryId == null ? null
				: em.find(CashEntry.class, entryId,
						LockModeType.PESSIMISTIC_WRITE);
		check(entry != null
				&& IConstants.CASH_STATUS_PENDING.equals(entry.getStatus()),
				"Giao dịch đã được xử lý bởi người khác. "
				+ "Vui lòng tải lại danh sách.");
		int updated = em.createQuery(
				"UPDATE CashEntry c SET c.status = :failed, c.note = :note "
				+ "WHERE c.entryId = :entryId "
				+ "AND c.status = :pending")
				.setParameter("failed", IConstants.CASH_STATUS_FAILED)
				.setParameter("note", reason.trim())
				.setParameter("entryId", entryId)
				.setParameter("pending", IConstants.CASH_STATUS_PENDING)
				.executeUpdate();
		check(updated == 1,
				"Giao dịch đã được xử lý bởi người khác. "
				+ "Vui lòng tải lại danh sách.");
		entry.setStatus(IConstants.CASH_STATUS_FAILED);
		entry.setNote(reason.trim());
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		notifyCustomer(accountantId, entry,
				"Giao dịch được đánh dấu lỗi",
				"Giao dịch " + entry.getReferenceCode()
				+ " đã được đánh dấu lỗi: " + reason.trim());
		writeAudit(accountantId, "PAYMENT_MARK_FAILED", entry,
				"{\"status\":\"FAILED\",\"reason\":\""
				+ jsonEscape(reason.trim()) + "\"}",
				now, "{\"status\":\"PENDING\"}");
	}

	@Override
	public CashEntry createRefundForLateMoney(Integer accountantId,
			Integer entryId) {
		requireAccountant(accountantId);
		CashEntry paidEntry = entryId == null ? null
				: em.find(CashEntry.class, entryId,
						LockModeType.PESSIMISTIC_WRITE);
		check(paidEntry != null
				&& IConstants.CASH_STATUS_PAID.equals(paidEntry.getStatus()),
				"Giao dịch đã được xử lý bởi người khác. "
				+ "Vui lòng tải lại danh sách.");
		check(!hasRefundRequest(paidEntry.getBookingId()),
				"Khoản này đã có yêu cầu hoàn tiền.");
		Booking booking = paidEntry.getBookingId() == null ? null
				: em.find(Booking.class, paidEntry.getBookingId(),
						LockModeType.PESSIMISTIC_WRITE);
		check(booking != null
				&& (IConstants.BOOKING_EXPIRED.equals(booking.getStatus())
					|| IConstants.BOOKING_CANCELLED.equals(booking.getStatus())
					|| IConstants.BOOKING_REJECTED.equals(booking.getStatus())),
				"Giao dịch đã được xử lý bởi người khác. "
				+ "Vui lòng tải lại danh sách.");
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		CashEntry refund = createRefundEntry(accountantId, paidEntry, now,
				"Hoàn tiền do tiền về muộn cho đơn đã kết thúc");
		notifyCustomer(accountantId, paidEntry,
				"Yêu cầu hoàn tiền",
				"Đã tạo yêu cầu hoàn tiền " + refund.getReferenceCode()
				+ " cho đơn #" + booking.getBookingId() + ".");
		writeAudit(accountantId, "PAYMENT_LATE_REFUND_CREATED",
				paidEntry, "{\"refundReference\":\""
				+ jsonEscape(refund.getReferenceCode()) + "\"}",
				now, "{}");
		return refund;
	}

	@Override
	public void contactCustomerForFailedTransaction(Integer accountantId,
			Integer entryId, String message) {
		requireAccountant(accountantId);
		CashEntry entry = entryId == null ? null
				: em.find(CashEntry.class, entryId);
		check(entry != null
				&& IConstants.CASH_STATUS_FAILED.equals(entry.getStatus()),
				"Giao dịch đã được xử lý bởi người khác. "
				+ "Vui lòng tải lại danh sách.");
		check(message != null && message.trim().length() >= 10,
				"Vui lòng nhập nội dung liên hệ khách ít nhất 10 ký tự.");
		notifyCustomer(accountantId, entry,
				"Liên hệ về giao dịch lỗi",
				message.trim());
		writeAudit(accountantId, "PAYMENT_FAILED_CUSTOMER_CONTACT", entry,
				"{\"contactMessage\":\""
				+ jsonEscape(message.trim()) + "\"}",
				LocalDateTime.now(BUSINESS_ZONE), "{}");
	}

	private void requireDemoEnabled() {
		check(isDemoEnabled(),
				"Cổng thanh toán giả lập hiện chưa được bật.");
	}

	private void transitionCashEntry(CashEntry entry, String newStatus) {
		em.flush();
		int updated = em.createQuery(
				"UPDATE CashEntry c SET c.status = :newStatus "
				+ "WHERE c.entryId = :entryId AND c.status = :oldStatus")
				.setParameter("newStatus", newStatus)
				.setParameter("entryId", entry.getEntryId())
				.setParameter("oldStatus", IConstants.CASH_STATUS_PENDING)
				.executeUpdate();
		check(updated == 1,
				"Dữ liệu vừa được người khác thay đổi. "
				+ "Vui lòng tải lại trang và thử lại.");
		em.refresh(entry);
	}

	private UserAccount requireCustomer(Integer customerId) {
		check(customerId != null,
				"Bạn không có quyền thực hiện thao tác này.");
		UserAccount customer = em.find(UserAccount.class, customerId);
		check(customer != null
				&& IConstants.ROLE_CUSTOMER.equals(customer.getRoleName())
				&& IConstants.USER_ACTIVE.equals(customer.getStatus()),
				"Bạn không có quyền thực hiện thao tác này.");
		return customer;
	}

	private UserAccount requireOperator(Integer operatorId) {
		UserAccount operator = operatorId == null
				? null : em.find(UserAccount.class, operatorId);
		check(operator != null
				&& IConstants.ROLE_OPERATOR.equals(operator.getRoleName())
				&& IConstants.USER_ACTIVE.equals(operator.getStatus()),
				"Bạn không có quyền đặt tour hộ.");
		return operator;
	}

	private Integer requireSystemUserId() {
		String value = getConfiguration(SYSTEM_USER_ENV,
				SYSTEM_USER_PROPERTY);
		try {
			Integer userId = value == null || value.isEmpty()
					? null : Integer.valueOf(value);
			check(userId != null
					&& em.find(UserAccount.class, userId) != null,
					"Hệ thống chưa cấu hình tài khoản xử lý giao dịch.");
			return userId;
		} catch (NumberFormatException e) {
			throw new BusinessException(
					"Hệ thống chưa cấu hình tài khoản xử lý giao dịch.");
		}
	}

	private TaxRate findActiveTaxRate() {
		List<TaxRate> rates = em.createQuery(
				"SELECT t FROM TaxRate t WHERE t.isActive = TRUE "
				+ "ORDER BY t.taxRateId DESC", TaxRate.class)
				.setMaxResults(1)
				.getResultList();
		check(!rates.isEmpty() && rates.get(0).getRate() != null,
				"Chưa cấu hình thuế suất đang hoạt động.");
		return rates.get(0);
	}

	private TaxRate findActiveTaxRateForUpdate() {
		List<TaxRate> rates = em.createQuery(
				"SELECT t FROM TaxRate t WHERE t.isActive = TRUE "
				+ "ORDER BY t.taxRateId DESC", TaxRate.class)
				.setLockMode(LockModeType.PESSIMISTIC_WRITE)
				.setMaxResults(1)
				.getResultList();
		check(!rates.isEmpty() && rates.get(0).getRate() != null,
				"Chưa cấu hình thuế suất đang hoạt động.");
		return rates.get(0);
	}

	private String nextCashReceiptReference(LocalDate date) {
		String prefix = "PT-" + date.format(
				DateTimeFormatter.BASIC_ISO_DATE) + "-";
		List<String> references = em.createQuery(
				"SELECT c.referenceCode FROM CashEntry c "
				+ "WHERE c.payMethod = :payMethod "
				+ "AND c.referenceCode LIKE :prefix", String.class)
				.setParameter("payMethod",
						BusinessRules.PAYMENT_METHOD_CASH)
				.setParameter("prefix", prefix + "%")
				.getResultList();
		int highestSequence = 0;
		for (String reference : references) {
			String suffix = reference.substring(prefix.length());
			try {
				highestSequence = Math.max(highestSequence,
						Integer.parseInt(suffix));
			} catch (NumberFormatException ignored) {
				// Ignore custom cash receipt references.
			}
		}
		return prefix + String.format(Locale.ROOT, "%06d",
				highestSequence + 1);
	}

	private String generateReferenceCode(Integer bookingId,
			LocalDateTime now) {
		for (int attempt = 0; attempt < 20; attempt++) {
			String suffix = randomSuffix();
			String referenceCode = "TV-" + bookingId + "-"
					+ REFERENCE_TIME_FORMAT.format(now) + "-" + suffix;
			Long count = em.createQuery(
					"SELECT COUNT(c) FROM CashEntry c "
					+ "WHERE c.referenceCode = :referenceCode", Long.class)
					.setParameter("referenceCode", referenceCode)
					.getSingleResult();
			if (count == 0) {
				return referenceCode;
			}
		}
		throw new IllegalStateException(
				"Không thể tạo mã giao dịch duy nhất.");
	}

	private String createVnPayUrl(PaymentView.Transaction transaction,
			String ipAddress) {
		long amount;
		try {
			amount = transaction.getAmount()
					.movePointRight(2).longValueExact();
		} catch (ArithmeticException e) {
			throw new BusinessException(
					"Số tiền thanh toán không phù hợp với VNPay.");
		}
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		Map<String, String> parameters = new TreeMap<>();
		parameters.put("vnp_Version", "2.1.0");
		parameters.put("vnp_Command", "pay");
		parameters.put("vnp_TmnCode", getVnPayTmnCode());
		parameters.put("vnp_Amount", String.valueOf(amount));
		parameters.put("vnp_CurrCode", "VND");
		parameters.put("vnp_TxnRef", transaction.getReferenceCode());
		parameters.put("vnp_OrderInfo",
				"Thanh toan don " + transaction.getReferenceCode());
		parameters.put("vnp_OrderType", "other");
		parameters.put("vnp_Locale", "vn");
		parameters.put("vnp_ReturnUrl", getVnPayReturnUrl());
		parameters.put("vnp_IpAddr", ipAddress);
		parameters.put("vnp_CreateDate", now.format(VNPAY_DATE_FORMAT));
		parameters.put("vnp_ExpireDate",
				now.plusMinutes(15).format(VNPAY_DATE_FORMAT));
		String query = buildVnPayQuery(parameters);
		return getVnPayPayUrl() + "?" + query
				+ "&vnp_SecureHash=" + signVnPay(query);
	}

	private String buildVnPayQuery(Map<String, String> parameters) {
		return new TreeMap<>(parameters).entrySet().stream()
				.filter(entry -> entry.getValue() != null
						&& !entry.getValue().isEmpty())
				.map(entry -> entry.getKey() + "="
						+ URLEncoder.encode(entry.getValue(),
								StandardCharsets.UTF_8))
				.collect(java.util.stream.Collectors.joining("&"));
	}

	private boolean isValidVnPayCallback(Map<String, String> parameters) {
		if (parameters == null) {
			return false;
		}
		String referenceCode = parameters.get("vnp_TxnRef");
		String amount = parameters.get("vnp_Amount");
		String receivedHash = parameters.get("vnp_SecureHash");
		if (!getVnPayTmnCode().equals(parameters.get("vnp_TmnCode"))
				|| !"2.1.0".equals(parameters.get("vnp_Version"))
				|| referenceCode == null || referenceCode.isEmpty()
				|| referenceCode.length() > 100
				|| amount == null || !amount.matches("[0-9]{1,18}")
				|| parameters.get("vnp_ResponseCode") == null
				|| !parameters.get("vnp_ResponseCode").matches("[0-9]{2}")
				|| parameters.get("vnp_TransactionStatus") == null
				|| !parameters.get("vnp_TransactionStatus")
						.matches("[0-9]{2}")
				|| receivedHash == null
				|| !receivedHash.matches("[0-9a-fA-F]{128}")) {
			return false;
		}
		Map<String, String> signedParameters = new TreeMap<>();
		parameters.forEach((key, value) -> {
			if (key.startsWith("vnp_")
					&& !"vnp_SecureHash".equals(key)
					&& !"vnp_SecureHashType".equals(key)
					&& value != null && !value.isEmpty()) {
				signedParameters.put(key, value);
			}
		});
		byte[] expected = hmacVnPay(buildVnPayQuery(signedParameters));
		byte[] received;
		try {
			received = HexFormat.of().parseHex(receivedHash);
		} catch (IllegalArgumentException e) {
			return false;
		}
		return MessageDigest.isEqual(expected, received);
	}

	private String signVnPay(String data) {
		return HexFormat.of().formatHex(hmacVnPay(data));
	}

	private byte[] hmacVnPay(String data) {
		try {
			Mac mac = Mac.getInstance("HmacSHA512");
			mac.init(new SecretKeySpec(getVnPaySecret()
					.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
			return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
		} catch (java.security.GeneralSecurityException e) {
			throw new IllegalStateException(
					"Không thể xác thực giao dịch VNPay.", e);
		}
	}

	private String getVnPayTmnCode() {
		return getConfiguration(VNPAY_TMN_ENV, VNPAY_TMN_PROPERTY);
	}

	private String getVnPaySecret() {
		return getConfiguration(VNPAY_SECRET_ENV, VNPAY_SECRET_PROPERTY);
	}

	private String getVnPayReturnUrl() {
		return getConfiguration(VNPAY_RETURN_URL_ENV,
				VNPAY_RETURN_URL_PROPERTY);
	}

	private String getVnPayPayUrl() {
		String configured = getConfiguration(VNPAY_PAY_URL_ENV,
				VNPAY_PAY_URL_PROPERTY);
		return configured == null || configured.isEmpty()
				? VNPAY_SANDBOX_PAY_URL : configured;
	}

	private String randomSuffix() {
		char[] alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
				.toCharArray();
		StringBuilder suffix = new StringBuilder(4);
		for (int index = 0; index < 4; index++) {
			suffix.append(alphabet[RANDOM.nextInt(alphabet.length)]);
		}
		return suffix.toString();
	}

	private boolean isValidCallback(String referenceCode, String status,
			String amount, String timestamp, String signature) {
		if (referenceCode == null || referenceCode.length() > 100
				|| !("SUCCESS".equals(status) || "FAILED".equals(status))
				|| amount == null || amount.length() > 32
				|| timestamp == null || timestamp.length() > 16
				|| signature == null || !signature.matches("[0-9a-fA-F]{64}")) {
			return false;
		}
		long timestampSeconds;
		try {
			timestampSeconds = Long.parseLong(timestamp);
			new BigDecimal(amount);
		} catch (NumberFormatException e) {
			return false;
		}
		long nowSeconds = java.time.Instant.now().getEpochSecond();
		if (timestampSeconds < nowSeconds
				- BusinessRules.PAYMENT_CALLBACK_TOLERANCE_SECONDS
				|| timestampSeconds > nowSeconds
				+ BusinessRules.PAYMENT_CALLBACK_TOLERANCE_SECONDS) {
			return false;
		}
		String secret = getGatewaySecret();
		if (secret == null) {
			return false;
		}
		String message = referenceCode + "|" + status + "|" + amount + "|"
				+ timestamp;
		byte[] expected = hmac(message, secret);
		byte[] received;
		try {
			received = HexFormat.of().parseHex(signature);
		} catch (IllegalArgumentException e) {
			return false;
		}
		return MessageDigest.isEqual(expected, received);
	}

	private String sign(String message, String secret) {
		return HexFormat.of().formatHex(hmac(message, secret));
	}

	private byte[] hmac(String message, String secret) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(
					secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			return mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
		} catch (java.security.GeneralSecurityException e) {
			throw new IllegalStateException(
					"Không thể xác thực giao dịch thanh toán.", e);
		}
	}

	private void rejectCallback(String reason) {
		LOGGER.warning("Từ chối callback thanh toán: " + reason + ".");
		throw new BusinessException("Chữ ký giao dịch không hợp lệ.");
	}

	private String getGatewaySecret() {
		String secret = getConfiguration(SECRET_ENV, SECRET_PROPERTY);
		return secret == null || secret.trim().isEmpty()
				? null : secret.trim();
	}

	private String requireGatewaySecret() {
		String secret = getGatewaySecret();
		check(secret != null,
				"Cổng thanh toán giả lập hiện chưa được bật.");
		return secret;
	}

	private String getConfiguration(String environmentName,
			String propertyName) {
		String value = System.getenv(environmentName);
		if (value == null || value.trim().isEmpty()) {
			value = System.getProperty(propertyName);
		}
		return value == null ? null : value.trim();
	}

	private PaymentView.Transaction toView(CashEntry entry,
			Booking booking) {
		return new PaymentView.Transaction(entry.getEntryId(),
				entry.getBookingId(), entry.getReferenceCode(),
				entry.getEntryType(), entry.getStatus(),
				entry.getPayMethod(), entry.getAmount(), entry.getNote(),
				entry.getEntryAt(), booking == null ? null
						: booking.getHoldUntil(), entry.getCreatedBy());
	}

	private String formatMoney(BigDecimal amount) {
		NumberFormat formatter = NumberFormat.getNumberInstance(
				Locale.forLanguageTag("vi-VN"));
		formatter.setMaximumFractionDigits(0);
		formatter.setMinimumFractionDigits(0);
		return formatter.format(amount == null ? BigDecimal.ZERO : amount)
				+ " ₫";
	}

	private void writeAudit(Integer userId, String actionName,
			CashEntry entry, String newData, LocalDateTime createdAt) {
		writeAudit(userId, actionName, entry, newData, createdAt, "{}");
	}

	private void writeAudit(Integer userId, String actionName,
			CashEntry entry, String newData, LocalDateTime createdAt,
			String oldData) {
		AuditLog audit = new AuditLog();
		audit.setUserId(userId);
		audit.setModuleName("PAYMENT");
		audit.setActionName(actionName);
		audit.setRecordId(String.valueOf(entry.getEntryId()));
		audit.setOldData(oldData);
		audit.setNewData(newData);
		audit.setCreatedAt(createdAt);
		em.persist(audit);
	}

	private String jsonEscape(String value) {
		return value.replace("\\", "\\\\").replace("\"", "\\\"")
				.replace("\r", "\\r").replace("\n", "\\n");
	}
}
