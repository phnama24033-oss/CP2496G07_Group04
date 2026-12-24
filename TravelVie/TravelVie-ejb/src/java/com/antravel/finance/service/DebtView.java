package com.antravel.finance.service;

import com.antravel.entity.PartnerDebt;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class DebtView {
	private DebtView() {}

	public static final class DebtRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final PartnerDebt debt;
		private final String partnerName;
		private final String partnerType;
		private final String departureName;
		private final String eventName;
		private final BigDecimal paidAmount;
		private final BigDecimal remainingAmount;
		private final String status;

		public DebtRow(PartnerDebt debt, String partnerName,
				String partnerType, String departureName, String eventName,
				BigDecimal paidAmount, BigDecimal remainingAmount,
				String status) {
			this.debt = debt;
			this.partnerName = partnerName;
			this.partnerType = partnerType;
			this.departureName = departureName;
			this.eventName = eventName;
			this.paidAmount = paidAmount;
			this.remainingAmount = remainingAmount;
			this.status = status;
		}
		public PartnerDebt getDebt() { return debt; }
		public String getPartnerName() { return partnerName; }
		public String getPartnerType() { return partnerType; }
		public String getDepartureName() { return departureName; }
		public String getEventName() { return eventName; }
		public BigDecimal getPaidAmount() { return paidAmount; }
		public BigDecimal getRemainingAmount() { return remainingAmount; }
		public String getStatus() { return status; }
	}
}
