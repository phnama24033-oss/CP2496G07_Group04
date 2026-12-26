package com.antravel.booking.service;

import jakarta.ejb.EJB;
import jakarta.ejb.Lock;
import jakarta.ejb.LockType;
import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Tự quét giữ chỗ hết hạn và nhắc khách mỗi năm phút.
 */
@Singleton
@Startup
public class BookingExpiryTimer {

	private static final Logger LOGGER =
			Logger.getLogger(BookingExpiryTimer.class.getName());
	private static final AtomicBoolean RUNNING = new AtomicBoolean();

	@EJB
	private BookingService bookingService;

	@Schedule(minute = "*/5", hour = "*", persistent = false)
	@Lock(LockType.READ)
	@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
	public void runScheduledExpiry() {
		if (!RUNNING.compareAndSet(false, true)) {
			LOGGER.warning(
					"Tác vụ hết hạn đang chạy; bỏ qua lần kích hoạt này.");
			return;
		}
		try {
			BookingExpiryResult result =
					bookingService.expireOverdueHoldings();
			LOGGER.info("BookingExpiryTimer: expired="
					+ result.getExpiredCount() + ", skipped="
					+ result.getSkippedCount() + ", pendingGrace="
					+ result.getSkippedPendingCount() + ", reminders="
					+ result.getReminderCount() + ", errors="
					+ result.getErrorCount() + ".");
		} catch (RuntimeException e) {
			LOGGER.log(Level.SEVERE,
					"Không thể hoàn tất lần chạy tác vụ hết hạn giữ chỗ.", e);
		} finally {
			RUNNING.set(false);
		}
	}
}
