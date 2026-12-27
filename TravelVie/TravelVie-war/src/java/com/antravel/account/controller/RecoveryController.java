//--------------------------- MAIN ---------------------------//
//  Filename	:	RecoveryController.java
//  Purpose		:	Backing bean quen mat khau (OTP)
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
import com.antravel.common.BusinessException;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.Map;

/**
 * Backing bean của AC_ForgotPassword (bước 1-2), AC_ResetOtp (bước 3) và
 * AC_ResetPassword (bước 4). Các trang này công khai (chưa đăng nhập).
 * Tài khoản đang khôi phục và phiếu đặt lại được nhớ trong session với khóa
 * "resetAccount" và "resetTicket".
 * @author Project Team
 */
@Named
@RequestScoped
public class RecoveryController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final String LOGIN_PAGE = "AC_Login?faces-redirect=true";
	private static final String OTP_PAGE = "AC_ResetOtp?faces-redirect=true";
	private static final String RESET_PAGE =
			"AC_ResetPassword?faces-redirect=true";
	private static final String ACCOUNT_KEY = "resetAccount";
	private static final String TICKET_KEY = "resetTicket";

	// Private variables ---------------------------------------------

	@EJB
	private AccountService accountService;

	private String account;
	private String code;
	private String newPassword;
	private String confirmPassword;


	// Constructors -------------------------------------------------

	public RecoveryController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	/**
	 * Bước 1-2: người dùng nhấn Tiếp tục trên trang quên mật khẩu. Email thì
	 * gửi OTP, số điện thoại thì gửi yêu cầu cho quản trị viên.
	 * @author Project Team
	 * @return Trang nhập mã, null nếu dữ liệu chưa hợp lệ
	 */
	public String actionRequestReset() {
		String method = null;

		try {
			method = accountService.requestReset(account);
		} catch (BusinessException e) {
			addError(e.getMessage());
			return null;
		}
		sessionMap().put(ACCOUNT_KEY, account.trim());
		sessionMap().remove(TICKET_KEY);
		if (AccountService.RESET_VIA_EMAIL.equals(method)) {
			addInfo("Nếu email đã đăng ký, mã OTP gồm 6 chữ số đã được gửi. "
					+ "Mã có hiệu lực trong 5 phút.");
		} else {
			addInfo("Yêu cầu đã được gửi tới quản trị viên. Sau khi xác minh "
					+ "danh tính, quản trị viên sẽ cấp mã OTP cho bạn qua "
					+ "điện thoại. Hãy nhập mã vào ô bên dưới.");
		}
		keepMessages();
		return OTP_PAGE;
	}

	/**
	 * Bước 3: người dùng nhấn Xác nhận mã OTP
	 * @author Project Team
	 * @return Trang đặt mật khẩu, null nếu mã chưa đúng
	 */
	public String actionVerifyCode() {
		String ticket = null;

		try {
			ticket = accountService.verifyResetCode(getAccount(), code);
		} catch (BusinessException e) {
			addError(e.getMessage());
			code = null;
			return null;
		}
		sessionMap().put(TICKET_KEY, ticket);
		return RESET_PAGE;
	}

	/**
	 * Bước 3: người dùng nhấn Gửi lại mã (chỉ gửi lại được sau 1 phút)
	 * @author Project Team
	 */
	public void actionResendCode() {
		boolean done = runAction(() -> accountService.requestReset(
				getAccount()), null);

		if (done) {
			addInfo("Nếu có thể gửi lại, mã mới đã được gửi. Mỗi lần gửi cách "
					+ "nhau ít nhất 1 phút.");
		}
	}

	/**
	 * Bước 4: người dùng nhấn Đặt lại mật khẩu
	 * @author Project Team
	 * @return Trang đăng nhập, null nếu dữ liệu chưa hợp lệ
	 */
	public String actionResetPassword() {
		if (newPassword == null || !newPassword.equals(confirmPassword)) {
			addError("Mật khẩu nhập lại không khớp.");
			return null;
		}
		try {
			accountService.resetPassword(getTicket(), newPassword);
		} catch (BusinessException e) {
			addError(e.getMessage());
			return null;
		}
		sessionMap().remove(TICKET_KEY);
		sessionMap().remove(ACCOUNT_KEY);
		addInfo("Đã đặt lại mật khẩu. Hãy đăng nhập.");
		keepMessages();
		return LOGIN_PAGE;
	}


	// Methods ---------------------------------------------------

	/** @return true nếu đã nhập đúng OTP và được phép đặt mật khẩu mới */
	public boolean isHasTicket() {
		return getTicket() != null;
	}

	private String getTicket() {
		return (String) sessionMap().get(TICKET_KEY);
	}

	private Map<String, Object> sessionMap() {
		return FacesContext.getCurrentInstance().getExternalContext()
				.getSessionMap();
	}

	private void keepMessages() {
		FacesContext.getCurrentInstance().getExternalContext().getFlash()
				.setKeepMessages(true);
	}


	// Getters and Setters ----------------------------------------

	/** Lấy từ ô nhập; nếu trống thì dùng tài khoản đã nhập ở bước 1. */
	public String getAccount() {
		if (account == null || account.trim().isEmpty()) {
			account = (String) sessionMap().get(ACCOUNT_KEY);
		}
		return account;
	}

	public void setAccount(String account) {
		this.account = account;
	}

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public String getNewPassword() {
		return newPassword;
	}

	public void setNewPassword(String newPassword) {
		this.newPassword = newPassword;
	}

	public String getConfirmPassword() {
		return confirmPassword;
	}

	public void setConfirmPassword(String confirmPassword) {
		this.confirmPassword = confirmPassword;
	}
}
