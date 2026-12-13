//--------------------------- MAIN ---------------------------//
//  Filename	:	FamilyService.java
//  Purpose		:	Đăng ký và xử lý tour gia đình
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

import com.antravel.entity.Booking;
import com.antravel.entity.TourDay;
import com.antravel.entity.TourStop;
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Đăng ký và xử lý tour gia đình. Module: tour. Được gọi bởi: Controller của
 * Nam.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface FamilyService {

	/**
	 * Khách gửi yêu cầu kèm lịch trình tự chọn
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @param startDate Ngày đi
	 * @param adultCount Số người lớn
	 * @param childCount Số trẻ em
	 * @param contactName Tên người liên hệ
	 * @param contactPhone Số điện thoại liên hệ
	 * @param contactEmail Email liên hệ
	 * @param dayList Danh sách ngày
	 * @param stopList Danh sách điểm dừng
	 * @return Booking tương ứng
	 */
	Booking submitRequest(Integer customerId, LocalDate startDate,
			int adultCount, int childCount, String contactName,
			String contactPhone, String contactEmail, List<TourDay> dayList,
			List<TourStop> stopList);

	/**
	 * Yêu cầu chờ người tạo tour xử lý
	 * @author Project Team
	 * @param creatorId Mã người tạo tour
	 * @return Danh sách Booking
	 */
	List<Booking> findRequests(Integer creatorId);

	/**
	 * Người tạo tour nhận xử lý yêu cầu
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param creatorId Mã người tạo tour
	 */
	void takeRequest(Integer bookingId, Integer creatorId);

	/**
	 * Điều chỉnh lịch trình khách gửi lên
	 * @author Project Team
	 * @param tourId Mã tour
	 * @param dayList Danh sách ngày
	 * @param stopList Danh sách điểm dừng
	 */
	void adjustItinerary(Integer tourId, List<TourDay> dayList,
			List<TourStop> stopList);

	/**
	 * Báo giá cho khách
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param adultPrice Giá người lớn
	 * @param childRate Tỷ lệ giá trẻ em (%)
	 */
	void sendQuote(Integer bookingId, BigDecimal adultPrice,
			BigDecimal childRate);

	/**
	 * Xác nhận, chuyến riêng bắt đầu có hiệu lực
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param creatorId Mã người tạo tour
	 */
	void confirmRequest(Integer bookingId, Integer creatorId);

	/**
	 * Từ chối kèm lý do
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param creatorId Mã người tạo tour
	 * @param reason Lý do
	 */
	void rejectRequest(Integer bookingId, Integer creatorId, String reason);
}
