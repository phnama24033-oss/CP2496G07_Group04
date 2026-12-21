package com.antravel.finance.service;

import com.antravel.entity.CashEntry;
import com.antravel.entity.Booking;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Local
public interface RefundService {

	Booking findBooking(Integer bookingId);

	UserAccount findCustomer(Integer userId);

	List<CashEntry> findPending(Integer accountantId);

	List<CashEntry> findPaid(Integer accountantId);

	RefundView.RefundDetail getDetail(Integer accountantId,
			Integer refundEntryId);

	CashEntry markRefunded(Integer accountantId, Integer refundEntryId,
			String referenceCode, String payMethod,
			LocalDateTime transferredAt);

	CashEntry adjustAmount(Integer accountantId, Integer refundEntryId,
			BigDecimal newAmount, String reason);
}
