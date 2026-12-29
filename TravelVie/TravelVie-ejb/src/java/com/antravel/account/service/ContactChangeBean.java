package com.antravel.account.service;

import com.antravel.common.AbstractService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Singleton;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Đổi email hoặc số điện thoại: gửi OTP đến địa chỉ MỚI, đúng mã mới lưu.
 * Yêu cầu đang chờ giữ trong bộ nhớ máy chủ (mất khi deploy lại) nên không
 * cần thêm bảng hay đổi ràng buộc của AuthToken.
 * @author Project Team
 */
@Singleton
public class ContactChangeBean extends AbstractService {

	public static final String EMAIL = "EMAIL";
	public static final String PHONE = "PHONE";

	private static final int OTP_MINUTES = 5;
	private static final int RESEND_SECONDS = 60;
	private static final int MAX_ATTEMPTS = 5;
	private static final int SMS_DAILY_LIMIT = 5;

	private final SecureRandom random = new SecureRandom();
	private final Map<String, Pending> pending = new ConcurrentHashMap<>();
	private final Map<String, Integer> smsCount = new ConcurrentHashMap<>();

	@EJB
	private AuthCodeSender codeSender;

	@EJB
	private AuditService auditService;

	private static final class Pending {
		String value;
		String code;
		LocalDateTime sentAt;
		int attempts;
	}

	/** Gửi mã đến email hoặc số điện thoại mới. */
	public synchronized void requestChange(Integer userId, String type, String input) {
		UserAccount user = require(UserAccount.class, userId,
				"Không tìm thấy tài khoản.");
		String value = normalize(type, input);
		checkAvailable(user, type, value);
		LocalDateTime now = LocalDateTime.now();
		Pending last = pending.get(userId + type);
		check(last == null
				|| last.sentAt.plusSeconds(RESEND_SECONDS).isBefore(now),
				"Vui lòng đợi 1 phút trước khi gửi lại mã.");
		if (PHONE.equals(type)) {
			String day = userId + ":" + now.toLocalDate();
			int sent = smsCount.getOrDefault(day, 0);
			check(sent < SMS_DAILY_LIMIT,
					"Bạn đã yêu cầu quá nhiều mã SMS hôm nay.");
			smsCount.put(day, sent + 1);
		}
		Pending next = new Pending();
		next.value = value;
		next.code = String.format("%06d", random.nextInt(1000000));
		next.sentAt = now;
		// Bản sao tạm, không được lưu xuống CSDL
		UserAccount receiver = new UserAccount();
		receiver.setFullName(user.getFullName());
		if (EMAIL.equals(type)) {
			receiver.setEmail(value);
			codeSender.sendVerifyCode(receiver, next.code, OTP_MINUTES);
		} else {
			receiver.setPhone(value);
			codeSender.sendSms(receiver, next.code, OTP_MINUTES);
		}
		pending.put(userId + type, next);
	}

	/** Kiểm tra mã và lưu email hoặc số điện thoại mới. */
	public synchronized String confirmChange(Integer userId, String type, String code) {
		Pending item = pending.get(userId + type);
		check(item != null && item.sentAt.plusMinutes(OTP_MINUTES)
				.isAfter(LocalDateTime.now()),
				"Mã đã hết hạn. Vui lòng gửi mã mới.");
		check(item.attempts < MAX_ATTEMPTS,
				"Bạn nhập sai quá nhiều lần. Vui lòng gửi mã mới.");
		if (code == null || !item.code.equals(code.trim())) {
			item.attempts++;
			throw new BusinessException("Mã OTP không đúng.");
		}
		UserAccount user = require(UserAccount.class, userId,
				"Không tìm thấy tài khoản.");
		checkAvailable(user, type, item.value);
		String old = EMAIL.equals(type) ? user.getEmail() : user.getPhone();
		if (EMAIL.equals(type)) {
			user.setEmail(item.value);
		} else {
			user.setPhone(item.value);
		}
		em.flush();
		String field = EMAIL.equals(type) ? "email" : "phone";
		auditService.writeLog(userId, "ACCOUNT", IConstants.ACTION_UPDATE,
				String.valueOf(userId), json(field, old),
				json(field, item.value));
		pending.remove(userId + type);
		return item.value;
	}

	private String normalize(String type, String input) {
		String text = input == null ? "" : input.trim();
		if (EMAIL.equals(type)) {
			text = text.toLowerCase(java.util.Locale.ROOT);
			check(text.length() <= 100
					&& text.matches("^[^@\\s\"\\\\]+@[^@\\s\"\\\\]+\\.[^@\\s\"\\\\]+$"),
					"Email không hợp lệ.");
		} else {
			check(PHONE.equals(type), "Loại thông tin không hợp lệ.");
			text = text.replaceAll("[\\s.-]", "");
			if (text.startsWith("+84")) {
				text = "0" + text.substring(3);
			}
			check(text.matches("^0\\d{9}$"),
					"Số điện thoại gồm 10 chữ số, bắt đầu bằng 0.");
		}
		return text;
	}

	private void checkAvailable(UserAccount user, String type, String value) {
		String field = EMAIL.equals(type) ? "email" : "phone";
		String current = EMAIL.equals(type) ? user.getEmail() : user.getPhone();
		check(!value.equalsIgnoreCase(current),
				"Thông tin mới trùng với thông tin hiện tại.");
		Long count = em.createQuery("SELECT COUNT(u) FROM UserAccount u "
				+ "WHERE u." + field + " = :value AND u.userId <> :id",
				Long.class)
				.setParameter("value", value)
				.setParameter("id", user.getUserId())
				.getSingleResult();
		check(count == 0, EMAIL.equals(type)
				? "Email đã được tài khoản khác sử dụng."
				: "Số điện thoại đã được tài khoản khác sử dụng.");
	}

	private String json(String field, String value) {
		return "{\"" + field + "\":"
				+ (value == null ? "null" : "\"" + value + "\"") + "}";
	}
}
