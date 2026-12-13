//--------------------------- MAIN ---------------------------//
//  Filename	:	AccountService.java
//  Purpose		:	Tài khoản, đăng nhập, phân quyền
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.account.service;

import com.antravel.entity.UserAccount;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Tài khoản, đăng nhập, phân quyền. Module: account. Được gọi bởi: Mọi module
 * (findUser).
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface AccountService {

	/**
	 * Đăng nhập bằng email hoặc số điện thoại; sai nhiều lần thì khóa tạm
	 * @author Project Team
	 * @param account Email hoặc số điện thoại
	 * @param password Mật khẩu
	 * @return UserAccount tương ứng
	 */
	UserAccount login(String account, String password);

	/**
	 * Đăng nhập bằng Google, tự tạo tài khoản khách nếu chưa có
	 * @author Project Team
	 * @param googleId Mã tài khoản Google
	 * @param email Email
	 * @param fullName Họ tên
	 * @return UserAccount tương ứng
	 */
	UserAccount loginGoogle(String googleId, String email, String fullName);

	/**
	 * Khách đăng ký bằng số điện thoại
	 * @author Project Team
	 * @param phone Số điện thoại
	 * @param fullName Họ tên
	 * @param password Mật khẩu
	 * @return UserAccount tương ứng
	 */
	UserAccount registerCustomer(String phone, String fullName,
			String password);

	/**
	 * Xác thực số điện thoại bằng mã gửi về
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param code Mã xác nhận
	 */
	void verifyPhone(Integer userId, String code);

	/**
	 * Đổi mật khẩu
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param oldPassword Mật khẩu cũ
	 * @param newPassword Mật khẩu mới
	 */
	void changePassword(Integer userId, String oldPassword, String newPassword);

	/**
	 * Gửi mã đặt lại mật khẩu
	 * @author Project Team
	 * @param account Email hoặc số điện thoại
	 */
	void requestReset(String account);

	/**
	 * Đặt lại mật khẩu bằng mã nhận được
	 * @author Project Team
	 * @param token Mã đặt lại mật khẩu
	 * @param newPassword Mật khẩu mới
	 */
	void resetPassword(String token, String newPassword);

	/**
	 * Lấy thông tin một tài khoản
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @return UserAccount tương ứng
	 */
	UserAccount findUser(Integer userId);

	/**
	 * Người dùng sửa thông tin cá nhân
	 * @author Project Team
	 * @param profile Thông tin cá nhân
	 * @return UserAccount tương ứng
	 */
	UserAccount updateProfile(UserAccount profile);

	/**
	 * Quản trị viên tạo tài khoản nhân viên
	 * @author Project Team
	 * @param adminId Mã quản trị viên
	 * @param staff Thông tin nhân viên
	 * @param password Mật khẩu
	 * @return UserAccount tương ứng
	 */
	UserAccount createStaff(Integer adminId, UserAccount staff,
			String password);

	/**
	 * Khóa hoặc mở khóa tài khoản
	 * @author Project Team
	 * @param adminId Mã quản trị viên
	 * @param userId Mã người dùng
	 * @param locked true để khóa
	 */
	void changeLock(Integer adminId, Integer userId, boolean locked);

	/**
	 * Danh sách tài khoản theo vai trò
	 * @author Project Team
	 * @param roleName Vai trò
	 * @return Danh sách UserAccount
	 */
	List<UserAccount> findUsers(String roleName);
}
