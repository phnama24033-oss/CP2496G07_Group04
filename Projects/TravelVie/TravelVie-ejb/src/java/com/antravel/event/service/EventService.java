//--------------------------- MAIN ---------------------------//
//  Filename	:	EventService.java
//  Purpose		:	Quy trình tổ chức sự kiện
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	14/12/2026
//  Content		:	Thêm updateEvent, deleteEvent, reopenPlan; findEvents(null) lấy tất cả
//  ChangedSign	:	@event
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
	 * Sửa thông tin sự kiện khi còn soạn kế hoạch (nháp hoặc bị từ chối).
	 * Đổi thời gian hoặc số khách làm địa điểm không còn phù hợp thì địa
	 * điểm bị bỏ chọn và phải chọn lại.
	 * @author Project Team
	 * @param plan Thông tin sự kiện (có eventId)
	 * @return EventPlan tương ứng
	 */
	EventPlan updateEvent(EventPlan plan);

	/**
	 * Xóa sự kiện chưa được duyệt (đang soạn, chờ duyệt hoặc bị từ chối)
	 * cùng báo giá, công việc đã nhập. Chỉ điều hành phụ trách được xóa.
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @param operatorId Mã nhân viên điều hành đang thao tác
	 */
	void deleteEvent(Integer eventId, Integer operatorId);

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
	 * Đưa kế hoạch đã duyệt về bước soạn lại (địa điểm không còn trống,
	 * cần đổi địa điểm hoặc đối tác), sau đó phải gửi duyệt lại.
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @param reason Lý do quay lại
	 */
	void reopenPlan(Integer eventId, String reason);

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
	 * Sự kiện của một điều hành, mới nhất trước
	 * @author Project Team
	 * @param operatorId Mã nhân viên điều hành, null để lấy tất cả (dành
	 * cho người duyệt)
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
