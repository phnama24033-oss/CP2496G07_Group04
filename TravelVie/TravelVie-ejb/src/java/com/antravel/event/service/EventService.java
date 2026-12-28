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

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Thêm findReadiness (danh sách việc cần xong trước khi
//				chuyển bước), findEventsFor và isVisibleTo (xem sự kiện
//				theo vai trò)
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.entity.EventPlan;
import jakarta.ejb.Local;
import java.time.LocalDate;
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
	 * @param actorId Mã người thực hiện (chỉ điều hành phụ trách)
	 */
	EventPlan updateEvent(EventPlan plan, Integer actorId);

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
	 * Ngày có địa điểm đã được giữ trong tháng, không kèm dữ liệu tên sự kiện.
	 * @param actorId Mã quản trị viên hoặc điều hành đã đăng nhập
	 * @param placeId Mã địa điểm
	 * @param fromDate Ngày đầu, bao gồm
	 * @param toDate Ngày cuối, không bao gồm
	 * @param excludeEventId Sự kiện đang xem, có thể null
	 * @return Các ngày bận trong khoảng đã chọn
	 */
	List<LocalDate> findBusyVenueDates(Integer actorId, Integer placeId,
			LocalDate fromDate, LocalDate toDate, Integer excludeEventId);

	/**
	 * Chọn địa điểm từ danh mục
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @param placeId Mã địa điểm
	 * @param actorId Mã người thực hiện (chỉ điều hành phụ trách)
	 */
	void chooseVenue(Integer eventId, Integer placeId, Integer actorId);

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
	 * @param actorId Mã người thực hiện (chỉ điều hành phụ trách)
	 */
	void reopenPlan(Integer eventId, String reason, Integer actorId);

	/**
	 * Cập nhật trạng thái tổ chức
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @param status Trạng thái
	 * @param actorId Mã người thực hiện (chỉ điều hành phụ trách)
	 */
	void changeStatus(Integer eventId, String status, Integer actorId);

	/**
	 * Hủy sự kiện chưa hoàn thành, bắt buộc có lý do. Điều hành phụ trách
	 * hoặc quản trị viên được hủy. Các dịch vụ đã xác nhận với đối tác cần
	 * được báo lại ngoài hệ thống, xem findCancelImpact.
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @param reason Lý do hủy
	 * @param actorId Mã người thực hiện
	 */
	void cancelEvent(Integer eventId, String reason, Integer actorId);

	/**
	 * Thu hồi kế hoạch đang chờ duyệt về bước soạn để sửa tiếp.
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @param actorId Mã người thực hiện (chỉ điều hành phụ trách)
	 */
	void withdrawPlan(Integer eventId, Integer actorId);

	/**
	 * Các dịch vụ đã được đối tác xác nhận: cần báo lại khi hủy sự kiện.
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return CancelImpact (số dịch vụ, tổng tiền, danh sách)
	 */
	CancelImpact findCancelImpact(Integer eventId);

	/**
	 * Lịch sử thay đổi của sự kiện, mới nhất trước.
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Danh sách dòng lịch sử
	 */
	List<EventHistoryRow> findHistory(Integer eventId);

	/**
	 * Xác nhận hoàn thành và tổng kết
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @param summaryNote Nội dung tổng kết
	 * @param actorId Mã người thực hiện (chỉ điều hành phụ trách)
	 */
	void completeEvent(Integer eventId, String summaryNote,
			Integer actorId);

	/**
	 * Danh sách việc cần xong để sự kiện sang bước kế tiếp. Chính danh sách
	 * này cũng được dùng để chặn chuyển bước, nên giao diện hiện đúng
	 * những gì service sẽ kiểm tra.
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Danh sách ReadinessItem, rỗng nếu không còn bước kế tiếp
	 */
	List<ReadinessItem> findReadiness(Integer eventId);

	/**
	 * Sự kiện của một điều hành, mới nhất trước
	 * @author Project Team
	 * @param operatorId Mã nhân viên điều hành, null để lấy tất cả (dành
	 * cho người duyệt)
	 * @return Danh sách EventPlan
	 */
	List<EventPlan> findEvents(Integer operatorId);

	/**
	 * Sự kiện mà một người dùng được xem, theo vai trò: quản trị viên xem
	 * tất cả, điều hành xem sự kiện của mình, hướng dẫn viên xem sự kiện
	 * có việc được giao, kế toán xem sự kiện đã được duyệt.
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param roleName Vai trò (IConstants.ROLE_...)
	 * @return Danh sách EventPlan, mới nhất trước
	 */
	List<EventPlan> findEventsFor(Integer userId, String roleName);

	/**
	 * Người dùng có được xem sự kiện này không (cùng luật với
	 * findEventsFor)
	 * @author Project Team
	 * @param plan Sự kiện cần kiểm tra
	 * @param userId Mã người dùng
	 * @param roleName Vai trò (IConstants.ROLE_...)
	 * @return true nếu được xem
	 */
	boolean isVisibleTo(EventPlan plan, Integer userId, String roleName);

	/**
	 * Chi tiết một sự kiện
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return EventPlan tương ứng
	 */
	EventPlan findEvent(Integer eventId);

	List<EventArticleOption> findEventsForArticle(Integer actorId);

	EventArticleOption findEventForArticle(Integer eventId, Integer actorId);
}
