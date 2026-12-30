//--------------------------- MAIN ---------------------------//
//  Filename	:	DepartureCompletionTimer.java
//  Purpose		:	Tự hoàn tất chuyến quá giờ kết thúc dự kiến
//  Author		:	Project Team
//--------------------------- EDIT ---------------------------//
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
 * Mỗi năm phút kiểm tra chuyến RUNNING quá endAt ít nhất 30 phút.
 */
@Singleton
@Startup
public class DepartureCompletionTimer {

	private static final Logger LOGGER =
			Logger.getLogger(DepartureCompletionTimer.class.getName());
	private static final AtomicBoolean RUNNING = new AtomicBoolean();

	@EJB
	private DepartureStateWorker departureStateWorker;

	@Schedule(minute = "*/5", hour = "*", persistent = false)
	@Lock(LockType.READ)
	@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
	public void completeExpiredDepartures() {
		if (!RUNNING.compareAndSet(false, true)) {
			LOGGER.warning(
					"Tác vụ tự hoàn tất chuyến đang chạy; bỏ qua lần kích hoạt này.");
			return;
		}
		try {
			List<Integer> departureIds =
					departureStateWorker.findExpiredRunningIds();
			int completed = 0;
			int errors = 0;
			for (Integer departureId : departureIds) {
				try {
					if (departureStateWorker
							.finishExpiredRunningDeparture(departureId)) {
						completed++;
					}
				} catch (RuntimeException e) {
					errors++;
					LOGGER.log(Level.WARNING,
							"Không thể tự hoàn tất chuyến "
							+ departureId + ".", e);
				}
			}
			if (completed > 0 || errors > 0) {
				LOGGER.info("DepartureCompletionTimer: completed="
						+ completed + ", errors=" + errors + ".");
			}
		} catch (RuntimeException e) {
			LOGGER.log(Level.SEVERE,
					"Không thể hoàn tất lần chạy tự hoàn tất chuyến.", e);
		} finally {
			RUNNING.set(false);
		}
	}
}
