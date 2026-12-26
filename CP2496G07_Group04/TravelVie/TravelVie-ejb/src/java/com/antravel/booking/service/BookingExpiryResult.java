package com.antravel.booking.service;

import java.io.Serializable;

/**
 * Thống kê một lần quét hết hạn giữ chỗ.
 */
public final class BookingExpiryResult implements Serializable {

	private static final long serialVersionUID = 1L;

	private final int expiredCount;
	private final int skippedPendingCount;
	private final int skippedCount;
	private final int errorCount;
	private final int reminderCount;

	public BookingExpiryResult(int expiredCount, int skippedPendingCount,
			int skippedCount, int errorCount, int reminderCount) {
		this.expiredCount = expiredCount;
		this.skippedPendingCount = skippedPendingCount;
		this.skippedCount = skippedCount;
		this.errorCount = errorCount;
		this.reminderCount = reminderCount;
	}

	public int getExpiredCount() {
		return expiredCount;
	}

	public int getSkippedPendingCount() {
		return skippedPendingCount;
	}

	public int getSkippedCount() {
		return skippedCount;
	}

	public int getErrorCount() {
		return errorCount;
	}

	public int getReminderCount() {
		return reminderCount;
	}

	public String getManualRunMessage() {
		return "Đã xử lý " + expiredCount + " đơn hết hạn, bỏ qua "
				+ skippedPendingCount + " đơn đang chờ giao dịch, "
				+ errorCount + " đơn lỗi.";
	}
}
