//--------------------------- MAIN ---------------------------//
//  Filename	:	InsuranceService.java
//  Purpose		:	Danh mục bảo hiểm du lịch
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
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Danh mục bảo hiểm du lịch. Module: catalog. Được gọi bởi: Module booking.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface InsuranceService extends CatalogService<DmInsurance> {

	/**
	 * Gói còn hiệu lực tại một ngày
	 * @author Project Team
	 * @param onDate Ngày cần xét
	 * @return Danh sách DmInsurance
	 */
	List<DmInsurance> findValid(LocalDate onDate);

	/**
	 * Tính phí bảo hiểm cộng vào đơn
	 * @author Project Team
	 * @param insuranceId Mã gói bảo hiểm
	 * @param personCount Số người
	 * @param dayCount Số ngày
	 * @return Số tiền
	 */
	BigDecimal calculateFee(Integer insuranceId, int personCount, int dayCount);

	List<DmInsurance> search(Integer partnerId, String feeType,
			String effectiveStatus, String searchText,
			boolean includeHidden);

	List<com.antravel.entity.DmPartner> findInsurancePartners();

	DmInsurance save(Integer adminId, DmInsurance insurance);

	void hide(Integer adminId, Integer insuranceId, boolean hidden);

	DmInsurance cloneInsurance(Integer adminId, Integer insuranceId);

	long countUsedBookings(Integer insuranceId);
}
