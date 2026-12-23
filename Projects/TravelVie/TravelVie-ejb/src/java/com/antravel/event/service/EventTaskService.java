//--------------------------- MAIN ---------------------------//
//  Filename	:	EventTaskService.java
//  Purpose		:	Timeline, phân công, tiến độ sự kiện
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	14/12/2026
//  Content		:	Thêm deleteTask
//  ChangedSign	:	@event

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	updateProgress nhận thêm người thao tác: điều hành phụ
//				trách hoặc người được giao việc mới cập nhật được
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.entity.EventTask;
import jakarta.ejb.Local;
import java.time.LocalDate;
import java.util.List;

/**
 * Timeline, phân công, tiến độ sự kiện. Module: event. Được gọi bởi: AiService.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface EventTaskService {

	/**
	 * Thêm mốc vào timeline (mã công việc rỗng) hoặc sửa mốc chưa xong
	 * @author Project Team
	 * @param task Công việc
	 * @return EventTask tương ứng
	 * @param actorId Mã người thực hiện (chỉ điều hành phụ trách)
	 */
	EventTask addTask(EventTask task, Integer actorId);

	/**
	 * Xóa mốc chưa bắt đầu khỏi timeline
	 * @author Project Team
	 * @param taskId Mã công việc
	 * @param actorId Mã người thực hiện (chỉ điều hành phụ trách)
	 */
	void deleteTask(Integer taskId, Integer actorId);

	/**
	 * Phân công nhân viên
	 * @author Project Team
	 * @param taskId Mã công việc
	 * @param assigneeId Mã người phụ trách
	 * @param actorId Mã người thực hiện (chỉ điều hành phụ trách)
	 */
	void assignTask(Integer taskId, Integer assigneeId, Integer actorId);

	/**
	 * Cập nhật tiến độ. Chỉ điều hành phụ trách sự kiện hoặc chính người
	 * được giao việc đó được cập nhật.
	 * @author Project Team
	 * @param taskId Mã công việc
	 * @param status Trạng thái
	 * @param actorId Mã người đang thao tác
	 */
	void updateProgress(Integer taskId, String status, Integer actorId);

	/**
	 * Timeline của sự kiện
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Danh sách EventTask
	 */
	List<EventTask> findTasks(Integer eventId);

	/**
	 * Các công việc đang hoặc đã được giao cho chính nhân viên đăng nhập.
	 * @param actorId Mã người dùng từ phiên đăng nhập
	 * @return Danh sách công việc cùng tên và trạng thái sự kiện
	 */
	List<AssignedEventTaskView> findMyTasks(Integer actorId);

	/**
	 * Việc được giao theo nhân sự trong khoảng lịch (chỉ admin/điều hành).
	 * @param actorId Mã quản trị viên hoặc điều hành
	 * @param fromDate Ngày đầu, bao gồm
	 * @param toDate Ngày cuối, không bao gồm
	 * @return Các công việc giao nhau với khoảng ngày
	 */
	List<AssignedEventTaskView> findWorkload(Integer actorId,
			LocalDate fromDate, LocalDate toDate);
}
