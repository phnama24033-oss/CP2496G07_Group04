//--------------------------- MAIN ---------------------------//
//  Filename	:	PushMemory.java
//  Purpose		:	Ghi nho trong bo nho cac thong bao day da xu ly
//  Create date	:	27/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thay cho cột mới trong CSDL. Dữ liệu mất khi máy chủ khởi động lại, nên
 * chỉ đẩy các thông báo tạo sau lúc khởi động.
 * @author Project Team
 */
public final class PushMemory {

	private static final LocalDateTime START_TIME =
			LocalDateTime.now().withNano(0);
	// Mã thông báo đã đưa vào hàng đẩy
	private static final Set<Integer> SENT_SET = ConcurrentHashMap.newKeySet();
	// Trang cần mở của thông báo sự kiện
	private static final Map<Integer, String> LINK_MAP =
			new ConcurrentHashMap<Integer, String>();

	// Constructors -------------------------------------------------

	private PushMemory() {
	}


	// Methods ---------------------------------------------------

	/** @return Thời điểm ứng dụng bắt đầu chạy */
	public static LocalDateTime getStartTime() {
		return START_TIME;
	}

	/**
	 * @param notificationId Mã thông báo
	 * @return true nếu đây là lần đầu xử lý thông báo này
	 */
	public static boolean markSent(Integer notificationId) {
		return SENT_SET.add(notificationId);
	}

	/**
	 * Bỏ các mã đã ra khỏi khoảng thời gian đang xét.
	 * @author Project Team
	 * @param recentList Mã các thông báo còn trong khoảng đó
	 */
	public static void keepOnly(Collection<Integer> recentList) {
		SENT_SET.retainAll(recentList);
	}

	/**
	 * @param notificationId Mã thông báo sự kiện
	 * @param linkPath Trang cần mở
	 */
	public static void addEventLink(Integer notificationId, String linkPath) {
		LINK_MAP.put(notificationId, linkPath);
	}

	/**
	 * @param notificationId Mã thông báo
	 * @return Trang của thông báo sự kiện, null nếu không phải sự kiện
	 */
	public static String findEventLink(Integer notificationId) {
		return LINK_MAP.get(notificationId);
	}
}
