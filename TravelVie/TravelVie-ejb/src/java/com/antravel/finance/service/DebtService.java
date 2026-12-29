//--------------------------- MAIN ---------------------------//
//  Filename	:	DebtService.java
//  Purpose		:	Công nợ đối tác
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
import com.antravel.entity.PartnerDebt;
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDate;

/**
 * Công nợ đối tác. Module: finance. Được gọi bởi: Module event.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface DebtService {

	/**
	 * Ghi một khoản phải trả đối tác
	 * @author Project Team
	 * @param debt Thông tin công nợ
	 * @return PartnerDebt tương ứng
	 */
	PartnerDebt createDebt(PartnerDebt debt);

	/**
	 * Trả nợ một phần hoặc toàn bộ
	 * @author Project Team
	 * @param debtId Mã công nợ
	 * @param amount Số tiền
	 * @param payMethod Hình thức thanh toán
	 * @param accountantId Mã kế toán
	 * @return CashEntry tương ứng
	 */
	CashEntry payDebt(Integer debtId, BigDecimal amount, String payMethod,
			Integer accountantId);

	/**
	 * Công nợ còn lại của đối tác
	 * @author Project Team
	 * @param partnerId Mã đối tác
	 * @return Danh sách dòng dữ liệu
	 */
	List<Object[]> findDebts(Integer partnerId);

	/**
	 * Công nợ quá hạn
	 * @author Project Team
	 * @return Danh sách dòng dữ liệu
	 */
	List<Object[]> findOverdueDebts();

	List<PartnerDebt> findAll(Integer accountantId);

	java.util.List<DebtView.DebtRow> findDebtRows(Integer accountantId);

	java.util.List<com.antravel.entity.DmPartner> findPartners(
			Integer accountantId);

	java.util.List<com.antravel.entity.Departure> findFinishedDepartures(
			Integer accountantId);

	PartnerDebt saveDebt(Integer accountantId, PartnerDebt debt);

	java.math.BigDecimal suggestInsuranceDebt(Integer departureId,
			Integer partnerId);

	java.math.BigDecimal suggestRestaurantDebt(Integer departureId,
			Integer partnerId, Integer vegetarianCount);

	CashEntry payDebt(Integer accountantId, Integer debtId,
			BigDecimal amount, String payMethod, String referenceCode,
			java.math.BigDecimal inputTaxRate, java.time.LocalDateTime paidAt);

	java.util.List<CashEntry> findPaymentHistory(Integer accountantId,
			Integer debtId);
}
