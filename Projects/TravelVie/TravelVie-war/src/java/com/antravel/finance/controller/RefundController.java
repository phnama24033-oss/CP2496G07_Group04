package com.antravel.finance.controller;

import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.Booking;
import com.antravel.entity.CashEntry;
import com.antravel.entity.UserAccount;
import com.antravel.finance.service.RefundService;
import com.antravel.finance.service.RefundView;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.io.IOException;
import java.io.Serializable;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Named
@ViewScoped
public class RefundController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	@EJB
	private RefundService refundService;

	@PersistenceContext(unitName = "AnTravelPU")
	private EntityManager em;

	private List<CashEntry> pending = new ArrayList<>();
	private List<CashEntry> paid = new ArrayList<>();
	private Integer activeEntryId;
	private RefundView.RefundDetail detail;
	private String refundReference;
	private String refundMethod;
	private LocalDateTime transferredAt;
	private BigDecimal adjustedAmount;
	private String adjustmentReason;

	public void loadRefunds() {
		if (!IConstants.ROLE_ACCOUNTANT.equals(getCurrentRole())
				&& !IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Bạn không có quyền thực hiện thao tác này.");
			return;
	 }
	 try {
			pending = refundService.findPending(getCurrentUserId());
			paid = refundService.findPaid(getCurrentUserId());
	 } catch (BusinessException e) {
			addError(e.getMessage());
			pending = new ArrayList<>();
			paid = new ArrayList<>();
	 }
	}

	public void openDetail(Integer entryId) {
		activeEntryId = entryId;
		refundReference = null;
		refundMethod = "BANK_TRANSFER";
		transferredAt = LocalDateTime.now(BUSINESS_ZONE);
		adjustedAmount = null;
		adjustmentReason = null;
		try {
			detail = refundService.getDetail(
					getCurrentUserId(), entryId);
			CashEntry entry = detail.getRefund();
			adjustedAmount = entry.getAmount();
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void markRefunded() {
		try {
			CashEntry refund = refundService.markRefunded(
					getCurrentUserId(), activeEntryId,
					refundReference, refundMethod, transferredAt);
			addInfo("Đã ghi nhận hoàn " + formatMoney(refund.getAmount())
					+ " cho đơn #" + refund.getBookingId() + ".");
			clearDialog();
			loadRefunds();
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void adjustAmount() {
		try {
			CashEntry refund = refundService.adjustAmount(
					getCurrentUserId(), activeEntryId,
					adjustedAmount, adjustmentReason);
			if (IConstants.CASH_STATUS_FAILED.equals(refund.getStatus())) {
				addInfo("Đã hủy yêu cầu hoàn tiền.");
			} else {
				addInfo("Đã điều chỉnh số tiền hoàn.");
			}
			clearDialog();
			loadRefunds();
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	private void clearDialog() {
		activeEntryId = null;
		detail = null;
		refundReference = null;
		adjustmentReason = null;
		adjustedAmount = null;
	}

	public List<CashEntry> getPendingRequests() { return pending; }
	public List<CashEntry> getPaidRefunds() { return paid; }
	public RefundView.RefundDetail getDetail() { return detail; }

	public String getSourceLabel(CashEntry entry) {
		if (entry == null || entry.getNote() == null) {
			return "Chưa xác định";
	 }
	 if (entry.getNote().contains("khách") || entry.getNote().contains("Hủy")) {
			return "Khách hủy";
	 }
	 if (entry.getNote().contains("từ chối")) {
			return "Điều hành từ chối";
	 }
	 if (entry.getNote().contains("muộn")) {
			return "Tiền về muộn";
	 }
	 return entry.getNote();
	}

	public String getPolicyLabel(CashEntry entry) {
		if (detail != null && detail.getRefund() != null
				&& detail.getRefund().getEntryId().equals(entry.getEntryId())) {
			return "Tỷ lệ hoàn " + detail.getRefundRate().toPlainString()
					+ "%";
	 }
	 return "Theo chính sách hoàn của đơn";
	}

	public String getCustomerName(CashEntry entry) {
		Booking booking = findBooking(entry);
		if (booking == null) {
			return "-";
	 }
	 if (booking.getContactName() != null
				&& !booking.getContactName().isBlank()) {
			return booking.getContactName();
	 }
	 UserAccount customer = booking.getCustomerId() == null ? null
				: em.find(UserAccount.class, booking.getCustomerId());
	 return customer == null ? "-" : customer.getFullName();
	}

	public String getCustomerPhone(CashEntry entry) {
		Booking booking = findBooking(entry);
		if (booking != null && booking.getContactPhone() != null
				&& !booking.getContactPhone().isBlank()) {
			return booking.getContactPhone();
	 }
	 if (booking == null || booking.getCustomerId() == null) {
			return "-";
	 }
	 UserAccount customer = em.find(UserAccount.class,
				booking.getCustomerId());
	 return customer == null || customer.getPhone() == null
				? "-" : customer.getPhone();
	}

	private Booking findBooking(CashEntry entry) {
		if (entry == null || entry.getBookingId() == null) {
			return null;
	 }
	 return em.find(Booking.class, entry.getBookingId());
	}

	public long getAgeDays(CashEntry entry) {
		if (entry == null || entry.getEntryAt() == null) {
			return 0;
	 }
	 return ChronoUnit.DAYS.between(
				entry.getEntryAt().toLocalDate(),
				java.time.LocalDate.now(BUSINESS_ZONE));
	}
	public boolean isOverdue(CashEntry entry) {
		return getAgeDays(entry) > 3;
	}
	public String formatMoney(BigDecimal amount) {
		NumberFormat formatter =
				NumberFormat.getInstance(new Locale("vi", "VN"));
		formatter.setMaximumFractionDigits(0);
		formatter.setMinimumFractionDigits(0);
		return formatter.format(amount == null ? BigDecimal.ZERO : amount)
				+ " ₫";
	}
	public String formatDateTime(LocalDateTime value) {
		return value == null ? "" : value.format(
				DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
	}

	public void exportPending() {
		if (pending.isEmpty()) {
			addError("Không có dữ liệu để xuất.");
			return;
	 }
	 StringBuilder csv = new StringBuilder(
			 "Mã yêu cầu,Đơn,Khách,Số tiền,Phương thức,Ngày yêu cầu,Tuổi (ngày),Nguồn gốc\r\n");
	 for (CashEntry entry : pending) {
			csv.append(csvField(entry.getReferenceCode()))
					.append(',').append(entry.getBookingId())
					.append(',').append(csvField(getCustomerName(entry)))
					.append(',').append(csvField(formatMoney(entry.getAmount())))
					.append(',').append(csvField(entry.getPayMethod()))
					.append(',').append(csvField(formatDateTime(entry.getEntryAt())))
					.append(',').append(getAgeDays(entry))
					.append(',').append(csvField(getSourceLabel(entry)))
					.append("\r\n");
	 }
	 try {
			FacesContext context = FacesContext.getCurrentInstance();
			context.getExternalContext().responseReset();
			context.getExternalContext().setResponseContentType("text/csv");
			context.getExternalContext().setResponseHeader(
					"Content-Disposition",
					"attachment; filename=\"DanhSachHoanTien.csv\"");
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

	public Integer getActiveEntryId() { return activeEntryId; }
	public String getRefundReference() { return refundReference; }
	public void setRefundReference(String value) { refundReference = value; }
	public String getRefundMethod() { return refundMethod; }
	public void setRefundMethod(String value) { refundMethod = value; }
	public LocalDateTime getTransferredAt() { return transferredAt; }
	public void setTransferredAt(LocalDateTime value) {
		transferredAt = value;
	}
	public BigDecimal getAdjustedAmount() { return adjustedAmount; }
	public void setAdjustedAmount(BigDecimal value) {
		adjustedAmount = value;
	}
	public String getAdjustmentReason() { return adjustmentReason; }
	public void setAdjustmentReason(String value) {
		adjustmentReason = value;
	}
}
