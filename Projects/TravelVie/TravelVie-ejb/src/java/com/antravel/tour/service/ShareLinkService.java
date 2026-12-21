//--------------------------- MAIN ---------------------------//
//  Filename	:	ShareLinkService.java
//  Purpose		:	Link theo dõi chuyến cho người thân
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
import com.antravel.entity.Notification;
import com.antravel.entity.ShareLink;
import com.antravel.entity.StopCheckin;
import com.antravel.entity.TripLocation;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Link theo dõi chuyến cho người thân. Module: tour. Được gọi bởi: Controller
 * của Nam.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface ShareLinkService {

	/**
	 * Tạo link có mã bảo mật và thời hạn
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @param departureId Mã chuyến
	 * @param recipientLabel Nhãn người nhận
	 * @param validHours Số giờ hiệu lực
	 * @return ShareLink tương ứng
	 */
	ShareLink createLink(Integer customerId, Integer departureId,
			String recipientLabel, int validHours);

	/**
	 * Danh sách link đã tạo
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @return Danh sách ShareLink
	 */
	List<ShareLink> findLinks(Integer customerId);

	/**
	 * Thu hồi link
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @param linkId Mã link
	 */
	void revokeLink(Integer customerId, Integer linkId);

	/**
	 * Mở link: kiểm tra hết hạn, thu hồi, tour đã kết thúc
	 * @author Project Team
	 * @param secretCode Mã bảo mật của link
	 * @return Departure tương ứng
	 */
	Departure findByCode(String secretCode);

	/**
	 * Tải đường GPS khi mã bảo mật còn hiệu lực.
	 * @author Project Team
	 * @param secretCode Mã bảo mật
	 * @return Danh sách vị trí theo thời gian
	 */
	List<TripLocation> findTrackByCode(String secretCode);

	/**
	 * Tải tiến độ điểm dừng khi mã bảo mật còn hiệu lực.
	 * @author Project Team
	 * @param secretCode Mã bảo mật
	 * @return Danh sách check-in
	 */
	List<StopCheckin> findCheckinsByCode(String secretCode);

	/**
	 * Tải thông báo chuyến khi mã bảo mật còn hiệu lực.
	 * @author Project Team
	 * @param secretCode Mã bảo mật
	 * @return Danh sách thông báo mới nhất
	 */
	List<Notification> findNotificationsByCode(String secretCode);
}
