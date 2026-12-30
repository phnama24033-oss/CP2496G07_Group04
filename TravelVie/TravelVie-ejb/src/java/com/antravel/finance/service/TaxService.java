//--------------------------- MAIN ---------------------------//
//  Filename	:	TaxService.java
//  Purpose		:	Thuế suất, hóa đơn, kê khai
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

import com.antravel.entity.TaxDeclaration;
import com.antravel.entity.TaxRate;
import jakarta.ejb.Local;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;

/**
 * Thuế suất, hóa đơn, kê khai. Module: finance. Được gọi bởi: Controller của
 * Nhân.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface TaxService {

	/**
	 * Danh sách thuế suất
	 * @author Project Team
	 * @return Danh sách TaxRate
	 */
	List<TaxRate> findRates();

	/**
	 * Thêm hoặc sửa thuế suất
	 * @author Project Team
	 * @param rate Thuế suất
	 * @return TaxRate tương ứng
	 */
	TaxRate saveRate(TaxRate rate);

	/**
	 * Lập bản kê khai của một tháng
	 * @author Project Team
	 * @param periodMonth Tháng kê khai (ngày đầu tháng)
	 * @param accountantId Mã kế toán
	 * @return TaxDeclaration tương ứng
	 */
	TaxDeclaration buildDeclaration(LocalDate periodMonth,
			Integer accountantId);

	/**
	 * Chốt số liệu và nộp
	 * @author Project Team
	 * @param declarationId Mã kỳ kê khai
	 * @param accountantId Mã kế toán
	 */
	void fileDeclaration(Integer declarationId, Integer accountantId);

	/**
	 * Các kỳ đã kê khai
	 * @author Project Team
	 * @return Danh sách TaxDeclaration
	 */
	List<TaxDeclaration> findDeclarations(Integer accountantId);

	TaxDeclaration calculate(Integer accountantId, LocalDate periodMonth);

	TaxDeclaration file(Integer accountantId, Integer declarationId);

	com.antravel.entity.CashEntry recordPayment(
			Integer accountantId, Integer declarationId,
			BigDecimal amount, String referenceCode,
			String payMethod, LocalDateTime paidAt);

	java.util.Map<LocalDate, TaxDeclaration> calculateMonthlyMap(
			Integer accountantId, LocalDate fromMonth,
			LocalDate toMonth);

	java.util.List<com.antravel.entity.CashEntry> findMonthEntries(
			Integer accountantId, LocalDate periodMonth);

	java.util.List<com.antravel.entity.CashEntry> findPayments(
			Integer accountantId, Integer declarationId);

	TaxDeclaration findDeclaration(Integer accountantId,
			Integer declarationId);
}
