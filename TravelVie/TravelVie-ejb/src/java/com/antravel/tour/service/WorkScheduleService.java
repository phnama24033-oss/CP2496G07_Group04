//--------------------------- MAIN ---------------------------//
//  Filename	:	WorkScheduleService.java
//  Purpose		:	Lịch làm việc của nhân viên
//  Create date	:	27/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import jakarta.ejb.Local;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Lịch làm việc của chính nhân viên đang đăng nhập, gồm chuyến tour được phân
 * công và công việc sự kiện được giao. Module: tour.
 * @author Project Team
 */
@Local
public interface WorkScheduleService {

	/**
	 * Các việc có phần nằm trong khoảng thời gian, không tính chuyến đã hủy.
	 * @author Project Team
	 * @param userId Mã nhân viên đang đăng nhập
	 * @param from Đầu khoảng
	 * @param to Cuối khoảng, không bao gồm
	 * @return Danh sách việc theo giờ bắt đầu
	 */
	List<WorkItem> findWork(Integer userId, LocalDateTime from,
			LocalDateTime to);

	/**
	 * Việc gần nhất từ một thời điểm trở đi.
	 * @author Project Team
	 * @param userId Mã nhân viên đang đăng nhập
	 * @param after Thời điểm bắt đầu tìm
	 * @return Việc gần nhất, null nếu không có
	 */
	WorkItem findNextWork(Integer userId, LocalDateTime after);
}
