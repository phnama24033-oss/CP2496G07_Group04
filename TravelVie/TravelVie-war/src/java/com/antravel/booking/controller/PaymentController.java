package com.antravel.booking.controller;

import com.antravel.booking.service.BookingService;
import com.antravel.booking.service.TicketService;
import com.antravel.booking.service.TicketView;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.Booking;
import com.antravel.entity.BookingDocument;
import com.antravel.finance.service.PaymentService;
import com.antravel.finance.service.PaymentView;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.Serializable;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Điều khiển thanh toán VNPay/demo, kết quả và lịch sử giao dịch.
 */
@Named
@ViewScoped
public class PaymentController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");
	private static final DateTimeFormatter DATE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	@EJB
	private BookingService bookingService;

	@EJB
	private PaymentService paymentService;

	@EJB
	private TicketService ticketService;

	private Integer bookingId;
	private Integer entryId;
	private Integer invoiceBookingId;
	private String referenceCode;
	private String payMethod = "CARD";
	private String entryType;
	private String status;
	private LocalDate fromDate;
	private LocalDate toDate;
	private Booking booking;
	private PaymentView.Transaction transaction;
	private PaymentView.Transaction selectedTransaction;
	private List<PaymentView.Transaction> transactions =
			new ArrayList<>();
	private TicketView ticket;
	private BookingDocument invoice;
	private String message;

	public String initializePayment() {
		if (bookingId == null) {
			bookingId = readIntegerParameter("bookingId");
		}
		if (bookingId == null) {
			addError("Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
			return null;
		}
		try {
			booking = bookingService.findCustomerBooking(bookingId,
					getCurrentUserId());
			transactions = paymentService.findCustomerTransactions(
					getCurrentUserId(), IConstants.ENTRY_BOOKING, null,
					null, null);
			transaction = transactions.stream()
					.filter(item -> bookingId.equals(item.getBookingId()))
					.findFirst().orElse(null);
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	public String startPayment() {
		try {
			if ("VNPAY".equals(payMethod)) {
				HttpServletRequest request = (HttpServletRequest)
						FacesContext.getCurrentInstance()
								.getExternalContext().getRequest();
				String paymentUrl = paymentService.startVnPayPayment(
						bookingId, getCurrentUserId(),
						request.getRemoteAddr());
				FacesContext.getCurrentInstance().getExternalContext()
						.redirect(paymentUrl);
				return null;
			}
			PaymentView.Transaction started =
					paymentService.startPayment(bookingId,
							getCurrentUserId(), payMethod);
			return "PAY_Gateway?faces-redirect=true&ref="
					+ started.getReferenceCode();
		} catch (BusinessException e) {
			addError(e.getMessage());
			return null;
		} catch (IOException e) {
			addError("Không thể chuyển tới cổng thanh toán VNPay. "
					+ "Vui lòng thử lại.");
			return null;
		}
	}

	public String initializeGateway() {
		referenceCode = referenceCode == null
				? readStringParameter("ref") : referenceCode;
		try {
			transaction = paymentService.findDemoTransaction(referenceCode,
					getCurrentUserId());
			if (!IConstants.CASH_STATUS_PENDING.equals(
					transaction.getStatus())) {
				return resultOutcome();
			}
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	public String initializeResult() {
		referenceCode = referenceCode == null
				? readStringParameter("ref") : referenceCode;
		loadResult();
		return null;
	}

	public void refreshResult() {
		loadResult();
	}

	public String refreshResultAction() {
		refreshResult();
		return null;
	}

	private void loadResult() {
		ticket = null;
		try {
			transaction = paymentService.findCustomerTransaction(
					referenceCode, getCurrentUserId());
			booking = bookingService.findCustomerBooking(
					transaction.getBookingId(), getCurrentUserId());
			if (IConstants.CASH_STATUS_PAID.equals(transaction.getStatus())) {
				message = "Thanh toán thành công. Đơn của bạn đang chờ "
						+ "Điều hành xác nhận.";
				invoice = paymentService.findCustomerInvoice(
						transaction.getBookingId(), getCurrentUserId());
				ticket = ticketService.findCustomerTicket(
						transaction.getBookingId(), getCurrentUserId());
			} else if (IConstants.CASH_STATUS_FAILED.equals(
					transaction.getStatus())) {
				message = "Thanh toán không thành công. Bạn có thể thử lại "
						+ "trước " + formatDateTime(booking.getHoldUntil())
						+ ".";
			} else if (transaction.getNote() != null
					&& transaction.getNote().startsWith("Lệch số tiền:")) {
				message = "Số tiền cổng thanh toán báo chưa khớp với đơn. "
						+ "Giao dịch đang được kiểm tra; vui lòng liên hệ "
						+ "Kế toán nếu đã bị trừ tiền.";
			} else {
				message = "Giao dịch đang được xử lý. Vui lòng không thanh "
						+ "toán lại.";
			}
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public String completeDemo(String gatewayStatus) {
		try {
			transaction = paymentService.simulateDemoCallback(referenceCode,
					gatewayStatus, getCurrentUserId());
			return resultOutcome();
		} catch (BusinessException e) {
			addError(e.getMessage());
			return null;
		}
	}

	private String resultOutcome() {
		return "BK_KetQuaThanhToan?faces-redirect=true&ref=" + referenceCode;
	}

	public String initializeHistory() {
		if (invoiceBookingId == null) {
			invoiceBookingId = readIntegerParameter("invoiceBookingId");
		}
		loadTransactions();
		if (invoiceBookingId != null) {
			try {
				invoice = paymentService.findCustomerInvoice(
						invoiceBookingId, getCurrentUserId());
				if (invoice == null) {
					addError("Chưa có hóa đơn cho đơn đặt tour này.");
				}
			} catch (BusinessException e) {
				addError(e.getMessage());
			}
		}
		if (entryId == null) {
			entryId = readIntegerParameter("entryId");
		}
		if (entryId != null) {
			showDetails(entryId);
		}
		return null;
	}

	public String filterTransactions() {
		loadTransactions();
		return null;
	}

	private void loadTransactions() {
		try {
			transactions = paymentService.findCustomerTransactions(
					getCurrentUserId(), entryType, status, fromDate, toDate);
		} catch (BusinessException e) {
			addError(e.getMessage());
			transactions = new ArrayList<>();
		}
	}

	public String showDetails(Integer selectedEntryId) {
		try {
			selectedTransaction = paymentService.findCustomerTransaction(
					selectedEntryId, getCurrentUserId());
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	public String showInvoice(Integer requestedBookingId) {
		try {
			invoice = paymentService.findCustomerInvoice(requestedBookingId,
					getCurrentUserId());
			if (invoice == null) {
				addError("Chưa có hóa đơn cho đơn đặt tour này.");
			}
			invoiceBookingId = requestedBookingId;
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	private Integer readIntegerParameter(String name) {
		try {
			String value = FacesContext.getCurrentInstance()
					.getExternalContext().getRequestParameterMap().get(name);
			return value == null || value.trim().isEmpty()
					? null : Integer.valueOf(value);
		} catch (NumberFormatException e) {
			addError("Thông tin yêu cầu không hợp lệ. Vui lòng tải lại trang.");
			return null;
		}
	}

	private String readStringParameter(String name) {
		return FacesContext.getCurrentInstance().getExternalContext()
				.getRequestParameterMap().get(name);
	}

	private String formatDateTime(LocalDateTime value) {
		return value == null ? "" : value.format(DATE_TIME_FORMAT);
	}

	private String formatMoney(BigDecimal value) {
		NumberFormat formatter = NumberFormat.getNumberInstance(
				Locale.forLanguageTag("vi-VN"));
		formatter.setMaximumFractionDigits(0);
		formatter.setMinimumFractionDigits(0);
		return formatter.format(value == null ? BigDecimal.ZERO : value)
				+ " ₫";
	}

	public String getFormattedAmount() {
		return formatMoney(transaction == null
				? null : transaction.getAmount());
	}

	public String getFormattedBookingAmount() {
		return formatMoney(booking == null ? null : booking.getTotalAmount());
	}

	public String getFormattedSelectedAmount() {
		return formatMoney(selectedTransaction == null
				? null : selectedTransaction.getAmount());
	}

	public String getFormattedEntryTime() {
		return transaction == null ? ""
				: formatDateTime(transaction.getEntryAt());
	}

	public long getHoldUntilEpochMillis() {
		if (booking == null || booking.getHoldUntil() == null) {
			return 0L;
		}
		return booking.getHoldUntil().atZone(BUSINESS_ZONE)
				.toInstant().toEpochMilli();
	}

	public long getGatewayDeadlineEpochMillis() {
		return transaction == null ? 0L
				: transaction.getGatewayDeadlineEpochMillis();
	}

	public String getFormattedHoldUntil() {
		return booking == null ? ""
				: formatDateTime(booking.getHoldUntil());
	}

	public String getFormattedTransactionHoldUntil() {
		return transaction == null ? ""
				: formatDateTime(transaction.getHoldUntil());
	}

	public String getResultMessage() {
		return message == null ? "" : message;
	}

	public boolean isPaymentAvailable() {
		return booking != null
				&& IConstants.BOOKING_HOLDING.equals(booking.getStatus())
				&& booking.getHoldUntil() != null
				&& booking.getHoldUntil().isAfter(
						LocalDateTime.now(BUSINESS_ZONE))
				&& (transaction == null
				|| !IConstants.CASH_STATUS_PENDING.equals(
						transaction.getStatus())
				&& !IConstants.CASH_STATUS_PAID.equals(
						transaction.getStatus()))
				&& (("VNPAY".equals(payMethod)
						&& paymentService.isVnPayEnabled())
				|| (!"VNPAY".equals(payMethod)
						&& paymentService.isDemoEnabled()));
	}

	public boolean isDemoEnabled() {
		return paymentService.isDemoEnabled();
	}

	public boolean isVnPayEnabled() {
		return paymentService.isVnPayEnabled();
	}

	public boolean isTicketEnabled() {
		return ticketService.isTicketEnabled();
	}

	public boolean isTicketAvailable() {
		return ticket != null;
	}

	public String getTicketQrImageUrl() {
		if (ticket == null) {
			return "";
		}
		String contextPath = FacesContext.getCurrentInstance()
				.getExternalContext().getRequestContextPath();
		return contextPath + "/booking/ticket-qr?bookingId="
				+ ticket.getBookingId();
	}

	public boolean isHoldExpired() {
		return booking != null && booking.getHoldUntil() != null
				&& !booking.getHoldUntil().isAfter(
						LocalDateTime.now(BUSINESS_ZONE));
	}

	public boolean isGatewayAvailable() {
		return transaction != null
				&& IConstants.CASH_STATUS_PENDING.equals(
						transaction.getStatus())
				&& paymentService.isDemoEnabled();
	}

	public boolean isInvoiceAvailable() {
		return invoice != null;
	}

	public boolean isTransactionPaid() {
		return transaction != null
				&& IConstants.CASH_STATUS_PAID.equals(
						transaction.getStatus());
	}

	public boolean isTransactionFailed() {
		return transaction != null
				&& IConstants.CASH_STATUS_FAILED.equals(
						transaction.getStatus());
	}

	public boolean isTransactionPending() {
		return transaction != null
				&& IConstants.CASH_STATUS_PENDING.equals(
						transaction.getStatus());
	}

	public String getStatusLabel(String value) {
		if (IConstants.CASH_STATUS_PAID.equals(value)) {
			return "Đã thanh toán";
		}
		if (IConstants.CASH_STATUS_FAILED.equals(value)) {
			return "Thất bại";
		}
		return "Đang xử lý";
	}

	public String getStatusStyle(String value) {
		if (IConstants.CASH_STATUS_PAID.equals(value)) {
			return "payment-status payment-status-paid";
		}
		if (IConstants.CASH_STATUS_FAILED.equals(value)) {
			return "payment-status payment-status-failed";
		}
		return "payment-status payment-status-pending";
	}

	public String getTypeLabel(String value) {
		return IConstants.ENTRY_REFUND.equals(value)
				? "Hoàn tiền" : "Thanh toán";
	}

	public String getMethodLabel(String value) {
		if ("VNPAY".equals(value)) {
			return "VNPay";
		}
		if ("EWALLET".equals(value)) {
			return "Ví điện tử";
		}
		if ("CARD".equals(value)) {
			return "Thẻ";
		}
		return value == null ? "" : value;
	}

	public boolean isInvoiceTransaction(PaymentView.Transaction value) {
		return value != null
				&& IConstants.ENTRY_BOOKING.equals(value.getEntryType())
				&& IConstants.CASH_STATUS_PAID.equals(value.getStatus());
	}

	public Booking getBooking() {
		return booking;
	}

	public Integer getBookingId() {
		return bookingId;
	}

	public void setBookingId(Integer bookingId) {
		this.bookingId = bookingId;
	}

	public Integer getEntryId() {
		return entryId;
	}

	public void setEntryId(Integer entryId) {
		this.entryId = entryId;
	}

	public Integer getInvoiceBookingId() {
		return invoiceBookingId;
	}

	public void setInvoiceBookingId(Integer invoiceBookingId) {
		this.invoiceBookingId = invoiceBookingId;
	}

	public String getReferenceCode() {
		return referenceCode;
	}

	public void setReferenceCode(String referenceCode) {
		this.referenceCode = referenceCode;
	}

	public String getPayMethod() {
		return payMethod;
	}

	public void setPayMethod(String payMethod) {
		this.payMethod = payMethod;
	}

	public String getEntryType() {
		return entryType;
	}

	public void setEntryType(String entryType) {
		this.entryType = entryType;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public LocalDate getFromDate() {
		return fromDate;
	}

	public void setFromDate(LocalDate fromDate) {
		this.fromDate = fromDate;
	}

	public LocalDate getToDate() {
		return toDate;
	}

	public void setToDate(LocalDate toDate) {
		this.toDate = toDate;
	}

	public PaymentView.Transaction getTransaction() {
		return transaction;
	}

	public List<PaymentView.Transaction> getTransactions() {
		return transactions;
	}

	public PaymentView.Transaction getSelectedTransaction() {
		return selectedTransaction;
	}

	public BookingDocument getInvoice() {
		return invoice;
	}

	public TicketView getTicket() {
		return ticket;
	}
}
