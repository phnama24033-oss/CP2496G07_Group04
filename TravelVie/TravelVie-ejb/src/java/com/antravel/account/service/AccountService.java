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
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	25/12/2026
//  Content		:	Đăng ký bằng email/SĐT, xác thực email OTP
//  ChangedSign	:	@regotp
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
	 * Khách đăng ký bằng email hoặc số điện thoại
	 * @author Project Team
	 * @param account Email hoặc số điện thoại
	 * @param fullName Họ tên
	 * @param password Mật khẩu
	 * @return UserAccount tương ứng
	 */
	UserAccount registerCustomer(String account, String fullName,
			String password);

	/**
	 * Kích hoạt tài khoản mới đăng ký. Phải đúng cả
	 * mật khẩu đã đặt và mã OTP gửi tới email/SĐT.
	 * @author Project Team
	 * @param account Email hoặc số điện thoại đã đăng ký
	 * @param password Mật khẩu đã đặt lúc đăng ký
	 * @param code Mã OTP 6 số
	 */
	void verifyRegistration(String account, String password, String code);

	/**
	 * Gửi lại mã xác thực (cách nhau ít nhất 1 phút)
	 * @author Project Team
	 * @param account Email hoặc SĐT đang chờ xác thực
	 */
	void resendVerifyCode(String account);

	/**
	 * Đổi mật khẩu
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param oldPassword Mật khẩu cũ
	 * @param newPassword Mật khẩu mới
	 */
	void changePassword(Integer userId, String oldPassword, String newPassword);

	/** Phương thức khôi phục: mã OTP gửi tới email. */
	String RESET_VIA_EMAIL = "EMAIL";

	/** Phương thức khôi phục: quản trị viên xác minh rồi cấp mã. */
	String RESET_VIA_ADMIN = "ADMIN";

	/** Phương thức khôi phục: mã OTP gửi bằng SMS. */
	String RESET_VIA_SMS = "SMS";

	/**
	 * Bước 2 quên mật khẩu: xác định phương thức theo thứ người dùng nhập.
	 * Nhập email thì gửi OTP 6 số tới email (hiệu lực 5 phút). Nhập số điện
	 * thoại thì tạo yêu cầu chờ quản trị viên xác minh và cấp mã. Luôn trả về
	 * giống nhau dù tài khoản có tồn tại hay không.
	 * @author Project Team
	 * @param account Email hoặc số điện thoại
	 * @return RESET_VIA_EMAIL hoặc RESET_VIA_ADMIN
	 */
	String requestReset(String account);

	/**
	 * Bước 3 quên mật khẩu: kiểm tra mã OTP. Mỗi mã dùng một lần, sai quá
	 * nhiều lần thì khóa tạm.
	 * @author Project Team
	 * @param account Email hoặc số điện thoại đã nhập ở bước 2
	 * @param code Mã OTP 6 số
	 * @return Phiếu cho phép đặt lại mật khẩu (dùng cho resetPassword)
	 */
	String verifyResetCode(String account, String code);

	/**
	 * Bước 4 quên mật khẩu: đặt mật khẩu mới bằng phiếu nhận được ở bước 3
	 * @author Project Team
	 * @param ticket Phiếu từ verifyResetCode
	 * @param newPassword Mật khẩu mới
	 */
	void resetPassword(String ticket, String newPassword);

	/**
	 * Quản trị viên xem các yêu cầu đặt lại mật khẩu của tài khoản số điện
	 * thoại đang chờ xử lý
	 * @author Project Team
	 * @param adminId Mã quản trị viên
	 * @return Danh sách ResetRequest
	 */
	List<ResetRequest> findResetRequests(Integer adminId);

	/**
	 * Quản trị viên cấp mã OTP sau khi xác minh người yêu cầu. Mã trả về
	 * chỉ có lần này, quản trị viên đọc cho khách qua điện thoại.
	 * @author Project Team
	 * @param adminId Mã quản trị viên
	 * @param requestId Mã yêu cầu (ResetRequest.tokenId)
	 * @return Mã OTP 6 số
	 */
	String grantReset(Integer adminId, Integer requestId);

	/**
	 * Quản trị viên từ chối yêu cầu đặt lại mật khẩu
	 * @author Project Team
	 * @param adminId Mã quản trị viên
	 * @param requestId Mã yêu cầu (ResetRequest.tokenId)
	 */
	void rejectReset(Integer adminId, Integer requestId);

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

	/**
	 * Quản trị viên sửa thông tin và đổi vai trò nhân viên. Không sửa
	 * được tài khoản quản trị viên hoặc khách hàng.
	 * @author Project Team
	 * @param adminId Mã quản trị viên
	 * @param staff Thông tin mới (có userId và roleName)
	 * @return UserAccount tương ứng
	 */
	UserAccount updateStaff(Integer adminId, UserAccount staff);
}
