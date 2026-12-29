//--------------------------- MAIN ---------------------------//
//  Filename	:	ResetRequestController.java
//  Purpose		:	Backing bean Admin cap ma dat lai mat khau cho tai khoan SDT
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
import com.antravel.account.service.ResetRequest;
import com.antravel.common.BaseController;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Backing bean của AC_DSResetRequest.xhtml: Admin xem yêu cầu đặt lại mật
 * khẩu của tài khoản số điện thoại, xác minh người yêu cầu (gọi điện) rồi cấp
 * mã OTP hoặc từ chối. Mã chỉ hiện một lần ngay sau khi cấp.
 * @author Project Team
 */
@Named
@ViewScoped
public class ResetRequestController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private AccountService accountService;

	private List<ResetRequest> requestList = new ArrayList<ResetRequest>();
	private String grantedCode;
	private String grantedName;


	// Constructors -------------------------------------------------

	public ResetRequestController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	@PostConstruct
	public void init() {
		loadRequestList();
	}

	/**
	 * Khi Admin nhấn nút Cấp mã
	 * @author Project Team
	 * @param request Dòng được chọn
	 */
	public void actionGrant(ResetRequest request) {
		grantedCode = null;
		grantedName = null;
		try {
			grantedCode = accountService.grantReset(getCurrentUserId(),
					request.getTokenId());
			grantedName = request.getFullName();
		} catch (com.antravel.common.BusinessException e) {
			addError(e.getMessage());
		}
		loadRequestList();
	}

	/**
	 * Khi Admin nhấn nút Từ chối
	 * @author Project Team
	 * @param request Dòng được chọn
	 */
	public void actionReject(ResetRequest request) {
		grantedCode = null;
		runAction(() -> accountService.rejectReset(getCurrentUserId(),
				request.getTokenId()), "Đã từ chối yêu cầu.");
		loadRequestList();
	}

	public void actionRefresh() {
		loadRequestList();
	}

	public void actionCloseCode() {
		grantedCode = null;
		grantedName = null;
	}


	// Methods ---------------------------------------------------

	private void loadRequestList() {
		try {
			requestList = accountService.findResetRequests(
					getCurrentUserId());
		} catch (com.antravel.common.BusinessException e) {
			addError(e.getMessage());
		}
	}


	// Getters and Setters ----------------------------------------

	public List<ResetRequest> getRequestList() {
		return requestList;
	}

	public String getGrantedCode() {
		return grantedCode;
	}

	public String getGrantedName() {
		return grantedName;
	}

	public boolean getShowCode() {
		return grantedCode != null;
	}
}
