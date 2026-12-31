//--------------------------- MAIN ---------------------------//
//  Filename	:	TourPlanService.java
//  Purpose		:	Gợi ý tour tự động theo tiêu chí
//  Create date	:	31/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.entity.Tour;
import com.antravel.entity.TourDay;
import com.antravel.entity.TourStop;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Gợi ý lịch trình, giá bán và cảnh báo khi tạo tour. Module: tour. Chỉ tính
 * toán, không ghi dữ liệu; việc lưu vẫn đi qua TourService.
 * @author Project Team
 */
@Local
public interface TourPlanService {

	/**
	 * Các tỉnh thành có điểm tham quan để làm tiêu chí chọn.
	 * @author Project Team
	 * @return Tên tỉnh thành theo thứ tự chữ cái
	 */
	List<String> findProvinces();

	/**
	 * Tạo các phương án tour theo tiêu chí.
	 * @author Project Team
	 * @param creatorId Mã người tạo tour
	 * @param request Tiêu chí
	 * @return Tối đa ba phương án, giá tăng dần
	 */
	List<TourPlan> suggest(Integer creatorId, TourPlanRequest request);

	/**
	 * Tính lại giá vốn và cảnh báo cho lịch trình đang soạn.
	 * @author Project Team
	 * @param creatorId Mã người tạo tour
	 * @param request Tiêu chí số khách và đơn giá
	 * @param tier Mức dịch vụ dùng để tính tiền phòng
	 * @param tour Tour đang soạn, lấy giá bán hiện tại
	 * @param days Các ngày đang soạn
	 * @param stops Các điểm dừng đang soạn
	 * @return Kết quả kiểm tra
	 */
	TourPlan review(Integer creatorId, TourPlanRequest request,
			TourPlanTier tier, Tour tour, List<TourDay> days,
			List<TourStop> stops);
}
