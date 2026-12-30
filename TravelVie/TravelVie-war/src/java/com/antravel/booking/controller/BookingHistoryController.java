package com.antravel.booking.controller;

import com.antravel.booking.service.BookingService;
import com.antravel.booking.service.BookingView;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;

@Named
@ViewScoped
public class BookingHistoryController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");
	private static final DateTimeFormatter DATE_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final DateTimeFormatter DATE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	@EJB
	private BookingService bookingService;

	private String statusFilter;
	private LocalDate fromDate;
	private LocalDate toDate;
	private String searchText;
	private LazyDataModel<BookingView.CustomerHistoryRow> bookingModel;
	private BookingView.CustomerBookingDetail selectedDetail;
	private Integer cancellingBookingId;
	private String cancelReason;
	private Integer resendingBookingId;
	private BookingView.RefundPreview refundPreview;
	private String cancelReasonChoice = "Khách thay đổi kế hoạch";
	private boolean cancelUnderstood;
	private boolean initialized;
	private long totalCount;

	public void initialize() {
		if (initialized) {
			return;
		}
		initialized = true;
		if (!IConstants.ROLE_CUSTOMER.equals(getCurrentRole())) {
			addError(getCurrentUserId() == null
					? "Phiên làm việc đã hết hạn. Vui lòng đăng nhập lại."
					: "Bạn không có quyền thực hiện thao tác này.");
			return;
		}
		bookingModel = createLazyModel();
		refreshCount();
	}

	public void applyFilter() {
		selectedDetail = null;
		refreshCount();
	}

	private void refreshCount() {
		try {
			totalCount = bookingService.countByCustomer(getCurrentUserId(),
					statusFilter, fromDate, toDate, searchText);
			if (bookingModel != null) {
				bookingModel.setRowCount((int) Math.min(
						Integer.MAX_VALUE, totalCount));
			}
		} catch (BusinessException e) {
			totalCount = 0;
			addError(e.getMessage());
		}
	}

	private LazyDataModel<BookingView.CustomerHistoryRow> createLazyModel() {
		return new LazyDataModel<BookingView.CustomerHistoryRow>() {
			private static final long serialVersionUID = 1L;

			@Override
			public int count(Map<String, FilterMeta> filterBy) {
				if (getCurrentUserId() == null) {
					return 0;
				}
				return (int) Math.min(Integer.MAX_VALUE,
						bookingService.countByCustomer(getCurrentUserId(),
								statusFilter, fromDate, toDate, searchText));
			}

			@Override
			public List<BookingView.CustomerHistoryRow> load(int first,
					int pageSize, Map<String, SortMeta> sortBy,
					Map<String, FilterMeta> filterBy) {
				if (getCurrentUserId() == null) {
					return List.of();
				}
				return bookingService.findByCustomer(getCurrentUserId(),
						statusFilter, fromDate, toDate, searchText,
						first, pageSize);
			}
		};
	}

	public void openDetail(Integer bookingId) {
		try {
			selectedDetail = bookingService.getDetail(
					bookingId, getCurrentUserId());
		} catch (BusinessException e) {
			selectedDetail = null;
			addError(e.getMessage());
		}
	}

	public void openCancelDialog(Integer bookingId) {
		cancellingBookingId = bookingId;
		cancelReason = null;
		cancelReasonChoice = "Khách thay đổi kế hoạch";
		cancelUnderstood = false;
		refundPreview = null;
		try {
			refundPreview = bookingService.previewRefund(
					bookingId, getCurrentUserId());
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void cancelBooking() {
		if (cancellingBookingId == null) {
			return;
		}
		try {
			String finalReason = cancelReasonChoice;
			if (cancelReason != null && !cancelReason.trim().isEmpty()) {
				finalReason += ": " + cancelReason.trim();
			}
			java.math.BigDecimal refundedBefore = refundPreview == null
					? null : refundPreview.getRefundAmount();
			bookingService.cancelBooking(cancellingBookingId,
					getCurrentUserId(), finalReason,
					refundPreview == null ? null
							: refundPreview.getRefundAmount(),
					cancelUnderstood);
			Integer cancelledId = cancellingBookingId;
			cancellingBookingId = null;
			cancelReason = null;
			refundPreview = null;
			applyFilter();
			if (refundedBefore != null
					&& refundedBefore.signum() > 0) {
				addInfo("Đã hủy đơn #" + cancelledId
						+ ". Số tiền hoàn dự kiến "
						+ formatMoney(refundedBefore)
						+ " sẽ được Kế toán xử lý.");
			} else {
				addInfo("Đã hủy đơn #" + cancelledId
						+ ". Đơn chưa thanh toán nên không có khoản hoàn.");
			}
		} catch (BusinessException e) {
			addError(e.getMessage());
			if (e.getMessage() != null
					&& e.getMessage().startsWith(
							"Số tiền hoàn đã thay đổi")) {
				try {
					refundPreview = bookingService.previewRefund(
							cancellingBookingId, getCurrentUserId());
				} catch (BusinessException reloadError) {
					addError(reloadError.getMessage());
				}
			}
		}
	}

	public void resendRequest(Integer bookingId) {
		try {
			bookingService.resendRequest(bookingId, getCurrentUserId());
			resendingBookingId = null;
			applyFilter();
			addInfo("Đã gửi lại yêu cầu xác nhận đơn #" + bookingId
					+ " lúc " + formatDateTime(
							LocalDateTime.now(BUSINESS_ZONE)) + ".");
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void openResendDialog(Integer bookingId) {
		resendingBookingId = bookingId;
	}

	public void confirmResendRequest() {
		if (resendingBookingId != null) {
			resendRequest(resendingBookingId);
		}
	}

	public String statusLabel(String status) {
		if (IConstants.BOOKING_REQUESTED.equals(status)) return "Yêu cầu";
		if (IConstants.BOOKING_HOLDING.equals(status)) return "Giữ chỗ";
		if (IConstants.BOOKING_PENDING.equals(status)) return "Chờ xác nhận";
		if (IConstants.BOOKING_CONFIRMED.equals(status)) return "Đã xác nhận";
		if (IConstants.BOOKING_REJECTED.equals(status)) return "Từ chối";
		if (IConstants.BOOKING_CANCELLED.equals(status)) return "Đã hủy";
		if (IConstants.BOOKING_EXPIRED.equals(status)) return "Hết hạn";
		return status;
	}

	public String statusStyleClass(String status) {
		if (IConstants.BOOKING_CONFIRMED.equals(status)) return "badge-success";
		if (IConstants.BOOKING_HOLDING.equals(status)
				|| IConstants.BOOKING_REQUESTED.equals(status)) {
			return "badge-warning";
		}
		if (IConstants.BOOKING_PENDING.equals(status)) return "badge-processing";
		if (IConstants.BOOKING_REJECTED.equals(status)
				|| IConstants.BOOKING_CANCELLED.equals(status)
				|| IConstants.BOOKING_EXPIRED.equals(status)) {
			return "badge-danger";
		}
		return "badge-muted";
	}

	public boolean isHoldingActive(BookingView.CustomerHistoryRow row) {
		return IConstants.BOOKING_HOLDING.equals(
				row.getBooking().getStatus())
				&& row.getBooking().getHoldUntil() != null
				&& row.getBooking().getHoldUntil()
						.isAfter(LocalDateTime.now(BUSINESS_ZONE));
	}

	public boolean isHoldingExpired(BookingView.CustomerHistoryRow row) {
		return IConstants.BOOKING_HOLDING.equals(
				row.getBooking().getStatus())
				&& (row.getBooking().getHoldUntil() == null
						|| !row.getBooking().getHoldUntil()
								.isAfter(LocalDateTime.now(BUSINESS_ZONE)));
	}

	public boolean canResend(BookingView.CustomerHistoryRow row) {
		if (!IConstants.BOOKING_PENDING.equals(
				row.getBooking().getStatus())) {
			return false;
		}
		LocalDateTime moc = row.getLatestPaidAt();
		if (row.getBooking().getResentAt() != null
				&& (moc == null
				|| row.getBooking().getResentAt().isAfter(moc))) {
			moc = row.getBooking().getResentAt();
		}
		if (moc == null) {
			moc = row.getBooking().getCreatedAt();
		}
		return moc != null
				&& !LocalDateTime.now(BUSINESS_ZONE)
						.isBefore(moc.plusHours(48));
	}

	public String resendAllowedTooltip(BookingView.CustomerHistoryRow row) {
		if (IConstants.BOOKING_PENDING.equals(
				row.getBooking().getStatus()) && canResend(row)) {
			return "Có thể gửi lại yêu cầu hiện tại";
		}
		LocalDateTime moc = row.getLatestPaidAt();
		if (row.getBooking().getResentAt() != null
				&& (moc == null
				|| row.getBooking().getResentAt().isAfter(moc))) {
			moc = row.getBooking().getResentAt();
		}
		if (moc == null) {
			moc = row.getBooking().getCreatedAt();
		}
		LocalDateTime allowedAt = moc == null
				? LocalDateTime.now(BUSINESS_ZONE)
				: moc.plusHours(48);
		return "Bạn có thể gửi lại sau "
				+ formatDateTime(allowedAt);
	}

	public String formatResentAt(BookingView.CustomerHistoryRow row) {
		return row.getBooking().getResentAt() == null ? ""
				: formatDateTime(row.getBooking().getResentAt());
	}

	public boolean canCancel(BookingView.CustomerHistoryRow row) {
		String status = row.getBooking().getStatus();
		return IConstants.BOOKING_HOLDING.equals(status)
				|| IConstants.BOOKING_PENDING.equals(status)
				|| IConstants.BOOKING_CONFIRMED.equals(status);
	}

	public boolean isSoon(BookingView.CustomerHistoryRow row) {
		if (row.getStartAt() == null) {
			return false;
		}
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		return row.getStartAt().isAfter(now)
				&& row.getStartAt().isBefore(now.plusDays(3));
	}

	public boolean isUpcoming(LocalDateTime startAt) {
		return startAt != null
				&& startAt.isAfter(LocalDateTime.now(BUSINESS_ZONE));
	}

	public String formatDate(LocalDateTime value) {
		return value == null ? "" : value.format(DATE_TIME_FORMAT);
	}

	public String formatDateTime(LocalDateTime value) {
		return formatDate(value);
	}

	public String formatMoney(java.math.BigDecimal amount) {
		if (amount == null) {
			return "0 ₫";
		}
		java.math.BigDecimal value = amount.setScale(0,
				java.math.RoundingMode.HALF_UP);
		String digits = value.abs().toBigInteger().toString();
		StringBuilder grouped = new StringBuilder();
		for (int index = 0; index < digits.length(); index++) {
			if (index > 0 && (digits.length() - index) % 3 == 0) {
				grouped.append('.');
			}
			grouped.append(digits.charAt(index));
		}
		return (value.signum() < 0 ? "-" : "") + grouped + " ₫";
	}

	public String formatStartDate(BookingView.CustomerHistoryRow row) {
		return row.getStartAt() == null ? ""
				: row.getStartAt().format(DATE_FORMAT);
	}

	public String formatBookingCreatedAt(BookingView.CustomerHistoryRow row) {
		return formatDateTime(row.getBooking().getCreatedAt());
	}

	public String formatPaymentDeadline(BookingView.CustomerHistoryRow row) {
		return formatDateTime(row.getBooking().getHoldUntil());
	}

	public boolean isUnpaid(BookingView.CustomerHistoryRow row) {
		java.math.BigDecimal total = row.getBooking().getTotalAmount();
		return total != null && row.getPaidAmount().compareTo(total) < 0;
	}

	public java.math.BigDecimal getRemainingAmount(
			BookingView.CustomerHistoryRow row) {
		java.math.BigDecimal total = row.getBooking().getTotalAmount();
		if (total == null) {
			return java.math.BigDecimal.ZERO;
		}
		return total.subtract(row.getPaidAmount())
				.max(java.math.BigDecimal.ZERO);
	}

	public String paymentStatusLabel(BookingView.CustomerHistoryRow row) {
		if (!isUnpaid(row)) {
			return "Đã thanh toán";
		}
		return row.getPaidAmount().signum() > 0
				? "Thanh toán một phần" : "Chưa thanh toán";
	}

	public LazyDataModel<BookingView.CustomerHistoryRow> getBookingModel() {
		return bookingModel;
	}
	public String getStatusFilter() { return statusFilter; }
	public void setStatusFilter(String value) { statusFilter = value; }
	public LocalDate getFromDate() { return fromDate; }
	public void setFromDate(LocalDate value) { fromDate = value; }
	public LocalDate getToDate() { return toDate; }
	public void setToDate(LocalDate value) { toDate = value; }
	public String getSearchText() { return searchText; }
	public void setSearchText(String value) { searchText = value; }
	public BookingView.CustomerBookingDetail getSelectedDetail() {
		return selectedDetail;
	}
	public Integer getCancellingBookingId() { return cancellingBookingId; }
	public String getCancelReason() { return cancelReason; }
	public void setCancelReason(String value) { cancelReason = value; }
	public long getTotalCount() { return totalCount; }
	public BookingView.RefundPreview getRefundPreview() {
		return refundPreview;
	}
	public String getCancelReasonChoice() { return cancelReasonChoice; }
	public void setCancelReasonChoice(String value) {
		cancelReasonChoice = value;
	}
	public boolean isCancelUnderstood() { return cancelUnderstood; }
	public void setCancelUnderstood(boolean value) {
		cancelUnderstood = value;
	}
}
