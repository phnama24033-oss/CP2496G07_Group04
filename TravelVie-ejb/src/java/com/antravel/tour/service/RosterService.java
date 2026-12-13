//--------------------------- MAIN ---------------------------//
//  Filename	:	RosterService.java
//  Purpose		:	Phân công hướng dẫn viên và nhân viên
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

import com.antravel.entity.Departure;
import com.antravel.entity.TripAssignment;
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.util.List;

/**
 * Phân công hướng dẫn viên và nhân viên. Module: tour. Được gọi bởi: Module
 * finance (updateCommission).
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface RosterService {

	/**
	 * Phân công, trả về danh sách cảnh báo trùng lịch
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param userId Mã người dùng
	 * @param duty Nhiệm vụ GUIDE hoặc STAFF
	 * @return Danh sách String
	 */
	List<String> assignStaff(Integer departureId, Integer userId, String duty);

	/**
	 * Bỏ phân công
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param userId Mã người dùng
	 */
	void removeStaff(Integer departureId, Integer userId);

	/**
	 * Người được phân công của một chuyến
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @return Danh sách TripAssignment
	 */
	List<TripAssignment> findAssignments(Integer departureId);

	/**
	 * Lịch cá nhân: chuyến đã và sắp được phân công
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @return Danh sách Departure
	 */
	List<Departure> findSchedule(Integer userId);

	/**
	 * Lịch sử chuyến đã dẫn và hoa hồng
	 * @author Project Team
	 * @param guideId Mã hướng dẫn viên
	 * @return Danh sách TripAssignment
	 */
	List<TripAssignment> findHistory(Integer guideId);

	/**
	 * Kế toán ghi tiền hoa hồng
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param userId Mã người dùng
	 * @param commission Tiền hoa hồng
	 */
	void updateCommission(Integer departureId, Integer userId,
			BigDecimal commission);
}
