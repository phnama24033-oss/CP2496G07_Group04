//--------------------------- MAIN ---------------------------//
//  Filename	:	InsuranceServiceImpl.java
//  Purpose		:	Cai dat InsuranceService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.catalog.service;

import com.antravel.entity.DmInsurance;
import com.antravel.entity.DmPartner;
import com.antravel.entity.AuditLog;
import com.antravel.entity.UserAccount;
import com.antravel.entity.Booking;
import com.antravel.common.IConstants;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Cài đặt InsuranceService. Người phụ trách module catalog viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class InsuranceServiceImpl extends AbstractCatalogImpl<DmInsurance>
		implements InsuranceService {

	// Methods ---------------------------------------------------

	@Override
	protected Class<DmInsurance> getEntityClass() {
		return DmInsurance.class;
	}

	@Override
	protected String getIdName() {
		return "insuranceId";
	}

	@Override
	public List<DmInsurance> findValid(LocalDate onDate) {
		LocalDate date = onDate == null
				? LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"))
				: onDate;
		return em.createQuery(
				"SELECT i FROM DmInsurance i "
				+ "WHERE i.isHidden = FALSE "
				+ "AND (i.validFrom IS NULL OR i.validFrom <= :date) "
				+ "AND (i.validTo IS NULL OR i.validTo >= :date) "
				+ "ORDER BY i.priority DESC, i.planName",
				DmInsurance.class)
				.setParameter("date", date)
				.getResultList();
	}

	@Override
	public BigDecimal calculateFee(Integer insuranceId, int personCount,
			int dayCount) {
		DmInsurance insurance = insuranceId == null ? null
				: em.find(DmInsurance.class, insuranceId);
		check(insurance != null,
				"Không tìm thấy gói bảo hiểm.");
		check(insurance.getFeeAmount() != null
				&& insurance.getFeeAmount().signum() >= 0,
				"Mức phí phải lớn hơn hoặc bằng 0.");
		BigDecimal fee = insurance.getFeeAmount()
				.multiply(BigDecimal.valueOf(Math.max(0, personCount)));
		if ("PER_DAY".equals(insurance.getFeeType())) {
			fee = fee.multiply(BigDecimal.valueOf(Math.max(0, dayCount)));
	 }
	 return fee.setScale(0, RoundingMode.HALF_UP);
	}

	@Override
	public List<DmInsurance> search(Integer partnerId, String feeType,
			String effectiveStatus, String searchText,
			boolean includeHidden) {
		StringBuilder jpql = new StringBuilder(
				"SELECT i FROM DmInsurance i WHERE 1=1");
		if (!includeHidden) {
			jpql.append(" AND i.isHidden = FALSE");
	 }
	 if (partnerId != null) {
			jpql.append(" AND i.partnerId = :partnerId");
	 }
	 if (feeType != null && !feeType.isBlank()) {
			jpql.append(" AND i.feeType = :feeType");
	 }
	 if (searchText != null && !searchText.trim().isEmpty()) {
			jpql.append(" AND LOWER(i.planName) LIKE :search");
	 }
	 LocalDate today = LocalDate.now(
				java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
	 if ("ACTIVE".equals(effectiveStatus)) {
			jpql.append(" AND i.isHidden = FALSE"
					+ " AND (i.validFrom IS NULL OR i.validFrom <= :today)"
					+ " AND (i.validTo IS NULL OR i.validTo >= :today)");
	 } else if ("UPCOMING".equals(effectiveStatus)) {
			jpql.append(" AND i.isHidden = FALSE"
					+ " AND i.validFrom IS NOT NULL"
					+ " AND i.validFrom > :today");
	 } else if ("EXPIRED".equals(effectiveStatus)) {
			jpql.append(" AND i.isHidden = FALSE"
					+ " AND i.validTo IS NOT NULL"
					+ " AND i.validTo < :today");
	 } else if ("HIDDEN".equals(effectiveStatus)) {
			jpql.setLength(0);
			jpql.append("SELECT i FROM DmInsurance i "
					+ "WHERE i.isHidden = TRUE");
			if (partnerId != null) {
				jpql.append(" AND i.partnerId = :partnerId");
		 }
		 if (feeType != null && !feeType.isBlank()) {
				jpql.append(" AND i.feeType = :feeType");
		 }
		 if (searchText != null && !searchText.trim().isEmpty()) {
				jpql.append(" AND LOWER(i.planName) LIKE :search");
		 }
	 }
	 jpql.append(" ORDER BY i.priority DESC, i.planName");
	 jakarta.persistence.TypedQuery<DmInsurance> query =
				em.createQuery(jpql.toString(), DmInsurance.class);
	 if (partnerId != null) query.setParameter("partnerId", partnerId);
	 if (feeType != null && !feeType.isBlank())
			query.setParameter("feeType", feeType);
	 if (searchText != null && !searchText.trim().isEmpty())
			query.setParameter("search",
					"%" + searchText.trim().toLowerCase(
							java.util.Locale.ROOT) + "%");
	 if ("ACTIVE".equals(effectiveStatus)
				|| "UPCOMING".equals(effectiveStatus)
				|| "EXPIRED".equals(effectiveStatus)) {
			query.setParameter("today", today);
	 }
	 return query.getResultList();
	}

	@Override
	public List<DmPartner> findInsurancePartners() {
		return em.createQuery(
				"SELECT p FROM DmPartner p "
				+ "WHERE p.partnerType = :partnerType "
				+ "AND p.isHidden = FALSE "
				+ "ORDER BY p.partnerName",
				DmPartner.class)
				.setParameter("partnerType", IConstants.PARTNER_INSURANCE)
				.getResultList();
	}

	@Override
	public DmInsurance save(Integer adminId, DmInsurance insurance) {
		requireAdmin(adminId);
		check(insurance != null && insurance.getPartnerId() != null,
				"Vui lòng chọn nhà cung cấp bảo hiểm.");
		DmPartner partner = em.find(
				DmPartner.class, insurance.getPartnerId());
		check(partner != null,
				"Vui lòng chọn nhà cung cấp bảo hiểm.");
		check(IConstants.PARTNER_INSURANCE.equals(partner.getPartnerType()),
				"Nhà cung cấp phải là đối tác loại Bảo hiểm.");
		check(insurance.getPlanName() != null
				&& !insurance.getPlanName().trim().isEmpty(),
				"Tên gói không được để trống.");
		check(insurance.getFeeType() != null
				&& ("PER_DAY".equals(insurance.getFeeType())
					|| "PER_TRIP".equals(insurance.getFeeType())
					|| "ANNUAL".equals(insurance.getFeeType())),
				"Vui lòng chọn loại phí.");
		check(insurance.getFeeAmount() != null
				&& insurance.getFeeAmount().signum() >= 0,
				"Mức phí phải lớn hơn hoặc bằng 0.");
		check(insurance.getPayoutRate() != null
				&& insurance.getPayoutRate().compareTo(
						BigDecimal.ZERO) >= 0
				&& insurance.getPayoutRate().compareTo(
						BigDecimal.valueOf(100)) <= 0,
				"Tỷ lệ trả nhà cung cấp phải từ 0 đến 100.");
		check(insurance.getMinAge() != null
				&& insurance.getMaxAge() != null
				&& insurance.getMinAge() >= 0
				&& insurance.getMaxAge() <= 100,
				"Độ tuổi phải từ 0 đến 100.");
		check(insurance.getMaxAge() >= insurance.getMinAge(),
				"Độ tuổi tối đa phải lớn hơn hoặc bằng độ tuổi tối thiểu.");
		if (insurance.getValidFrom() != null
				&& insurance.getValidTo() != null) {
			check(!insurance.getValidTo().isBefore(
					insurance.getValidFrom()),
					"Ngày kết thúc hiệu lực phải sau hoặc bằng ngày bắt đầu.");
	 }
	 check(insurance.getPriority() != null
				&& insurance.getPriority() >= IConstants.MIN_PRIORITY
				&& insurance.getPriority() <= IConstants.MAX_PRIORITY,
				"Mức ưu tiên phải từ 1 đến 5.");
	 String normalizedName = insurance.getPlanName().trim();
	 Long duplicate = em.createQuery(
				"SELECT COUNT(i) FROM DmInsurance i "
				+ "WHERE i.partnerId = :partnerId "
				+ "AND LOWER(i.planName) = :name "
				+ "AND i.insuranceId <> :id",
				Long.class)
				.setParameter("partnerId", insurance.getPartnerId())
				.setParameter("name",
						normalizedName.toLowerCase(
								java.util.Locale.ROOT))
				.setParameter("id",
						insurance.getInsuranceId() == null
								? -1 : insurance.getInsuranceId())
				.getSingleResult();
	 check(duplicate == null || duplicate == 0,
				"Nhà cung cấp " + partner.getPartnerName()
				+ " đã có gói '" + normalizedName + "'.");
	 insurance.setPlanName(normalizedName);
	 insurance.setFeeAmount(insurance.getFeeAmount()
				.setScale(0, RoundingMode.HALF_UP));
	 insurance.setPayoutRate(insurance.getPayoutRate()
				.setScale(0, RoundingMode.HALF_UP));
	 DmInsurance old = insurance.getInsuranceId() == null ? null
				: em.find(DmInsurance.class,
						insurance.getInsuranceId());
	 DmInsurance saved;
	 if (insurance.getInsuranceId() == null) {
			em.persist(insurance);
			saved = insurance;
	 } else {
			saved = em.merge(insurance);
	 }
	 em.flush();
	 AuditLog audit = new AuditLog();
	 audit.setUserId(adminId);
	 audit.setModuleName("CATALOG");
	 audit.setActionName(old == null
				? IConstants.ACTION_INSERT : IConstants.ACTION_UPDATE);
	 audit.setRecordId(String.valueOf(saved.getInsuranceId()));
	 audit.setOldData(old == null ? "{}" : insuranceAudit(old));
	 audit.setNewData(insuranceAudit(saved));
	 audit.setCreatedAt(LocalDateTime.now(
				java.time.ZoneId.of("Asia/Ho_Chi_Minh")));
	 em.persist(audit);
	 return saved;
	}

	@Override
	public void hide(Integer adminId, Integer insuranceId,
			boolean hidden) {
		requireAdmin(adminId);
		DmInsurance insurance = insuranceId == null ? null
				: em.find(DmInsurance.class, insuranceId);
		check(insurance != null,
				"Không tìm thấy gói bảo hiểm.");
		String oldStatus = insurance.getIsHidden() == null
				|| !insurance.getIsHidden() ? "VISIBLE" : "HIDDEN";
		int changed = em.createQuery(
				"UPDATE DmInsurance i SET i.isHidden = :hidden "
				+ "WHERE i.insuranceId = :id")
				.setParameter("hidden", hidden)
				.setParameter("id", insuranceId)
				.executeUpdate();
		check(changed == 1,
				"Không tìm thấy gói bảo hiểm.");
		insurance.setIsHidden(hidden);
		AuditLog audit = new AuditLog();
		audit.setUserId(adminId);
		audit.setModuleName("CATALOG");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(insuranceId));
		audit.setOldData("{\"isHidden\":\"" + oldStatus + "\"}");
		audit.setNewData("{\"isHidden\":" + hidden + "}");
		audit.setCreatedAt(LocalDateTime.now(
				java.time.ZoneId.of("Asia/Ho_Chi_Minh")));
		em.persist(audit);
	}

	@Override
	public DmInsurance cloneInsurance(Integer adminId,
			Integer insuranceId) {
		requireAdmin(adminId);
		DmInsurance source = insuranceId == null ? null
				: em.find(DmInsurance.class, insuranceId);
		check(source != null,
				"Không tìm thấy gói bảo hiểm.");
		String baseName = source.getPlanName() == null
				? "Gói bảo hiểm" : source.getPlanName().trim();
		String cloneName = baseName + " - Sao chép";
		int copyNumber = 2;
		while (countPlanName(source.getPartnerId(), cloneName) > 0) {
			cloneName = baseName + " - Sao chép " + copyNumber;
			copyNumber++;
	 }
		DmInsurance clone = new DmInsurance();
		clone.setPartnerId(source.getPartnerId());
		clone.setPlanName(cloneName);
		clone.setBenefits(source.getBenefits());
		clone.setFeeType(source.getFeeType());
		clone.setFeeAmount(source.getFeeAmount());
		clone.setPayoutRate(source.getPayoutRate());
		clone.setMinAge(source.getMinAge());
		clone.setMaxAge(source.getMaxAge());
		clone.setValidFrom(source.getValidFrom());
		clone.setValidTo(source.getValidTo());
		clone.setPriority(source.getPriority());
		clone.setIsHidden(source.getIsHidden());
		em.persist(clone);
		em.flush();
		AuditLog audit = new AuditLog();
		audit.setUserId(adminId);
		audit.setModuleName("CATALOG");
		audit.setActionName(IConstants.ACTION_INSERT);
		audit.setRecordId(String.valueOf(clone.getInsuranceId()));
		audit.setOldData("{\"clonedFrom\":" + insuranceId + "}");
		audit.setNewData(insuranceAudit(clone));
		audit.setCreatedAt(LocalDateTime.now(
				java.time.ZoneId.of("Asia/Ho_Chi_Minh")));
		em.persist(audit);
		return clone;
	}

	@Override
	public long countUsedBookings(Integer insuranceId) {
		if (insuranceId == null) return 0;
		Long count = em.createQuery(
				"SELECT COUNT(b) FROM Booking b "
				+ "WHERE b.insuranceId = :insuranceId",
				Long.class)
				.setParameter("insuranceId", insuranceId)
				.getSingleResult();
		return count == null ? 0 : count;
	}

	private long countPlanName(Integer partnerId, String planName) {
		if (partnerId == null || planName == null) return 0;
		Long count = em.createQuery(
				"SELECT COUNT(i) FROM DmInsurance i "
				+ "WHERE i.partnerId = :partnerId "
				+ "AND LOWER(i.planName) = :planName",
				Long.class)
				.setParameter("partnerId", partnerId)
				.setParameter("planName",
						planName.toLowerCase(java.util.Locale.ROOT))
				.getSingleResult();
		return count == null ? 0 : count;
	}

	private void requireAdmin(Integer adminId) {
		UserAccount user = adminId == null ? null
				: em.find(UserAccount.class, adminId);
		check(user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus())
				&& IConstants.ROLE_ADMIN.equals(user.getRoleName()),
				"Bạn không có quyền thực hiện thao tác này.");
	}

	private String insuranceAudit(DmInsurance insurance) {
		return "{\"partnerId\":"
				+ (insurance.getPartnerId() == null ? "null"
						: insurance.getPartnerId())
				+ ",\"planName\":\""
				+ jsonEscape(insurance.getPlanName())
				+ "\",\"feeType\":\""
				+ jsonEscape(insurance.getFeeType())
				+ "\",\"feeAmount\":"
				+ (insurance.getFeeAmount() == null ? "0"
						: insurance.getFeeAmount().toPlainString())
				+ ",\"payoutRate\":"
				+ (insurance.getPayoutRate() == null ? "100"
						: insurance.getPayoutRate().toPlainString())
				+ ",\"isHidden\":"
				+ (insurance.getIsHidden() != null
						&& insurance.getIsHidden())
				+ "}";
	}

	private String jsonEscape(String value) {
		if (value == null) return "";
		return value.replace("\\", "\\\\").replace("\"", "\\\"")
				.replace("\r", "\\r").replace("\n", "\\n");
	}
}
