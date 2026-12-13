//--------------------------- MAIN ---------------------------//
//  Filename	:	EventService.java
//  Purpose		:	Quy trình tổ chức sự kiện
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

import com.antravel.entity.EventPlan;
import jakarta.ejb.Local;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Quy trình tổ chức sự kiện. Module: event. Được gọi bởi: Controller của Phấn.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface EventService {

	/**
	 * Tạo sự kiện (loại, thời gian, số khách)
	 * @author Project Team
	 * @param plan Thông tin sự kiện
	 * @return EventPlan tương ứng
	 */
	EventPlan createEvent(EventPlan plan);

	/**
	 * Kiểm tra lịch trống và tình trạng địa điểm
	 * @author Project Team
	 * @param placeId Mã địa điểm
	 * @param fromTime Từ thời điểm
	 * @param toTime Đến thời điểm
	 * @return true nếu đúng
	 */
	boolean checkVenueFree(Integer placeId, LocalDateTime fromTime,
			LocalDateTime toTime);

	/**
	 * Chọn địa điểm từ danh mục
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @param placeId Mã địa điểm
	 */
	void chooseVenue(Integer eventId, Integer placeId);

	/**
	 * Gửi kế hoạch và ngân sách chờ duyệt
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @param operatorId Mã nhân viên điều hành
	 */
	void submitPlan(Integer eventId, Integer operatorId);

	/**
	 * Duyệt hoặc từ chối kế hoạch
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @param reviewerId Mã người duyệt
	 * @param approved true nếu đồng ý
	 * @param note Ghi chú
	 */
	void reviewPlan(Integer eventId, Integer reviewerId, boolean approved,
			String note);

	/**
	 * Cập nhật trạng thái tổ chức
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @param status Trạng thái
	 */
	void changeStatus(Integer eventId, String status);

	/**
	 * Xác nhận hoàn thành và tổng kết
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @param summaryNote Nội dung tổng kết
	 */
	void completeEvent(Integer eventId, String summaryNote);

	/**
	 * Sự kiện của một điều hành
	 * @author Project Team
	 * @param operatorId Mã nhân viên điều hành
	 * @return Danh sách EventPlan
	 */
	List<EventPlan> findEvents(Integer operatorId);

	/**
	 * Chi tiết một sự kiện
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return EventPlan tương ứng
	 */
	EventPlan findEvent(Integer eventId);
}
