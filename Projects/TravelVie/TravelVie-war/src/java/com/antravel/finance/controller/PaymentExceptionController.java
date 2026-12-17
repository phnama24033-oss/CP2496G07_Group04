package com.antravel.finance.controller;

import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.BusinessRules;
import com.antravel.common.IConstants;
import com.antravel.entity.CashEntry;
import com.antravel.finance.service.PaymentService;
import com.antravel.finance.service.PaymentView;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.IOException;
import java.io.Serializable;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Named
@ViewScoped
public class PaymentExceptionController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");
	private static final DateTimeFormatter DATE_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	@EJB
	private PaymentService paymentService;

	private PaymentView.ExceptionLists lists;
	private String methodFilter;
	private LocalDate fromDate;
	private LocalDate toDate;
	private Integer activeEntryId;
	private BigDecimal actualAmount;
	private String failureReason;

	public void loadExceptionTransactions() {
		if (!IConstants.ROLE_ACCOUNTANT.equals(getCurrentRole())
				&& !IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Bạn không có quyền thực hiện thao tác này.");
			return;
		}
		if (fromDate != null && toDate != null
				&& fromDate.isAfter(toDate)) {
			addError("Khoảng ngày không hợp lệ: ngày bắt đầu phải trước ngày kết thúc.");
			return;
		}
		try {
			lists = paymentService.findExceptionTransactions(
					getCurrentUserId());
		} catch (BusinessException e) {
			addError(e.getMessage());
			lists = new PaymentView.ExceptionLists(
					new ArrayList<>(), new ArrayList<>(),
					new ArrayList<>(), new ArrayList<>());
		}
	}

	public void openResolve(Integer entryId) {
		activeEntryId = entryId;
		actualAmount = null;
		failureReason = null;
	}

	public void openContact(Integer entryId) {
		activeEntryId = entryId;
		contactMessage = null;
	}

	public void resolvePending() {
		if (activeEntryId == null) {
			return;
		}
		try {
			paymentService.resolvePending(
					getCurrentUserId(), activeEntryId, actualAmount);
			CashEntry entry = findEntry(activeEntryId);
			addInfo("Đã xác nhận giao dịch "
					+ (entry == null ? "#" + activeEntryId
							: entry.getReferenceCode()) + ".");
			clearDialog();
			loadExceptionTransactions();
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void markFailed() {
		if (activeEntryId == null) {
			return;
		}
		try {
			paymentService.markFailed(
					getCurrentUserId(), activeEntryId, failureReason);
			clearDialog();
			loadExceptionTransactions();
			addInfo("Giao dịch đã được đánh dấu lỗi.");
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void createRefund(Integer entryId) {
		try {
			CashEntry refund = paymentService.createRefundForLateMoney(
					getCurrentUserId(), entryId);
			CashEntry original = findEntry(entryId);
			Integer bookingId = original == null
					? null : original.getBookingId();
			addInfo("Đã tạo yêu cầu hoàn tiền " + refund.getReferenceCode()
					+ " cho đơn #" + (bookingId == null ? "" : bookingId)
					+ ".");
			loadExceptionTransactions();
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	private String contactMessage;
	public void contactCustomer() {
		try {
			paymentService.contactCustomerForFailedTransaction(
					getCurrentUserId(), activeEntryId, contactMessage);
			contactMessage = null;
			addInfo("Đã gửi thông báo cho khách.");
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	private CashEntry findEntry(Integer entryId) {
		if (lists == null || entryId == null) {
			return null;
	 }
	 for (CashEntry entry : allEntries()) {
			if (entryId.equals(entry.getEntryId())) {
				return entry;
			}
	 }
	 return null;
	}

	private List<CashEntry> allEntries() {
		List<CashEntry> entries = new ArrayList<>();
		entries.addAll(lists.getHanging());
		entries.addAll(lists.getFailed());
		entries.addAll(lists.getLateMoney());
		entries.addAll(lists.getMismatched());
		return entries;
	}

	private void clearDialog() {
		activeEntryId = null;
		actualAmount = null;
		failureReason = null;
	}

	private List<CashEntry> applyFilter(List<CashEntry> source) {
		List<CashEntry> result = new ArrayList<>();
		for (CashEntry entry : source) {
			if (methodFilter != null
					&& !methodFilter.isBlank()
					&& !methodFilter.equals(entry.getPayMethod())) {
				continue;
			}
			if (fromDate != null
					&& (entry.getEntryAt() == null
							|| entry.getEntryAt().toLocalDate()
									.isBefore(fromDate))) {
				continue;
			}
			if (toDate != null
					&& (entry.getEntryAt() == null
							|| entry.getEntryAt().toLocalDate()
									.isAfter(toDate))) {
				continue;
			}
			result.add(entry);
		}
		return result;
	}

	public List<CashEntry> getHangingEntries() {
		return lists == null ? new ArrayList<>()
				: applyFilter(lists.getHanging());
	}
	public List<CashEntry> getFailedEntries() {
		return lists == null ? new ArrayList<>()
				: applyFilter(lists.getFailed());
	}
	public List<CashEntry> getLateMoneyEntries() {
		return lists == null ? new ArrayList<>()
				: applyFilter(lists.getLateMoney());
	}
	public List<CashEntry> getMismatchedEntries() {
		return lists == null ? new ArrayList<>()
				: applyFilter(lists.getMismatched());
	}
	public int getHangingCount() { return getHangingEntries().size(); }
	public int getFailedCount() { return getFailedEntries().size(); }
	public int getLateMoneyCount() { return getLateMoneyEntries().size(); }
	public int getMismatchedCount() { return getMismatchedEntries().size(); }

	public String getHangingDuration(CashEntry entry) {
		if (entry == null || entry.getEntryAt() == null) {
			return "";
		}
		long minutes = Math.max(0,
				Duration.between(entry.getEntryAt(),
						LocalDateTime.now(BUSINESS_ZONE)).toMinutes());
		if (minutes < 60) {
			return "treo " + minutes + " phút";
	 }
		long hours = minutes / 60;
		if (hours < 24) {
			return "treo " + hours + " giờ";
	 }
		return "treo " + (hours / 24) + " ngày";
	}
	public boolean isOver48Hours(CashEntry entry) {
		if (entry == null || entry.getEntryAt() == null) {
			return false;
	 }
	 return entry.getEntryAt().plusHours(48)
				.isBefore(LocalDateTime.now(BUSINESS_ZONE));
	}
	public long getAgeDays(CashEntry entry) {
		if (entry == null || entry.getEntryAt() == null) {
			return 0;
	 }
	 return java.time.temporal.ChronoUnit.DAYS.between(
				entry.getEntryAt().toLocalDate(),
				LocalDate.now(BUSINESS_ZONE));
	}
	public String formatMoney(BigDecimal amount) {
		java.text.NumberFormat formatter =
				java.text.NumberFormat.getInstance(new Locale("vi", "VN"));
		formatter.setMaximumFractionDigits(0);
		formatter.setMinimumFractionDigits(0);
		return formatter.format(amount == null ? BigDecimal.ZERO : amount)
				+ " ₫";
	}
	public String formatDateTime(LocalDateTime value) {
		return value == null ? "" : value.format(DATE_FORMAT);
	}
	public String methodLabel(String value) {
		if ("CASH".equals(value)) return "Tiền mặt";
		if ("BANK_TRANSFER".equals(value)) return "Chuyển khoản";
		if ("CARD".equals(value)) return "Thẻ";
		if ("EWALLET".equals(value)) return "Ví điện tử";
		return value == null ? "" : value;
	}

	public void exportExceptionEntries() {
		List<CashEntry> entries = new ArrayList<>();
		entries.addAll(getHangingEntries());
		entries.addAll(getFailedEntries());
		entries.addAll(getLateMoneyEntries());
		entries.addAll(getMismatchedEntries());
		if (entries.isEmpty()) {
			addError("Không có dữ liệu để xuất.");
			return;
	 }
	 StringBuilder csv = new StringBuilder(
			 "Mã giao dịch,Đơn,Khách,Số tiền,Phương thức,Thời điểm,Tuổi (ngày),Ghi chú\r\n");
	 for (CashEntry entry : entries) {
			csv.append(csvField(entry.getReferenceCode()))
					.append(',').append(csvField(String.valueOf(entry.getBookingId())))
					.append(',').append(csvField(String.valueOf(entry.getCreatedBy())))
					.append(',').append(csvField(formatMoney(entry.getAmount())))
					.append(',').append(csvField(methodLabel(entry.getPayMethod())))
					.append(',').append(csvField(formatDateTime(entry.getEntryAt())))
					.append(',').append(csvField(String.valueOf(getAgeDays(entry))))
					.append(',').append(csvField(entry.getNote()))
					.append("\r\n");
	 }
	 try {
			FacesContext context = FacesContext.getCurrentInstance();
			context.getExternalContext().responseReset();
			context.getExternalContext().setResponseContentType("text/csv");
			context.getExternalContext().setResponseHeader(
					"Content-Disposition",
					"attachment; filename=\"GiaoDichNgoaiLe.csv\"");
			byte[] content = csv.toString().getBytes(StandardCharsets.UTF_8);
			context.getExternalContext().setResponseContentLength(content.length);
			context.getExternalContext().getResponseOutputStream().write(content);
			context.responseComplete();
	 } catch (IOException e) {
			addError("Không thể xuất danh sách.");
	 }
	}
	private String csvField(String value) {
		String text = value == null ? "" : value;
		return "\"" + text.replace("\"", "\"\"") + "\"";
	}

	public String getMethodFilter() { return methodFilter; }
	public void setMethodFilter(String value) { methodFilter = value; }
	public LocalDate getFromDate() { return fromDate; }
	public void setFromDate(LocalDate value) { fromDate = value; }
	public LocalDate getToDate() { return toDate; }
	public void setToDate(LocalDate value) { toDate = value; }
	public BigDecimal getActualAmount() { return actualAmount; }
	public void setActualAmount(BigDecimal value) { actualAmount = value; }
	public String getFailureReason() { return failureReason; }
	public void setFailureReason(String value) { failureReason = value; }
	public String getContactMessage() { return contactMessage; }
	public void setContactMessage(String value) { contactMessage = value; }
}
