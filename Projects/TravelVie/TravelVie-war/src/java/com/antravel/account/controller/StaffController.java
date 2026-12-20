//--------------------------- MAIN ---------------------------//
//  Filename	:	StaffController.java
//  Purpose		:	Backing bean admin tao va quan ly tai khoan nhan vien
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
import com.antravel.entity.UserAccount;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Backing bean của trang AC_DSStaff.xhtml và UI_AC_CNStaff.xhtml: quản trị
 * viên xem danh sách, tạo mới, khóa/mở khóa tài khoản nhân viên (điều hành,
 * hướng dẫn viên, kế toán). Điều hành đã bao gồm việc tạo tour..
 * @author Project Team
 */
@Named
@ViewScoped
public class StaffController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final String[] STAFF_ROLES = {
		IConstants.ROLE_OPERATOR, IConstants.ROLE_GUIDE,
		IConstants.ROLE_ACCOUNTANT};

	// Private variables ---------------------------------------------

	@EJB
	private AccountService accountService;

	private List<UserAccount> staffList = new ArrayList<UserAccount>();
	private UserAccount updateStaff = new UserAccount();
	private String password;
	private String confirmPassword;
	private String filterRole;
	private boolean showEdit;


	// Constructors -------------------------------------------------

	public StaffController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	@PostConstruct
	public void init() {
		loadStaffList();
	}

	/**
	 * Khi quản trị viên nhấn nút Thêm nhân viên
	 * @author Project Team
	 */
	public void preAddStaff() {
		updateStaff = new UserAccount();
		updateStaff.setRoleName(IConstants.ROLE_OPERATOR);
		password = null;
		confirmPassword = null;
		showEdit = true;
	}

	/**
	 * Khi quản trị viên nhấn nút Sửa
	 * @author Project Team
	 * @param staff Dòng được chọn
	 */
	public void preEditStaff(UserAccount staff) {
		// Sửa trên bản sao để bấm Hủy thì dòng trong bảng không bị đổi
		UserAccount copy = new UserAccount();

		copy.setUserId(staff.getUserId());
		copy.setRoleName(staff.getRoleName());
		copy.setFullName(staff.getFullName());
		copy.setEmail(staff.getEmail());
		copy.setPhone(staff.getPhone());
		copy.setBirthDate(staff.getBirthDate());
		copy.setGender(staff.getGender());
		copy.setAddress(staff.getAddress());
		updateStaff = copy;
		password = null;
		confirmPassword = null;
		showEdit = true;
	}

	/**
	 * Khi quản trị viên nhấn nút Lưu (thêm mới hoặc sửa)
	 * @author Project Team
	 */
	public void actionSaveStaff() {
		boolean saved = false;

		if (getEditing()) {
			saved = runAction(() -> accountService.updateStaff(
					getCurrentUserId(), updateStaff),
					"Đã cập nhật thông tin nhân viên.");
			if (saved) {
				showEdit = false;
				loadStaffList();
			}
			return;
		}
		if (password == null || !password.equals(confirmPassword)) {
			addError("Mật khẩu nhập lại không khớp.");
			return;
		}
		saved = runAction(() -> accountService.createStaff(
				getCurrentUserId(), updateStaff, password),
				"Đã tạo tài khoản nhân viên.");
		if (saved) {
			showEdit = false;
			password = null;
			confirmPassword = null;
			loadStaffList();
		}
	}

	/**
	 * Khi quản trị viên nhấn nút Hủy
	 * @author Project Team
	 */
	public void actionCancel() {
		showEdit = false;
	}

	/**
	 * Khi quản trị viên nhấn nút Khóa / Mở khóa
	 * @author Project Team
	 * @param staff Dòng được chọn
	 */
	public void actionChangeLock(UserAccount staff) {
		boolean lock = !isLocked(staff);

		runAction(() -> accountService.changeLock(getCurrentUserId(),
				staff.getUserId(), lock),
				lock ? "Đã khóa tài khoản." : "Đã mở khóa tài khoản.");
		loadStaffList();
	}

	public void actionChangeFilter() {
		loadStaffList();
	}


	// Methods ---------------------------------------------------

	public boolean isLocked(UserAccount staff) {
		return IConstants.USER_LOCKED.equals(staff.getStatus());
	}

	private void loadStaffList() {
		List<UserAccount> result = new ArrayList<UserAccount>();

		if (filterRole != null && !filterRole.isEmpty()) {
			result.addAll(accountService.findUsers(filterRole));
		} else {
			for (String role : STAFF_ROLES) {
				result.addAll(accountService.findUsers(role));
			}
			result.sort((a, b) -> a.getFullName()
					.compareToIgnoreCase(b.getFullName()));
		}
		staffList = result;
	}


	// Getters and Setters ----------------------------------------

	public List<UserAccount> getStaffList() {
		return staffList;
	}

	public UserAccount getUpdateStaff() {
		return updateStaff;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getConfirmPassword() {
		return confirmPassword;
	}

	public void setConfirmPassword(String confirmPassword) {
		this.confirmPassword = confirmPassword;
	}

	public String getFilterRole() {
		return filterRole;
	}

	public void setFilterRole(String filterRole) {
		this.filterRole = filterRole;
	}

	public boolean getShowEdit() {
		return showEdit;
	}

	/** @return true nếu đang sửa nhân viên có sẵn, false nếu đang thêm mới */
	public boolean getEditing() {
		return updateStaff.getUserId() != null;
	}
}
