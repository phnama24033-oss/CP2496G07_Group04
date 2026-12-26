//--------------------------- MAIN ---------------------------//
//  Filename	:	ResetRequest.java
//  Purpose		:	Yeu cau dat lai mat khau cho tai khoan SDT cho Admin duyet
//  Create date	:	14/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.account.service;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Một yêu cầu đặt lại mật khẩu của tài khoản đăng nhập bằng số điện thoại,
 * đang chờ quản trị viên xác minh và cấp mã.
 * @author Project Team
 */
public class ResetRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	private Integer tokenId;
	private Integer userId;
	private String fullName;
	private String phone;
	private LocalDateTime requestedAt;


	// Constructors -------------------------------------------------

	public ResetRequest(Integer tokenId, Integer userId, String fullName,
			String phone, LocalDateTime requestedAt) {
		this.tokenId = tokenId;
		this.userId = userId;
		this.fullName = fullName;
		this.phone = phone;
		this.requestedAt = requestedAt;
	}


	// Getters ------------------------------------------------------

	public Integer getTokenId() {
		return tokenId;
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

	public LocalDateTime getRequestedAt() {
		return requestedAt;
	}
}
