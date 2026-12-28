package com.antravel.booking.service;

import com.antravel.common.AbstractService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.Booking;
import com.antravel.entity.CashEntry;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Tạo URL vé có chữ ký và chỉ xác minh booking đã thanh toán, còn hiệu lực.
 */
@Stateless
public class TicketServiceImpl extends AbstractService
		implements TicketService {

	private static final String TICKET_SECRET_ENV =
			"ANTRAVEL_TICKET_SECRET";
	private static final String TICKET_SECRET_PROPERTY =
			"antravel.ticket.secret";
	private static final String PUBLIC_BASE_URL_ENV =
			"ANTRAVEL_PUBLIC_BASE_URL";
	private static final String PUBLIC_BASE_URL_PROPERTY =
			"antravel.public.baseUrl";

	@Override
	public TicketView findCustomerTicket(Integer bookingId,
			Integer customerId) {
		requireCustomer(customerId);
		check(isTicketEnabled(),
				"Hệ thống chưa cấu hình phát hành vé QR.");
		Booking booking = bookingId == null ? null
				: em.find(Booking.class, bookingId);
		check(booking != null
				&& Objects.equals(booking.getCustomerId(), customerId),
				"Không tìm thấy đơn đặt tour.");
		check(isBookingTicketable(booking),
				"Đơn đặt tour chưa đủ điều kiện nhận vé QR.");
		CashEntry payment = findPaidBookingEntry(bookingId);
		check(payment != null,
				"Đơn đặt tour chưa được thanh toán.");

		String signature = sign(bookingId, payment.getReferenceCode());
		String verificationUrl = getPublicBaseUrl()
				+ "/booking/ticket-verify?bookingId=" + bookingId
				+ "&ref=" + URLEncoder.encode(payment.getReferenceCode(),
						StandardCharsets.UTF_8)
				+ "&sig=" + signature;
		return new TicketView(bookingId, verificationUrl);
	}

	@Override
	public boolean verifyTicket(Integer bookingId, String referenceCode,
			String signature) {
		if (!isTicketEnabled() || bookingId == null || bookingId <= 0
				|| referenceCode == null || referenceCode.isEmpty()
				|| referenceCode.length() > 100 || signature == null
				|| !signature.matches("[0-9a-fA-F]{64}")) {
			return false;
		}
		byte[] expected = HexFormat.of().parseHex(
				sign(bookingId, referenceCode));
		byte[] received;
		try {
			received = HexFormat.of().parseHex(signature);
		} catch (IllegalArgumentException e) {
			return false;
		}
		if (!MessageDigest.isEqual(expected, received)) {
			return false;
		}

		Booking booking = em.find(Booking.class, bookingId);
		if (!isBookingTicketable(booking)) {
			return false;
		}
		Long paidCount = em.createQuery(
				"SELECT COUNT(c) FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.referenceCode = :referenceCode "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status", Long.class)
				.setParameter("bookingId", bookingId)
				.setParameter("referenceCode", referenceCode)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.getSingleResult();
		return paidCount != null && paidCount > 0;
	}

	@Override
	public boolean isTicketEnabled() {
		String secret = getTicketSecret();
		return secret != null
				&& secret.getBytes(StandardCharsets.UTF_8).length >= 32
				&& getPublicBaseUrl() != null;
	}

	private CashEntry findPaidBookingEntry(Integer bookingId) {
		List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status "
				+ "ORDER BY c.entryAt DESC, c.entryId DESC",
				CashEntry.class)
				.setParameter("bookingId", bookingId)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.setMaxResults(1)
				.getResultList();
		return entries.isEmpty() ? null : entries.get(0);
	}

	private boolean isBookingTicketable(Booking booking) {
		return booking != null
				&& (IConstants.BOOKING_PENDING.equals(booking.getStatus())
				|| IConstants.BOOKING_CONFIRMED.equals(booking.getStatus()));
	}

	private UserAccount requireCustomer(Integer customerId) {
		UserAccount customer = customerId == null
				? null : em.find(UserAccount.class, customerId);
		check(customer != null
				&& IConstants.ROLE_CUSTOMER.equals(customer.getRoleName())
				&& IConstants.USER_ACTIVE.equals(customer.getStatus()),
				"Bạn không có quyền xem vé QR này.");
		return customer;
	}

	private String sign(Integer bookingId, String referenceCode) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(getTicketSecret()
					.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			byte[] digest = mac.doFinal((bookingId + "|" + referenceCode)
					.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (java.security.GeneralSecurityException e) {
			throw new IllegalStateException(
					"Không thể xác thực vé QR.", e);
		}
	}

	private String getTicketSecret() {
		return getConfiguration(TICKET_SECRET_ENV, TICKET_SECRET_PROPERTY);
	}

	private String getPublicBaseUrl() {
		String value = getConfiguration(PUBLIC_BASE_URL_ENV,
				PUBLIC_BASE_URL_PROPERTY);
		if (value == null || value.isEmpty()) {
			return null;
		}
		try {
			URI uri = URI.create(value);
			String scheme = uri.getScheme();
			boolean localHttp = "http".equalsIgnoreCase(scheme)
					&& ("localhost".equalsIgnoreCase(uri.getHost())
					|| "127.0.0.1".equals(uri.getHost())
					|| "::1".equals(uri.getHost()));
			if (!"https".equalsIgnoreCase(scheme) && !localHttp
					|| uri.getHost() == null || uri.getUserInfo() != null
					|| uri.getQuery() != null || uri.getFragment() != null) {
				return null;
			}
			return value.replaceAll("/+$", "");
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private String getConfiguration(String environmentName,
			String propertyName) {
		String value = System.getenv(environmentName);
		if (value == null || value.trim().isEmpty()) {
			value = System.getProperty(propertyName);
		}
		return value == null || value.trim().isEmpty()
				? null : value.trim();
	}
}
