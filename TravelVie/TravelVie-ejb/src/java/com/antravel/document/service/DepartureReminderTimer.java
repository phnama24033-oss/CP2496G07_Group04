package com.antravel.document.service;

import jakarta.ejb.EJB;
import jakarta.ejb.Lock;
import jakarta.ejb.LockType;
import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

// [LIÊN KẾT CHỨC NĂNG - LOAN] Quét đơn đặt chỗ đến hạn và gọi DocumentService
// để gửi email theo mẫu; không gửi mail trực tiếp từ tác vụ định kỳ.
@Singleton
@Startup
public class DepartureReminderTimer {

	private static final Logger LOGGER =
			Logger.getLogger(DepartureReminderTimer.class.getName());
	private static final AtomicBoolean RUNNING = new AtomicBoolean();

	@EJB
	private DocumentService documentService;

	@Schedule(minute = "*/5", hour = "*", persistent = false)
	@Lock(LockType.READ)
	@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
	public void sendScheduledReminders() {
		if (!RUNNING.compareAndSet(false, true)) {
			LOGGER.warning("Tác vụ nhắc khởi hành đang chạy; bỏ qua lần kích hoạt.");
			return;
		}
		try {
			List<Integer> bookingIds =
					documentService.findDepartureReminderBookingIds();
			for (Integer bookingId : bookingIds) {
				try {
					documentService.sendDepartureReminder(bookingId);
				} catch (RuntimeException e) {
					LOGGER.log(Level.SEVERE,
							"Không gửi được email nhắc khởi hành cho đơn #"
									+ bookingId + ".", e);
				}
			}
		} catch (RuntimeException e) {
			LOGGER.log(Level.SEVERE,
					"Không thể tìm các đơn đến hạn nhắc khởi hành.", e);
		} finally {
			RUNNING.set(false);
		}
	}
}
