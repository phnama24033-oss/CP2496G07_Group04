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
package com.antravel.event.service;

import com.antravel.entity.EventTask;
import jakarta.ejb.Local;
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
	 */
	EventTask addTask(EventTask task);

	/**
	 * Xóa mốc chưa bắt đầu khỏi timeline
	 * @author Project Team
	 * @param taskId Mã công việc
	 */
	void deleteTask(Integer taskId);

	/**
	 * Phân công nhân viên
	 * @author Project Team
	 * @param taskId Mã công việc
	 * @param assigneeId Mã người phụ trách
	 */
	void assignTask(Integer taskId, Integer assigneeId);

	/**
	 * Cập nhật tiến độ
	 * @author Project Team
	 * @param taskId Mã công việc
	 * @param status Trạng thái
	 */
	void updateProgress(Integer taskId, String status);

	/**
	 * Timeline của sự kiện
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Danh sách EventTask
	 */
	List<EventTask> findTasks(Integer eventId);
}
