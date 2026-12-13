//--------------------------- MAIN ---------------------------//
//  Filename	:	AccountServiceImpl.java
//  Purpose		:	Cai dat dang ky, dang nhap, tai khoan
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

import com.antravel.account.util.PasswordUtil;
import com.antravel.common.AbstractService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.PersistenceException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Cài đặt AccountService: đăng ký, đăng nhập, khóa tạm, đổi mật khẩu,
 * quản lý tài khoản. Các hàm Google, xác thực số điện thoại và quên mật
 * khẩu chưa cài đặt vì cần dịch vụ bên ngoài (Google, SMS, email).
 * @author Project Team
 */
@Stateless
public class AccountServiceImpl extends AbstractService
		implements AccountService {

	private static final int MIN_PASSWORD_LENGTH = 8;
	private static final String PHONE_PATTERN = "^0\\d{9}$";
	private static final String EMAIL_PATTERN =
			"^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";
	private static final String LOGIN_ERROR =
			"Tài khoản hoặc mật khẩu không đúng.";
	private static final DateTimeFormatter TIME_FORMAT =
			DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

	@EJB
	private LoginAttemptBean loginAttemptBean;


	// Methods ---------------------------------------------------

	@Override
	public UserAccount login(String account, String password) {
		String key = normalizeAccount(account);
		UserAccount user = null;

		check(key != null && password != null && !password.isEmpty(),
				LOGIN_ERROR);
		user = findByAccount(key);
		check(user != null, LOGIN_ERROR);
		checkLoginAllowed(user);
		if (!PasswordUtil.matches(password, user.getPasswordHash())) {
			throw new BusinessException(failureMessage(
					loginAttemptBean.recordFailure(user.getUserId())));
		}
		user.setFailedCount(0);
		user.setLockedUntil(null);
		return user;
	}

	/**
	 * Đăng nhập bằng Google. Email phải do servlet xác minh với Google trước
	 * khi gọi hàm này. Chưa có tài khoản thì tạo tài khoản KHÁCH HÀNG; tài
	 * khoản nhân viên (ADMIN, OPERATOR...) không được vào bằng Google.
	 */
	@Override
	public UserAccount loginGoogle(String googleId, String email,
			String fullName) {
		String mail = email == null ? null : email.trim().toLowerCase();
		UserAccount user = null;
		List<UserAccount> userList = null;

		check(googleId != null && !googleId.isEmpty() && mail != null
				&& mail.matches(EMAIL_PATTERN),
				"Không lấy được thông tin tài khoản Google.");
		userList = em.createQuery("SELECT u FROM UserAccount u "
				+ "WHERE u.googleId = :gid OR u.email = :mail",
				UserAccount.class)
				.setParameter("gid", googleId)
				.setParameter("mail", mail)
				.getResultList();
		for (UserAccount item : userList) {
			if (googleId.equals(item.getGoogleId())) {
				user = item;
				break;
			}
			if (user == null) {
				user = item;
			}
		}
		if (user == null) {
			return createGoogleCustomer(googleId, mail, fullName);
		}
		check(IConstants.ROLE_CUSTOMER.equals(user.getRoleName()),
				"Tài khoản nhân viên vui lòng đăng nhập bằng email và mật khẩu.");
		check(user.getGoogleId() == null
				|| googleId.equals(user.getGoogleId()),
				"Email này đã liên kết với một tài khoản Google khác.");
		checkLoginAllowed(user);
		if (user.getGoogleId() == null) {
			user.setGoogleId(googleId);
		}
		user.setFailedCount(0);
		user.setLockedUntil(null);
		return user;
	}

	@Override
	public UserAccount registerCustomer(String phone, String fullName,
			String password) {
		String normalPhone = normalizePhone(phone);
		UserAccount user = new UserAccount();

		check(normalPhone != null && normalPhone.matches(PHONE_PATTERN),
				"Số điện thoại phải gồm 10 số và bắt đầu bằng 0.");
		check(fullName != null && !fullName.trim().isEmpty()
				&& fullName.trim().length() <= 100,
				"Họ tên không được để trống và tối đa 100 ký tự.");
		checkPassword(password);
		check(!exists("phone", normalPhone),
				"Số điện thoại đã được đăng ký.");
		user.setRoleName(IConstants.ROLE_CUSTOMER);
		user.setFullName(fullName.trim());
		user.setPhone(normalPhone);
		user.setPasswordHash(PasswordUtil.hashPassword(password));
		saveNew(user);
		return user;
	}

	@Override
	public void verifyPhone(Integer userId, String code) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void changePassword(Integer userId, String oldPassword,
			String newPassword) {
		UserAccount user = require(UserAccount.class, userId,
				"Không tìm thấy tài khoản.");

		check(PasswordUtil.matches(oldPassword, user.getPasswordHash()),
				"Mật khẩu cũ không đúng.");
		checkPassword(newPassword);
		user.setPasswordHash(PasswordUtil.hashPassword(newPassword));
	}

	@Override
	public void requestReset(String account) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void resetPassword(String token, String newPassword) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public UserAccount findUser(Integer userId) {
		return em.find(UserAccount.class, userId);
	}

	/** Chỉ sửa họ tên, ngày sinh, giới tính, địa chỉ, ảnh đại diện. */
	@Override
	public UserAccount updateProfile(UserAccount profile) {
		UserAccount user = require(UserAccount.class, profile.getUserId(),
				"Không tìm thấy tài khoản.");

		check(profile.getFullName() != null
				&& !profile.getFullName().trim().isEmpty(),
				"Họ tên không được để trống.");
		user.setFullName(profile.getFullName().trim());
		user.setBirthDate(profile.getBirthDate());
		user.setGender(profile.getGender());
		user.setAddress(profile.getAddress());
		user.setAvatarUrl(profile.getAvatarUrl());
		return user;
	}

	@Override
	public UserAccount createStaff(Integer adminId, UserAccount staff,
			String password) {
		String email = normalizeAccount(staff.getEmail());
		String phone = normalizePhone(staff.getPhone());
		UserAccount user = new UserAccount();

		requireAdmin(adminId);
		check(isStaffRole(staff.getRoleName()),
				"Vai trò nhân viên không hợp lệ.");
		check(staff.getFullName() != null
				&& !staff.getFullName().trim().isEmpty(),
				"Họ tên không được để trống.");
		check(email != null || phone != null,
				"Cần có email hoặc số điện thoại.");
		check(email == null || email.matches(EMAIL_PATTERN),
				"Email không hợp lệ.");
		check(phone == null || phone.matches(PHONE_PATTERN),
				"Số điện thoại phải gồm 10 số và bắt đầu bằng 0.");
		checkPassword(password);
		check(email == null || !exists("email", email),
				"Email đã được sử dụng.");
		check(phone == null || !exists("phone", phone),
				"Số điện thoại đã được sử dụng.");
		user.setRoleName(staff.getRoleName());
		user.setFullName(staff.getFullName().trim());
		user.setEmail(email);
		user.setPhone(phone);
		user.setBirthDate(staff.getBirthDate());
		user.setGender(staff.getGender());
		user.setAddress(staff.getAddress());
		user.setPasswordHash(PasswordUtil.hashPassword(password));
		saveNew(user);
		return user;
	}

	@Override
	public void changeLock(Integer adminId, Integer userId,
			boolean locked) {
		UserAccount user = require(UserAccount.class, userId,
				"Không tìm thấy tài khoản.");

		requireAdmin(adminId);
		check(!adminId.equals(userId), "Không thể tự khóa tài khoản mình.");
		user.setStatus(locked ? IConstants.USER_LOCKED
				: IConstants.USER_ACTIVE);
		user.setFailedCount(0);
		user.setLockedUntil(null);
	}

	@Override
	public List<UserAccount> findUsers(String roleName) {
		String jpql = "SELECT u FROM UserAccount u "
				+ (roleName == null ? "" : "WHERE u.roleName = :role ")
				+ "ORDER BY u.fullName";
		jakarta.persistence.TypedQuery<UserAccount> query =
				em.createQuery(jpql, UserAccount.class);

		if (roleName != null) {
			query.setParameter("role", roleName);
		}
		return query.getResultList();
	}

	private void checkLoginAllowed(UserAccount user) {
		LocalDateTime lockedUntil = user.getLockedUntil();

		check(!IConstants.USER_LOCKED.equals(user.getStatus()),
				"Tài khoản đã bị khóa. Hãy liên hệ quản trị viên.");
		check(!IConstants.USER_PENDING.equals(user.getStatus()),
				"Tài khoản chưa được xác thực.");
		if (lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now())) {
			throw new BusinessException("Tài khoản bị khóa tạm đến "
					+ lockedUntil.format(TIME_FORMAT)
					+ ". Vui lòng thử lại sau.");
		}
	}

	private String failureMessage(int attemptLeft) {
		if (attemptLeft > 0) {
			return LOGIN_ERROR + " Còn " + attemptLeft + " lần thử.";
		}
		return "Đăng nhập sai quá nhiều lần, tài khoản bị khóa tạm "
				+ IConstants.LOCK_MINUTES + " phút.";
	}

	private void requireAdmin(Integer adminId) {
		UserAccount admin = adminId == null ? null
				: em.find(UserAccount.class, adminId);

		check(admin != null
				&& IConstants.ROLE_ADMIN.equals(admin.getRoleName())
				&& IConstants.USER_ACTIVE.equals(admin.getStatus()),
				"Chỉ quản trị viên được thực hiện thao tác này.");
	}

	private boolean isStaffRole(String roleName) {
		return IConstants.ROLE_OPERATOR.equals(roleName)
				|| IConstants.ROLE_TOUR_CREATOR.equals(roleName)
				|| IConstants.ROLE_GUIDE.equals(roleName)
				|| IConstants.ROLE_ACCOUNTANT.equals(roleName);
	}

	private UserAccount findByAccount(String key) {
		List<UserAccount> userList = em.createQuery(
				"SELECT u FROM UserAccount u "
				+ "WHERE u.email = :key OR u.phone = :key",
				UserAccount.class)
				.setParameter("key", key)
				.getResultList();

		return userList.isEmpty() ? null : userList.get(0);
	}

	private boolean exists(String field, String value) {
		String jpql = "SELECT COUNT(u) FROM UserAccount u WHERE u." + field
				+ " = :value";
		Long total = em.createQuery(jpql, Long.class)
				.setParameter("value", value)
				.getSingleResult();

		return total > 0;
	}

	private UserAccount createGoogleCustomer(String googleId, String mail,
			String fullName) {
		UserAccount user = new UserAccount();
		String name = fullName == null ? "" : fullName.trim();

		if (name.isEmpty()) {
			name = mail.substring(0, mail.indexOf('@'));
		}
		if (name.length() > 100) {
			name = name.substring(0, 100);
		}
		user.setRoleName(IConstants.ROLE_CUSTOMER);
		user.setFullName(name);
		user.setEmail(mail);
		user.setGoogleId(googleId);
		// Mật khẩu ngẫu nhiên không ai biết: tài khoản này chỉ vào bằng Google
		user.setPasswordHash(PasswordUtil.hashPassword(
				java.util.UUID.randomUUID() + "Aa1"));
		saveNew(user);
		return user;
	}

	private void saveNew(UserAccount user) {
		try {
			em.persist(user);
			em.flush();
		} catch (PersistenceException e) {
			throw new BusinessException(
					"Email hoặc số điện thoại đã được sử dụng.");
		}
	}

	private void checkPassword(String password) {
		check(password != null && password.length() >= MIN_PASSWORD_LENGTH
				&& password.matches(".*[A-Za-z].*")
				&& password.matches(".*\\d.*"),
				"Mật khẩu cần ít nhất " + MIN_PASSWORD_LENGTH
				+ " ký tự, gồm cả chữ và số.");
	}

	/** Email viết thường; số điện thoại bỏ dấu cách và đổi +84 thành 0. */
	private String normalizeAccount(String account) {
		String text = account == null ? "" : account.trim();

		if (text.isEmpty()) {
			return null;
		}
		return text.contains("@") ? text.toLowerCase()
				: normalizePhone(text);
	}

	private String normalizePhone(String phone) {
		String text = phone == null ? "" : phone.replaceAll("[\\s.-]", "");

		if (text.isEmpty()) {
			return null;
		}
		return text.startsWith("+84") ? "0" + text.substring(3) : text;
	}
}
