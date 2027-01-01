//--------------------------- MAIN ---------------------------//
//  Filename	:	RoleBean.java
//  Purpose		:	Cho giao dien biet vai tro de an/hien menu
//  Create date	:	13/12/2026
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
import com.antravel.common.IConstants;
import com.antravel.common.RoleAccess;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean dùng trong menu và trang chủ: #{roleBean.canAccess('/X.xhtml')},
 * #{roleBean.hasRole('ADMIN,OPERATOR')}, #{roleBean.homeOutcome}...
 * @author Project Team
 */
@Named("roleBean")
@RequestScoped
public class RoleBean extends BaseController implements Serializable {

	private static final long serialVersionUID = 1L;


	@EJB
	private AccountService accountService;

	// Methods ---------------------------------------------------

	/** @return đường dẫn ảnh đại diện, chuỗi rỗng nếu chưa có */
	public String getAvatarUrl() {
		if (getCurrentUserId() == null) {
			return "";
		}
		java.util.Map<String, Object> session = FacesContext
				.getCurrentInstance().getExternalContext().getSessionMap();
		Object url = session.get("avatarUrl");
		if (url == null) {
			com.antravel.entity.UserAccount user =
					accountService.findUser(getCurrentUserId());
			url = user == null || user.getAvatarUrl() == null
					? "" : user.getAvatarUrl();
			session.put("avatarUrl", url);
		}
		return url.toString();
	}

	/** @return true nếu đã đăng nhập */
	public boolean isLoggedIn() {
		return getCurrentUserId() != null;
	}

	/**
	 * Vai trò hiện tại có nằm trong danh sách không.
	 * @param roles Danh sách vai trò cách nhau dấu phẩy, ví dụ "ADMIN,GUIDE"
	 * @return true nếu có
	 */
	public boolean hasRole(String roles) {
		String current = getCurrentRole();

		if (current == null || roles == null) {
			return false;
		}
		for (String role : roles.split(",")) {
			if (current.equals(role.trim())) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Dùng cùng bảng luật với AuthFilter để menu không lệch quyền.
	 * @param path Đường dẫn trang, ví dụ /DM_DSCategory.xhtml
	 * @return true nếu vai trò hiện tại được vào trang
	 */
	public boolean canAccess(String path) {
		return RoleAccess.isAllowed(getCurrentRole(), path);
	}

	public boolean isAdmin() {
		return IConstants.ROLE_ADMIN.equals(getCurrentRole());
	}

	public boolean isCustomer() {
		return IConstants.ROLE_CUSTOMER.equals(getCurrentRole());
	}

	public boolean isGuide() {
		return IConstants.ROLE_GUIDE.equals(getCurrentRole());
	}

	public boolean isStaff() {
		return RoleAccess.isStaff(getCurrentRole());
	}

	/** @return Outcome trang chủ của vai trò hiện tại */
	public String getHomeOutcome() {
		return "/" + RoleAccess.homePage(getCurrentRole());
	}

	public String getRoleLabel() {
		return RoleAccess.roleLabel(getCurrentRole());
	}

	public String getRoleLabelKey() {
		String role = getCurrentRole();
		if (IConstants.ROLE_ADMIN.equals(role)) {
			return "role.admin";
		}
		if (IConstants.ROLE_OPERATOR.equals(role)) {
			return "role.operator";
		}
		if (IConstants.ROLE_GUIDE.equals(role)) {
			return "role.guide";
		}
		if (IConstants.ROLE_ACCOUNTANT.equals(role)) {
			return "role.accountant";
		}
		if (IConstants.ROLE_CUSTOMER.equals(role)) {
			return "role.customer";
		}
		return "role.unknown";
	}

	public String getFullName() {
		return (String) FacesContext.getCurrentInstance()
				.getExternalContext().getSessionMap().get("fullName");
	}

	/** @return true nếu đã đăng nhập và không phải phiên Google */
	public boolean isPasswordChangeAllowed() {
		return isLoggedIn() && !Boolean.TRUE.equals(jakarta.faces.context
				.FacesContext.getCurrentInstance().getExternalContext()
				.getSessionMap().get("googleLogin"));
	}
}
