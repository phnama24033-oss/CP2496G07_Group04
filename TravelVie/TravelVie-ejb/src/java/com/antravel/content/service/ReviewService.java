//--------------------------- MAIN ---------------------------//
//  Filename	:	ReviewService.java
//  Purpose		:	Đánh giá dịch vụ sau tour
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.content.service;

import com.antravel.entity.TourReview;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Đánh giá sau tour và sự kiện. Module: content. Được gọi bởi: Module tour
 * và module sự kiện khi hoàn thành.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface ReviewService {

	/**
	 * Khách đánh giá đơn đã hoàn thành, mỗi đơn một lần
	 * @author Project Team
	 * @param review Đánh giá
	 * @param customerId Mã khách hàng
	 * @return TourReview tương ứng
	 */
	TourReview submitReview(TourReview review, Integer customerId);

	/** Gửi đánh giá một lần cho sự kiện đã hoàn thành của khách đại diện. */
	TourReview submitEventReview(TourReview review, Integer eventId,
			Integer customerId);

	/** Tra đánh giá tour theo mã đơn; dùng để tương thích các báo cáo hiện có. */
	TourReview findByBookingId(Integer bookingId);

	/** Kiểm tra khách có thể gửi đánh giá sự kiện hay không. */
	boolean canReviewEvent(Integer eventId, Integer customerId);

	/** Kiểm tra khách đã đánh giá sự kiện hay chưa. */
	boolean hasEventReview(Integer eventId, Integer customerId);

	/**
	 * Nhắc khách đại diện đánh giá ngay sau khi sự kiện hoàn thành.
	 * @param eventId Mã sự kiện
	 * @param operatorId Điều hành phụ trách, dùng để kiểm tra quyền truy cập
	 */
	void remindEventReview(Integer eventId, Integer operatorId);

	/**
	 * Nhắc khách đánh giá khi tour kết thúc
	 * @author Project Team
	 * @param departureId Mã chuyến
	 */
	/**
	 * [LIÊN KẾT CHỨC NĂNG - LOAN] Được gọi khi FieldService kết thúc chuyến;
	 * việc tạo thông báo tuân theo feature flag đánh giá sau tour.
	 */
	void remindReviews(Integer departureId);

	/**
	 * Người tạo tour xem đánh giá
	 * @author Project Team
	 * @param creatorId Mã người tạo tour
	 * @return Danh sách TourReview
	 */
	List<TourReview> findByCreator(Integer creatorId);

	/**
	 * [LIÊN KẾT CHỨC NĂNG - LOAN] Đánh giá có ít nhất một tiêu chí 1-2 sao,
	 * chỉ dành cho Admin hoặc người tạo tour đang đăng nhập.
	 * @param managerId Mã người quản lý
	 * @return Danh sách đánh giá điểm thấp
	 */
	List<TourReview> findLowScoreReviews(Integer managerId);

	/**
	 * Danh sách đánh giá bị gắn cờ dành cho quản trị viên.
	 * @param adminId Mã quản trị viên
	 * @return Danh sách đánh giá cần rà soát
	 */
	List<TourReview> findFlaggedReviews(Integer adminId);

	/**
	 * Quản trị viên duyệt công khai hoặc ẩn một đánh giá đang bị gắn cờ.
	 * @param reviewId Mã đánh giá
	 * @param adminId Mã quản trị viên
	 * @param status Trạng thái VISIBLE hoặc HIDDEN
	 */
	void resolveFlaggedReview(Integer reviewId, Integer adminId,
			String status);

	/**
	 * Hướng dẫn viên xem đánh giá
	 * @author Project Team
	 * @param guideId Mã hướng dẫn viên
	 * @return Danh sách TourReview
	 */
	List<TourReview> findByGuide(Integer guideId);

	/**
	 * Người tạo tour phản hồi
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param creatorId Mã người tạo tour
	 * @param reply Nội dung phản hồi
	 */
	void replyReview(Integer bookingId, Integer creatorId, String reply);

	/**
	 * Ẩn đánh giá vi phạm
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @param creatorId Mã người tạo tour
	 * @param status Trạng thái
	 */
	void moderateReview(Integer bookingId, Integer creatorId, String status);
}
