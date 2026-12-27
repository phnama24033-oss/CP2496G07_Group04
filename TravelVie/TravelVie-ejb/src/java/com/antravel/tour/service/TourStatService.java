//--------------------------- MAIN ---------------------------//
//  Filename	:	TourStatService.java
//  Purpose		:	Số liệu thống kê của module tour
//  Create date	:	26/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import jakarta.ejb.Local;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Số liệu cho dashboard và biểu đồ của module tour. Mọi hàm nhận người xem
 * và tự giới hạn dữ liệu: Admin xem tất cả, người tạo tour xem tour của mình,
 * hướng dẫn viên xem chuyến của mình. Số câu truy vấn không phụ thuộc số
 * chuyến.
 * @author Project Team
 */
@Local
public interface TourStatService {

	/**
	 * Chuyến được phân công cho chính người xem, chuyến mới nhất trước.
	 * @author Project Team
	 * @param userId Mã hướng dẫn viên hoặc nhân viên
	 * @return Danh sách chuyến, không kèm số chỗ
	 */
	List<TripStat> findAssignedTrips(Integer userId);

	/**
	 * Chuyến kèm tên tour, sắp theo giờ khởi hành tăng dần.
	 * @author Project Team
	 * @param actorId Mã người tạo tour hoặc Admin
	 * @param filter Điều kiện lọc
	 * @return Danh sách chuyến, không kèm số chỗ
	 */
	List<TripStat> findTrips(Integer actorId, TourStatFilter filter);

	/**
	 * Chuyến kèm tên tour và số chỗ, sắp theo giờ khởi hành tăng dần.
	 * @author Project Team
	 * @param actorId Mã người tạo tour hoặc Admin
	 * @param filter Điều kiện lọc
	 * @return Danh sách chuyến kèm số chỗ
	 */
	List<TripStat> findTripSeats(Integer actorId, TourStatFilter filter);

	/**
	 * Các chuyến đang chạy, chuyến cần xử lý đứng trước.
	 * @author Project Team
	 * @param actorId Mã người tạo tour hoặc Admin
	 * @return Tình trạng từng chuyến
	 */
	List<RunningTripStat> findRunningTrips(Integer actorId);

	/**
	 * Số liệu trang tổng quan.
	 * @author Project Team
	 * @param actorId Mã người tạo tour hoặc Admin
	 * @param tourId Mã tour, null nếu lấy mọi tour được xem
	 * @param fromDate Từ ngày khởi hành
	 * @param toDate Đến ngày khởi hành
	 * @return Số liệu tổng quan
	 */
	TourOverview findOverview(Integer actorId, Integer tourId,
			LocalDate fromDate, LocalDate toDate);

	/**
	 * Lịch dẫn tour của các hướng dẫn viên trong một tháng, gồm cả người
	 * chưa có chuyến. Người tạo tour chỉ thấy chuyến thuộc tour của mình.
	 * @author Project Team
	 * @param actorId Mã người tạo tour hoặc Admin
	 * @param month Tháng cần xem
	 * @return Lịch từng hướng dẫn viên
	 */
	List<GuideWorkload> findGuideWorkload(Integer actorId, YearMonth month);
}
