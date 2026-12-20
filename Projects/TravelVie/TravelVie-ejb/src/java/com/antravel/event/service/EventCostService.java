//--------------------------- MAIN ---------------------------//
//  Filename	:	EventCostService.java
//  Purpose		:	Báo giá đối tác và dự toán chi phí
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	14/12/2026
//  Content		:	Thêm deleteQuote, rejectByPartner, actualCost
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.entity.EventCost;
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.util.List;

/**
 * Báo giá đối tác và dự toán chi phí. Module: event. Được gọi bởi: AiService.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface EventCostService {

	// Dấu đầu ghi chú của dòng báo giá bị đối tác từ chối
	public static final String PARTNER_REJECTED = "[Đối tác từ chối] ";


	/**
	 * Ghi báo giá của đối tác (mã dòng rỗng là thêm mới, có mã là sửa).
	 * Sau khi đã duyệt chỉ thêm được khoản phát sinh khi đang chuẩn bị
	 * hoặc đang tổ chức.
	 * @author Project Team
	 * @param cost Dòng chi phí
	 * @return EventCost tương ứng
	 */
	EventCost addQuote(EventCost cost);

	/**
	 * Xóa một dòng báo giá khi còn soạn kế hoạch
	 * @author Project Team
	 * @param costId Mã dòng chi phí
	 */
	void deleteQuote(Integer costId);

	/**
	 * Các dòng báo giá để so sánh
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Danh sách EventCost
	 */
	List<EventCost> findCosts(Integer eventId);

	/**
	 * Chọn hoặc bỏ chọn vào dự toán. Mỗi hạng mục chỉ giữ một báo giá
	 * được chọn.
	 * @author Project Team
	 * @param costId Mã dòng chi phí
	 * @param selected true nếu chọn
	 */
	void chooseQuote(Integer costId, boolean selected);

	/**
	 * Dự toán = tổng các dòng được chọn
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Số tiền
	 */
	BigDecimal estimateBudget(Integer eventId);

	/**
	 * Chi phí thực tế = tổng các dòng được chọn và đối tác đã xác nhận
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Số tiền
	 */
	BigDecimal actualCost(Integer eventId);

	/**
	 * Xác nhận dịch vụ với đối tác
	 * @author Project Team
	 * @param costId Mã dòng chi phí
	 */
	void confirmWithPartner(Integer costId);

	/**
	 * Ghi nhận đối tác từ chối hoặc không xác nhận được dịch vụ. Dòng bị
	 * bỏ chọn và kế hoạch quay lại bước soạn để chọn đối tác khác.
	 * @author Project Team
	 * @param costId Mã dòng chi phí
	 * @param reason Lý do
	 */
	void rejectByPartner(Integer costId, String reason);
}
