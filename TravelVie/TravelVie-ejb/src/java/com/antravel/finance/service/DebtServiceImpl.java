//--------------------------- MAIN ---------------------------//
//  Filename	:	DebtServiceImpl.java
//  Purpose		:	Cai dat DebtService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.finance.service;

import com.antravel.common.AbstractService;
import com.antravel.common.BusinessRules;
import com.antravel.common.IConstants;
import com.antravel.entity.AuditLog;
import com.antravel.entity.Attendance;
import com.antravel.entity.Booking;
import com.antravel.entity.Departure;
import com.antravel.entity.DmInsurance;
import com.antravel.entity.DmPartner;
import com.antravel.entity.DmPlace;
import com.antravel.entity.EventPlan;
import com.antravel.entity.Notification;
import com.antravel.entity.CashEntry;
import com.antravel.entity.PartnerDebt;
import com.antravel.entity.Tour;
import com.antravel.entity.TourStop;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Cài đặt DebtService. Người phụ trách module finance viết code trong file này.
 * @author Project Team
 */
@Stateless
public class DebtServiceImpl extends AbstractService
		implements DebtService {

	// Methods ---------------------------------------------------

	@Override
	public PartnerDebt createDebt(PartnerDebt debt) {
		throw new UnsupportedOperationException(
				"Vui lòng gọi saveDebt với mã kế toán.");
	}

	@Override
	public CashEntry payDebt(Integer debtId, BigDecimal amount,
			String payMethod, Integer accountantId) {
		return payDebt(accountantId, debtId, amount, payMethod,
				null, BigDecimal.ZERO, LocalDateTime.now(
						ZoneId.of("Asia/Ho_Chi_Minh")));
	}

	@Override
	public List<Object[]> findDebts(Integer partnerId) {
		List<Object[]> result = new ArrayList<>();
		for (DebtView.DebtRow row : findDebtRows(null)) {
			if (partnerId != null
					&& !partnerId.equals(row.getDebt().getPartnerId())) {
				continue;
			}
			result.add(new Object[] {
					row.getDebt(), row.getPartnerName(),
					row.getPartnerType(), row.getPaidAmount(),
					row.getRemainingAmount(), row.getStatus()
			});
		}
		return result;
	}

	@Override
	public List<Object[]> findOverdueDebts() {
		List<Object[]> result = new ArrayList<>();
		LocalDate now = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
		for (Object[] row : findDebts(null)) {
			PartnerDebt debt = (PartnerDebt) row[0];
			if (debt.getDueDate() != null
					&& debt.getDueDate().isBefore(now)
					&& ((BigDecimal) row[4]).signum() > 0) {
				result.add(row);
			}
		}
		return result;
	}

	@Override
	public List<PartnerDebt> findAll(Integer accountantId) {
		requireAccountant(accountantId);
		return em.createQuery(
				"SELECT d FROM PartnerDebt d "
				+ "ORDER BY d.dueDate ASC, d.debtId ASC",
				PartnerDebt.class).getResultList();
	}

	@Override
	public List<DebtView.DebtRow> findDebtRows(Integer accountantId) {
		if (accountantId != null) {
			requireAccountant(accountantId);
	 }
	 List<DebtView.DebtRow> rows = new ArrayList<>();
	 LocalDate now = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
	 for (PartnerDebt debt : findAllInternal()) {
			DmPartner partner = debt.getPartnerId() == null ? null
					: em.find(DmPartner.class, debt.getPartnerId());
			Departure departure = debt.getDepartureId() == null ? null
					: em.find(Departure.class, debt.getDepartureId());
			Tour tour = departure == null || departure.getTourId() == null
					? null : em.find(Tour.class, departure.getTourId());
			EventPlan event = debt.getEventId() == null ? null
					: em.find(EventPlan.class, debt.getEventId());
			BigDecimal paid = sumDebtPayments(debt.getDebtId());
			BigDecimal remaining = debt.getAmount().subtract(paid)
					.max(BigDecimal.ZERO).setScale(0, RoundingMode.HALF_UP);
			String status;
			if (remaining.signum() == 0) {
				status = "Đã thanh toán";
		 } else if (debt.getDueDate() != null
					&& debt.getDueDate().isBefore(now)) {
				status = "Quá hạn";
		 } else if (debt.getDueDate() != null
					&& !debt.getDueDate().isAfter(now.plusDays(7))) {
				status = "Sắp đến hạn";
		 } else {
				status = "Còn hạn";
		 }
			rows.add(new DebtView.DebtRow(
					debt,
					partner == null ? "-" : partner.getPartnerName(),
					partner == null ? "-" : partner.getPartnerType(),
					tour == null ? "-" : tour.getTourName(),
					event == null ? "-" : event.getEventName(),
					paid, remaining, status));
	 }
	 return rows;
	}

	@Override
	public List<DmPartner> findPartners(Integer accountantId) {
		requireAccountant(accountantId);
		return em.createQuery(
				"SELECT p FROM DmPartner p "
				+ "WHERE p.isHidden = FALSE "
				+ "ORDER BY p.partnerName",
				DmPartner.class).getResultList();
	}

	@Override
	public List<Departure> findFinishedDepartures(Integer accountantId) {
		requireAccountant(accountantId);
		return em.createQuery(
				"SELECT d FROM Departure d "
				+ "WHERE d.status = :finished "
				+ "ORDER BY d.endAt DESC",
				Departure.class)
				.setParameter("finished", IConstants.DEPARTURE_FINISHED)
				.getResultList();
	}

	@Override
	public PartnerDebt saveDebt(Integer accountantId, PartnerDebt debt) {
		requireAccountant(accountantId);
		check(debt != null && debt.getPartnerId() != null,
				"Vui lòng chọn đối tác.");
		check(debt.getAmount() != null
				&& debt.getAmount().signum() > 0,
				"Số tiền công nợ phải lớn hơn 0.");
		check(debt.getDepartureId() != null
				|| debt.getEventId() != null,
				"Vui lòng chọn chuyến hoặc sự kiện liên quan.");
		check(debt.getDueDate() != null,
				"Vui lòng nhập hạn thanh toán.");
		Departure departureForDue = debt.getDepartureId() == null
				? null : getDeparture(debt.getDepartureId());
		LocalDate originDate = departureForDue == null
				|| departureForDue.getEndAt() == null
				? null : departureForDue.getEndAt().toLocalDate();
		if (originDate == null && debt.getEventId() != null) {
			EventPlan event = em.find(EventPlan.class, debt.getEventId());
			originDate = event == null || event.getEndAt() == null
					? null : event.getEndAt().toLocalDate();
	 }
	 if (originDate != null && debt.getDueDate().isBefore(originDate)) {
			throw new com.antravel.common.BusinessException(
					"Hạn thanh toán không được trước ngày phát sinh.");
	 }
	 if (debt.getDepartureId() != null) {
			Departure departure = getDeparture(debt.getDepartureId());
			check(departure != null
					&& IConstants.DEPARTURE_FINISHED.equals(
							departure.getStatus()),
					"Chuyến chưa kết thúc, chưa thể gợi ý công nợ.");
			Long duplicate = em.createQuery(
					"SELECT COUNT(d) FROM PartnerDebt d "
					+ "WHERE d.departureId = :departureId "
					+ "AND d.partnerId = :partnerId "
					+ "AND d.debtId <> :debtId",
					Long.class)
					.setParameter("departureId", debt.getDepartureId())
					.setParameter("partnerId", debt.getPartnerId())
					.setParameter("debtId", debt.getDebtId() == null
							? -1 : debt.getDebtId())
					.getSingleResult();
			check(duplicate == null || duplicate == 0,
					getDuplicateDepartureMessage(departure,
							em.find(DmPartner.class, debt.getPartnerId())));
	 }
	 debt.setAmount(debt.getAmount().setScale(0,
				RoundingMode.HALF_UP));
	 if (debt.getDebtId() == null) {
			em.persist(debt);
	 } else {
			debt = em.merge(debt);
	 }
	 em.flush();
	 writeDebtAudit(accountantId, debt,
			"{\"amount\":" + debt.getAmount().toPlainString()
			+ ",\"dueDate\":\"" + debt.getDueDate() + "\"}");
		return debt;
	}

	@Override
	public BigDecimal suggestInsuranceDebt(Integer departureId,
			Integer partnerId) {
		Departure departure = getDeparture(departureId);
		check(departure != null
				&& IConstants.DEPARTURE_FINISHED.equals(departure.getStatus()),
				"Chuyến chưa kết thúc, chưa thể gợi ý công nợ.");
		List<Booking> bookings = em.createQuery(
				"SELECT b FROM Booking b "
				+ "WHERE b.departureId = :departureId "
				+ "AND b.status = :confirmed "
				+ "AND b.insuranceId IS NOT NULL",
				Booking.class)
				.setParameter("departureId", departureId)
				.setParameter("confirmed", IConstants.BOOKING_CONFIRMED)
				.getResultList();
		BigDecimal total = BigDecimal.ZERO;
		for (Booking booking : bookings) {
			DmInsurance insurance = em.find(
					DmInsurance.class, booking.getInsuranceId());
			if (insurance == null
					|| !partnerId.equals(insurance.getPartnerId())) {
				continue;
		 }
		 BigDecimal fee = booking.getInsuranceFee() == null
					? BigDecimal.ZERO : booking.getInsuranceFee();
		 BigDecimal payoutRate = findInsurancePayoutRate(
					booking.getInsuranceId());
		 BigDecimal payout = fee.multiply(payoutRate)
					.divide(BigDecimal.valueOf(100), 0,
							RoundingMode.HALF_UP);
			total = total.add(payout);
	 }
	 return total.setScale(0, RoundingMode.HALF_UP);
	}

	@Override
	public BigDecimal suggestRestaurantDebt(Integer departureId,
			Integer partnerId, Integer vegetarianCount) {
		Departure departure = getDeparture(departureId);
		check(departure != null
				&& IConstants.DEPARTURE_FINISHED.equals(departure.getStatus()),
				"Chuyến chưa kết thúc, chưa thể gợi ý công nợ.");
		DmPlace place = em.createQuery(
				"SELECT p FROM DmPlace p "
				+ "WHERE p.partnerId = :partnerId "
				+ "AND p.placeType = :placeType",
				DmPlace.class)
				.setParameter("partnerId", partnerId)
				.setParameter("placeType", IConstants.PLACE_RESTAURANT)
				.setMaxResults(1)
				.getResultList()
				.stream().findFirst().orElse(null);
		check(place != null,
				"Không tìm thấy nhà hàng của đối tác.");
		Long presentCount = em.createQuery(
				"SELECT COUNT(a) FROM Attendance a, TourStop s "
				+ "WHERE a.stopId = s.stopId "
				+ "AND s.tourId = :tourId "
				+ "AND s.placeId = :placeId "
				+ "AND a.isPresent = TRUE",
				Long.class)
				.setParameter("tourId", departure.getTourId())
				.setParameter("placeId", place.getPlaceId())
				.getSingleResult();
		long mealCount;
		if (presentCount != null && presentCount > 0) {
			mealCount = presentCount;
	 } else {
			Long booked = em.createQuery(
					"SELECT COALESCE(SUM(b.adultCount + b.childCount),0) "
					+ "FROM Booking b "
					+ "WHERE b.departureId = :departureId "
					+ "AND b.status = :confirmed",
					Long.class)
					.setParameter("departureId", departureId)
					.setParameter("confirmed", IConstants.BOOKING_CONFIRMED)
					.getSingleResult();
			mealCount = booked == null ? 0 : booked;
	 }
	 BigDecimal mealPrice = place.getMealPrice() == null
				? BigDecimal.ZERO : place.getMealPrice();
	 BigDecimal vegPrice = place.getVegPrice() == null
				? BigDecimal.ZERO : place.getVegPrice();
	 int veg = vegetarianCount == null ? 0
				: Math.max(0, vegetarianCount);
	 BigDecimal total = mealPrice.multiply(
				BigDecimal.valueOf(mealCount))
				.add(vegPrice.multiply(BigDecimal.valueOf(veg)));
	 return total.setScale(0, RoundingMode.HALF_UP);
	}

	@Override
	public CashEntry payDebt(Integer accountantId, Integer debtId,
		BigDecimal amount, String payMethod, String referenceCode,		BigDecimal inputTaxRate, LocalDateTime paidAt) {	 requireAccountant(accountantId);
	 check(referenceCode != null
			&& !referenceCode.trim().isEmpty(),			"Vui lòng nhập mã chứng từ thanh toán.");	 PartnerDebt debt = debtId == null ? null
			: em.find(PartnerDebt.class, debtId,					LockModeType.PESSIMISTIC_WRITE);	 check(debt != null,
			"Công nợ không tồn tại.");	 BigDecimal remaining = debt.getAmount()
			.subtract(sumDebtPayments(debtId))			.max(BigDecimal.ZERO).setScale(0,					RoundingMode.HALF_UP);	 check(remaining.signum() > 0,
			"Công nợ đã thanh toán đủ.");	 check(amount != null && amount.signum() > 0,
			"Số tiền thanh toán phải lớn hơn 0.");	 check(amount.compareTo(remaining) <= 0,
			"Số tiền thanh toán vượt số còn nợ ("			+ formatMoney(remaining) + ").");	 check(payMethod != null
			&& (BusinessRules.PAYMENT_METHOD_CASH.equals(payMethod)					|| BusinessRules.PAYMENT_METHOD_BANK_TRANSFER.equals(payMethod)),			"Phương thức thanh toán không hợp lệ.");	 check(inputTaxRate != null
			&& inputTaxRate.compareTo(BigDecimal.ZERO) >= 0			&& inputTaxRate.compareTo(BigDecimal.valueOf(100)) <= 0,			"Thuế suất không hợp lệ.");	 check(paidAt != null
			&& !paidAt.isAfter(LocalDateTime.now(					ZoneId.of("Asia/Ho_Chi_Minh"))),			"Ngày giờ không được ở tương lai.");
	 String normalizedCode = referenceCode.trim();
	 Long used = em.createQuery(
			"SELECT COUNT(c) FROM CashEntry c "			+ "WHERE c.referenceCode = :referenceCode",			Long.class)			.setParameter("referenceCode", normalizedCode)			.getSingleResult();	 check(used == null || used == 0,
			"Mã giao dịch " + normalizedCode + " đã được sử dụng.");
	 CashEntry payment = new CashEntry();
	 payment.setDirection(IConstants.CASH_OUT);
	 payment.setEntryType(IConstants.ENTRY_PARTNER);
	 payment.setStatus(IConstants.CASH_STATUS_PAID);
	 payment.setAmount(amount.setScale(0, RoundingMode.HALF_UP));
	 payment.setTaxRate(inputTaxRate.setScale(0,
			RoundingMode.HALF_UP));	 payment.setPayMethod(payMethod);
	 payment.setReferenceCode(normalizedCode);
	 payment.setDebtId(debtId);
	 payment.setBookingId(null);
	 payment.setDepartureId(debt.getDepartureId());
	 payment.setCreatedBy(accountantId);
	 payment.setEntryAt(paidAt);
	 payment.setReconciledAt(paidAt);
	 payment.setNote("Thanh toán công nợ #" + debtId);
	 em.persist(payment);
	 em.flush();

	 BigDecimal newRemaining = remaining.subtract(payment.getAmount())
			.max(BigDecimal.ZERO).setScale(0, RoundingMode.HALF_UP);	 AuditLog audit = new AuditLog();
	 audit.setUserId(accountantId);
	 audit.setModuleName("FINANCE");
	 audit.setActionName(IConstants.ACTION_INSERT);
	 audit.setRecordId(String.valueOf(payment.getEntryId()));
	 audit.setOldData("{\"debtId\":" + debtId
			+ ",\"remaining\":" + remaining.toPlainString() + "}");	 audit.setNewData("{\"amount\":"
			+ payment.getAmount().toPlainString()			+ ",\"remaining\":" + newRemaining.toPlainString()			+ ",\"referenceCode\":\""			+ jsonEscape(normalizedCode) + "\"}");	 audit.setCreatedAt(paidAt);
	 em.persist(audit);
	 return payment;
	}

	@Override
	public List<CashEntry> findPaymentHistory(Integer accountantId,
		Integer debtId) {	 requireAccountant(accountantId);
	 if (debtId == null) {
		return new ArrayList<>();	 }
	 return em.createQuery(
			"SELECT c FROM CashEntry c "			+ "WHERE c.debtId = :debtId "			+ "AND c.direction = :direction "			+ "AND c.entryType = :entryType "			+ "AND c.status = :status "			+ "ORDER BY c.entryAt DESC, c.entryId DESC",			CashEntry.class)			.setParameter("debtId", debtId)			.setParameter("direction", IConstants.CASH_OUT)			.setParameter("entryType", IConstants.ENTRY_PARTNER)			.setParameter("status", IConstants.CASH_STATUS_PAID)			.getResultList();	}

	private List<PartnerDebt> findAllInternal() {
		return em.createQuery(
			"SELECT d FROM PartnerDebt d "			+ "ORDER BY d.dueDate ASC, d.debtId ASC",			PartnerDebt.class).getResultList();	}

	private Departure getDeparture(Integer departureId) {
		return departureId == null ? null
			: em.find(Departure.class, departureId);	}

	private void requireAccountant(Integer userId) {
		UserAccount user = userId == null
			? null : em.find(UserAccount.class, userId);		check(user != null
			&& IConstants.USER_ACTIVE.equals(user.getStatus())			&& (IConstants.ROLE_ACCOUNTANT.equals(user.getRoleName())				|| IConstants.ROLE_ADMIN.equals(user.getRoleName())),			"Bạn không có quyền thực hiện thao tác này.");	}

	private BigDecimal sumDebtPayments(Integer debtId) {
		if (debtId == null) {
			return BigDecimal.ZERO;
	 }
	 List<CashEntry> payments = em.createQuery(
			"SELECT c FROM CashEntry c "			+ "WHERE c.debtId = :debtId "			+ "AND c.direction = :direction "			+ "AND c.entryType = :entryType "			+ "AND c.status = :status",			CashEntry.class)			.setParameter("debtId", debtId)			.setParameter("direction", IConstants.CASH_OUT)			.setParameter("entryType", IConstants.ENTRY_PARTNER)			.setParameter("status", IConstants.CASH_STATUS_PAID)			.getResultList();	 BigDecimal sum = BigDecimal.ZERO;
	 for (CashEntry payment : payments) {
			if (payment.getAmount() != null) {
			sum = sum.add(payment.getAmount());		 }
	 }
	 return sum.setScale(0, RoundingMode.HALF_UP);
	}

	private BigDecimal findInsurancePayoutRate(Integer insuranceId) {
		try {
			List<Object[]> rows = em.createNativeQuery(
				"SELECT feeType, feeAmount "				+ "FROM DmInsurance WHERE insuranceId = ?")				.setParameter(1, insuranceId)				.getResultList();			if (rows.isEmpty()) {
			return BigDecimal.ZERO;		 }
		 Object feeType = rows.get(0)[0];
		 Object feeAmount = rows.get(0)[1];
		 if (!"PERCENT".equalsIgnoreCase(
				feeType == null ? "" : feeType.toString())) {			return BigDecimal.ZERO;		 }
		 return feeAmount == null ? BigDecimal.ZERO
				: new BigDecimal(feeAmount.toString());	 } catch (RuntimeException e) {
			return BigDecimal.ZERO;
	 }
	}

	private void writeDebtAudit(Integer accountantId, PartnerDebt debt,
			String newData) {
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("FINANCE");
		audit.setActionName(IConstants.ACTION_INSERT);
		audit.setRecordId(String.valueOf(debt.getDebtId()));
		audit.setOldData("{}");
		audit.setNewData(newData);
		audit.setCreatedAt(LocalDateTime.now(
			ZoneId.of("Asia/Ho_Chi_Minh")));		em.persist(audit);
	}

	private String formatMoney(BigDecimal amount) {
		java.text.NumberFormat formatter =
			java.text.NumberFormat.getInstance(					java.util.Locale.forLanguageTag("vi-VN"));		formatter.setMaximumFractionDigits(0);
		formatter.setMinimumFractionDigits(0);
		return formatter.format(amount == null ? BigDecimal.ZERO : amount)
			+ " ₫";	}

	private String jsonEscape(String value) {
		if (value == null) return "";
		return value.replace("\\", "\\\\").replace("\"", "\\\"")
			.replace("\r", "\\r").replace("\n", "\\n");	}

	private String getDuplicateDepartureMessage(Departure departure,
			DmPartner partner) {
		String departureName = "-";
		if (departure != null) {
			Tour tour = departure.getTourId() == null ? null
				: em.find(Tour.class, departure.getTourId());			departureName = tour == null ? "chuyến #"
				+ departure.getDepartureId() : tour.getTourName();	 }
	 String partnerName = partner == null ? "-" : partner.getPartnerName();
	 return "Chuyến " + departureName
			+ " đã có công nợ với đối tác " + partnerName			+ ". Vui lòng chỉnh sửa công nợ hiện có.";	}
}
