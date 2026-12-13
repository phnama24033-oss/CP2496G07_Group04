//--------------------------- MAIN ---------------------------//
//  Filename	:	FieldService.java
//  Purpose		:	Thực hiện tour tại hiện trường và theo dõi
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
import com.antravel.entity.StopCheckin;
import com.antravel.entity.TripLocation;
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Thực hiện tour tại hiện trường và theo dõi. Module: tour. Được gọi bởi:
 * Controller của Nam.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface FieldService {

	/**
	 * Bắt đầu tour, báo cho khách
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên
	 */
	void startTour(Integer departureId, Integer guideId);

	/**
	 * Gửi GPS định kỳ
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên
	 * @param latitude Vĩ độ
	 * @param longitude Kinh độ
	 */
	void recordLocation(Integer departureId, Integer guideId,
			BigDecimal latitude, BigDecimal longitude);

	/**
	 * Check-in điểm dừng, tính độ trễ (trên 10 phút là Trễ)
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param stopId Mã điểm dừng
	 * @param guideId Mã hướng dẫn viên
	 * @param latitude Vĩ độ
	 * @param longitude Kinh độ
	 * @param note Ghi chú
	 * @return StopCheckin tương ứng
	 */
	StopCheckin checkIn(Integer departureId, Integer stopId, Integer guideId,
			BigDecimal latitude, BigDecimal longitude, String note);

	/**
	 * Báo trễ hoặc đổi lịch
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên
	 * @param noticeType Loại thông báo
	 * @param content Nội dung
	 */
	void reportChange(Integer departureId, Integer guideId, String noticeType,
			String content);

	/**
	 * Điểm danh khách
	 * @author Project Team
	 * @param passengerId Mã hành khách
	 * @param stopId Mã điểm dừng
	 * @param present true nếu có mặt
	 */
	void markAttendance(Integer passengerId, Integer stopId, boolean present);

	/**
	 * Kết thúc tour, nhắc khách đánh giá
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên
	 */
	void finishTour(Integer departureId, Integer guideId);

	/**
	 * Tiến độ các điểm dừng
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @return Danh sách StopCheckin
	 */
	List<StopCheckin> findCheckins(Integer departureId);

	/**
	 * Đường đã đi của đoàn
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @return Danh sách TripLocation
	 */
	List<TripLocation> findTrack(Integer departureId);

	/**
	 * Dashboard các chuyến đang chạy
	 * @author Project Team
	 * @param creatorId Mã người tạo tour
	 * @return Danh sách Departure
	 */
	List<Departure> findRunning(Integer creatorId);

	/**
	 * Dữ liệu báo cáo độ trễ
	 * @author Project Team
	 * @param fromTime Từ thời điểm
	 * @param toTime Đến thời điểm
	 * @return Danh sách dòng dữ liệu
	 */
	List<Object[]> findDelayReport(LocalDateTime fromTime,
			LocalDateTime toTime);
}
