//--------------------------- MAIN ---------------------------//
//  Filename	:	PayoutServiceImpl.java
//  Purpose		:	Cai dat PayoutService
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
import com.antravel.entity.Booking;
import com.antravel.entity.CashEntry;
import com.antravel.entity.Departure;
import com.antravel.entity.Notification;
import com.antravel.entity.Tour;
import com.antravel.entity.TripAssignment;
import com.antravel.entity.TripAssignmentPK;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Cài đặt PayoutService. Người phụ trách module finance viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class PayoutServiceImpl extends AbstractService
		implements PayoutService {

	// Methods ---------------------------------------------------

	@Override
	public BigDecimal calculateCommission(Integer departureId,
			Integer guideId) {
		Departure departure = em.find(Departure.class, departureId);
		check(departure != null
				&& IConstants.DEPARTURE_FINISHED.equals(departure.getStatus()),
				"Chuyến chưa kết thúc, chưa thể tính hoa hồng.");
		BigDecimal revenue = calculateCommissionRevenue(departureId);
		List<TripAssignment> guides = findGuides(departureId);
		check(!guides.isEmpty(),
				"Chuyến này chưa có hướng dẫn viên được phân công.");
		TripAssignment assignment = guides.stream()
				.filter(item -> guideId.equals(item.getUserId()))
				.findFirst().orElse(null);
		check(assignment != null,
				"Người này không phải hướng dẫn viên của chuyến.");
		BigDecimal total = revenue.multiply(
				BusinessRules.COMMISSION_RATE_PERCENT)
				.divide(BigDecimal.valueOf(100), 0,
						RoundingMode.HALF_UP);
		return total.divide(BigDecimal.valueOf(guides.size()), 0,
				RoundingMode.HALF_UP);
	}

	@Override
	public CashEntry payCommission(Integer departureId, Integer guideId,
			Integer accountantId) {
		return createCommissionPending(accountantId,
				departureId, guideId);
	}

	@Override
	public List<CashEntry> findPayments(Integer guideId) {
		return em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.payeeId = :guideId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :paid "
				+ "ORDER BY c.entryAt DESC",
				CashEntry.class)
				.setParameter("guideId", guideId)
				.setParameter("direction", IConstants.CASH_OUT)
				.setParameter("entryType", IConstants.ENTRY_COMMISSION)
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.getResultList();
	}

	@Override
	public List<CommissionView.DepartureCommissionRow> findFinishedRows(
			Integer accountantId) {
		requireAccountant(accountantId);
		List<Departure> departures = em.createQuery(
				"SELECT d FROM Departure d "
				+ "WHERE d.status = :finished "
				+ "ORDER BY d.endAt DESC, d.departureId DESC",
				Departure.class)
				.setParameter("finished", IConstants.DEPARTURE_FINISHED)
				.getResultList();
		List<CommissionView.DepartureCommissionRow> rows =
				new ArrayList<>();
		for (Departure departure : departures) {
			List<TripAssignment> guides = findGuides(
					departure.getDepartureId());
			List<CommissionView.GuideCommissionResult> guideResults =
					new ArrayList<>();
			String status = "Chưa tính";
			boolean hasPending = false;
			boolean hasPaid = false;
			boolean hasSaved = false;
			for (TripAssignment guide : guides) {
				UserAccount user = em.find(
						UserAccount.class, guide.getUserId());
				String name = user == null ? "#" + guide.getUserId()
						: user.getFullName();
				guideResults.add(new CommissionView.GuideCommissionResult(
						guide.getUserId(), name,
						guide.getCommission()));
				if (guide.getCommission() != null
						&& guide.getCommission().signum() > 0) {
					hasSaved = true;
			 }
			 if (hasCommissionEntry(departure.getDepartureId(),
						guide.getUserId(), IConstants.CASH_STATUS_PAID)) {
					hasPaid = true;
			 }
			 if (hasCommissionEntry(departure.getDepartureId(),
						guide.getUserId(), IConstants.CASH_STATUS_PENDING)) {
					hasPending = true;
			 }
			}
			if (hasPaid) status = "Đã chi";
			else if (hasPending) status = "Chờ chi";
			else if (hasSaved) status = "Đã tính";
			rows.add(new CommissionView.DepartureCommissionRow(
					departure,
					findTourName(departure),
					calculateCommissionRevenue(departure.getDepartureId()),
					guideResults, status));
	 }
	 return rows;
	}

	@Override
	public CommissionView.CommissionSuggestion suggestCommission(
			Integer accountantId, Integer departureId,
			BigDecimal rate) {
		requireAccountant(accountantId);
		Departure departure = em.find(Departure.class, departureId);
		check(departure != null
				&& IConstants.DEPARTURE_FINISHED.equals(departure.getStatus()),
				"Chuyến chưa kết thúc, chưa thể tính hoa hồng.");
		check(rate != null
				&& rate.compareTo(BigDecimal.ZERO) >= 0
				&& rate.compareTo(BigDecimal.valueOf(100)) <= 0,
				"Tỷ lệ hoa hồng phải từ 0 đến 100.");
		List<TripAssignment> guides = findGuides(departureId);
		check(!guides.isEmpty(),
				"Chuyến này chưa có hướng dẫn viên được phân công.");
		BigDecimal revenue = calculateCommissionRevenue(departureId);
		BigDecimal total = revenue.multiply(rate)
				.divide(BigDecimal.valueOf(100), 0,
						RoundingMode.HALF_UP);
		BigDecimal guideAmount = guides.isEmpty() ? BigDecimal.ZERO
				: total.divide(BigDecimal.valueOf(guides.size()), 0,
						RoundingMode.HALF_UP);
		List<CommissionView.GuideCommission> result = new ArrayList<>();
		for (TripAssignment guide : guides) {
			UserAccount user = em.find(
					UserAccount.class, guide.getUserId());
			String name = user == null ? "#" + guide.getUserId()
					: user.getFullName();
			result.add(new CommissionView.GuideCommission(
					guide.getUserId(), name,
					guideAmount,
					guide.getCommission()));
	 }
	 return new CommissionView.CommissionSuggestion(
				revenue, rate, result);
	}

	@Override
	public List<CommissionView.GuideCommissionResult> saveCommissions(
		Integer accountantId, Integer departureId,		BigDecimal rate, Map<Integer, BigDecimal> amounts) {	 requireAccountant(accountantId);
	 Departure departure = em.find(Departure.class, departureId);
	 check(departure != null
			&& IConstants.DEPARTURE_FINISHED.equals(departure.getStatus()),			"Chuyến chưa kết thúc, chưa thể tính hoa hồng.");	 check(rate != null
			&& rate.compareTo(BigDecimal.ZERO) >= 0			&& rate.compareTo(BigDecimal.valueOf(100)) <= 0,			"Tỷ lệ hoa hồng phải từ 0 đến 100.");	 List<CommissionView.GuideCommissionResult> result =
			new ArrayList<>();	 for (TripAssignment assignment
			: findGuides(departureId)) {		if (hasCommissionEntry(departureId, assignment.getUserId(),				IConstants.CASH_STATUS_PAID)) {			UserAccount user = em.find(					UserAccount.class, assignment.getUserId());			String name = user == null ? "#" + assignment.getUserId()					: user.getFullName();			throw new com.antravel.common.BusinessException(					"Hoa hồng của " + name					+ " đã được chi, không thể tính lại.");	  }
	  BigDecimal amount = amounts == null ? null
				: amounts.get(assignment.getUserId());	  check(amount != null && amount.signum() >= 0,
				"Số tiền hoa hồng không được âm.");	  TripAssignment managed = em.find(
				TripAssignment.class,				tripAssignmentKey(departureId,						assignment.getUserId()),				LockModeType.PESSIMISTIC_WRITE);	  BigDecimal oldAmount = managed.getCommission();
	  managed.setCommission(amount.setScale(0,
				RoundingMode.HALF_UP));	  em.flush();
	  UserAccount user = em.find(
				UserAccount.class, managed.getUserId());	  AuditLog audit = new AuditLog();
	  audit.setUserId(accountantId);
	  audit.setModuleName("FINANCE");
	  audit.setActionName(IConstants.ACTION_UPDATE);
	  audit.setRecordId(departureId + ":" + managed.getUserId());
	  audit.setOldData("{\"commission\":"
				+ (oldAmount == null ? "0" : oldAmount.toPlainString())				+ "}");	  audit.setNewData("{\"commission\":"
				+ managed.getCommission().toPlainString()				+ ",\"rate\":" + rate.toPlainString() + "}");	  audit.setCreatedAt(LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh")));	  em.persist(audit);
	  if (managed.getCommission().signum() > 0) {
		 Notification notification = new Notification();		 notification.setDepartureId(departureId);		 notification.setUserId(managed.getUserId());		 notification.setSenderId(accountantId);		 notification.setNoticeType(IConstants.NOTICE_BOOKING_INFO);		 notification.setTitle("Hoa hồng mới");		 notification.setContent("Hoa hồng của chuyến #"					+ departureId + " đã được tính: "					+ managed.getCommission().toPlainString() + " ₫.");		 notification.setCreatedAt(LocalDateTime.now(					ZoneId.of("Asia/Ho_Chi_Minh")));		 em.persist(notification);	  }
	  result.add(new CommissionView.GuideCommissionResult(
				managed.getUserId(),				user == null ? "#" + managed.getUserId()						: user.getFullName(),				managed.getCommission()));	 }
	 return result;
	}

	@Override
	public CashEntry createCommissionPending(Integer accountantId,
			Integer departureId, Integer guideId) {
		requireAccountant(accountantId);
		Departure departure = em.find(Departure.class, departureId);
		check(departure != null
				&& IConstants.DEPARTURE_FINISHED.equals(departure.getStatus()),
				"Chuyến chưa kết thúc, chưa thể tính hoa hồng.");
		TripAssignment assignment = em.find(
				TripAssignment.class,
				tripAssignmentKey(departureId, guideId),
				LockModeType.PESSIMISTIC_WRITE);
		check(assignment != null
				&& IConstants.DUTY_GUIDE.equals(assignment.getDuty()),
				"Hướng dẫn viên không được phân công cho chuyến.");
		UserAccount guide = em.find(UserAccount.class, guideId);
		String name = guide == null ? "#" + guideId : guide.getFullName();
		check(assignment.getCommission() != null
				&& assignment.getCommission().signum() > 0,
				"Hoa hồng của " + name + " bằng 0, không có gì để chi.");
		List<CashEntry> existing = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.departureId = :departureId "
				+ "AND c.payeeId = :guideId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status IN (:pending,:paid)",
				CashEntry.class)
				.setParameter("departureId", departureId)
				.setParameter("guideId", guideId)
				.setParameter("direction", IConstants.CASH_OUT)
				.setParameter("entryType", IConstants.ENTRY_COMMISSION)
				.setParameter("pending", IConstants.CASH_STATUS_PENDING)
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.setMaxResults(1)
				.getResultList();
		check(existing.isEmpty(),
				"Đã có khoản chi hoa hồng cho " + name
				+ " trong chuyến này.");
		LocalDateTime now = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		CashEntry entry = new CashEntry();
		entry.setDirection(IConstants.CASH_OUT);
		entry.setEntryType(IConstants.ENTRY_COMMISSION);
		entry.setStatus(IConstants.CASH_STATUS_PENDING);
		entry.setAmount(assignment.getCommission().setScale(
				0, RoundingMode.HALF_UP));
		entry.setTaxRate(BigDecimal.ZERO);
		entry.setPayMethod("BANK_TRANSFER");
		entry.setReferenceCode("TV-COM-" + departureId + "-"
				+ guideId + "-" + java.util.UUID.randomUUID()
						.toString().substring(0, 8).toUpperCase());
		entry.setDepartureId(departureId);
		entry.setPayeeId(guideId);
		entry.setCreatedBy(accountantId);
		entry.setEntryAt(now);
		entry.setNote("Hoa hồng hướng dẫn viên chuyến #" + departureId
				+ ". Hoàn tiền muộn không truy thu lại hoa hồng.");
		em.persist(entry);
		em.flush();
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("FINANCE");
		audit.setActionName(IConstants.ACTION_INSERT);
		audit.setRecordId(String.valueOf(entry.getEntryId()));
		audit.setOldData("{}");
		audit.setNewData("{\"entryType\":\"COMMISSION\",\"departureId\":"
				+ departureId + ",\"payeeId\":" + guideId
				+ ",\"amount\":"
				+ entry.getAmount().toPlainString() + ",\"status\":\"PENDING\"}");
		audit.setCreatedAt(now);
		em.persist(audit);
		return entry;
	}

	@Override
	public CashEntry confirmCommissionPaid(Integer accountantId,
			Integer departureId, Integer guideId,
			String referenceCode) {
		requireAccountant(accountantId);
		check(referenceCode != null
				&& !referenceCode.trim().isEmpty(),
				"Vui lòng nhập mã chứng từ chi hoa hồng.");
		CashEntry entry = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.departureId = :departureId "
				+ "AND c.payeeId = :guideId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :pending",
				CashEntry.class)
				.setParameter("departureId", departureId)
				.setParameter("guideId", guideId)
				.setParameter("direction", IConstants.CASH_OUT)
				.setParameter("entryType", IConstants.ENTRY_COMMISSION)
				.setParameter("pending", IConstants.CASH_STATUS_PENDING)
				.setMaxResults(1)
				.getResultList()
				.stream().findFirst().orElse(null);
		check(entry != null,
				"Không có khoản chi hoa hồng đang chờ xử lý.");
		String code = referenceCode.trim();
		Long used = em.createQuery(
				"SELECT COUNT(c) FROM CashEntry c "
				+ "WHERE c.referenceCode = :code "
				+ "AND c.entryId <> :entryId",
				Long.class)
				.setParameter("code", code)
				.setParameter("entryId", entry.getEntryId())
				.getSingleResult();
		check(used == null || used == 0,
				"Mã giao dịch " + code + " đã được sử dụng.");
		LocalDateTime now = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		int changed = em.createQuery(
				"UPDATE CashEntry c SET c.status = :paid, "
				+ "c.referenceCode = :code, c.reconciledAt = :now "
				+ "WHERE c.entryId = :entryId "
				+ "AND c.status = :pending")
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.setParameter("code", code)
				.setParameter("now", now)
				.setParameter("entryId", entry.getEntryId())
				.setParameter("pending", IConstants.CASH_STATUS_PENDING)
				.executeUpdate();
		check(changed == 1,
				"Khoản chi hoa hồng đã được xử lý.");
		entry.setStatus(IConstants.CASH_STATUS_PAID);
		entry.setReferenceCode(code);
		entry.setReconciledAt(now);
		UserAccount guide = em.find(UserAccount.class, guideId);
		if (guide != null) {
			Notification notification = new Notification();
			notification.setDepartureId(departureId);
			notification.setUserId(guideId);
			notification.setSenderId(accountantId);
			notification.setNoticeType(IConstants.NOTICE_BOOKING_INFO);
			notification.setTitle("Hoa hồng đã chi");
			notification.setContent("Hoa hồng chuyến #" + departureId
					+ " đã được chi: "
					+ entry.getAmount().toPlainString() + " ₫.");
			notification.setCreatedAt(now);
			em.persist(notification);
	 }
	 AuditLog audit = new AuditLog();
	 audit.setUserId(accountantId);
	 audit.setModuleName("FINANCE");
	 audit.setActionName(IConstants.ACTION_UPDATE);
	 audit.setRecordId(String.valueOf(entry.getEntryId()));
	 audit.setOldData("{\"status\":\"PENDING\"}");
	 audit.setNewData("{\"status\":\"PAID\",\"referenceCode\":\""
				+ code + "\"}");
	 audit.setCreatedAt(now);
	 em.persist(audit);
	 return entry;
	}

	private TripAssignmentPK tripAssignmentKey(Integer departureId,
			Integer guideId) {
		TripAssignmentPK key = new TripAssignmentPK();
		key.setDepartureId(departureId);
		key.setUserId(guideId);
		return key;
	}

	private void requireAccountant(Integer accountantId) {
		UserAccount user = accountantId == null ? null
				: em.find(UserAccount.class, accountantId);
		check(user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_ACCOUNTANT.equals(user.getRoleName())
					|| IConstants.ROLE_ADMIN.equals(user.getRoleName())),
				"Bạn không có quyền thực hiện thao tác này.");
	}

	private List<TripAssignment> findGuides(Integer departureId) {
		return em.createQuery(
				"SELECT a FROM TripAssignment a "
				+ "WHERE a.departureId = :departureId "
				+ "AND a.duty = :duty "
				+ "ORDER BY a.userId",
				TripAssignment.class)
				.setParameter("departureId", departureId)
				.setParameter("duty", IConstants.DUTY_GUIDE)
				.getResultList();
	}

	private BigDecimal calculateCommissionRevenue(Integer departureId) {
		List<Booking> bookings = em.createQuery(
				"SELECT b FROM Booking b "
				+ "WHERE b.departureId = :departureId "
				+ "AND b.status = :confirmed",
				Booking.class)
				.setParameter("departureId", departureId)
				.setParameter("confirmed", IConstants.BOOKING_CONFIRMED)
				.getResultList();
		BigDecimal revenue = BigDecimal.ZERO;
		for (Booking booking : bookings) {
			BigDecimal base = booking.getTotalAmount() == null
					? BigDecimal.ZERO : booking.getTotalAmount();
			BigDecimal insurance = booking.getInsuranceFee() == null
					? BigDecimal.ZERO : booking.getInsuranceFee();
			BigDecimal refunded = sumCash(
					booking.getBookingId(),
					IConstants.CASH_OUT,
					IConstants.ENTRY_REFUND,
					IConstants.CASH_STATUS_PAID);
			BigDecimal bookingRevenue = base.subtract(insurance)
					.subtract(refunded).max(BigDecimal.ZERO);
			revenue = revenue.add(bookingRevenue);
	 }
	 return revenue.setScale(0, RoundingMode.HALF_UP);
	}

	private BigDecimal sumCash(Integer bookingId, String direction,
			String entryType, String status) {
		if (bookingId == null) {
			return BigDecimal.ZERO;
	 }
	 List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status",
				CashEntry.class)
				.setParameter("bookingId", bookingId)
				.setParameter("direction", direction)
				.setParameter("entryType", entryType)
				.setParameter("status", status)
				.getResultList();
	 BigDecimal sum = BigDecimal.ZERO;
	 for (CashEntry entry : entries) {
			if (entry.getAmount() != null) {
				sum = sum.add(entry.getAmount());
		 }
	 }
	 return sum.setScale(0, RoundingMode.HALF_UP);
	}

	private boolean hasCommissionEntry(Integer departureId,
			Integer guideId, String status) {
		List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.departureId = :departureId "
				+ "AND c.payeeId = :guideId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status",
				CashEntry.class)
				.setParameter("departureId", departureId)
				.setParameter("guideId", guideId)
				.setParameter("direction", IConstants.CASH_OUT)
				.setParameter("entryType", IConstants.ENTRY_COMMISSION)
				.setParameter("status", status)
				.setMaxResults(1)
				.getResultList();
	 return !entries.isEmpty();
	}

	private String findTourName(Departure departure) {
		Tour tour = departure == null || departure.getTourId() == null
				? null : em.find(Tour.class, departure.getTourId());
		return tour == null ? "Chuyến #" + departure.getDepartureId()
				: tour.getTourName();
	}
}
