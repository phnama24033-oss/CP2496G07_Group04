//--------------------------- MAIN ---------------------------//
//  Filename	:	ProfileController.java
//  Purpose		:	Backing bean xem va sua thong tin ca nhan
//  Create date	:	14/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.account.controller;

import com.antravel.account.service.AccountService;
import com.antravel.common.BaseController;
import com.antravel.common.RoleAccess;
import com.antravel.entity.UserAccount;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean của trang AC_Profile.xhtml: ai đăng nhập cũng xem và sửa được
 * thông tin cá nhân của chính mình (họ tên, ngày sinh, giới tính, địa chỉ,
 * ảnh đại diện). Email và số điện thoại chỉ xem.
 * @author Project Team
 */
@Named
@ViewScoped
public class ProfileController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private AccountService accountService;

	private UserAccount profile = new UserAccount();
	private String roleLabel;


	// Constructors -------------------------------------------------

	public ProfileController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	@PostConstruct
	public void init() {
		loadProfile();
	}

	/**
	 * Khi người dùng nhấn nút Lưu
	 * @author Project Team
	 */
	public void actionSaveProfile() {
		boolean saved = runAction(() -> {
			UserAccount edit = new UserAccount();

			// Chỉ lấy đúng mã người đăng nhập, không tin mã từ form
			edit.setUserId(getCurrentUserId());
			edit.setFullName(profile.getFullName());
			edit.setBirthDate(profile.getBirthDate());
			edit.setGender(profile.getGender());
			edit.setAddress(profile.getAddress());
			edit.setAvatarUrl(profile.getAvatarUrl());
			accountService.updateProfile(edit);
		}, "Đã lưu thông tin cá nhân.");

		if (saved) {
			// Cập nhật tên hiển thị trên menu
			FacesContext.getCurrentInstance().getExternalContext()
					.getSessionMap().put("fullName",
							profile.getFullName().trim());
		}
		loadProfile();
	}


	// Methods ---------------------------------------------------

	private void loadProfile() {
		UserAccount user = accountService.findUser(getCurrentUserId());

		if (user != null) {
			profile = user;
			roleLabel = RoleAccess.roleLabel(user.getRoleName());
		}
	}


	// Getters and Setters ----------------------------------------

	public UserAccount getProfile() {
		return profile;
	}

	public String getRoleLabel() {
		return roleLabel;
	}
}
