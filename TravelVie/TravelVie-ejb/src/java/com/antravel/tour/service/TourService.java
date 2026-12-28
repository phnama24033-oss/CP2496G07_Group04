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
	 * Chữ ký cũ không có mã người thực hiện; dùng overload có creatorId.
	 * @author Project Team
	 * @param tour Thông tin tour
	 * @param dayList Danh sách ngày
	 * @param stopList Danh sách điểm dừng
	 * @param policyList Danh sách mốc hủy
	 * @return Không trả về vì không thể xác thực người thực hiện
	 * @deprecated dùng {@link #saveTour(Integer, Tour, List, List, List)}
	 */
	@Deprecated
	Tour saveTour(Tour tour, List<TourDay> dayList, List<TourStop> stopList,
			List<CancelPolicy> policyList);

	/**
	 * Lưu tour khi đã xác định người thực hiện để service kiểm tra quyền sở hữu.
	 * @param creatorId Mã người đang thao tác
	 * @param tour Thông tin tour
	 * @param dayList Danh sách ngày
	 * @param stopList Danh sách điểm dừng
	 * @param policyList Danh sách mốc hủy
	 * @return Tour đã lưu
	 */
	Tour saveTour(Integer creatorId, Tour tour, List<TourDay> dayList,
			List<TourStop> stopList, List<CancelPolicy> policyList);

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
	 * Người tạo tour mở bán lại tour đang tạm dừng
	 * @author Project Team
	 * @param tourId Mã tour
	 * @param creatorId Mã người tạo tour
	 */
	void resumeTour(Integer tourId, Integer creatorId);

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
	 * Mọi tour của người tạo, gồm cả tour đã xóa mềm, để tiếp tục vận hành
	 * các chuyến đã mở trước đó
	 * @author Project Team
	 * @param creatorId Mã người tạo tour
	 * @return Danh sách Tour
	 */
	List<Tour> findToursForOperation(Integer creatorId);

	/**
	 * Tìm toàn bộ tour cho quản trị viên xem, gồm cả tour đã xóa mềm.
	 * @param adminId Mã quản trị viên
	 * @return Danh sách tour
	 */
	List<Tour> findAllToursForAdmin(Integer adminId);

	/**
	 * Chi tiết một tour
	 * @author Project Team
	 * @param tourId Mã tour
	 * @return Tour tương ứng
	 */
	Tour findTour(Integer tourId);

	/**
	 * Tìm tour đang được phép sửa của đúng người tạo.
	 * @param tourId Mã tour
	 * @param creatorId Mã người tạo tour
	 * @return Tour có thể sửa
	 */
	Tour findEditableTour(Integer tourId, Integer creatorId);

	/**
	 * Tìm tour để xem chi tiết trước khi xử lý.
	 * @author Project Team
	 * @param tourId Mã tour
	 * @param actorId Mã người xem, là quản trị viên hoặc người tạo tour
	 * @return Tour ở mọi trạng thái
	 */
	Tour findManagedTour(Integer tourId, Integer actorId);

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
