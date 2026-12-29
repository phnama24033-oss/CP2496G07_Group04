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
import com.antravel.account.service.ContactChangeBean;
import com.antravel.common.BusinessException;
import java.io.IOException;
import org.primefaces.event.FileUploadEvent;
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
 * ảnh đại diện). Đổi email hoặc số điện thoại phải xác thực bằng OTP.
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

	@EJB
	private ContactChangeBean contactChange;

	private boolean editing;
	// EMAIL, PHONE hoặc null khi không đổi
	private String contactType;
	private String newContact;
	private String otp;
	private boolean codeSent;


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
			FacesContext.getCurrentInstance().getExternalContext()
					.getSessionMap().put("avatarUrl",
							profile.getAvatarUrl() == null ? ""
							: profile.getAvatarUrl());
			editing = false;
			loadProfile();
		}
		// Lưu lỗi thì giữ nguyên dữ liệu đang nhập
	}

	public void actionEdit() {
		editing = true;
		actionCancelContact();
	}

	public void actionCancel() {
		editing = false;
		loadProfile();
	}

	/** Nhận ảnh chọn từ máy; chỉ ghi vào tài khoản khi nhấn Lưu. */
	public void handleAvatarUpload(FileUploadEvent event) {
		try {
			profile.setAvatarUrl("/avatar-image/"
					+ AvatarStorage.store(event.getFile().getContent()));
		} catch (BusinessException e) {
			addError(e.getMessage());
		} catch (IOException e) {
			addError("Không thể lưu ảnh. Vui lòng thử lại.");
		}
	}

	public void actionChangeEmail() {
		startContact(ContactChangeBean.EMAIL);
	}

	public void actionChangePhone() {
		startContact(ContactChangeBean.PHONE);
	}

	private void startContact(String type) {
		contactType = type;
		newContact = null;
		otp = null;
		codeSent = false;
	}

	public void actionCancelContact() {
		startContact(null);
	}

	public void actionSendCode() {
		if (runAction(() -> contactChange.requestChange(getCurrentUserId(),
				contactType, newContact), "Đã gửi mã OTP.")) {
			codeSent = true;
		}
	}

	public void actionConfirmCode() {
		if (runAction(() -> contactChange.confirmChange(getCurrentUserId(),
				contactType, otp), "Đã cập nhật thông tin liên hệ.")) {
			actionCancelContact();
			loadProfile();
		}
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

	public java.time.LocalDate getToday() {
		return java.time.LocalDate.now();
	}

	public boolean isEditing() {
		return editing;
	}

	public String getContactType() {
		return contactType;
	}

	public boolean isCodeSent() {
		return codeSent;
	}

	public String getNewContact() {
		return newContact;
	}

	public void setNewContact(String newContact) {
		this.newContact = newContact;
	}

	public String getOtp() {
		return otp;
	}

	public void setOtp(String otp) {
		this.otp = otp;
	}

	public String getRoleLabel() {
		return roleLabel;
	}
}
