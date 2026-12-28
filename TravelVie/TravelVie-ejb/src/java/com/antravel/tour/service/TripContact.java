//--------------------------- MAIN ---------------------------//
//  Filename	:	TripContact.java
//  Purpose		:	Thông tin liên hệ hướng dẫn viên của chuyến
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

import java.io.Serializable;

/**
 * Thông tin liên hệ của người phụ trách một chuyến.
 * @author Project Team
 */
public final class TripContact implements Serializable {

	private static final long serialVersionUID = 1L;

	private final Integer userId;
	private final String fullName;
	private final String phone;
	private final String email;
	private final int unreadCount;

	/**
	 * @param userId Mã người dùng
	 * @param fullName Họ tên
	 * @param phone Số điện thoại
	 * @param email Email
	 * @param unreadCount Số tin nhắn người này gửi mà quản lý chưa đọc
	 */
	TripContact(Integer userId, String fullName, String phone, String email,
			int unreadCount) {
		this.userId = userId;
		this.fullName = fullName;
		this.phone = phone;
		this.email = email;
		this.unreadCount = unreadCount;
	}

	public Integer getUserId() {
		return userId;
	}

	public String getFullName() {
		return fullName;
	}

	public String getPhone() {
		return phone;
	}

	public String getEmail() {
		return email;
	}

	public int getUnreadCount() {
		return unreadCount;
	}
}
