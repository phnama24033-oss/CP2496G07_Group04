package com.antravel.finance.controller;

import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.CashEntry;
import com.antravel.entity.TaxDeclaration;
import com.antravel.finance.service.TaxService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Named
@ViewScoped
public class TaxDeclarationController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	@EJB
	private TaxService taxService;

	private LocalDate selectedMonth;
	private LocalDate detailMonth;
	private TaxDeclaration declaration;
	private List<CashEntry> monthEntries = new ArrayList<>();
	private List<CashEntry> taxPayments = new ArrayList<>();
	private List<TaxDeclaration> declarations = new ArrayList<>();
	private String entryDirectionFilter;
	private String taxRateFilter;
	private Integer pendingCount;
	private Integer unreconciledCount;
	private boolean staleAfterCalculation;
	private BigDecimal payAmount;
	private String payReference;
	private String payMethod = "BANK_TRANSFER";
	private LocalDateTime paidAt =
			LocalDateTime.now(BUSINESS_ZONE);

	public void initialize() {
		declarations = taxService.findDeclarations(getCurrentUserId());
		if (selectedMonth == null) {
			selectedMonth = LocalDate.now(BUSINESS_ZONE)
					.withDayOfMonth(1);
	 }
	}

	public void calculate() {
		if (selectedMonth == null) {
			addError("Vui lòng chọn tháng cần kê khai.");
			return;
	 }
	 try {
			declaration = taxService.calculate(
					getCurrentUserId(), selectedMonth);
			detailMonth = selectedMonth.withDayOfMonth(1);
			entryDirectionFilter = null;
			taxRateFilter = null;
			monthEntries = taxService.findMonthEntries(
					getCurrentUserId(), detailMonth);
			taxPayments = taxService.findPayments(
					getCurrentUserId(), declaration.getDeclarationId());
			pendingCount = countPending();
			unreconciledCount = countUnreconciled();
			staleAfterCalculation = false;
			declarations = taxService.findDeclarations(getCurrentUserId());
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void viewDeclaration(Integer declarationId) {
		try {
			TaxDeclaration selected = taxService.findDeclaration(
					getCurrentUserId(), declarationId);
			if (selected == null) {
				addError("Không tìm thấy kỳ kê khai.");
				return;
			}
			declaration = selected;
			detailMonth = selected.getPeriodMonth();
			selectedMonth = detailMonth;
			entryDirectionFilter = null;
			taxRateFilter = null;
			monthEntries = taxService.findMonthEntries(
					getCurrentUserId(), detailMonth);
			taxPayments = taxService.findPayments(
					getCurrentUserId(), declarationId);
			pendingCount = countPending();
			unreconciledCount = countUnreconciled();
			staleAfterCalculation = false;
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void fileDeclaration() {
		if (declaration == null) {
			return;
	 }
	 if (staleAfterCalculation) {
			addError("Dữ liệu đã thay đổi sau lần tính. Vui lòng tính lại.");
			return;
	 }
	 try {
			declaration = taxService.file(
					getCurrentUserId(), declaration.getDeclarationId());
			staleAfterCalculation = false;
			declarations = taxService.findDeclarations(getCurrentUserId());
			taxPayments = taxService.findPayments(
					getCurrentUserId(), declaration.getDeclarationId());
			addInfo("Đã chốt kê khai tháng "
					+ formatMonth(declaration.getPeriodMonth())
					+ (isDeductible()
							? ": số được khấu trừ "
									+ formatMoney(getTaxCredit()) + "."
							: ": thuế tạm phải nộp "
									+ formatMoney(getTaxDue()) + "."));
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void recordTaxPayment() {
		if (declaration == null) {
			addError("Chỉ ghi nhận nộp thuế cho kỳ đã chốt.");
			return;
	 }
	 try {
			taxService.recordPayment(getCurrentUserId(),
					declaration.getDeclarationId(), payAmount,
					payReference, payMethod, paidAt);
			taxPayments = taxService.findPayments(
					getCurrentUserId(), declaration.getDeclarationId());
			addInfo("Đã ghi nhận nộp thuế. Số còn phải nộp: "
					+ formatMoney(getRemainingTax()) + ".");
			payAmount = null;
			payReference = null;
	 } catch (BusinessException e) {
			FacesContext.getCurrentInstance().validationFailed();
			addError(e.getMessage());
	 }
	}

	public void openPaymentDialog() {
		if (getRemainingTax().signum() <= 0) {
			addError("Kỳ kê khai không còn số thuế phải nộp.");
			return;
		}
	 payAmount = getRemainingTax();
	 payReference = null;
	 payMethod = "BANK_TRANSFER";
	 paidAt = LocalDateTime.now(BUSINESS_ZONE);
	}

	private int countPending() {
		int count = 0;
		for (CashEntry entry : monthEntries) {
			if (IConstants.CASH_STATUS_PENDING.equals(entry.getStatus())) {
				count++;
		 }
	 }
	 return count;
	}
	private int countUnreconciled() {
		int count = 0;
		for (CashEntry entry : monthEntries) {
			if (IConstants.CASH_STATUS_PAID.equals(entry.getStatus())
					&& IConstants.CASH_IN.equals(entry.getDirection())
					&& entry.getReconciledAt() == null) {
				count++;
		 }
	 }
	 return count;
	}

	public List<CashEntry> getFilteredEntries() {
		List<CashEntry> result = new ArrayList<>();
		for (CashEntry entry : monthEntries) {
			if (IConstants.CASH_STATUS_PAID.equals(entry.getStatus())
					&& !IConstants.ENTRY_TAX.equals(entry.getEntryType())) {
				boolean includeDirection =
						entryDirectionFilter == null
						|| entryDirectionFilter.isBlank()
						|| entryDirectionFilter.equals(entry.getDirection());
				boolean includeRate =
						taxRateFilter == null
						|| taxRateFilter.isBlank()
						|| (entry.getTaxRate() != null
								&& taxRateFilter.equals(
										entry.getTaxRate().stripTrailingZeros()
												.toPlainString()));
				if (includeDirection && includeRate) {
					result.add(entry);
			 }
		 }
	 }
	 return result;
	}

	public BigDecimal getOutputTax() {
		return declaration == null ? BigDecimal.ZERO
				: safe(declaration.getOutputTax());
	}
	public BigDecimal getInputTax() {
		return declaration == null ? BigDecimal.ZERO
				: safe(declaration.getInputTax());
	}
	public BigDecimal getPayableTax() {
		return getOutputTax().subtract(getInputTax())
				.setScale(0, java.math.RoundingMode.HALF_UP);
	}
	public BigDecimal getTaxDue() {
		return getPayableTax().max(BigDecimal.ZERO);
	}
	public BigDecimal getTaxCredit() {
		return getPayableTax().negate().max(BigDecimal.ZERO);
	}
	public BigDecimal getTaxDue(TaxDeclaration value) {
		return safe(value == null ? null : value.getOutputTax())
				.subtract(safe(value == null ? null : value.getInputTax()))
				.max(BigDecimal.ZERO)
				.setScale(0, java.math.RoundingMode.HALF_UP);
	}
	public BigDecimal getTaxCredit(TaxDeclaration value) {
		return safe(value == null ? null : value.getInputTax())
				.subtract(safe(value == null ? null : value.getOutputTax()))
				.max(BigDecimal.ZERO)
				.setScale(0, java.math.RoundingMode.HALF_UP);
	}
	public BigDecimal getPaidTaxAmount() {
		BigDecimal total = BigDecimal.ZERO;
		for (CashEntry payment : taxPayments) {
			if (payment.getAmount() != null) {
				total = IConstants.CASH_OUT.equals(payment.getDirection())
						? total.add(payment.getAmount())
						: total.subtract(payment.getAmount());
			}
		}
		return total.max(BigDecimal.ZERO)
				.setScale(0, java.math.RoundingMode.HALF_UP);
	}
	public BigDecimal getRemainingTax() {
		return getTaxDue()
				.subtract(getPaidTaxAmount()).max(BigDecimal.ZERO)
				.setScale(0, java.math.RoundingMode.HALF_UP);
	}
	public boolean isDeductible() {
		return getPayableTax().signum() < 0;
	}
	private BigDecimal safe(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}

	public List<TaxDeclaration> getDeclarations() { return declarations; }
	public List<CashEntry> getTaxPayments() { return taxPayments; }
	public TaxDeclaration getDeclaration() { return declaration; }
	public List<CashEntry> getMonthEntries() { return monthEntries; }
	public int getPendingCount() { return pendingCount == null ? 0
			: pendingCount; }
	public int getUnreconciledCount() { return unreconciledCount == null ? 0
			: unreconciledCount; }
	public boolean isStaleAfterCalculation() {
		return staleAfterCalculation;
	}
	public boolean isFiled() {
		return declaration != null
				&& IConstants.TAX_FILED.equals(declaration.getStatus());
	}
	public String getWarningText() {
		if (getPendingCount() == 0 && getUnreconciledCount() == 0) {
			return "Không có cảnh báo giao dịch treo hoặc chưa đối chiếu.";
	 }
	 return "Còn " + getPendingCount()
				+ " giao dịch đang chờ và " + getUnreconciledCount()
				+ " khoản thu chưa đối chiếu trong tháng này.";
	}

	public BigDecimal getComparedAmount() {
		if (detailMonth == null) {
			return BigDecimal.ZERO;
	 }
	 LocalDate prior = detailMonth.minusMonths(1);
	 Map<LocalDate, TaxDeclaration> map =
				taxService.calculateMonthlyMap(getCurrentUserId(),
						prior, prior);
	 TaxDeclaration priorDeclaration = map.get(prior);
	 if (priorDeclaration == null) {
			return BigDecimal.ZERO;
	 }
	 BigDecimal priorOutput = safe(priorDeclaration.getOutputTax());
	 if (priorOutput.signum() == 0) {
			return BigDecimal.ZERO;
	 }
	 return getOutputTax().subtract(priorOutput)
				.multiply(BigDecimal.valueOf(100))
				.divide(priorOutput, 2,
						java.math.RoundingMode.HALF_UP);
	}

	public String formatMoney(BigDecimal amount) {
		NumberFormat formatter =
				NumberFormat.getInstance(new Locale("vi", "VN"));
		formatter.setMaximumFractionDigits(0);
		formatter.setMinimumFractionDigits(0);
		return formatter.format(amount == null ? BigDecimal.ZERO : amount)
				+ " ₫";
	}
	public String formatMonth(LocalDate month) {
		return month == null ? "" :
				String.format("%02d", month.getMonthValue())
				+ "/" + month.getYear();
	}
	public String formatDateTime(LocalDateTime value) {
		return value == null ? "" : value.format(
				DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
	}
	public BigDecimal taxAmount(CashEntry entry) {
		if (entry.getTaxAmount() != null) {
			return entry.getTaxAmount();
	 }
	 if (entry.getAmount() == null
				|| entry.getTaxRate() == null
				|| entry.getTaxRate().signum() == 0) {
			return BigDecimal.ZERO;
	 }
	 return entry.getAmount()
				.multiply(entry.getTaxRate())
				.divide(BigDecimal.valueOf(100).add(entry.getTaxRate()),
						0, java.math.RoundingMode.HALF_UP);
	}

	public void exportEntries() {
		if (declaration == null) {
			addError("Không có dữ liệu để xuất.");
			return;
	 }
	 StringBuilder csv = new StringBuilder("\uFEFF");
	 csv.append("Kê khai thuế kỳ,")
				.append(csvField(formatMonth(declaration.getPeriodMonth())))
				.append("\r\nTrạng thái,")
				.append(csvField(declaration.getStatus()))
				.append("\r\nThuế đầu ra,")
				.append(csvField(getOutputTax().toPlainString()))
				.append("\r\nThuế đầu vào,")
				.append(csvField(getInputTax().toPlainString()))
				.append("\r\nThuế phải nộp,")
				.append(csvField(getTaxDue().toPlainString()))
				.append("\r\nĐược khấu trừ,")
				.append(csvField(getTaxCredit().toPlainString()))
				.append("\r\nĐã nộp,")
				.append(csvField(getPaidTaxAmount().toPlainString()))
				.append("\r\nCòn phải nộp,")
				.append(csvField(getRemainingTax().toPlainString()))
				.append("\r\n\r\nGiao dịch tính thuế\r\n")
				.append("Mã giao dịch,Mã đơn,Hướng,Loại,Số tiền,")
				.append("Thuế suất,Tiền thuế,Trạng thái,Thời điểm\r\n");
	 for (CashEntry entry : getFilteredEntries()) {
			csv.append(csvField(entry.getReferenceCode()))
					.append(',').append(entry.getBookingId())
					.append(',').append(csvField(entry.getDirection()))
					.append(',').append(csvField(entry.getEntryType()))
					.append(',').append(csvField(entry.getAmount()))
					.append(',').append(entry.getTaxRate())
					.append(',').append(csvField(taxAmount(entry)))
					.append(',').append(csvField(entry.getStatus()))
					.append(',').append(csvField(formatDateTime(entry.getEntryAt())))
					.append("\r\n");
	 }
	 csv.append("\r\nLịch sử nộp thuế\r\n")
				.append("Mã chứng từ,Hướng,Số tiền,Phương thức,Thời điểm,Người ghi nhận\r\n");
	 for (CashEntry payment : taxPayments) {
			csv.append(csvField(payment.getReferenceCode()))
					.append(',').append(csvField(payment.getDirection()))
					.append(',').append(csvField(payment.getAmount()))
					.append(',').append(csvField(payment.getPayMethod()))
					.append(',').append(csvField(formatDateTime(
							payment.getEntryAt())))
					.append(',').append(csvField(payment.getCreatedBy()))
					.append("\r\n");
	 }
	 try {
			FacesContext context = FacesContext.getCurrentInstance();
			context.getExternalContext().responseReset();
			context.getExternalContext().setResponseContentType("text/csv");
			context.getExternalContext().setResponseHeader(
					"Content-Disposition",
					"attachment; filename=\"KeKhaiThue_"
							+ formatMonth(declaration.getPeriodMonth())
									.replace('/', '_')
							+ ".csv\"");
			byte[] content = csv.toString().getBytes(
					java.nio.charset.StandardCharsets.UTF_8);
			context.getExternalContext().setResponseContentLength(content.length);
			context.getExternalContext().getResponseOutputStream().write(content);
			context.responseComplete();
	 } catch (java.io.IOException e) {
			addError("Không thể xuất bảng kê khai.");
	 }
	}
	private String csvField(Object value) {
		String text = value == null ? "" : String.valueOf(value);
		return "\"" + text.replace("\"", "\"\"") + "\"";
	}

	public LocalDate getSelectedMonth() { return selectedMonth; }
	public void setSelectedMonth(LocalDate value) { selectedMonth = value; }
	public LocalDate getDetailMonth() { return detailMonth; }
	public String getEntryDirectionFilter() { return entryDirectionFilter; }
	public void setEntryDirectionFilter(String value) {
		entryDirectionFilter = value;
	}
	public String getTaxRateFilter() { return taxRateFilter; }
	public void setTaxRateFilter(String value) { taxRateFilter = value; }
	public BigDecimal getPayAmount() { return payAmount; }
	public void setPayAmount(BigDecimal value) { payAmount = value; }
	public String getPayReference() { return payReference; }
	public void setPayReference(String value) { payReference = value; }
	public String getPayMethod() { return payMethod; }
	public void setPayMethod(String value) { payMethod = value; }
	public LocalDateTime getPaidAt() { return paidAt; }
	public void setPaidAt(LocalDateTime value) { paidAt = value; }
}
