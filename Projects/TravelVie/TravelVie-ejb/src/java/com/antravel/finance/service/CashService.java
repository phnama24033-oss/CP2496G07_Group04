//--------------------------- MAIN ---------------------------//
//  Filename	:	CashService.java
//  Purpose		:	Thanh toán, hoàn tiền, sổ thu chi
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Thanh toán, hoàn tiền, sổ thu chi. Module: finance. Được gọi bởi: Module
 * booking.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface CashService {

	/**
	 * Ghi một khoản thanh toán của đơn
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param amount Số tiền
	 * @param payMethod Hình thức thanh toán
	 * @param referenceCode Mã giao dịch
	 * @param userId Mã người dùng
	 * @return CashEntry tương ứng
	 */
	CashEntry recordPayment(Integer bookingId, BigDecimal amount,
			String payMethod, String referenceCode, Integer userId);

	/**
	 * Kế toán xác nhận thanh toán
	 * @author Project Team
	 * @param entryId Mã giao dịch
	 * @param accountantId Mã kế toán
	 */
	void confirmPayment(Integer entryId, Integer accountantId);

	/**
	 * Đánh dấu giao dịch lỗi
	 * @author Project Team
	 * @param entryId Mã giao dịch
	 * @param accountantId Mã kế toán
	 * @param note Ghi chú
	 */
	void markFailed(Integer entryId, Integer accountantId, String note);

	/**
	 * Đối chiếu thanh toán
	 * @author Project Team
	 * @param entryId Mã giao dịch
	 * @param accountantId Mã kế toán
	 */
	void reconcile(Integer entryId, Integer accountantId);

	/**
	 * Xử lý hoàn tiền
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param amount Số tiền
	 * @param accountantId Mã kế toán
	 * @return CashEntry tương ứng
	 */
	CashEntry refund(Integer bookingId, BigDecimal amount,
			Integer accountantId);

	/**
	 * Ghi sổ thu chi
	 * @author Project Team
	 * @param entry Bản ghi thu chi
	 * @return CashEntry tương ứng
	 */
	CashEntry recordEntry(CashEntry entry);

	/**
	 * Tra cứu sổ thu chi
	 * @author Project Team
	 * @param entryType Loại khoản
	 * @param fromTime Từ thời điểm
	 * @param toTime Đến thời điểm
	 * @return Danh sách CashEntry
	 */
	List<CashEntry> findEntries(String entryType, LocalDateTime fromTime,
			LocalDateTime toTime);

	/**
	 * Lịch sử giao dịch của một đơn
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @return Danh sách CashEntry
	 */
	List<CashEntry> findByBooking(Integer bookingId);

	/**
	 * Giao dịch treo hoặc lỗi cần xử lý
	 * @author Project Team
	 * @return Danh sách CashEntry
	 */
	List<CashEntry> findPending();

	/**
	 * Các khoản thu đã nhận nhưng chưa được kế toán đối chiếu.
	 * @param accountantId Mã kế toán hoặc quản trị viên
	 * @return Danh sách khoản thu chưa đối chiếu
	 */
	List<CashEntry> findUnreconciledIncome(Integer accountantId);

	/**
	 * Yêu cầu hoàn tiền PENDING cho Kế toán xử lý.
	 */
	List<CashEntry> findPendingRefundRequests(Integer accountantId);

	List<CashEntry> findLedgerEntries(Integer accountantId,
			LocalDateTime fromTime, LocalDateTime toTime);

	/**
	 * Paid event outflows for one event. Admin/accountant or its operator may
	 * view the total; booking and other ledger entries are excluded.
	 */
	BigDecimal sumPaidEventExpenses(Integer actorId, Integer eventId);

	/** Paid event outflows grouped by event for finance analytics. */
	Map<Integer, BigDecimal> findPaidEventExpenseTotals(Integer accountantId);

	List<com.antravel.entity.TaxRate> findTaxRates(Integer accountantId);

	CashEntry recordLedgerEntry(Integer accountantId, CashEntry entry);

	CashEntry updatePendingEntryNote(Integer accountantId,
			Integer entryId, String note);

	CashEntry createOffsetEntry(Integer accountantId,
			Integer entryId, String reason);
}
