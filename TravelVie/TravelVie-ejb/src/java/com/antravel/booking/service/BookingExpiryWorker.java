package com.antravel.booking.service;

import jakarta.ejb.Local;
import java.time.LocalDateTime;

/**
 * Các thao tác hết hạn và nhắc hạn, mỗi lời gọi chạy transaction riêng.
 */
@Local
public interface BookingExpiryWorker {

	enum ExpiryOutcome {
		EXPIRED,
		SKIPPED_PENDING,
		SKIPPED
	}

	ExpiryOutcome expireHolding(Integer bookingId, LocalDateTime now,
			Integer systemUserId);

	boolean sendExpiryReminder(Integer bookingId, LocalDateTime now,
			Integer systemUserId);
}
