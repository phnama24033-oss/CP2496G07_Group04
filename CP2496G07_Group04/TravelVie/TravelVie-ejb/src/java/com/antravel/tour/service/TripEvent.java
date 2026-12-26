//--------------------------- MAIN ---------------------------//
//  Filename	:	TripEvent.java
//  Purpose		:	Su kien thoi gian thuc cua mot chuyen
//  Create date	:	23/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import java.util.Set;

/**
 * Sự kiện của chuyến, chỉ phát sau khi dữ liệu đã được lưu.
 * @author Project Team
 */
public final class TripEvent {

	/** Chuyến bắt đầu, kết thúc hoặc bị hủy. */
	public static final String STATUS = "STATUS";
	/** Có vị trí GPS mới. */
	public static final String LOCATION = "LOCATION";
	/** Check-in một điểm dừng. */
	public static final String CHECKIN = "CHECKIN";
	/** Hướng dẫn viên gửi thông báo. */
	public static final String NOTICE = "NOTICE";
	/** Một link theo dõi bị thu hồi. */
	public static final String LINK = "LINK";

	private final String type;
	private final Integer departureId;
	private final String title;
	private final String content;
	private final Set<Integer> userIds;

	/**
	 * @param type Loại sự kiện
	 * @param departureId Mã chuyến
	 * @param title Tiêu đề hiển thị, null nếu chỉ cần làm mới trang
	 * @param content Nội dung hiển thị
	 * @param userIds Những tài khoản được nhận
	 */
	public TripEvent(String type, Integer departureId, String title,
			String content, Set<Integer> userIds) {
		this.type = type;
		this.departureId = departureId;
		this.title = title;
		this.content = content;
		this.userIds = Set.copyOf(userIds);
	}

	public String getType() {
		return type;
	}

	public Integer getDepartureId() {
		return departureId;
	}

	public String getTitle() {
		return title;
	}

	public String getContent() {
		return content;
	}

	public Set<Integer> getUserIds() {
		return userIds;
	}
}
