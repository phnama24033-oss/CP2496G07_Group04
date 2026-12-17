package com.antravel.finance.service;

import com.antravel.entity.CashEntry;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

public final class RefundView {

	private RefundView() {
	}

	public static final class RefundDetail implements Serializable {
		private static final long serialVersionUID = 1L;
		private final CashEntry refund;
		private final BigDecimal totalPaid;
		private final BigDecimal totalPaidRefunded;
		private final BigDecimal pendingRefunds;
		private final BigDecimal remaining;
		private final BigDecimal refundRate;
		private final List<CashEntry> paidEntries;

		public RefundDetail(CashEntry refund, BigDecimal totalPaid,
				BigDecimal totalPaidRefunded, BigDecimal pendingRefunds,
				BigDecimal remaining, BigDecimal refundRate,
				List<CashEntry> paidEntries) {
			this.refund = refund;
			this.totalPaid = totalPaid;
			this.totalPaidRefunded = totalPaidRefunded;
			this.pendingRefunds = pendingRefunds;
			this.remaining = remaining;
			this.refundRate = refundRate;
			this.paidEntries = paidEntries;
		}

		public CashEntry getRefund() { return refund; }
		public BigDecimal getTotalPaid() { return totalPaid; }
		public BigDecimal getTotalPaidRefunded() { return totalPaidRefunded; }
		public BigDecimal getPendingRefunds() { return pendingRefunds; }
		public BigDecimal getRemaining() { return remaining; }
		public BigDecimal getRefundRate() { return refundRate; }
		public List<CashEntry> getPaidEntries() { return paidEntries; }
	}
}
