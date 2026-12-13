//--------------------------- MAIN ---------------------------//
//  Filename	:	AccountController.java
//  Purpose		:	Backing bean dang ky, dang nhap, doi mat khau
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.account.controller;

import com.antravel.account.servlet.GoogleConfig;
import com.antravel.account.service.AccountService;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.RoleAccess;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import java.io.Serializable;
import java.util.Map;

/**
 * Backing bean của các trang AC_Login, AC_Register, AC_CNPassword và nút
 * Đăng xuất trên menu. Đăng nhập thành công thì ghi vào session các khóa
 * userId, roleName, fullName để mọi controller khác đọc qua BaseController.
 * @author Project Team
 */
@Named
@RequestScoped
public class AccountController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final String LOGIN_PAGE = "AC_Login?faces-redirect=true";

	// Private variables ---------------------------------------------

	@EJB
	private AccountService accountService;

	private String account;
	private String password;
	private String fullName;
	private String phone;
	private String confirmPassword;
	private String oldPassword;
	private String newPassword;
	private String externalError;
	private boolean externalErrorLoaded;


	// Constructors -------------------------------------------------

	public AccountController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	/**
	 * Khi người dùng nhấn nút Đăng nhập
	 * @author Project Team
	 * @return Trang kế tiếp, null nếu đăng nhập thất bại
	 */
	public String actionLogin() {
		UserAccount user = null;
		ExternalContext context = null;
		Map<String, Object> sessionMap = null;

		try {
			user = accountService.login(account, password);
		} catch (BusinessException e) {
			addError(e.getMessage());
			password = null;
			return null;
		}
		// Hủy session cũ, tạo session mới để chống chiếm phiên
		context = FacesContext.getCurrentInstance().getExternalContext();
		context.invalidateSession();
		sessionMap = context.getSessionMap();
		sessionMap.put("userId", user.getUserId());
		sessionMap.put("roleName", user.getRoleName());
		sessionMap.put("fullName", user.getFullName());
		// Chuyển tới trang chủ đúng vai trò
		return RoleAccess.homePage(user.getRoleName())
				+ "?faces-redirect=true";
	}

	/**
	 * Khi khách nhấn nút Đăng ký
	 * @author Project Team
	 * @return Trang kế tiếp, null nếu dữ liệu chưa hợp lệ
	 */
	public String actionRegister() {
		if (password == null || !password.equals(confirmPassword)) {
			addError("Mật khẩu nhập lại không khớp.");
			return null;
		}
		try {
			accountService.registerCustomer(phone, fullName, password);
		} catch (BusinessException e) {
			addError(e.getMessage());
			return null;
		}
		addInfo("Đăng ký thành công. Hãy đăng nhập.");
		FacesContext.getCurrentInstance().getExternalContext().getFlash()
				.setKeepMessages(true);
		return LOGIN_PAGE;
	}

	/**
	 * Khi người dùng nhấn Đăng xuất
	 * @author Project Team
	 * @return Trang đăng nhập
	 */
	public String actionLogout() {
		FacesContext.getCurrentInstance().getExternalContext()
				.invalidateSession();
		return LOGIN_PAGE;
	}

	/**
	 * Khi người dùng nhấn nút Đổi mật khẩu
	 * @author Project Team
	 * @return Trang kế tiếp, null nếu dữ liệu chưa hợp lệ
	 */
	public String actionChangePassword() {
		if (newPassword == null || !newPassword.equals(confirmPassword)) {
			addError("Mật khẩu mới nhập lại không khớp.");
			return null;
		}
		try {
			accountService.changePassword(getCurrentUserId(), oldPassword,
					newPassword);
		} catch (BusinessException e) {
			addError(e.getMessage());
			return null;
		}
		addInfo("Đã đổi mật khẩu.");
		return null;
	}


	// Đăng nhập Google -------------------------------------------

	/** @return true nếu đã cấu hình Google Client ID (hiện nút Google) */
	public boolean isGoogleEnabled() {
		return GoogleConfig.getClientId(servletContext()) != null;
	}

	public String getGoogleClientId() {
		return GoogleConfig.getClientId(servletContext());
	}

	/** Địa chỉ đầy đủ mà Google gửi token về. */
	public String getGoogleLoginUri() {
		HttpServletRequest request = (HttpServletRequest)
				FacesContext.getCurrentInstance().getExternalContext()
						.getRequest();
		int port = request.getServerPort();
		boolean defaultPort = port == 80 || port == 443;

		return request.getScheme() + "://" + request.getServerName()
				+ (defaultPort ? "" : ":" + port) + request.getContextPath()
				+ "/auth/google";
	}

	/**
	 * Lỗi do GoogleLoginServlet để lại trong session; đọc một lần rồi xóa.
	 * @return Nội dung lỗi, null nếu không có
	 */
	public String getExternalError() {
		Map<String, Object> sessionMap = null;

		if (!externalErrorLoaded) {
			sessionMap = FacesContext.getCurrentInstance()
					.getExternalContext().getSessionMap();
			externalError = (String) sessionMap.remove("authError");
			externalErrorLoaded = true;
		}
		return externalError;
	}

	private ServletContext servletContext() {
		return (ServletContext) FacesContext.getCurrentInstance()
				.getExternalContext().getContext();
	}


	// Getters and Setters ----------------------------------------

	public String getAccount() {
		return account;
	}

	public void setAccount(String account) {
		this.account = account;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public String getConfirmPassword() {
		return confirmPassword;
	}

	public void setConfirmPassword(String confirmPassword) {
		this.confirmPassword = confirmPassword;
	}

	public String getOldPassword() {
		return oldPassword;
	}

	public void setOldPassword(String oldPassword) {
		this.oldPassword = oldPassword;
	}

	public String getNewPassword() {
		return newPassword;
	}

	public void setNewPassword(String newPassword) {
		this.newPassword = newPassword;
	}
}
