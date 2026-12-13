//--------------------------- MAIN ---------------------------//
//  Filename	:	BookingService.java
//  Purpose		:	Đặt tour, xác nhận, hủy, giữ chỗ
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.booking.service;

import com.antravel.entity.Booking;
import com.antravel.entity.DmInsurance;
import com.antravel.entity.Passenger;
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.util.List;

/**
 * Đặt tour, xác nhận, hủy, giữ chỗ. Module: booking. Được gọi bởi: Module tour,
 * support, finance.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface BookingService {

	/**
	 * Đặt tour và giữ chỗ (điều hành đặt hộ giữ 24 giờ), khóa dòng chuyến chống
	 * bán lố
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @param createdBy createdBy
	 * @param departureId Mã chuyến
	 * @param adultCount Số người lớn
	 * @param childCount Số trẻ em
	 * @param contactName Tên người liên hệ
	 * @param contactPhone Số điện thoại liên hệ
	 * @param contactEmail Email liên hệ
	 * @param insuranceId Mã gói bảo hiểm
	 * @param passengerList Danh sách hành khách
	 * @return Booking tương ứng
	 */
	Booking createBooking(Integer customerId, Integer createdBy,
			Integer departureId, int adultCount, int childCount,
			String contactName, String contactPhone, String contactEmail,
			Integer insuranceId, List<Passenger> passengerList);

	/**
	 * Tạo đơn yêu cầu cho tour gia đình
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @param departureId Mã chuyến
	 * @param adultCount Số người lớn
	 * @param childCount Số trẻ em
	 * @param contactName Tên người liên hệ
	 * @param contactPhone Số điện thoại liên hệ
	 * @param contactEmail Email liên hệ
	 * @return Booking tương ứng
	 */
	Booking createRequest(Integer customerId, Integer departureId,
			int adultCount, int childCount, String contactName,
			String contactPhone, String contactEmail);

	/**
	 * Ghi giá báo cho đơn tour gia đình
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param totalAmount Tổng tiền
	 */
	void applyQuote(Integer bookingId, BigDecimal totalAmount);

	/**
	 * Chuyển đơn sang giữ chỗ chờ thanh toán
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 */
	void openForPayment(Integer bookingId);

	/**
	 * Xác nhận đơn, tạo hợp đồng, gửi thông tin chuyến
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param staffId Mã nhân viên
	 */
	void confirmBooking(Integer bookingId, Integer staffId);

	/**
	 * Từ chối đơn kèm lý do
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param staffId Mã nhân viên
	 * @param reason Lý do
	 */
	void rejectBooking(Integer bookingId, Integer staffId, String reason);

	/**
	 * Chỉnh mức ưu tiên từ 1 đến 5
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param priority Mức ưu tiên 1 đến 5
	 */
	void changePriority(Integer bookingId, int priority);

	/**
	 * Gửi lại yêu cầu xác nhận sau 2 ngày
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param customerId Mã khách hàng
	 */
	void resendRequest(Integer bookingId, Integer customerId);

	/**
	 * Tiền hoàn dự kiến theo chính sách hủy
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @return Số tiền
	 */
	BigDecimal estimateRefund(Integer bookingId);

	/**
	 * Hủy đơn
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param userId Mã người dùng
	 * @param reason Lý do
	 */
	void cancelBooking(Integer bookingId, Integer userId, String reason);

	/**
	 * Hủy mọi đơn khi chuyến bị hủy
	 * @author Project Team
	 * @param departureId Mã chuyến
	 */
	void cancelByDeparture(Integer departureId);

	/**
	 * Hết hạn giữ chỗ chưa thanh toán (chạy theo giờ)
	 * @author Project Team
	 * @return Giá trị số
	 */
	int expireHolds();

	/**
	 * Lịch sử đặt tour của khách
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @return Danh sách Booking
	 */
	List<Booking> findByCustomer(Integer customerId);

	/**
	 * Đặt chỗ theo chuyến
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @return Danh sách Booking
	 */
	List<Booking> findByDeparture(Integer departureId);

	/**
	 * Chi tiết một đơn
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @return Booking tương ứng
	 */
	Booking findBooking(Integer bookingId);

	/**
	 * Danh sách khách của chuyến (đơn đã xác nhận)
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @return Danh sách Passenger
	 */
	List<Passenger> findPassengers(Integer departureId);

	/**
	 * Mã khách của chuyến, dùng để gửi thông báo
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @return Danh sách Integer
	 */
	List<Integer> findCustomerIds(Integer departureId);

	/**
	 * Khách có đơn đã xác nhận ở chuyến này không
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @param departureId Mã chuyến
	 * @return true nếu đúng
	 */
	boolean hasConfirmedBooking(Integer customerId, Integer departureId);

	/**
	 * Gói bảo hiểm của khách, hiện khi có SOS y tế
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @param departureId Mã chuyến
	 * @return DmInsurance tương ứng
	 */
	DmInsurance findInsurance(Integer customerId, Integer departureId);
}
