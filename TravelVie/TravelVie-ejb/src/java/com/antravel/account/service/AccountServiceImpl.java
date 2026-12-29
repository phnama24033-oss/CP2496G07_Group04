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
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	24/12/2026
//  Content		:	Ẩn tài khoản khách vãng lai
//  ChangedSign	:	@guestchat
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	25/12/2026
//  Content		:	Đăng ký bằng email/SĐT, xác thực email OTP
//  ChangedSign	:	@regotp
package com.antravel.account.service;

import com.antravel.account.util.PasswordUtil;
import com.antravel.common.AbstractService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.AuthToken;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.PersistenceException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;

/**
 * Cài đặt AccountService: đăng ký, đăng nhập, khóa tạm, đổi mật khẩu,
 * quản lý tài khoản, quên mật khẩu bằng OTP. Mã OTP gửi email qua
 * AuthCodeSender; tài khoản số điện thoại do Admin xác minh và cấp mã.
 * @author Project Team
 */
@Stateless
public class AccountServiceImpl extends AbstractService
		implements AccountService {

	// Mã OTP quên mật khẩu hiệu lực 5 phút
	private static final int OTP_MINUTES = 5;
	// Phiếu đặt lại mật khẩu sau khi nhập đúng OTP
	private static final int TICKET_MINUTES = 10;
	// Yêu cầu của tài khoản số điện thoại chờ Admin xử lý
	private static final int ADMIN_REQUEST_HOURS = 24;
	// Dùng thay cho tokenHash để đánh dấu yêu cầu chờ Admin cấp mã
	private static final String ADMIN_REQUEST_MARK = "ADMIN_REQUEST";
	private static final int RESEND_SECONDS = 60;
	// Đếm cả mã OTP lẫn phiếu đặt lại, tương đương khoảng 5 lần khôi phục
	private static final int SMS_DAILY_LIMIT = 10;
	// @regotp: số mã đăng ký tối đa mỗi SĐT trong 24 giờ
	private static final int VERIFY_SMS_LIMIT = 5;
	private static final String MODULE_NAME = "ACCOUNT";
	private static final SecureRandom RANDOM = new SecureRandom();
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

	@EJB
	private AuditService auditService;

	@EJB
	private AuthCodeSender codeSender;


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
		// @regotp: Google đã xác minh email nên kích hoạt,
		// bỏ mật khẩu chưa được xác thực
		if (isPendingCustomer(user)) {
			user.setPasswordHash(PasswordUtil.hashPassword(
					java.util.UUID.randomUUID() + "Aa1"));
			user.setStatus(IConstants.USER_ACTIVE);
		}
		checkLoginAllowed(user);
		if (user.getGoogleId() == null) {
			user.setGoogleId(googleId);
		}
		user.setFailedCount(0);
		user.setLockedUntil(null);
		return user;
	}

	@Override
	public UserAccount registerCustomer(String account, String fullName,
			String password) {
		String key = normalizeAccount(account);
		boolean byEmail = key != null && key.contains("@");
		UserAccount user = new UserAccount();
		UserAccount oldUser = null;

		check(key != null, "Hãy nhập email hoặc số điện thoại.");
		if (byEmail) {
			check(key.length() <= 100 && key.matches(EMAIL_PATTERN),
					"Email không hợp lệ.");
		} else {
			check(key.matches(PHONE_PATTERN),
					"Số điện thoại phải gồm 10 số "
					+ "và bắt đầu bằng 0.");
		}
		check(fullName != null && !fullName.trim().isEmpty()
				&& fullName.trim().length() <= 100,
				"Họ tên không được để trống và tối đa 100 ký tự.");
		checkPassword(password);
		oldUser = findByAccount(key);
		if (oldUser != null) {
			// @regotp: chưa xác thực thì được đăng ký lại
			check(isPendingCustomer(oldUser), byEmail
					? "Email đã được đăng ký."
					: "Số điện thoại đã được đăng ký.");
			oldUser.setFullName(fullName.trim());
			oldUser.setPasswordHash(PasswordUtil.hashPassword(password));
			sendVerifyOtp(oldUser);
			return oldUser;
		}
		user.setRoleName(IConstants.ROLE_CUSTOMER);
		user.setFullName(fullName.trim());
		if (byEmail) {
			user.setEmail(key);
		} else {
			user.setPhone(key);
		}
		user.setPasswordHash(PasswordUtil.hashPassword(password));
		user.setStatus(IConstants.USER_PENDING);
		saveNew(user);
		sendVerifyOtp(user);
		return user;
	}

	/** @regotp: Kích hoạt tài khoản mới bằng OTP. */
	@Override
	public void verifyRegistration(String account, String password,
			String code) {
		String message = "Thông tin xác thực không đúng "
				+ "hoặc mã đã hết hạn.";
		String key = normalizeAccount(account);
		String input = code == null ? "" : code.trim();
		UserAccount user = key == null ? null : findByAccount(key);
		AuthToken token = null;
		LocalDateTime lockedUntil = null;

		check(user != null && isPendingCustomer(user), message);
		lockedUntil = user.getLockedUntil();
		if (lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now())) {
			throw new BusinessException("Bạn nhập sai quá nhiều lần. "
					+ "Thử lại sau "
					+ lockedUntil.format(TIME_FORMAT) + ".");
		}
		token = latestToken(user.getUserId(), verifyPurpose(user));
		check(token != null
				&& token.getExpiresAt().isAfter(LocalDateTime.now()), message);
		// Kiểm cả mật khẩu: nếu bị người khác đăng ký đè
		// thì chủ email không kích hoạt nhầm mật khẩu của họ
		if (password == null
				|| !PasswordUtil.matches(password, user.getPasswordHash())
				|| !sameHash(token.getTokenHash(),
						hash(otpKey(user.getUserId(), input)))) {
			int attemptLeft =
					loginAttemptBean.recordFailure(user.getUserId());

			throw new BusinessException(attemptLeft > 0
					? "Mật khẩu hoặc mã không đúng. Còn "
					+ attemptLeft + " lần thử."
					: "Bạn nhập sai quá nhiều lần, tạm khóa "
					+ IConstants.LOCK_MINUTES + " phút.");
		}
		token.setUsedAt(LocalDateTime.now());
		user.setStatus(IConstants.USER_ACTIVE);
		user.setFailedCount(0);
		user.setLockedUntil(null);
	}

	/** @regotp: Gửi lại mã xác thực đăng ký. */
	@Override
	public void resendVerifyCode(String account) {
		String key = normalizeAccount(account);
		UserAccount user = key == null ? null : findByAccount(key);

		if (user != null && isPendingCustomer(user)) {
			sendVerifyOtp(user);
		}
	}

	/**
	 * Kiểm tra tài khoản khách đang chờ xác thực
	 * @author Project Team
	 * @param user Tài khoản cần kiểm tra
	 * @return true nếu là khách hàng ở trạng thái PENDING
	 */
	private boolean isPendingCustomer(UserAccount user) {
		return IConstants.ROLE_CUSTOMER.equals(user.getRoleName())
				&& IConstants.USER_PENDING.equals(user.getStatus());
	}

	/**
	 * Loại token xác thực theo kênh đăng ký của tài khoản
	 * @author Project Team
	 * @param user Tài khoản đang chờ xác thực
	 * @return VERIFY_EMAIL hoặc VERIFY_PHONE
	 */
	private String verifyPurpose(UserAccount user) {
		return user.getEmail() != null ? IConstants.TOKEN_VERIFY_EMAIL
				: IConstants.TOKEN_VERIFY_PHONE;
	}

	/**
	 * Gửi OTP qua email hoặc SMS. Gửi lại chỉ được sau 1 phút,
	 * SMS tốn phí nên còn giới hạn số mã trong 24 giờ
	 * @author Project Team
	 * @param user Người nhận
	 */
	private void sendVerifyOtp(UserAccount user) {
		String purpose = verifyPurpose(user);
		AuthToken lastToken = latestToken(user.getUserId(), purpose);
		String code = String.format("%06d", RANDOM.nextInt(1000000));

		if (lastToken != null && lastToken.getExpiresAt().isAfter(
				LocalDateTime.now().plusMinutes(OTP_MINUTES)
						.minusSeconds(RESEND_SECONDS))) {
			return;
		}
		if (user.getEmail() == null && em.createQuery(
				"SELECT COUNT(t) FROM AuthToken t WHERE t.userId = :userId "
				+ "AND t.purpose = :purpose AND t.expiresAt > :since",
				Long.class)
				.setParameter("userId", user.getUserId())
				.setParameter("purpose", purpose)
				.setParameter("since", LocalDateTime.now().minusHours(24))
				.getSingleResult() >= VERIFY_SMS_LIMIT) {
			return;
		}
		issueToken(user.getUserId(), purpose,
				hash(otpKey(user.getUserId(), code)), OTP_MINUTES);
		if (user.getEmail() != null) {
			codeSender.sendVerifyCode(user, code, OTP_MINUTES);
		} else {
			codeSender.sendSms(user, code, OTP_MINUTES);
		}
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
	public String requestReset(String account) {
		String text = account == null ? "" : account.trim();
		boolean byEmail = text.contains("@");
		String key = normalizeAccount(text);
		UserAccount user = null;

		check(!text.isEmpty(), "Hãy nhập email hoặc số điện thoại.");
		if (byEmail) {
			check(key != null && key.matches(EMAIL_PATTERN),
					"Email không hợp lệ.");
		} else {
			check(key != null && key.matches(PHONE_PATTERN),
					"Số điện thoại phải gồm 10 số và bắt đầu bằng 0.");
		}
		user = findByAccount(key);
		// Không báo tài khoản có tồn tại hay không để người lạ không dò được
		if (user != null && IConstants.USER_ACTIVE.equals(user.getStatus())) {
			if (byEmail) {
				sendEmailOtp(user);
			} else {
				sendSmsOtp(user);
			}
		}
		return byEmail ? RESET_VIA_EMAIL : RESET_VIA_SMS;
	}

	/** Sai quá số lần quy định thì khóa tạm giống đăng nhập. */
	@Override
	public String verifyResetCode(String account, String code) {
		String message = "Mã không đúng hoặc đã hết hạn.";
		String key = normalizeAccount(account);
		String input = code == null ? "" : code.trim();
		UserAccount user = key == null ? null : findByAccount(key);
		AuthToken token = null;
		LocalDateTime lockedUntil = null;
		byte[] raw = new byte[32];
		String ticket = null;

		check(user != null && IConstants.USER_ACTIVE.equals(user.getStatus()),
				message);
		lockedUntil = user.getLockedUntil();
		if (lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now())) {
			throw new BusinessException("Bạn nhập sai quá nhiều lần. Thử lại "
					+ "sau " + lockedUntil.format(TIME_FORMAT) + ".");
		}
		token = latestOtp(user.getUserId());
		check(token != null
				&& token.getExpiresAt().isAfter(LocalDateTime.now()), message);
		if (!input.matches("\\d{6}") || !sameHash(token.getTokenHash(),
				hash(otpKey(user.getUserId(), input)))) {
			int left = loginAttemptBean.recordFailure(user.getUserId());

			throw new BusinessException(left > 0
					? "Mã không đúng. Còn " + left + " lần thử."
					: "Bạn nhập sai quá nhiều lần, tạm khóa "
					+ IConstants.LOCK_MINUTES + " phút.");
		}
		// Mỗi mã chỉ dùng một lần
		token.setUsedAt(LocalDateTime.now());
		RANDOM.nextBytes(raw);
		ticket = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
		issueToken(user.getUserId(), IConstants.TOKEN_RESET_PASSWORD,
				hash(ticketKey(ticket)), TICKET_MINUTES);
		return ticket;
	}

	@Override
	public void resetPassword(String ticket, String newPassword) {
		String message = "Phiên đặt lại mật khẩu không hợp lệ hoặc đã hết "
				+ "hạn. Hãy thực hiện lại từ đầu.";
		AuthToken found = null;
		UserAccount user = null;
		List<AuthToken> tokenList = null;

		check(ticket != null && !ticket.trim().isEmpty(), message);
		checkPassword(newPassword);
		tokenList = em.createQuery("SELECT t FROM AuthToken t "
				+ "WHERE t.tokenHash = :hash AND t.purpose = :purpose",
				AuthToken.class)
				.setParameter("hash", hash(ticketKey(ticket.trim())))
				.setParameter("purpose", IConstants.TOKEN_RESET_PASSWORD)
				.getResultList();
		found = tokenList.isEmpty() ? null : tokenList.get(0);
		check(found != null && found.getUsedAt() == null
				&& found.getExpiresAt().isAfter(LocalDateTime.now()),
				message);
		user = require(UserAccount.class, found.getUserId(),
				"Không tìm thấy tài khoản.");
		check(!IConstants.USER_LOCKED.equals(user.getStatus()),
				"Tài khoản đã bị khóa. Hãy liên hệ quản trị viên.");
		user.setPasswordHash(PasswordUtil.hashPassword(newPassword));
		user.setFailedCount(0);
		user.setLockedUntil(null);
		found.setUsedAt(LocalDateTime.now());
	}

	@Override
	public List<ResetRequest> findResetRequests(Integer adminId) {
		List<ResetRequest> result = new java.util.ArrayList<ResetRequest>();
		List<AuthToken> tokenList = null;

		requireAdmin(adminId);
		tokenList = em.createQuery("SELECT t FROM AuthToken t "
				+ "WHERE t.purpose = :purpose AND t.tokenHash = :mark "
				+ "AND t.usedAt IS NULL AND t.expiresAt > :now "
				+ "ORDER BY t.expiresAt", AuthToken.class)
				.setParameter("purpose", IConstants.TOKEN_RESET_PASSWORD)
				.setParameter("mark", ADMIN_REQUEST_MARK)
				.setParameter("now", LocalDateTime.now())
				.getResultList();
		for (AuthToken token : tokenList) {
			UserAccount user = em.find(UserAccount.class, token.getUserId());

			if (user != null) {
				result.add(new ResetRequest(token.getTokenId(),
						user.getUserId(), user.getFullName(), user.getPhone(),
						token.getExpiresAt().minusHours(ADMIN_REQUEST_HOURS)));
			}
		}
		return result;
	}

	@Override
	public String grantReset(Integer adminId, Integer requestId) {
		AuthToken token = null;
		String code = String.format("%06d", RANDOM.nextInt(1000000));

		requireAdmin(adminId);
		token = requirePendingRequest(requestId);
		token.setTokenHash(hash(otpKey(token.getUserId(), code)));
		token.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_MINUTES));
		auditService.writeLog(adminId, MODULE_NAME,
				IConstants.ACTION_UPDATE, String.valueOf(token.getUserId()),
				null, "{\"event\":\"grantPasswordReset\"}");
		return code;
	}

	@Override
	public void rejectReset(Integer adminId, Integer requestId) {
		AuthToken token = null;

		requireAdmin(adminId);
		token = requirePendingRequest(requestId);
		token.setUsedAt(LocalDateTime.now());
		auditService.writeLog(adminId, MODULE_NAME,
				IConstants.ACTION_UPDATE, String.valueOf(token.getUserId()),
				null, "{\"event\":\"rejectPasswordReset\"}");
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
		check(profile.getFullName().trim().length() <= 100,
				"Họ tên không quá 100 ký tự.");
		check(profile.getBirthDate() == null
				|| (profile.getBirthDate().getYear() >= 1900
				&& !profile.getBirthDate().isAfter(java.time.LocalDate.now())),
				"Ngày sinh không hợp lệ.");
		check(profile.getAddress() == null
				|| profile.getAddress().length() <= 255,
				"Địa chỉ không quá 255 ký tự.");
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
		auditService.writeLog(adminId, MODULE_NAME,
				IConstants.ACTION_INSERT, String.valueOf(user.getUserId()),
				null, toJson(user));
		return user;
	}

	/** Sửa thông tin và vai trò; không đổi mật khẩu, không sửa admin/khách. */
	@Override
	public UserAccount updateStaff(Integer adminId, UserAccount staff) {
		String email = normalizeAccount(staff.getEmail());
		String phone = normalizePhone(staff.getPhone());
		UserAccount user = null;
		String oldJson = null;

		requireAdmin(adminId);
		user = require(UserAccount.class, staff.getUserId(),
				"Không tìm thấy tài khoản.");
		check(isStaffRole(user.getRoleName()),
				"Chỉ sửa được tài khoản nhân viên.");
		check(isStaffRole(staff.getRoleName()),
				"Vai trò nhân viên không hợp lệ.");
		check(staff.getFullName() != null
				&& !staff.getFullName().trim().isEmpty()
				&& staff.getFullName().trim().length() <= 100,
				"Họ tên không được để trống và tối đa 100 ký tự.");
		check(email != null || phone != null,
				"Cần có email hoặc số điện thoại.");
		check(email == null || email.matches(EMAIL_PATTERN),
				"Email không hợp lệ.");
		check(phone == null || phone.matches(PHONE_PATTERN),
				"Số điện thoại phải gồm 10 số và bắt đầu bằng 0.");
		check(email == null || !existsOther("email", email, user.getUserId()),
				"Email đã được sử dụng.");
		check(phone == null || !existsOther("phone", phone, user.getUserId()),
				"Số điện thoại đã được sử dụng.");
		oldJson = toJson(user);
		user.setRoleName(staff.getRoleName());
		user.setFullName(staff.getFullName().trim());
		user.setEmail(email);
		user.setPhone(phone);
		user.setBirthDate(staff.getBirthDate());
		user.setGender(staff.getGender());
		user.setAddress(staff.getAddress());
		try {
			em.flush();
		} catch (PersistenceException e) {
			throw new BusinessException(
					"Email hoặc số điện thoại đã được sử dụng.");
		}
		auditService.writeLog(adminId, MODULE_NAME,
				IConstants.ACTION_UPDATE, String.valueOf(user.getUserId()),
				oldJson, toJson(user));
		return user;
	}

	@Override
	public void changeLock(Integer adminId, Integer userId,
			boolean locked) {
		UserAccount user = require(UserAccount.class, userId,
				"Không tìm thấy tài khoản.");

		requireAdmin(adminId);
		String oldJson = null;

		check(!adminId.equals(userId), "Không thể tự khóa tài khoản mình.");
		oldJson = toJson(user);
		user.setStatus(locked ? IConstants.USER_LOCKED
				: IConstants.USER_ACTIVE);
		user.setFailedCount(0);
		user.setLockedUntil(null);
		auditService.writeLog(adminId, MODULE_NAME,
				IConstants.ACTION_UPDATE, String.valueOf(userId), oldJson,
				toJson(user));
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
		// @guestchat: ẩn tài khoản chung khỏi danh sách người dùng
		return query.getResultList().stream()
				.filter(u -> !IConstants.GUEST_EMAIL.equals(u.getEmail())
						&& !IConstants.BOT_EMAIL.equals(u.getEmail()))
				.collect(java.util.stream.Collectors.toList());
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
				|| IConstants.ROLE_GUIDE.equals(roleName)
				|| IConstants.ROLE_ACCOUNTANT.equals(roleName);
	}

	/** Tạo token mới và vô hiệu các token cũ chưa dùng cùng mục đích. */
	private void issueToken(Integer userId, String purpose, String tokenHash,
			int minutes) {
		AuthToken token = new AuthToken();

		em.createQuery("UPDATE AuthToken t SET t.usedAt = :now "
				+ "WHERE t.userId = :userId AND t.purpose = :purpose "
				+ "AND t.usedAt IS NULL")
				.setParameter("now", LocalDateTime.now())
				.setParameter("userId", userId)
				.setParameter("purpose", purpose)
				.executeUpdate();
		token.setUserId(userId);
		token.setPurpose(purpose);
		token.setTokenHash(tokenHash);
		token.setExpiresAt(LocalDateTime.now().plusMinutes(minutes));
		em.persist(token);
	}

	/** Token mới nhất chưa dùng, null nếu không có. */
	private AuthToken latestToken(Integer userId, String purpose) {
		List<AuthToken> tokenList = em.createQuery("SELECT t FROM AuthToken t "
				+ "WHERE t.userId = :userId AND t.purpose = :purpose "
				+ "AND t.usedAt IS NULL ORDER BY t.expiresAt DESC",
				AuthToken.class)
				.setParameter("userId", userId)
				.setParameter("purpose", purpose)
				.setMaxResults(1)
				.getResultList();

		return tokenList.isEmpty() ? null : tokenList.get(0);
	}

	/** Mã OTP mới nhất chưa dùng (bỏ qua yêu cầu đang chờ Admin). */
	private AuthToken latestOtp(Integer userId) {
		List<AuthToken> tokenList = em.createQuery("SELECT t FROM AuthToken t "
				+ "WHERE t.userId = :userId AND t.purpose = :purpose "
				+ "AND t.usedAt IS NULL AND t.tokenHash <> :mark "
				+ "ORDER BY t.expiresAt DESC", AuthToken.class)
				.setParameter("userId", userId)
				.setParameter("purpose", IConstants.TOKEN_RESET_PASSWORD)
				.setParameter("mark", ADMIN_REQUEST_MARK)
				.setMaxResults(1)
				.getResultList();

		return tokenList.isEmpty() ? null : tokenList.get(0);
	}

	/**
	 * Gửi OTP qua SMS. SMS tốn phí nên ngoài khoảng chờ gửi lại còn giới hạn
	 * số mã của mỗi tài khoản trong khoảng 24 giờ (im lặng bỏ qua).
	 */
	private void sendSmsOtp(UserAccount user) {
		AuthToken last = latestOtp(user.getUserId());
		String code = String.format("%06d", RANDOM.nextInt(1000000));
		Long recent = em.createQuery("SELECT COUNT(t) FROM AuthToken t "
				+ "WHERE t.userId = :userId AND t.purpose = :purpose "
				+ "AND t.expiresAt > :since", Long.class)
				.setParameter("userId", user.getUserId())
				.setParameter("purpose", IConstants.TOKEN_RESET_PASSWORD)
				.setParameter("since", LocalDateTime.now().minusHours(24))
				.getSingleResult();

		if (user.getPhone() == null || recent >= SMS_DAILY_LIMIT
				|| (last != null && last.getExpiresAt().isAfter(
				LocalDateTime.now().plusMinutes(OTP_MINUTES)
						.minusSeconds(RESEND_SECONDS)))) {
			return;
		}
		issueToken(user.getUserId(), IConstants.TOKEN_RESET_PASSWORD,
				hash(otpKey(user.getUserId(), code)), OTP_MINUTES);
		codeSender.sendSms(user, code, OTP_MINUTES);
	}

	/** Gửi OTP qua email; gửi lại chỉ được sau 1 phút (im lặng bỏ qua). */
	private void sendEmailOtp(UserAccount user) {
		AuthToken last = latestOtp(user.getUserId());
		String code = String.format("%06d", RANDOM.nextInt(1000000));

		if (user.getEmail() == null || (last != null
				&& last.getExpiresAt().isAfter(LocalDateTime.now()
				.plusMinutes(OTP_MINUTES).minusSeconds(RESEND_SECONDS)))) {
			return;
		}
		issueToken(user.getUserId(), IConstants.TOKEN_RESET_PASSWORD,
				hash(otpKey(user.getUserId(), code)), OTP_MINUTES);
		codeSender.sendResetCode(user, code, OTP_MINUTES);
	}

	/** Tạo yêu cầu chờ Admin; đã có yêu cầu hoặc mã còn hạn thì không tạo thêm. */
	private void createAdminRequest(UserAccount user) {
		AuthToken last = latestToken(user.getUserId(),
				IConstants.TOKEN_RESET_PASSWORD);

		if (last != null && last.getExpiresAt().isAfter(LocalDateTime.now())) {
			return;
		}
		issueToken(user.getUserId(), IConstants.TOKEN_RESET_PASSWORD,
				ADMIN_REQUEST_MARK, ADMIN_REQUEST_HOURS * 60);
	}

	private AuthToken requirePendingRequest(Integer requestId) {
		AuthToken token = require(AuthToken.class, requestId,
				"Không tìm thấy yêu cầu.");

		check(IConstants.TOKEN_RESET_PASSWORD.equals(token.getPurpose())
				&& ADMIN_REQUEST_MARK.equals(token.getTokenHash())
				&& token.getUsedAt() == null
				&& token.getExpiresAt().isAfter(LocalDateTime.now()),
				"Yêu cầu đã được xử lý hoặc đã hết hạn.");
		return token;
	}

	// Tiền tố khác nhau để mã OTP và phiếu không bao giờ trùng giá trị bằm,
	// tránh dùng OTP trực tiếp ở bước đặt mật khẩu mà bỏ qua giới hạn nhập sai
	private String otpKey(Integer userId, String code) {
		return "otp:" + userId + ":" + code;
	}

	private String ticketKey(String ticket) {
		return "ticket:" + ticket;
	}

	private boolean sameHash(String stored, String input) {
		return MessageDigest.isEqual(
				stored.getBytes(StandardCharsets.UTF_8),
				input.getBytes(StandardCharsets.UTF_8));
	}

	private String hash(String text) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(text.getBytes(StandardCharsets.UTF_8));
			StringBuilder hex = new StringBuilder();

			for (byte item : digest) {
				hex.append(String.format("%02x", item));
			}
			return hex.toString();
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("Không bằm được mã", e);
		}
	}

	private boolean existsOther(String field, String value, Integer userId) {
		String jpql = "SELECT COUNT(u) FROM UserAccount u WHERE u." + field
				+ " = :value AND u.userId <> :userId";

		return em.createQuery(jpql, Long.class)
				.setParameter("value", value)
				.setParameter("userId", userId)
				.getSingleResult() > 0;
	}

	/** JSON để ghi nhật ký; KHÔNG chứa mật khẩu. */
	private String toJson(UserAccount user) {
		return "{\"userId\":" + user.getUserId()
				+ ",\"roleName\":" + quote(user.getRoleName())
				+ ",\"fullName\":" + quote(user.getFullName())
				+ ",\"email\":" + quote(user.getEmail())
				+ ",\"phone\":" + quote(user.getPhone())
				+ ",\"birthDate\":" + quote(user.getBirthDate())
				+ ",\"gender\":" + quote(user.getGender())
				+ ",\"address\":" + quote(user.getAddress())
				+ ",\"status\":" + quote(user.getStatus()) + "}";
	}

	private String quote(Object value) {
		if (value == null) {
			return "null";
		}
		return "\"" + value.toString().replace("\\", "\\\\")
				.replace("\"", "\\\"").replace("\n", "\\n")
				.replace("\r", "\\r") + "\"";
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
