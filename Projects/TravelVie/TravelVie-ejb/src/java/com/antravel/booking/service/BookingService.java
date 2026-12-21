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
import com.antravel.entity.CancelPolicy;
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.time.LocalDate;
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
	 * Kiểm tra tour có đơn giữ chỗ, chờ xử lý hoặc đã xác nhận hay không.
	 * @param tourId Mã tour
	 * @return true nếu có ít nhất một đơn còn hiệu lực
	 */
	boolean hasActiveBookingsForTour(Integer tourId);

	/**
	 * Đặt tour và giữ chỗ theo chuyến đã chọn, khóa dòng chuyến chống bán lố.
	 * @author Project Team
	 * @param source Nguồn tạo đơn
	 * @param customerId Mã khách hàng
	 * @param createdBy Mã người tạo đơn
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
	Booking createBooking(BookingSource source, Integer customerId,
			Integer createdBy,
			Integer departureId, int adultCount, int childCount,
			String contactName, String contactPhone, String contactEmail,
			Integer insuranceId, List<Passenger> passengerList);

	/**
	 * Đặt tour có xác thực chuyến thuộc đúng tour đang hiển thị.
	 * @param source Nguồn tạo đơn
	 * @param customerId Mã khách hàng
	 * @param createdBy Mã người tạo đơn
	 * @param tourId Mã tour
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
	Booking createBooking(BookingSource source, Integer customerId,
			Integer createdBy,
			Integer tourId, Integer departureId, int adultCount, int childCount,
			String contactName, String contactPhone, String contactEmail,
			Integer insuranceId, List<Passenger> passengerList);

	List<BookingView.DepartureOption> findOperatorBookableDepartures(
			Integer operatorId);

	List<BookingView.InsuranceOption> findOperatorInsuranceOptions(
			Integer departureId, List<Passenger> passengerList,
			Integer operatorId);

	BookingView.Quote calculateOperatorBookingQuote(Integer departureId,
			int adultCount, int childCount, Integer insuranceId,
			List<Passenger> passengerList, Integer operatorId);

	void validateOperatorBookingDetails(Integer departureId, int adultCount,
			int childCount, String contactName, String contactPhone,
			String contactEmail, List<Passenger> passengerList,
			Integer operatorId);

	List<CancelPolicy> findOperatorBookingPolicies(Integer departureId,
			Integer operatorId);

	List<BookingView.GuestSuggestion> findRecentOperatorGuests(
			String searchText, Integer operatorId);

	List<Passenger> findPreviousOperatorPassengers(String contactPhone,
			Integer operatorId);

	BookingView.OperatorReceipt findOperatorReceipt(Integer bookingId,
			Integer operatorId);

	/**
	 * Các chuyến GROUP của tour đã duyệt, kèm số chỗ và trạng thái có thể đặt.
	 * @param tourId Mã tour
	 * @param customerId Mã khách hàng đang đăng nhập
	 * @return Các chuyến có lịch khởi hành trong tương lai
	 */
	List<BookingView.DepartureOption> findBookableDepartures(Integer tourId,
			Integer customerId);

	/**
	 * Tóm tắt liên hệ của khách hàng đang đăng nhập.
	 * @param customerId Mã khách hàng
	 * @return Thông tin liên hệ
	 */
	BookingView.CustomerInfo findBookingCustomer(Integer customerId);

	/**
	 * Danh sách gói bảo hiểm và lý do không áp dụng cho đoàn.
	 * @param departureId Mã chuyến
	 * @param passengerList Hành khách
	 * @param customerId Mã khách hàng
	 * @return Danh sách lựa chọn bảo hiểm
	 */
	List<BookingView.InsuranceOption> findInsuranceOptions(
			Integer departureId, List<Passenger> passengerList,
			Integer customerId);

	/**
	 * Tính tạm tính ở máy chủ để cập nhật bảng tóm tắt.
	 * @param departureId Mã chuyến
	 * @param adultCount Số người lớn
	 * @param childCount Số trẻ em
	 * @param insuranceId Mã gói bảo hiểm, null nếu không mua
	 * @param passengerList Hành khách
	 * @param customerId Mã khách hàng
	 * @return Báo giá
	 */
	BookingView.Quote calculateBookingQuote(Integer departureId,
			int adultCount, int childCount, Integer insuranceId,
			List<Passenger> passengerList, Integer customerId);

	/**
	 * Kiểm tra dữ liệu trước khi chuyển khỏi bước hành khách.
	 * @param tourId Mã tour
	 * @param departureId Mã chuyến
	 * @param adultCount Số người lớn
	 * @param childCount Số trẻ em
	 * @param contactName Tên liên hệ
	 * @param contactPhone Số điện thoại liên hệ
	 * @param contactEmail Email liên hệ
	 * @param passengerList Hành khách
	 * @param customerId Mã khách hàng
	 */
	void validateBookingDetails(Integer tourId, Integer departureId,
			int adultCount, int childCount, String contactName,
			String contactPhone, String contactEmail,
			List<Passenger> passengerList, Integer customerId);

	/**
	 * Chính sách hủy của tour; nếu không có thì dùng chính sách mặc định.
	 * @param tourId Mã tour
	 * @param customerId Mã khách hàng
	 * @return Danh sách mốc hoàn tiền
	 */
	List<CancelPolicy> findBookingPolicies(Integer tourId,
			Integer customerId);

	/**
	 * Đọc đơn của chính khách để hiển thị thông tin sau khi giữ chỗ.
	 * @param bookingId Mã đơn
	 * @param customerId Mã khách hàng
	 * @return Đơn đặt tour
	 */
	Booking findCustomerBooking(Integer bookingId, Integer customerId);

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

	void changePriority(Integer bookingId, int priority, Integer operatorId);

	List<BookingView.PendingBookingRow> findPendingQueue(Integer operatorId);

	long countPendingQueue(Integer operatorId);

	List<BookingView.BatchConfirmResult> confirmPendingBatch(
			List<Integer> bookingIds, Integer operatorId);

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

	BookingView.RefundPreview previewRefund(Integer bookingId,
			Integer customerId);

	void cancelBooking(Integer bookingId, Integer userId, String reason,
			BigDecimal previewedRefundAmount, boolean understood);

	/**
	 * Hủy mọi đơn khi chuyến bị hủy
	 * @author Project Team
	 * @param departureId Mã chuyến
	 */
	void cancelByDeparture(Integer departureId);

	/**
	 * Hủy hàng loạt đơn do chuyến bị hủy.
	 * @param departureId Mã chuyến
	 * @param reason Lý do hủy chuyến
	 * @param actorId Người thực hiện hủy chuyến
	 * @return Kết quả tổng hợp
	 */
	DepartureCancellationResult cancelByDeparture(Integer departureId,
			String reason, Integer actorId);

	/**
	 * Tương thích với các caller cũ; kết quả là số đơn vừa hết hạn.
	 * @author Project Team
	 * @return Giá trị số
	 */
	int expireHolds();

	/**
	 * Hết hạn các đơn giữ chỗ đã quá hạn và gửi nhắc sắp hết hạn.
	 * Mỗi đơn được xử lý trong transaction riêng.
	 * @return Thống kê của lần chạy
	 */
	BookingExpiryResult expireOverdueHoldings();

	/**
	 * Lịch sử đặt tour của khách
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @return Danh sách Booking
	 */
	List<Booking> findByCustomer(Integer customerId);

	List<BookingView.CustomerHistoryRow> findByCustomer(
			Integer customerId, String status, LocalDate fromDate,
			LocalDate toDate, String searchText, int first, int pageSize);

	long countByCustomer(Integer customerId, String status,
			LocalDate fromDate, LocalDate toDate, String searchText);

	BookingView.CustomerBookingDetail getDetail(Integer bookingId,
			Integer customerId);

	List<BookingView.DepartureOption> findOperatorDepartureSuggestions(
			String searchText, Integer operatorId);

	BookingView.DepartureSummary findOperatorDepartureSummary(
			Integer departureId, Integer operatorId);

	/**
	 * Tóm tắt chỗ của chuyến thuộc tour do người tạo sở hữu.
	 * @param departureId Mã chuyến
	 * @param creatorId Mã người tạo tour
	 * @return Tóm tắt chuyến và số chỗ
	 */
	BookingView.DepartureSummary findTourCreatorDepartureSummary(
			Integer departureId, Integer creatorId);

	/**
	 * Số chỗ còn để module chuyến khởi hành xác thực sức chứa.
	 * @param departureId Mã chuyến
	 * @return Số chỗ còn
	 */
	int countFreeSeatsForDeparture(Integer departureId);

	List<BookingView.DepartureBookingRow> findByDeparture(
			Integer departureId, String status, String searchText,
			int first, int pageSize, String sortField, boolean ascending,
			Integer operatorId);

	long countByDeparture(Integer departureId, String status,
			String searchText, Integer operatorId);

	List<BookingView.PassengerExportRow> findDeparturePassengerExport(
			Integer departureId, String status, String searchText,
			Integer operatorId);

	BookingView.DepartureBookingDetail findDepartureBookingDetail(
			Integer bookingId, Integer departureId, Integer operatorId);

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
