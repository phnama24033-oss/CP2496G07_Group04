//--------------------------- MAIN ---------------------------//
//  Filename	:	DepartureService.java
//  Purpose		:	Chuyến khởi hành
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.entity.Departure;
import com.antravel.entity.Tour;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Chuyến khởi hành. Module: tour. Được gọi bởi: Module booking
 * (countFreeSeats), support.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface DepartureService {

	/**
	 * Tạo chuyến, số chỗ mặc định theo số ghế của xe
	 * @author Project Team
	 * @param departure Thông tin chuyến
	 * @param creatorId Mã người tạo tour
	 * @return Departure tương ứng
	 */
	Departure createDeparture(Departure departure, Integer creatorId);

	/**
	 * Lịch các chuyến của tour
	 * @author Project Team
	 * @param tourId Mã tour
	 * @return Danh sách Departure
	 */
	List<Departure> findDepartures(Integer tourId);

	/**
	 * Chi tiết một chuyến
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @return Departure tương ứng
	 */
	Departure findDeparture(Integer departureId);

	/**
	 * Số chỗ còn lại
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @return Giá trị số
	 */
	int countFreeSeats(Integer departureId);

	/**
	 * Hủy chuyến và báo cho khách đã đặt
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param creatorId Mã người tạo tour
	 * @param reason Lý do
	 */
	void cancelDeparture(Integer departureId, Integer creatorId, String reason);

	/**
	 * Tour đang chạy của khách (chỉ đơn đã xác nhận)
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @return Danh sách Departure
	 */
	List<Departure> findRunningTrips(Integer customerId);

	/**
	 * Các chuyến sắp khởi hành hoặc đang chạy khách đã xác nhận đặt.
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @return Danh sách chuyến được phép chia sẻ
	 */
	List<Departure> findConfirmedDepartures(Integer customerId);
}
