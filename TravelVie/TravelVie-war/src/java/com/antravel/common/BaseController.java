//--------------------------- MAIN ---------------------------//
//  Filename	:	BaseController.java
//  Purpose		:	Lop cha cua moi backing bean
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.common;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import com.antravel.i18n.UiMessageLocalizer;
import java.io.Serializable;

/**
 * Lớp cha của mọi controller: lấy người dùng đang đăng nhập, hiện thông báo
 * và bắt BusinessException.
 * @author Project Team
 */
public abstract class BaseController implements Serializable {

	private static final long serialVersionUID = 1L;

	// Methods ---------------------------------------------------

	/**
	 * Mã người dùng đang đăng nhập. Module account ghi vào session khi
	 * đăng nhập thành công với khóa "userId".
	 * @return Mã người dùng, null nếu chưa đăng nhập
	 */
	protected Integer getCurrentUserId() {
		return (Integer) FacesContext.getCurrentInstance()
				.getExternalContext().getSessionMap().get("userId");
	}

	/**
	 * Vai trò người dùng đang đăng nhập (session khóa "roleName").
	 * @return Vai trò, so sánh với IConstants.ROLE_...
	 */
	protected String getCurrentRole() {
		return (String) FacesContext.getCurrentInstance()
				.getExternalContext().getSessionMap().get("roleName");
	}

	protected void addInfo(String message) {
		FacesContext.getCurrentInstance().addMessage(null,
				new FacesMessage(FacesMessage.SEVERITY_INFO,
						UiMessageLocalizer.localize(message), null));
	}

	protected void addError(String message) {
		FacesContext.getCurrentInstance().addMessage(null,
				new FacesMessage(FacesMessage.SEVERITY_ERROR,
						UiMessageLocalizer.localize(message), null));
	}

	/**
	 * Chạy một thao tác, lỗi nghiệp vụ thì hiện thông báo lỗi.
	 * @param action Thao tác cần chạy
	 * @param success Thông báo khi thành công, null nếu không cần
	 * @return true nếu thành công
	 */
	protected boolean runAction(Runnable action, String success) {
		try {
			action.run();
			if (success != null) {
				addInfo(success);
			}
			return true;
		} catch (com.antravel.common.BusinessException e) {
			addError(e.getMessage());
			return false;
		}
	}
}
