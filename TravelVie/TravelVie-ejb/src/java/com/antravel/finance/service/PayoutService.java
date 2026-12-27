//--------------------------- MAIN ---------------------------//
//  Filename	:	PayoutService.java
//  Purpose		:	Hoa hồng hướng dẫn viên
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.finance.service;

import com.antravel.entity.CashEntry;
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.util.List;

/**
 * Hoa hồng hướng dẫn viên. Module: finance. Được gọi bởi: Controller của Nhân.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface PayoutService {

	/**
	 * Tính hoa hồng và ghi qua RosterService
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên
	 * @return Số tiền
	 */
	BigDecimal calculateCommission(Integer departureId, Integer guideId);

	/**
	 * Chi hoa hồng
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên
	 * @param accountantId Mã kế toán
	 * @return CashEntry tương ứng
	 */
	CashEntry payCommission(Integer departureId, Integer guideId,
			Integer accountantId);

	/**
	 * Hướng dẫn viên xem hoa hồng đã nhận
	 * @author Project Team
	 * @param guideId Mã hướng dẫn viên
	 * @return Danh sách CashEntry
	 */
	List<CashEntry> findPayments(Integer guideId);

	java.util.List<CommissionView.DepartureCommissionRow> findFinishedRows(
			Integer accountantId);

	CommissionView.CommissionSuggestion suggestCommission(
			Integer accountantId, Integer departureId,
			java.math.BigDecimal rate);

	java.util.List<CommissionView.GuideCommissionResult> saveCommissions(
			Integer accountantId, Integer departureId,
			java.math.BigDecimal rate,
			java.util.Map<Integer, java.math.BigDecimal> amounts);

	CashEntry createCommissionPending(Integer accountantId,
			Integer departureId, Integer guideId);

	CashEntry confirmCommissionPaid(Integer accountantId,
			Integer departureId, Integer guideId,
			String referenceCode);
}
