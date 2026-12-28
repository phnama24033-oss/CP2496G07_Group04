//--------------------------- MAIN ---------------------------//
//  Filename	:	TripMessageService.java
//  Purpose		:	Tin nhắn giữa quản lý và hướng dẫn viên của chuyến
//  Create date	:	28/12/2026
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
import java.util.List;

/**
 * Nhắn tin trong hệ thống giữa người quản lý chuyến và hướng dẫn viên được
 * phân công. Mỗi hướng dẫn viên có một cuộc trò chuyện riêng trong từng
 * chuyến; Admin và người tạo tour cùng xem được.
 * @author Project Team
 */
@Local
public interface TripMessageService {

	/**
	 * Đọc cuộc trò chuyện và đánh dấu các tin gửi đến là đã đọc.
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên
	 * @param actorId Người đang xem
	 * @return Tin nhắn theo thứ tự gửi
	 */
	List<TripMessage> openThread(Integer departureId, Integer guideId,
			Integer actorId);

	/**
	 * Gửi tin nhắn khi chuyến đang chạy. Tin của hướng dẫn viên đến người
	 * quản lý nhắn gần nhất, chưa có ai nhắn thì đến người tạo tour.
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên
	 * @param actorId Người gửi
	 * @param content Nội dung
	 */
	void send(Integer departureId, Integer guideId, Integer actorId,
			String content);
}
