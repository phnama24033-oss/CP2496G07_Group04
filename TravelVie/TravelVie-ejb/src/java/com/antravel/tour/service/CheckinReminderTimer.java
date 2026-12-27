//--------------------------- MAIN ---------------------------//
//  Filename	:	CheckinReminderTimer.java
//  Purpose		:	Định kỳ nhắc hướng dẫn viên quá giờ chưa check-in
//  Create date	:	27/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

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

/**
 * Quét các chuyến đang chạy mỗi năm phút để nhắc điểm dừng quá giờ.
 * @author Project Team
 */
@Singleton
@Startup
public class CheckinReminderTimer {

	private static final Logger LOGGER =
			Logger.getLogger(CheckinReminderTimer.class.getName());
	private static final AtomicBoolean RUNNING = new AtomicBoolean();

	@EJB
	private CheckinReminderWorker worker;

	@EJB
	private TripEventPublisher tripEventPublisher;

	@Schedule(minute = "*/5", hour = "*", persistent = false)
	@Lock(LockType.READ)
	@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
	public void runScheduledReminder() {
		if (!RUNNING.compareAndSet(false, true)) {
			LOGGER.warning(
					"Tác vụ nhắc check-in đang chạy; bỏ qua lần kích hoạt này.");
			return;
		}
		try {
			int sent = 0;
			int errors = 0;
			for (Integer departureId : worker.findRunningIds()) {
				try {
					// Giao dịch của worker đã lưu xong khi hàm trả về
					List<TripEvent> events = worker.remind(departureId);
					events.forEach(tripEventPublisher::dispatch);
					sent += events.size();
				} catch (RuntimeException e) {
					errors++;
					LOGGER.log(Level.WARNING, "Không nhắc được check-in của "
							+ "chuyến " + departureId, e);
				}
			}
			if (sent + errors > 0) {
				LOGGER.info("CheckinReminderTimer: sent=" + sent
						+ ", errors=" + errors + ".");
			}
		} catch (RuntimeException e) {
			LOGGER.log(Level.SEVERE,
					"Không thể hoàn tất lần chạy tác vụ nhắc check-in.", e);
		} finally {
			RUNNING.set(false);
		}
	}
}
