//--------------------------- MAIN ---------------------------//
//  Filename	:	TripEventPublisher.java
//  Purpose		:	Phat su kien thoi gian thuc cua chuyen
//  Create date	:	23/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.booking.service.BookingService;
import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.Tour;
import jakarta.annotation.Resource;
import jakarta.ejb.EJB;
import jakarta.ejb.Lock;
import jakarta.ejb.LockType;
import jakarta.ejb.Singleton;
import jakarta.enterprise.concurrent.ManagedExecutorService;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.TransactionSynchronizationRegistry;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Cầu nối giữa nghiệp vụ chuyến và kênh WebSocket ở module WAR.
 * @author Project Team
 */
@Singleton
@Lock(LockType.READ)
public class TripEventPublisher extends AbstractService {

	private static final Logger LOGGER =
			Logger.getLogger(TripEventPublisher.class.getName());

	private final List<Consumer<TripEvent>> listeners =
			new CopyOnWriteArrayList<Consumer<TripEvent>>();

	@Resource
	private TransactionSynchronizationRegistry registry;

	@Resource
	private ManagedExecutorService executor;

	@EJB
	private BookingService bookingService;

	// Methods ---------------------------------------------------

	/**
	 * Đăng ký nơi nhận sự kiện.
	 * @param listener Hàm xử lý
	 */
	public void addListener(Consumer<TripEvent> listener) {
		listeners.add(listener);
	}

	/**
	 * Phát sự kiện khi giao dịch hiện tại lưu thành công; hủy nếu rollback.
	 * @param type Loại sự kiện, xem TripEvent
	 * @param departureId Mã chuyến
	 * @param title Tiêu đề, null nếu chỉ cần làm mới
	 * @param content Nội dung
	 */
	public void publishAfterCommit(String type, Integer departureId,
			String title, String content) {
		publishAfterCommit(new TripEvent(type, departureId, title, content,
				findAudience(departureId)));
	}

	/**
	 * Phát sự kiện đã chọn sẵn người nhận khi giao dịch lưu thành công.
	 * @param event Sự kiện
	 */
	public void publishAfterCommit(TripEvent event) {
		registry.registerInterposedSynchronization(new Synchronization() {
			@Override
			public void beforeCompletion() {
				// Chỉ quan tâm kết quả sau khi giao dịch kết thúc
			}

			@Override
			public void afterCompletion(int status) {
				if (status == Status.STATUS_COMMITTED) {
					dispatch(event);
				}
			}
		});
	}

	/**
	 * Phát ngay sự kiện cho dữ liệu đã được lưu ở giao dịch khác.
	 * @param event Sự kiện
	 */
	public void dispatch(TripEvent event) {
		executor.execute(() -> {
			for (Consumer<TripEvent> listener : listeners) {
				try {
					listener.accept(event);
				} catch (RuntimeException e) {
					LOGGER.log(Level.WARNING,
							"Không phát được sự kiện chuyến", e);
				}
			}
		});
	}

	/**
	 * Người được nhận sự kiện: khách đã xác nhận, người tạo tour và nhân sự
	 * được phân công.
	 * @param departureId Mã chuyến
	 * @return Tập mã người dùng
	 */
	public Set<Integer> findAudience(Integer departureId) {
		Set<Integer> userIds = new HashSet<Integer>(
				bookingService.findCustomerIds(departureId));
		userIds.addAll(em.createQuery("SELECT a.userId FROM TripAssignment a "
				+ "WHERE a.departureId = :departureId AND a.duty = :duty",
				Integer.class)
				.setParameter("departureId", departureId)
				.setParameter("duty", IConstants.DUTY_GUIDE)
				.getResultList());
		Departure departure = em.find(Departure.class, departureId);
		Tour tour = departure == null ? null
				: em.find(Tour.class, departure.getTourId());
		if (tour != null && tour.getCreatorId() != null) {
			userIds.add(tour.getCreatorId());
		}
		return userIds;
	}
}
