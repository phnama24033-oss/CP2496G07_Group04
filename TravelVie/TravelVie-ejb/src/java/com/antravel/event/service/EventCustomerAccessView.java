//--------------------------- MAIN ---------------------------//
//  Filename	:	EventCustomerAccessView.java
//  Purpose		:	Du lieu hien thi quyen truy cap su kien cho nhan vien
//  Create date	:	22/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events
package com.antravel.event.service;

import com.antravel.entity.EventCustomerAccess;
import com.antravel.entity.UserAccount;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Bản chiếu an toàn của quyền khách hàng trong màn hình điều hành.
 * @author Project Team
 */
public class EventCustomerAccessView implements Serializable {

	private static final long serialVersionUID = 1L;

	private final Integer accessId;
	private final Integer userId;
	private final String fullName;
	private final String email;
	private final String accessRole;
	private final String accessStatus;
	private final LocalDateTime invitedAt;

	public EventCustomerAccessView(EventCustomerAccess access,
			UserAccount user) {
		accessId = access.getAccessId();
		userId = access.getUserId();
		fullName = user.getFullName();
		email = user.getEmail();
		accessRole = access.getAccessRole();
		accessStatus = access.getAccessStatus();
		invitedAt = access.getInvitedAt();
	}

	public Integer getAccessId() {
		return accessId;
	}

	public Integer getUserId() {
		return userId;
	}

	public String getFullName() {
		return fullName;
	}

	public String getEmail() {
		return email;
	}

	public String getAccessRole() {
		return accessRole;
	}

	public String getAccessRoleLabel() {
		return "OWNER".equals(accessRole) ? "Đại diện khách hàng"
				: "Người xem";
	}

	public String getAccessStatus() {
		return accessStatus;
	}

	public String getAccessStatusLabel() {
		switch (accessStatus) {
		case "INVITED":
			return "Chờ khách xác nhận";
		case "ACTIVE":
			return "Đang được chia sẻ";
		case "REVOKED":
			return "Đã thu hồi";
		default:
			return "Không xác định";
		}
	}

	public LocalDateTime getInvitedAt() {
		return invitedAt;
	}
}
