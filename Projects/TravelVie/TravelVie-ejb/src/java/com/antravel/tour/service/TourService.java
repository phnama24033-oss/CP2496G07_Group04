//--------------------------- MAIN ---------------------------//
//  Filename	:	TourService.java
//  Purpose		:	Quản lý tour, duyệt tour, chính sách hủy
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

import com.antravel.entity.CancelPolicy;
import com.antravel.entity.Tour;
import com.antravel.entity.TourDay;
import com.antravel.entity.TourStop;
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.util.List;

/**
 * Quản lý tour, duyệt tour, chính sách hủy. Module: tour. Được gọi bởi: Module
 * booking (findPolicies), Admin.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface TourService {

	/**
	 * Người tạo tour lưu nháp tour ghép cùng lịch trình
	 * @author Project Team
	 * @param tour Thông tin tour
	 * @param dayList Danh sách ngày
	 * @param stopList Danh sách điểm dừng
	 * @param policyList Danh sách mốc hủy
	 * @return Tour tương ứng
	 */
	Tour saveTour(Tour tour, List<TourDay> dayList, List<TourStop> stopList,
			List<CancelPolicy> policyList);

	/**
	 * Gửi duyệt, chuyển từ Nháp sang Chờ duyệt
	 * @author Project Team
	 * @param tourId Mã tour
	 * @param creatorId Mã người tạo tour
	 */
	void submitTour(Integer tourId, Integer creatorId);

	/**
	 * Quản trị viên duyệt hoặc từ chối kèm lý do
	 * @author Project Team
	 * @param tourId Mã tour
	 * @param adminId Mã quản trị viên
	 * @param approved true nếu đồng ý
	 * @param reason Lý do
	 */
	void reviewTour(Integer tourId, Integer adminId, boolean approved,
			String reason);

	/**
	 * Tạm dừng tour vi phạm
	 * @author Project Team
	 * @param tourId Mã tour
	 * @param adminId Mã quản trị viên
	 * @param reason Lý do
	 */
	void suspendTour(Integer tourId, Integer adminId, String reason);

	/**
	 * Xin tạm dừng hoặc xóa tour đã có người đặt
	 * @author Project Team
	 * @param tourId Mã tour
	 * @param creatorId Mã người tạo tour
	 * @param action PAUSE hoặc DELETE
	 */
	void requestChange(Integer tourId, Integer creatorId, String action);

	/**
	 * Quản trị viên đồng ý hoặc từ chối yêu cầu thay đổi
	 * @author Project Team
	 * @param tourId Mã tour
	 * @param adminId Mã quản trị viên
	 * @param approved true nếu đồng ý
	 */
	void decideChange(Integer tourId, Integer adminId, boolean approved);

	/**
	 * Khách tìm và lọc tour
	 * @author Project Team
	 * @param tourType Loại tour
	 * @param categoryId Mã danh mục
	 * @param province Tỉnh thành
	 * @param maxPrice Giá tối đa
	 * @param keyword Từ khóa
	 * @return Danh sách Tour
	 */
	List<Tour> findTours(String tourType, Integer categoryId, String province,
			BigDecimal maxPrice, String keyword);

	/**
	 * Tour của một người tạo tour
	 * @author Project Team
	 * @param creatorId Mã người tạo tour
	 * @return Danh sách Tour
	 */
	List<Tour> findToursOf(Integer creatorId);

	/**
	 * Chi tiết một tour
	 * @author Project Team
	 * @param tourId Mã tour
	 * @return Tour tương ứng
	 */
	Tour findTour(Integer tourId);

	/**
	 * Hành trình từng ngày
	 * @author Project Team
	 * @param tourId Mã tour
	 * @return Danh sách TourDay
	 */
	List<TourDay> findDays(Integer tourId);

	/**
	 * Các điểm dừng của tour
	 * @author Project Team
	 * @param tourId Mã tour
	 * @return Danh sách TourStop
	 */
	List<TourStop> findStops(Integer tourId);

	/**
	 * Chính sách hủy riêng, nếu không có thì chính sách mặc định
	 * @author Project Team
	 * @param tourId Mã tour
	 * @return Danh sách CancelPolicy
	 */
	List<CancelPolicy> findPolicies(Integer tourId);

	/**
	 * Kế toán cấu hình chính sách hoàn hủy
	 * @author Project Team
	 * @param policy Chính sách hủy
	 * @return CancelPolicy tương ứng
	 */
	CancelPolicy savePolicy(CancelPolicy policy);

	/**
	 * Xóa một mốc chính sách hủy
	 * @author Project Team
	 * @param policyId Mã chính sách
	 */
	void deletePolicy(Integer policyId);
}
