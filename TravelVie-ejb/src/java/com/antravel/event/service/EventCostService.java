//--------------------------- MAIN ---------------------------//
//  Filename	:	EventCostService.java
//  Purpose		:	Báo giá đối tác và dự toán chi phí
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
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

	/**
	 * Ghi báo giá của đối tác
	 * @author Project Team
	 * @param cost Dòng chi phí
	 * @return EventCost tương ứng
	 */
	EventCost addQuote(EventCost cost);

	/**
	 * Các dòng báo giá để so sánh
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Danh sách EventCost
	 */
	List<EventCost> findCosts(Integer eventId);

	/**
	 * Chọn hoặc bỏ chọn vào dự toán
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
	 * Xác nhận dịch vụ với đối tác
	 * @author Project Team
	 * @param costId Mã dòng chi phí
	 */
	void confirmWithPartner(Integer costId);
}
