package com.antravel.common;

/**
 * Các hằng số nghiệp vụ có thể thay đổi theo quy định vận hành.
 */
public final class BusinessRules {

	public static final int HOLD_HOURS = 24;
	public static final int RESEND_AFTER_DAYS = 2;
	public static final int PENDING_GRACE_MINUTES = 30;
	public static final int OFFLINE_PENDING_HOURS = 24;
	public static final int UNRECONCILED_WARN_DAYS = 3;
	public static final int CHILD_MAX_AGE_EXCLUSIVE = 12;
	public static final int MAX_PASSENGERS_PER_BOOKING = 20;
	public static final int BOOKING_CLOSE_HOURS = 24;
	public static final int DEBT_DUE_DAYS = 30;
	public static final int PAYMENT_GATEWAY_TIMEOUT_MINUTES = 10;
	public static final int PAYMENT_CALLBACK_TOLERANCE_SECONDS = 600;
	public static final int BOOKING_EXPIRY_REMINDER_HOURS = 2;
	public static final String PAYMENT_METHOD_CASH = "CASH";
	public static final String PAYMENT_METHOD_BANK_TRANSFER =
			"BANK_TRANSFER";
	public static final String NOTICE_BOOKING_EXPIRED = "BOOKING_EXPIRED";
	public static final String NOTICE_BOOKING_EXPIRY_REMINDER =
			"BOOKING_EXPIRY_REMINDER";
	public static final String NOTICE_PAYMENT_RECONCILIATION =
			"PAYMENT_RECONCILIATION";
	public static final java.math.BigDecimal COMMISSION_RATE_PERCENT =
			new java.math.BigDecimal("10");

	private BusinessRules() {
	}
}
