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
import com.antravel.entity.DmVehicle;
import com.antravel.entity.Tour;
import jakarta.ejb.Local;
import java.time.LocalDateTime;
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
	 * Tạo chuyến và kiểm tra xe đủ chỗ cho số khách dự kiến.
	 * @param departure Thông tin chuyến
	 * @param creatorId Mã người tạo tour
	 * @param expectedGuestCount Số khách dự kiến dùng để xác nhận sức chứa
	 * @return Departure tương ứng
	 */
	Departure createDeparture(Departure departure, Integer creatorId,
			Integer expectedGuestCount);

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Dùng danh mục xe từ VehicleService;
	// module tour bổ sung kiểm tra lịch chuyến trước khi trả gợi ý.
	/**
	 * Gợi ý xe đang hoạt động, đủ chỗ và không trùng lịch; giữ thứ tự ưu tiên.
	 * @param startAt Thời gian bắt đầu chuyến
	 * @param endAt Thời gian kết thúc chuyến
	 * @param requiredSeats Số ghế tối thiểu cần có
	 * @return Các phương tiện phù hợp
	 */
	List<DmVehicle> findAvailableVehicles(LocalDateTime startAt,
			LocalDateTime endAt, Integer requiredSeats);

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
