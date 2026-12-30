//--------------------------- MAIN ---------------------------//
//  Filename	:	InsuranceController.java
//  Purpose		:	Backing bean cua danh mục bảo hiểm du lịch
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.catalog.controller;

import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.catalog.service.InsuranceService;
import com.antravel.catalog.service.PartnerService;
import com.antravel.entity.DmInsurance;
import com.antravel.entity.DmPartner;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Backing bean: Danh mục bảo hiểm du lịch.
 * @author Project Team
 */
@Named
@ViewScoped
public class InsuranceController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private InsuranceService insuranceService;
	// [LIÊN KẾT CHỨC NĂNG - LOAN] Danh mục bảo hiểm dùng chung PartnerService để chọn đối tác.
	@EJB
	private PartnerService partnerService;
	private List<DmInsurance> insuranceList = new ArrayList<>();
	private List<DmInsurance> insuranceSummaryList = new ArrayList<>();
	private List<DmPartner> insurancePartners = new ArrayList<>();
	private DmInsurance updateInsurance = new DmInsurance();
	private boolean showEdit;
	private Integer partnerFilter;
	private String feeTypeFilter;
	private String effectiveStatusFilter;
	private String searchText;
	private boolean includeHidden;
	private Integer usageCount;

	@PostConstruct
	public void init() {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Bạn không có quyền thực hiện thao tác này.");
			return;
	 }
	 insurancePartners = insuranceService.findInsurancePartners();
	 refreshSummary();
	 loadInsuranceList();
	}

	public void preAdd() {
		updateInsurance = new DmInsurance();
		updateInsurance.setFeeType("PER_DAY");
		updateInsurance.setFeeAmount(BigDecimal.ZERO);
		updateInsurance.setPayoutRate(BigDecimal.valueOf(100));
		updateInsurance.setMinAge((short) 0);
		updateInsurance.setMaxAge((short) 100);
		updateInsurance.setPriority((short) 3);
		updateInsurance.setIsHidden(false);
		usageCount = 0;
		showEdit = true;
	}

	public void preEdit(DmInsurance insurance) {
		updateInsurance = copyInsurance(insurance);
		usageCount = Math.toIntExact(
				insuranceService.countUsedBookings(
						insurance.getInsuranceId()));
		showEdit = true;
	}

	public void clone(DmInsurance insurance) {
		try {
			DmInsurance cloned = insuranceService.cloneInsurance(
					getCurrentUserId(), insurance.getInsuranceId());
			updateInsurance = copyInsurance(cloned);
			showEdit = true;
			loadInsuranceList();
			refreshSummary();
			addInfo("Đã sao chép gói bảo hiểm.");
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void save() {
		try {
			DmInsurance saved = insuranceService.save(
					getCurrentUserId(), updateInsurance);
			showEdit = false;
			loadInsuranceList();
			refreshSummary();
			addInfo("Đã lưu gói bảo hiểm " + saved.getPlanName() + ".");
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void cancelEdit() {
		showEdit = false;
	}

	public void changeHidden(DmInsurance insurance) {
		boolean hidden = Boolean.TRUE.equals(
				insurance.getIsHidden());
		long usage = insuranceService.countUsedBookings(
				insurance.getInsuranceId());
		if (hidden && usage > 0) {
			addError("Gói này đang có " + usage
					+ " đơn sử dụng. Gói bị ẩn sẽ không còn hiển thị "
					+ "khi đặt tour mới.");
			// Restore the submitted state instead of leaving the plan hidden
			// while existing bookings still reference it.
			insurance.setIsHidden(false);
			return;
	 }
	 try {
			insuranceService.hide(getCurrentUserId(),
					insurance.getInsuranceId(), hidden);
			loadInsuranceList();
			refreshSummary();
			addInfo("Đã " + (hidden ? "ẩn" : "hiện")
					+ " gói bảo hiểm " + insurance.getPlanName() + ".");
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void loadInsuranceList() {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			return;
	 }
		insuranceList = insuranceService.search(
				partnerFilter, feeTypeFilter,
				effectiveStatusFilter, searchText, includeHidden);
	}

	public void actionChangeFilter() {
		loadInsuranceList();
	}

	public void resetFilters() {
		partnerFilter = null;
		feeTypeFilter = null;
		effectiveStatusFilter = null;
		searchText = null;
		includeHidden = false;
		loadInsuranceList();
	}

	private void refreshSummary() {
		insuranceSummaryList = insuranceService.search(
				null, null, null, null, true);
	}

	public long getActivePlanCount() {
		return insuranceSummaryList.stream()
				.filter(item -> "Đang hiệu lực".equals(
						effectiveStatus(item)))
				.count();
	}

	public long getExpiringSoonCount() {
		return insuranceSummaryList.stream()
				.filter(item -> !Boolean.TRUE.equals(item.getIsHidden()))
				.filter(this::expiringSoon)
				.count();
	}

	public BigDecimal getExampleFee() {
		if (updateInsurance == null
				|| updateInsurance.getFeeAmount() == null) {
			return BigDecimal.ZERO;
	 }
	 BigDecimal fee = updateInsurance.getFeeAmount()
				.multiply(BigDecimal.valueOf(2));
	 if ("PER_DAY".equals(updateInsurance.getFeeType())) {
			fee = fee.multiply(BigDecimal.valueOf(5));
	 }
	 return fee.setScale(0, RoundingMode.HALF_UP);
	}

	public String feeLabel(DmInsurance insurance) {
		if (insurance == null) return "";
		if ("PER_DAY".equals(insurance.getFeeType())) return "/ngày";
		if ("PER_TRIP".equals(insurance.getFeeType())) return "/chuyến";
		if ("ANNUAL".equals(insurance.getFeeType())) return "/năm";
		return "";
	}

	public long usageCount(DmInsurance insurance) {
		return insurance == null ? 0
				: insuranceService.countUsedBookings(
						insurance.getInsuranceId());
	}

	public boolean expiringSoon(DmInsurance insurance) {
		if (insurance == null || insurance.getValidTo() == null) {
			return false;
	 }
	 LocalDate today = LocalDate.now(
				java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
	 return !insurance.getValidTo().isBefore(today)
				&& !insurance.getValidTo().isAfter(
						today.plusDays(30));
	}

	public String effectiveStatus(DmInsurance insurance) {
		if (insurance == null) return "";
		if (Boolean.TRUE.equals(insurance.getIsHidden())) return "Đang ẩn";
		LocalDate today = LocalDate.now(
				java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
		if (insurance.getValidFrom() != null
				&& today.isBefore(insurance.getValidFrom())) return "Sắp hiệu lực";
		if (insurance.getValidTo() != null
				&& today.isAfter(insurance.getValidTo())) return "Hết hạn";
		return "Đang hiệu lực";
	}

	private DmInsurance copyInsurance(DmInsurance source) {
		DmInsurance copy = new DmInsurance();
		copy.setInsuranceId(source.getInsuranceId());
		copy.setPartnerId(source.getPartnerId());
		copy.setPlanName(source.getPlanName());
		copy.setBenefits(source.getBenefits());
		copy.setFeeType(source.getFeeType());
		copy.setFeeAmount(source.getFeeAmount());
		copy.setPayoutRate(source.getPayoutRate());
		copy.setMinAge(source.getMinAge());
		copy.setMaxAge(source.getMaxAge());
		copy.setValidFrom(source.getValidFrom());
		copy.setValidTo(source.getValidTo());
		copy.setPriority(source.getPriority());
		copy.setIsHidden(source.getIsHidden());
		return copy;
	}

	public List<DmInsurance> getInsuranceList() { return insuranceList; }
	public List<DmInsurance> getInsuranceSummaryList() {
		return insuranceSummaryList;
	}
	public List<DmPartner> getInsurancePartners() { return insurancePartners; }
	public DmInsurance getUpdateInsurance() { return updateInsurance; }
	public boolean getShowEdit() { return showEdit; }
	public Integer getPartnerFilter() { return partnerFilter; }
	public void setPartnerFilter(Integer value) { partnerFilter = value; }
	public String getFeeTypeFilter() { return feeTypeFilter; }
	public void setFeeTypeFilter(String value) { feeTypeFilter = value; }
	public String getEffectiveStatusFilter() { return effectiveStatusFilter; }
	public void setEffectiveStatusFilter(String value) {
		effectiveStatusFilter = value;
	}
	public String getSearchText() { return searchText; }
	public void setSearchText(String value) { searchText = value; }
	public boolean getIncludeHidden() { return includeHidden; }
	public void setIncludeHidden(boolean value) { includeHidden = value; }
	public Integer getUsageCount() { return usageCount; }
	public String formatMoney(BigDecimal amount) {
		java.text.NumberFormat formatter =
				java.text.NumberFormat.getInstance(
						new java.util.Locale("vi", "VN"));
		formatter.setMaximumFractionDigits(0);
		formatter.setMinimumFractionDigits(0);
		return formatter.format(amount == null
				? BigDecimal.ZERO : amount) + " ₫";
	}
	public String getPartnerName(DmInsurance insurance) {
		if (insurance == null || insurance.getPartnerId() == null) {
			return "-";
	 }
	 DmPartner partner = partnerService.find(
				insurance.getPartnerId());
	 return partner == null ? "-"
				: partner.getPartnerName();
	}
	public String getPartnerName() {
		return getSelectedPartner() == null ? "-"
				: getSelectedPartner().getPartnerName();
	}
	public String getSelectedProviderPhone() {
		DmPartner partner = getSelectedPartner();
		return partner == null ? ""
				: partner.getPhone();
	}
	private DmPartner getSelectedPartner() {
		if (updateInsurance == null
				|| updateInsurance.getPartnerId() == null) {
			return null;
	 }
	 for (DmPartner partner : insurancePartners) {
			if (updateInsurance.getPartnerId().equals(
					partner.getPartnerId())) {
				return partner;
		 }
	 }
	 return null;
	}
}
