package com.antravel.finance.service;

import com.antravel.entity.BookingDocument;
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

/**
 * Ghi nhận thanh toán ngoại tuyến, tạo giao dịch online và xử lý callback.
 */
@Local
public interface PaymentService {

	PaymentView.Transaction startPayment(Integer bookingId,
			Integer customerId, String payMethod);

	PaymentView.OfflineReceipt recordOfflinePayment(Integer bookingId,
			Integer operatorId, String payMethod, BigDecimal receivedAmount,
			String referenceCode, LocalDateTime receivedAt, String note);

	String suggestCashReceiptReference(Integer operatorId);

	PaymentView.OfflineReceipt findOperatorOfflineReceipt(
			Integer bookingId, Integer operatorId);

	PaymentView.Transaction findCustomerTransaction(String referenceCode,
			Integer customerId);

	PaymentView.Transaction findCustomerTransaction(Integer entryId,
			Integer customerId);

	PaymentView.Transaction findDemoTransaction(String referenceCode,
			Integer customerId);

	List<PaymentView.Transaction> findCustomerTransactions(
			Integer customerId, String entryType, String status,
			LocalDate fromDate, LocalDate toDate);

	BookingDocument findCustomerInvoice(Integer bookingId,
			Integer customerId);

	String handleCallback(String referenceCode, String status,
			String amount, String timestamp, String signature);

	PaymentView.Transaction simulateDemoCallback(String referenceCode,
			String status, Integer customerId);

	boolean isDemoEnabled();

	PaymentView.ExceptionLists findExceptionTransactions(
			Integer accountantId);

	void resolvePending(Integer accountantId, Integer entryId,
			BigDecimal actualAmount);

	void markFailed(Integer accountantId, Integer entryId, String reason);

	com.antravel.entity.CashEntry createRefundForLateMoney(
			Integer accountantId, Integer entryId);

	void contactCustomerForFailedTransaction(Integer accountantId,
			Integer entryId, String message);
}
