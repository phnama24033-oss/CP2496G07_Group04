package com.antravel.finance.service;

import com.antravel.entity.TaxDeclaration;
import java.math.BigDecimal;

public final class TaxPaymentRulesTest {

	private TaxPaymentRulesTest() {
	}

	public static void main(String[] args) {
		TaxDeclaration declaration = new TaxDeclaration();
		declaration.setOutputTax(new BigDecimal("125000"));
		declaration.setInputTax(new BigDecimal("25000"));
		assertEqual(new BigDecimal("60000"),
				TaxPaymentRules.remainingToPay(
						declaration, new BigDecimal("40000")));
		assertEqual(BigDecimal.ZERO,
				TaxPaymentRules.remainingToPay(
						declaration, new BigDecimal("110000")));

		declaration.setOutputTax(new BigDecimal("10000"));
		declaration.setInputTax(new BigDecimal("12000"));
		assertEqual(BigDecimal.ZERO,
				TaxPaymentRules.remainingToPay(declaration, BigDecimal.ZERO));

		BigDecimal remaining = new BigDecimal("50000");
		assertTrue(TaxPaymentRules.isWithinRemaining(
				new BigDecimal("50000"), remaining));
		assertFalse(TaxPaymentRules.isWithinRemaining(
				new BigDecimal("50001"), remaining));
		assertFalse(TaxPaymentRules.isWithinRemaining(
				BigDecimal.ZERO, remaining));
		assertEqual(new BigDecimal("1"),
				TaxPaymentRules.normalizeAmount(
						new BigDecimal("0.6")));
		System.out.println("TaxPaymentRulesTest PASS");
	}

	private static void assertEqual(BigDecimal expected,
			BigDecimal actual) {
		if (expected.compareTo(actual) != 0) {
			throw new AssertionError("Kỳ vọng " + expected
					+ ", thực tế " + actual);
		}
	}

	private static void assertTrue(boolean value) {
		if (!value) {
			throw new AssertionError("Kỳ vọng true");
		}
	}

	private static void assertFalse(boolean value) {
		if (value) {
			throw new AssertionError("Kỳ vọng false");
		}
	}
}
