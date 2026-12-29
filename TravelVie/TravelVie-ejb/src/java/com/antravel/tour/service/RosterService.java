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
	 * Phân công nhân sự sau khi xác thực người tạo tour.
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param userId Mã nhân sự
	 * @param duty Nhiệm vụ GUIDE hoặc STAFF
	 * @param creatorId Mã người tạo tour đang thao tác
	 * @return Danh sách cảnh báo trùng lịch
	 */
	List<String> assignStaff(Integer departureId, Integer userId, String duty,
			Integer creatorId);

	/**
	 * Các chuyến nhân sự đã nhận bị trùng với chuyến đang xếp, dùng để cảnh
	 * báo trước khi phân công.
	 * @author Project Team
	 * @param departureId Mã chuyến đang xếp
	 * @param userId Mã nhân sự
	 * @param creatorId Mã người tạo tour đang thao tác
	 * @return Danh sách chuyến trùng, rỗng nếu không trùng
	 */
	List<ScheduleConflict> findScheduleConflicts(Integer departureId,
			Integer userId, Integer creatorId);

	/**
	 * Bỏ phân công
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param userId Mã người dùng
	 */
	void removeStaff(Integer departureId, Integer userId);

	/**
	 * Bỏ phân công sau khi xác thực chủ tour.
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param userId Mã nhân sự
	 * @param creatorId Mã người tạo tour đang thao tác
	 */
	void removeStaff(Integer departureId, Integer userId, Integer creatorId);

	/**
	 * Người được phân công của một chuyến
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @return Danh sách TripAssignment
	 */
	List<TripAssignment> findAssignments(Integer departureId);

	/**
	 * Lấy nhân sự chuyến sau khi xác thực chủ tour.
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param creatorId Mã người tạo tour đang thao tác
	 * @return Danh sách phân công
	 */
	List<TripAssignment> findAssignments(Integer departureId,
			Integer creatorId);

	/**
	 * Lịch cá nhân: chuyến đã và sắp được phân công
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @return Danh sách Departure
	 */
	List<Departure> findSchedule(Integer userId);

	/**
	 * Lấy lịch cá nhân, chỉ cho phép người dùng xem lịch của chính mình.
	 * @author Project Team
	 * @param userId Mã người dùng có lịch
	 * @param actorId Mã người đang đăng nhập
	 * @return Danh sách chuyến được phân công
	 */
	List<Departure> findSchedule(Integer userId, Integer actorId);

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
