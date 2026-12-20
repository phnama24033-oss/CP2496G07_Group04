//--------------------------- MAIN ---------------------------//
//  Filename	:	SosService.java
//  Purpose		:	Cảnh báo khẩn cấp SOS
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.service;

import com.antravel.entity.SosAlert;
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cảnh báo khẩn cấp SOS. Module: support. Được gọi bởi: Controller của Loan;
 * FieldService (sendEmergencyNotice).
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface SosService {

	/**
	 * Khách gửi SOS, chặn gửi liên tục trong 2 phút, tạo phòng chat SOS
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @param departureId Mã chuyến
	 * @param message Nội dung mô tả
	 * @param latitude Vĩ độ
	 * @param longitude Kinh độ
	 * @return SosAlert tương ứng
	 */
	SosAlert sendAlert(Integer customerId, Integer departureId, String message,
			BigDecimal latitude, BigDecimal longitude);

	/**
	 * Cảnh báo chưa đóng mà điều hành hoặc hướng dẫn viên được xem
	 * @author Project Team
	 * @param staffId Mã nhân viên
	 * @return Danh sách SosAlert
	 */
	List<SosAlert> findOpenAlerts(Integer staffId);

	/**
	 * Khách xem kết quả xử lý SOS của mình
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @return Danh sách SosAlert
	 */
	List<SosAlert> findAlertsOfCustomer(Integer customerId);

	/**
	 * Tiếp nhận cảnh báo
	 * @author Project Team
	 * @param staffId Mã nhân viên
	 * @param sosId Mã cảnh báo SOS
	 */
	void acceptAlert(Integer staffId, Integer sosId);

	/**
	 * Điều hành xử lý xong và đóng SOS
	 * @author Project Team
	 * @param operatorId Mã nhân viên điều hành
	 * @param sosId Mã cảnh báo SOS
	 * @param resultNote Kết quả xử lý
	 */
	void resolveAlert(Integer operatorId, Integer sosId, String resultNote);

	/**
	 * Hướng dẫn viên gửi thông báo khẩn cho đoàn
	 * @author Project Team
	 * @param guideId Mã hướng dẫn viên
	 * @param departureId Mã chuyến
	 * @param content Nội dung
	 */
	void sendEmergencyNotice(Integer guideId, Integer departureId,
			String content);

	/**
	 * Dữ liệu báo cáo SOS cho Admin
	 * @author Project Team
	 * @param fromTime Từ thời điểm
	 * @param toTime Đến thời điểm
	 * @return Danh sách SosAlert
	 */
	List<SosAlert> findAlerts(LocalDateTime fromTime, LocalDateTime toTime);

	/**
	 * Cảnh báo SOS gắn với một phòng chat
	 * @author Project Team
	 * @param requestId Mã phòng chat
	 * @return SosAlert hoặc null
	 */
	SosAlert findAlertByRequest(Integer requestId);
}
