package com.antravel.finance.service;

import com.antravel.entity.TaxDeclaration;
import java.math.BigDecimal;
import java.math.RoundingMode;

final class TaxPaymentRules {

	private TaxPaymentRules() {
	}

	static BigDecimal normalizeAmount(BigDecimal amount) {
		return amount == null ? BigDecimal.ZERO
				: amount.setScale(0, RoundingMode.HALF_UP);
	}

	static BigDecimal remainingToPay(TaxDeclaration declaration,
			BigDecimal paidAmount) {
		BigDecimal payable = safe(declaration == null
				? null : declaration.getOutputTax())
				.subtract(safe(declaration == null
						? null : declaration.getInputTax()))
				.setScale(0, RoundingMode.HALF_UP)
				.max(BigDecimal.ZERO);
		return payable.subtract(safe(paidAmount))
				.max(BigDecimal.ZERO)
				.setScale(0, RoundingMode.HALF_UP);
	}

	static boolean isWithinRemaining(BigDecimal amount,
			BigDecimal remaining) {
		return amount != null && remaining != null
				&& amount.signum() > 0
				&& amount.compareTo(remaining) <= 0;
	}

	private static BigDecimal safe(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}
}
