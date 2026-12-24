//--------------------------- MAIN ---------------------------//
//  Filename	:	AuditService.java
//  Purpose		:	Nhật ký thay đổi dữ liệu
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.account.service;

import com.antravel.entity.AuditLog;
import jakarta.ejb.Local;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Nhật ký thay đổi dữ liệu. Module: account. Được gọi bởi: Mọi module quản lý
 * của Admin (writeLog).
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface AuditService {

	/**
	 * Ghi một dòng nhật ký thêm, sửa hoặc xóa
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param moduleName Tên module
	 * @param actionName Hành động
	 * @param recordId Mã bản ghi
	 * @param oldData Dữ liệu trước (JSON)
	 * @param newData Dữ liệu sau (JSON)
	 */
	void writeLog(Integer userId, String moduleName, String actionName,
			String recordId, String oldData, String newData);

	/**
	 * Tìm và lọc nhật ký
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param moduleName Tên module
	 * @param actionName Hành động
	 * @param fromTime Từ thời điểm
	 * @param toTime Đến thời điểm
	 * @return Danh sách AuditLog
	 */
	List<AuditLog> findLogs(Integer userId, String moduleName,
			String actionName, LocalDateTime fromTime, LocalDateTime toTime);

	/**
	 * Nhật ký của một bản ghi cụ thể, mới nhất trước (tối đa 200 dòng)
	 * @author Project Team
	 * @param moduleName Tên module
	 * @param recordId Mã bản ghi
	 * @return Danh sách AuditLog
	 */
	List<AuditLog> findLogsByRecord(String moduleName, String recordId);

	/**
	 * Xem chi tiết dữ liệu trước và sau khi sửa
	 * @author Project Team
	 * @param logId Mã nhật ký
	 * @return AuditLog tương ứng
	 */
	AuditLog findLog(Long logId);

	/**
	 * Danh sách tên module đã có nhật ký, dùng cho ô lọc
	 * @author Project Team
	 * @return Danh sách tên module
	 */
	List<String> findModuleNames();
}
