//--------------------------- MAIN ---------------------------//
//  Filename	:	ReportServiceImpl.java
//  Purpose		:	Cai dat ReportService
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
import com.antravel.common.IConstants;
import com.antravel.entity.UserAccount;
import com.antravel.entity.Booking;
import com.antravel.entity.Departure;
import com.antravel.entity.Tour;
import com.antravel.entity.CashEntry;
import com.antravel.entity.SosAlert;
import com.antravel.entity.TripAssignment;
import com.antravel.entity.TourReview;
import com.antravel.entity.StopCheckin;
import com.antravel.entity.DmCategory;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Cài đặt ReportService. Người phụ trách module finance viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class ReportServiceImpl extends AbstractService
		implements ReportService {

	// Methods ---------------------------------------------------

	@Override
	public List<Tour> findTourOptions() {
		return em.createQuery(
				"SELECT t FROM Tour t ORDER BY t.tourName",
				Tour.class)
				.getResultList();
	}

	@Override
	public List<Tour> findToursByCreator(Integer creatorId) {
		return em.createQuery(
				"SELECT t FROM Tour t "
				+ "WHERE t.creatorId = :creatorId "
				+ "ORDER BY t.tourName",
				Tour.class)
				.setParameter("creatorId", creatorId)
				.getResultList();
	}

	@Override
	public List<DmCategory> findCategoryOptions() {
		return em.createQuery(
				"SELECT c FROM DmCategory c "
				+ "WHERE c.isHidden = FALSE "
				+ "ORDER BY c.categoryName",
				DmCategory.class)
				.getResultList();
	}

	@Override
	public List<Object[]> findRevenueReport(LocalDate fromDate,
			LocalDate toDate) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Object[]> findBookingReport(LocalDate fromDate,
			LocalDate toDate, Integer tourId, Integer categoryId,
			Integer guideId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Object[]> findPendingBookings() {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Object[]> findFinanceReport(LocalDate fromDate,
			LocalDate toDate) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Object[]> findCreatorRevenue(Integer creatorId,
			LocalDate fromDate, LocalDate toDate) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Object[]> findInsuranceRevenue(LocalDate fromDate,
			LocalDate toDate) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public byte[] exportReport(String reportName, LocalDate fromDate,
			LocalDate toDate) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public ReportView.FinanceReport loadFinanceReport(Integer actorId,
			LocalDate fromDate, LocalDate toDate,
			Integer tourId, Integer categoryId, String groupBy) {
		requireAccountant(actorId);
		validateRange(fromDate, toDate);
		LocalDateTime from = fromDate.atStartOfDay();
		LocalDateTime toExclusive = toDate.plusDays(1).atStartOfDay();

		String tourJoin = tourId == null ? "" : " AND d.tourId = :tourId";
		String categoryJoin = categoryId == null ? ""
				: " AND t.categoryId = :categoryId";
		String join = " LEFT JOIN Booking b ON c.bookingId = b.bookingId "
				+ " LEFT JOIN Departure d ON b.departureId = d.departureId "
				+ " LEFT JOIN Tour t ON d.tourId = t.tourId ";
		String inFilter = join + " WHERE c.entryAt >= :from "
				+ "AND c.entryAt < :toExclusive "
				+ "AND c.status = 'PAID' " + tourJoin + categoryJoin;

		BigDecimal totalIn = nativeSum(
				"SELECT COALESCE(SUM(c.amount),0) FROM CashEntry c "
				+ inFilter + " AND c.direction='IN'",
				from, toExclusive, tourId, categoryId);
		BigDecimal totalOut = nativeSum(
				"SELECT COALESCE(SUM(c.amount),0) FROM CashEntry c "
				+ inFilter
				+ " AND c.direction='OUT' "
				+ "AND c.entryType IN ('PARTNER','COMMISSION','EVENT','OTHER')",
				from, toExclusive, tourId, categoryId);
		BigDecimal outputTax = nativeSum(
				"SELECT COALESCE(SUM(CASE "
				+ "WHEN c.direction='IN' AND c.entryType='BOOKING' "
				+ "THEN c.taxAmount "
				+ "WHEN c.direction='OUT' AND c.entryType='REFUND' "
				+ "THEN -c.taxAmount ELSE 0 END),0) "
				+ "FROM CashEntry c " + inFilter
				+ " AND ((c.direction='IN' AND c.entryType='BOOKING') "
				+ "OR (c.direction='OUT' AND c.entryType='REFUND'))",
				from, toExclusive, tourId, categoryId);
		BigDecimal inputTax = nativeTax(
				"SELECT COALESCE(SUM(c.taxAmount),0) FROM CashEntry c "
				+ inFilter
				+ " AND c.direction='OUT' "
				+ "AND c.entryType IN ('PARTNER','EVENT','OTHER')",
				from, toExclusive, tourId, categoryId,
				IConstants.CASH_OUT);

		List<ReportView.AmountRow> periodRows = periodFinanceRows(
				from, toExclusive, tourId, categoryId, groupBy);
		List<ReportView.AmountRow> typeRows = typeFinanceRows(
				from, toExclusive, tourId, categoryId);
		BigDecimal debtRemaining = nativePartnerDebt(
				tourId, categoryId);
		BigDecimal pendingRefund = nativeSum(
				"SELECT COALESCE(SUM(c.amount),0) FROM CashEntry c "
				+ join
				+ " WHERE c.entryAt >= :from "
				+ "AND c.entryAt < :toExclusive "
				+ "AND c.status='PENDING' "
				+ "AND c.direction='OUT' "
				+ "AND c.entryType='REFUND' " + tourJoin + categoryJoin,
				from, toExclusive, tourId, categoryId);

		BigDecimal difference = totalIn.subtract(totalOut)
				.setScale(0, RoundingMode.HALF_UP);
		BigDecimal payableTax = outputTax.subtract(inputTax)
				.setScale(0, RoundingMode.HALF_UP);

		List<ReportView.DebtRow> debtRows = partnerDebtRows(
				tourId, categoryId);
		ReportView.FinanceReport current = new ReportView.FinanceReport(
				totalIn, totalOut, difference, outputTax, inputTax,
				payableTax, debtRemaining, pendingRefund,
				periodRows, typeRows, debtRows, BigDecimal.ZERO,
				BigDecimal.ZERO);
		BigDecimal previousDifference = comparePreviousFinance(
				current, fromDate, toDate, tourId, categoryId);
		BigDecimal percent = percentChange(
				difference, previousDifference);
		return new ReportView.FinanceReport(
				totalIn, totalOut, difference, outputTax, inputTax,
				payableTax, debtRemaining, pendingRefund,
				periodRows, typeRows, debtRows,
				previousDifference, percent);
	}

	@Override
	public ReportView.RevenueReport loadRevenueReport(Integer actorId,
			LocalDate fromDate, LocalDate toDate,
			Integer tourId, Integer categoryId, String groupBy) {
		requireAccountant(actorId);
		validateRange(fromDate, toDate);
		LocalDateTime from = fromDate.atStartOfDay();
		LocalDateTime toExclusive = toDate.plusDays(1).atStartOfDay();
		BigDecimal totalRevenue = revenueTotal(
				from, toExclusive, tourId, categoryId);
		List<ReportView.AmountRow> periodRows = revenuePeriodRows(
				from, toExclusive, tourId, categoryId, groupBy);
		List<ReportView.AmountRow> tourRows = revenueTourRows(
				from, toExclusive, tourId, categoryId);
		List<ReportView.AmountRow> categoryRows = revenueCategoryRows(
				from, toExclusive, tourId, categoryId);
		BigDecimal insuranceRevenue = insuranceRevenue(
				from, toExclusive, tourId, categoryId);
		BigDecimal previousRevenue = comparePreviousRevenue(
				fromDate, toDate, tourId, categoryId);
		BigDecimal percent = percentChange(
				totalRevenue, previousRevenue);
		return new ReportView.RevenueReport(
				totalRevenue, insuranceRevenue, periodRows,
				tourRows, categoryRows, previousRevenue, percent);
	}

	private void requireAccountant(Integer actorId) {
		UserAccount user = actorId == null ? null
				: em.find(UserAccount.class, actorId);
		check(user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_ACCOUNTANT.equals(user.getRoleName())
						|| IConstants.ROLE_ADMIN.equals(user.getRoleName())),
				"Bạn không có quyền xem báo cáo này.");
	}

	private void validateRange(LocalDate fromDate, LocalDate toDate) {
		check(fromDate != null && toDate != null,
				"Khoảng ngày không hợp lệ: ngày bắt đầu phải trước ngày kết thúc.");
		check(!fromDate.isAfter(toDate),
				"Khoảng ngày không hợp lệ: ngày bắt đầu phải trước ngày kết thúc.");
		check(java.time.temporal.ChronoUnit.DAYS.between(
				fromDate, toDate) <= 365,
				"Khoảng thời gian tối đa là 366 ngày.");
	}

	private BigDecimal nativeSum(String sql, LocalDateTime from,
			LocalDateTime toExclusive, Integer tourId,
			Integer categoryId) {
		jakarta.persistence.Query query = em.createNativeQuery(sql)
				.setParameter("from", from)
				.setParameter("toExclusive", toExclusive);
		if (tourId != null) query.setParameter("tourId", tourId);
		if (categoryId != null) query.setParameter("categoryId", categoryId);
		List<?> rows = query.getResultList();
		Object value = rows.isEmpty() ? null : rows.get(0);
		return number(value);
	}

	private BigDecimal nativeTax(String sql, LocalDateTime from,
			LocalDateTime toExclusive, Integer tourId,
			Integer categoryId, String direction) {
		jakarta.persistence.Query query = em.createNativeQuery(sql)
				.setParameter("from", from)
				.setParameter("toExclusive", toExclusive);
		if (tourId != null) query.setParameter("tourId", tourId);
		if (categoryId != null) query.setParameter("categoryId", categoryId);
		List<?> rows = query.getResultList();
		Object value = rows.isEmpty() ? null : rows.get(0);
		return number(value);
	}

	private BigDecimal number(Object value) {
		if (value == null) return BigDecimal.ZERO;
		if (value instanceof Object[]) {
			Object[] row = (Object[]) value;
			return row.length == 0 ? BigDecimal.ZERO : number(row[0]);
	 }
		if (value instanceof BigDecimal)
			return ((BigDecimal) value).setScale(0, RoundingMode.HALF_UP);
		if (value instanceof Number)
			return new BigDecimal(value.toString())
					.setScale(0, RoundingMode.HALF_UP);
		return BigDecimal.ZERO;
	}

	private List<ReportView.AmountRow> periodFinanceRows(
			LocalDateTime from, LocalDateTime toExclusive,
			Integer tourId, Integer categoryId, String groupBy) {
		String groupExpression = "CONVERT(varchar(10), c.entryAt, 23)";
		if ("MONTH".equalsIgnoreCase(groupBy)) {
			groupExpression = "FORMAT(c.entryAt, 'yyyy-MM')";
	 } else if ("QUARTER".equalsIgnoreCase(groupBy)) {
			groupExpression = "CONCAT(YEAR(c.entryAt), '-Q', DATEPART(quarter,c.entryAt))";
	 }
	 String sql = "SELECT " + groupExpression
				+ " AS periodLabel, "
				+ "COALESCE(SUM(CASE WHEN c.direction='IN' THEN c.amount ELSE 0 END),0), "
				+ "COALESCE(SUM(CASE WHEN c.direction='OUT' THEN c.amount ELSE 0 END),0) "
				+ "FROM CashEntry c "
				+ "LEFT JOIN Booking b ON c.bookingId=b.bookingId "
				+ "LEFT JOIN Departure d ON b.departureId=d.departureId "
				+ "LEFT JOIN Tour t ON d.tourId=t.tourId "
				+ "WHERE c.entryAt >= :from AND c.entryAt < :toExclusive "
				+ "AND c.status='PAID'";
	 if (tourId != null) sql += " AND d.tourId=:tourId";
	 if (categoryId != null) sql += " AND t.categoryId=:categoryId";
	 sql += " GROUP BY " + groupExpression + " ORDER BY " + groupExpression;
	 jakarta.persistence.Query query = em.createNativeQuery(sql)
				.setParameter("from", from)
				.setParameter("toExclusive", toExclusive);
	 if (tourId != null) query.setParameter("tourId", tourId);
	 if (categoryId != null) query.setParameter("categoryId", categoryId);
	 List<ReportView.AmountRow> rows = new ArrayList<>();
	 for (Object rowObject : query.getResultList()) {
			Object[] row = (Object[]) rowObject;
			BigDecimal inAmount = number(row[1]);
			BigDecimal outAmount = number(row[2]);
			rows.add(new ReportView.AmountRow(
					String.valueOf(row[0]), String.valueOf(row[0]),
					inAmount.subtract(outAmount), inAmount, outAmount));
	 }
	 return rows;
	}

	private List<ReportView.AmountRow> typeFinanceRows(
			LocalDateTime from, LocalDateTime toExclusive,
			Integer tourId, Integer categoryId) {
		String sql = "SELECT c.entryType, "
				+ "COALESCE(SUM(CASE WHEN c.direction='IN' THEN c.amount ELSE 0 END),0), "
				+ "COALESCE(SUM(CASE WHEN c.direction='OUT' THEN c.amount ELSE 0 END),0) "
				+ "FROM CashEntry c "
				+ "LEFT JOIN Booking b ON c.bookingId=b.bookingId "
				+ "LEFT JOIN Departure d ON b.departureId=d.departureId "
				+ "LEFT JOIN Tour t ON d.tourId=t.tourId "
				+ "WHERE c.entryAt >= :from AND c.entryAt < :toExclusive "
				+ "AND c.status='PAID'";
	 if (tourId != null) sql += " AND d.tourId=:tourId";
	 if (categoryId != null) sql += " AND t.categoryId=:categoryId";
	 sql += " GROUP BY c.entryType";
	 jakarta.persistence.Query query = em.createNativeQuery(sql)
				.setParameter("from", from)
				.setParameter("toExclusive", toExclusive);
	 if (tourId != null) query.setParameter("tourId", tourId);
	 if (categoryId != null) query.setParameter("categoryId", categoryId);
	 List<ReportView.AmountRow> rows = new ArrayList<>();
	 for (Object rowObject : query.getResultList()) {
			Object[] row = (Object[]) rowObject;
			BigDecimal inAmount = number(row[1]);
			BigDecimal outAmount = number(row[2]);
			String type = String.valueOf(row[0]);
			rows.add(new ReportView.AmountRow(
					type, type, inAmount.subtract(outAmount),
					inAmount, outAmount));
	 }
	 return rows;
	}

	private BigDecimal nativePartnerDebt(Integer tourId,
			Integer categoryId) {
		String debtSql = "SELECT COALESCE(SUM(pd.amount),0) "
				+ "FROM PartnerDebt pd";
	 if (tourId != null || categoryId != null) {
			debtSql += " LEFT JOIN Departure d ON pd.departureId=d.departureId "
					+ " LEFT JOIN Tour t ON d.tourId=t.tourId";
	 }
	 if (tourId != null) debtSql += " WHERE d.tourId=:tourId";
	 if (categoryId != null) debtSql += (tourId == null ? " WHERE " : " AND ")
				+ "t.categoryId=:categoryId";
	 BigDecimal debt = nativeSumNoDate(debtSql, tourId, categoryId);
	 String paidSql = "SELECT COALESCE(SUM(c.amount),0) "
				+ "FROM CashEntry c "
				+ "WHERE c.debtId IS NOT NULL "
				+ "AND c.status='PAID' "
				+ "AND c.direction='OUT' "
				+ "AND c.entryType='PARTNER'";
	 BigDecimal paid = nativeSumNoDate(paidSql, null, null);
	 return debt.subtract(paid).max(BigDecimal.ZERO)
				.setScale(0, RoundingMode.HALF_UP);
	}

	private List<ReportView.DebtRow> partnerDebtRows(
			Integer tourId, Integer categoryId) {
		String sql = "SELECT p.partnerName, p.partnerType, "
				+ "COALESCE(SUM(pd.amount),0) "
				+ "FROM PartnerDebt pd "
				+ "LEFT JOIN DmPartner p ON pd.partnerId=p.partnerId ";
	 if (tourId != null || categoryId != null) {
			sql += "LEFT JOIN Departure d ON pd.departureId=d.departureId "
					+ "LEFT JOIN Tour t ON d.tourId=t.tourId ";
	 }
	 if (tourId != null) sql += "WHERE d.tourId=:tourId ";
	 if (categoryId != null) sql += (tourId == null ? "WHERE " : "AND ")
				+ "t.categoryId=:categoryId ";
	 sql += "GROUP BY p.partnerName,p.partnerType";
	 jakarta.persistence.Query query = em.createNativeQuery(sql);
	 if (tourId != null) query.setParameter("tourId", tourId);
	 if (categoryId != null) query.setParameter("categoryId", categoryId);
	 List<ReportView.DebtRow> rows = new ArrayList<>();
	 for (Object rowObject : query.getResultList()) {
			Object[] row = (Object[]) rowObject;
			BigDecimal debt = number(row[2]);
			rows.add(new ReportView.DebtRow(
					row[0] == null ? "-" : String.valueOf(row[0]),
					row[1] == null ? "-" : String.valueOf(row[1]),
					debt, BigDecimal.ZERO,
					debt));
	 }
	 return rows;
	}

	private BigDecimal nativeSumNoDate(String sql,
			Integer tourId, Integer categoryId) {
		jakarta.persistence.Query query = em.createNativeQuery(sql);
	 if (tourId != null) query.setParameter("tourId", tourId);
	 if (categoryId != null) query.setParameter("categoryId", categoryId);
	 List<?> rows = query.getResultList();
	 return rows.isEmpty() ? BigDecimal.ZERO
				: number(rows.get(0));
	}

	private BigDecimal revenueTotal(LocalDateTime from,
			LocalDateTime toExclusive, Integer tourId,
			Integer categoryId) {
		String sql = "SELECT "
				+ "COALESCE(SUM(CASE WHEN c.direction='IN' "
				+ "AND c.entryType='BOOKING' THEN c.amount ELSE 0 END),0) "
				+ "- COALESCE(SUM(CASE WHEN c.direction='OUT' "
				+ "AND c.entryType='REFUND' THEN c.amount ELSE 0 END),0) "
				+ "FROM CashEntry c "
				+ "LEFT JOIN Booking b ON c.bookingId=b.bookingId "
				+ "LEFT JOIN Departure d ON b.departureId=d.departureId "
				+ "LEFT JOIN Tour t ON d.tourId=t.tourId "
				+ "WHERE c.entryAt >= :from AND c.entryAt < :toExclusive "
				+ "AND c.status='PAID'";
	 if (tourId != null) sql += " AND d.tourId=:tourId";
	 if (categoryId != null) sql += " AND t.categoryId=:categoryId";
	 return nativeSum(sql, from, toExclusive, tourId, categoryId);
	}

	private List<ReportView.AmountRow> revenuePeriodRows(
			LocalDateTime from, LocalDateTime toExclusive,
			Integer tourId, Integer categoryId, String groupBy) {
		String expression = "CONVERT(varchar(10), c.entryAt, 23)";
	 if ("MONTH".equalsIgnoreCase(groupBy)) expression =
				"FORMAT(c.entryAt,'yyyy-MM')";
	 if ("QUARTER".equalsIgnoreCase(groupBy)) expression =
				"CONCAT(YEAR(c.entryAt),'-Q',DATEPART(quarter,c.entryAt))";
	 String sql = "SELECT " + expression + ", "
				+ "COALESCE(SUM(CASE WHEN c.direction='IN' "
				+ "AND c.entryType='BOOKING' THEN c.amount ELSE 0 END),0) "
				+ "- COALESCE(SUM(CASE WHEN c.direction='OUT' "
				+ "AND c.entryType='REFUND' THEN c.amount ELSE 0 END),0) "
				+ "FROM CashEntry c "
				+ "LEFT JOIN Booking b ON c.bookingId=b.bookingId "
				+ "LEFT JOIN Departure d ON b.departureId=d.departureId "
				+ "LEFT JOIN Tour t ON d.tourId=t.tourId "
				+ "WHERE c.entryAt >= :from AND c.entryAt < :toExclusive "
				+ "AND c.status='PAID'";
	 if (tourId != null) sql += " AND d.tourId=:tourId";
	 if (categoryId != null) sql += " AND t.categoryId=:categoryId";
	 sql += " GROUP BY " + expression + " ORDER BY " + expression;
	 jakarta.persistence.Query query = em.createNativeQuery(sql)
				.setParameter("from", from)
				.setParameter("toExclusive", toExclusive);
	 if (tourId != null) query.setParameter("tourId", tourId);
	 if (categoryId != null) query.setParameter("categoryId", categoryId);
	 List<ReportView.AmountRow> rows = new ArrayList<>();
	 for (Object rowObject : query.getResultList()) {
			Object[] row = (Object[]) rowObject;
			BigDecimal amount = number(row[1]);
			rows.add(new ReportView.AmountRow(
					String.valueOf(row[0]), String.valueOf(row[0]),
					amount, amount, BigDecimal.ZERO));
	 }
	 return rows;
	}

	private List<ReportView.AmountRow> revenueTourRows(
			LocalDateTime from, LocalDateTime toExclusive,
			Integer tourId, Integer categoryId) {
		String sql = "SELECT t.tourName, "
				+ "COALESCE(SUM(CASE WHEN c.direction='IN' "
				+ "AND c.entryType='BOOKING' THEN c.amount ELSE 0 END),0) "
				+ "- COALESCE(SUM(CASE WHEN c.direction='OUT' "
				+ "AND c.entryType='REFUND' THEN c.amount ELSE 0 END),0) "
				+ "FROM CashEntry c "
				+ "LEFT JOIN Booking b ON c.bookingId=b.bookingId "
				+ "LEFT JOIN Departure d ON b.departureId=d.departureId "
				+ "LEFT JOIN Tour t ON d.tourId=t.tourId "
				+ "WHERE c.entryAt >= :from AND c.entryAt < :toExclusive "
				+ "AND c.status='PAID'";
	 if (tourId != null) sql += " AND d.tourId=:tourId";
	 if (categoryId != null) sql += " AND t.categoryId=:categoryId";
	 sql += " GROUP BY t.tourName ORDER BY t.tourName";
	 return nativeRevenueRows(sql, from, toExclusive,
				tourId, categoryId);
	}

	private List<ReportView.AmountRow> revenueCategoryRows(
			LocalDateTime from, LocalDateTime toExclusive,
			Integer tourId, Integer categoryId) {
		String sql = "SELECT dc.categoryName, "
				+ "COALESCE(SUM(CASE WHEN c.direction='IN' "
				+ "AND c.entryType='BOOKING' THEN c.amount ELSE 0 END),0) "
				+ "- COALESCE(SUM(CASE WHEN c.direction='OUT' "
				+ "AND c.entryType='REFUND' THEN c.amount ELSE 0 END),0) "
				+ "FROM CashEntry c "
				+ "LEFT JOIN Booking b ON c.bookingId=b.bookingId "
				+ "LEFT JOIN Departure d ON b.departureId=d.departureId "
				+ "LEFT JOIN Tour t ON d.tourId=t.tourId "
				+ "LEFT JOIN DmCategory dc ON t.categoryId=dc.categoryId "
				+ "WHERE c.entryAt >= :from AND c.entryAt < :toExclusive "
				+ "AND c.status='PAID'";
	 if (tourId != null) sql += " AND d.tourId=:tourId";
	 if (categoryId != null) sql += " AND t.categoryId=:categoryId";
	 sql += " GROUP BY dc.categoryName ORDER BY dc.categoryName";
	 return nativeRevenueRows(sql, from, toExclusive,
				tourId, categoryId);
	}

	private List<ReportView.AmountRow> nativeRevenueRows(String sql,
			LocalDateTime from, LocalDateTime toExclusive,
			Integer tourId, Integer categoryId) {
		jakarta.persistence.Query query = em.createNativeQuery(sql)
				.setParameter("from", from)
				.setParameter("toExclusive", toExclusive);
	 if (tourId != null) query.setParameter("tourId", tourId);
	 if (categoryId != null) query.setParameter("categoryId", categoryId);
	 List<ReportView.AmountRow> rows = new ArrayList<>();
	 for (Object rowObject : query.getResultList()) {
			Object[] row = (Object[]) rowObject;
			String label = row[0] == null ? "-" : String.valueOf(row[0]);
			BigDecimal amount = number(row[1]);
			rows.add(new ReportView.AmountRow(
					label, label, amount, amount, BigDecimal.ZERO));
	 }
	 return rows;
	}

	private BigDecimal insuranceRevenue(LocalDateTime from,
			LocalDateTime toExclusive, Integer tourId,
			Integer categoryId) {
		String sql = "SELECT COALESCE(SUM(b.insuranceFee),0) "
				+ "FROM Booking b "
				+ "LEFT JOIN Departure d ON b.departureId=d.departureId "
				+ "LEFT JOIN Tour t ON d.tourId=t.tourId "
				+ "WHERE b.status='CONFIRMED'";
	 if (tourId != null) sql += " AND d.tourId=:tourId";
	 if (categoryId != null) sql += " AND t.categoryId=:categoryId";
	 jakarta.persistence.Query query = em.createNativeQuery(sql);
	 if (tourId != null) query.setParameter("tourId", tourId);
	 if (categoryId != null) query.setParameter("categoryId", categoryId);
	 List<?> rows = query.getResultList();
	 BigDecimal insurance = rows.isEmpty() ? BigDecimal.ZERO
				: number(rows.get(0));
	 String debtSql = "SELECT COALESCE(SUM(pd.amount),0) "
				+ "FROM PartnerDebt pd "
				+ "LEFT JOIN DmPartner p ON pd.partnerId=p.partnerId "
				+ "WHERE p.partnerType='INSURANCE'";
	 BigDecimal partnerDebt = nativeSumNoDate(
				debtSql, null, null);
	 return insurance.subtract(partnerDebt).max(BigDecimal.ZERO)
				.setScale(0, RoundingMode.HALF_UP);
	}

	private BigDecimal comparePreviousRevenue(LocalDate fromDate,
			LocalDate toDate, Integer tourId, Integer categoryId) {
		long days = java.time.temporal.ChronoUnit.DAYS.between(
				fromDate, toDate) + 1;
		LocalDate previousTo = fromDate.minusDays(1);
		LocalDate previousFrom = previousTo.minusDays(days - 1);
		return revenueTotal(previousFrom.atStartOfDay(),
				previousTo.plusDays(1).atStartOfDay(),
				tourId, categoryId);
	}

	private BigDecimal comparePreviousFinance(
			ReportView.FinanceReport current,
			LocalDate fromDate, LocalDate toDate,
			Integer tourId, Integer categoryId) {
		long days = java.time.temporal.ChronoUnit.DAYS.between(
				fromDate, toDate) + 1;
		LocalDate previousTo = fromDate.minusDays(1);
		LocalDate previousFrom = previousTo.minusDays(days - 1);
		BigDecimal inAmount = nativeSum(
				"SELECT COALESCE(SUM(c.amount),0) FROM CashEntry c "
				+ "LEFT JOIN Booking b ON c.bookingId=b.bookingId "
				+ "LEFT JOIN Departure d ON b.departureId=d.departureId "
				+ "LEFT JOIN Tour t ON d.tourId=t.tourId "
				+ "WHERE c.entryAt>=:from AND c.entryAt<:toExclusive "
				+ "AND c.status='PAID' AND c.direction='IN'",
				previousFrom.atStartOfDay(),
				previousTo.plusDays(1).atStartOfDay(),
				tourId, categoryId);
		BigDecimal outAmount = nativeSum(
				"SELECT COALESCE(SUM(c.amount),0) FROM CashEntry c "
				+ "LEFT JOIN Booking b ON c.bookingId=b.bookingId "
				+ "LEFT JOIN Departure d ON b.departureId=d.departureId "
				+ "LEFT JOIN Tour t ON d.tourId=t.tourId "
				+ "WHERE c.entryAt>=:from AND c.entryAt<:toExclusive "
				+ "AND c.status='PAID' AND c.direction='OUT'",
				previousFrom.atStartOfDay(),
				previousTo.plusDays(1).atStartOfDay(),
				tourId, categoryId);
		return inAmount.subtract(outAmount)
				.setScale(0, RoundingMode.HALF_UP);
	}

	private BigDecimal percentChange(BigDecimal current,
			BigDecimal previous) {
		if (previous == null || previous.signum() == 0) {
			return BigDecimal.ZERO;
	 }
	 return current.subtract(previous)
				.multiply(BigDecimal.valueOf(100))
				.divide(previous.abs(), 2, RoundingMode.HALF_UP);
	}

	@Override
	public ReportView.AdminDashboard loadAdminDashboard(
			Integer adminId, LocalDate fromDate, LocalDate toDate) {
		requireAdmin(adminId);
		validateRange(fromDate, toDate);
		LocalDateTime from = fromDate.atStartOfDay();
		LocalDateTime toExclusive = toDate.plusDays(1).atStartOfDay();

		java.util.Map<String, Long> counts =
				new java.util.LinkedHashMap<>();
		for (String status : List.of(
				IConstants.BOOKING_HOLDING,
				IConstants.BOOKING_PENDING,
				IConstants.BOOKING_CONFIRMED,
				IConstants.BOOKING_CANCELLED,
				IConstants.BOOKING_EXPIRED)) {
			Long count = em.createQuery(
					"SELECT COUNT(b) FROM Booking b "
					+ "WHERE b.status = :status "
					+ "AND b.createdAt >= :from "
					+ "AND b.createdAt < :to",
					Long.class)
					.setParameter("status", status)
					.setParameter("from", from)
					.setParameter("to", toExclusive)
					.getSingleResult();
			counts.put(status, count == null ? 0 : count);
	 }
	 BigDecimal currentRevenue = revenueTotal(
				from, toExclusive, null, null);
	 BigDecimal previousRevenue = comparePreviousRevenue(
				fromDate, toDate, null, null);
	 BigDecimal fillRate = calculateFillRate(
				from, toExclusive);
	 Long pending = em.createQuery(
				"SELECT COUNT(b) FROM Booking b "
				+ "WHERE b.status = :pending",
				Long.class)
				.setParameter("pending", IConstants.BOOKING_PENDING)
				.getSingleResult();
	 Long openSos = em.createQuery(
				"SELECT COUNT(s) FROM SosAlert s "
				+ "WHERE s.status = :open",
				Long.class)
				.setParameter("open", IConstants.SOS_NEW)
				.getSingleResult();

		List<ReportView.AmountRow> periodRows =
				revenuePeriodRows(from, toExclusive,
						null, null, "DAY");
		List<ReportView.AmountRow> topTours =
				revenueTourRows(from, toExclusive, null, null);
		topTours = topTours.stream()
				.sorted((a,b) -> b.getAmount().compareTo(a.getAmount()))
				.limit(5).toList();
		List<ReportView.AmountRow> topNearFull =
				findTopNearFull();
		return new ReportView.AdminDashboard(
				counts, currentRevenue, previousRevenue,
				fillRate, pending == null ? 0 : pending,
				openSos == null ? 0 : openSos,
				periodRows, topTours, topNearFull);
	}

	@Override
	public ReportView.BookingDetailPage findBookingDetails(
			Integer adminId, LocalDate fromDate, LocalDate toDate,
			String status, Integer tourId, Integer categoryId,
			BigDecimal minAmount, BigDecimal maxAmount,
			String searchText, int first, int pageSize,
			String sortField, boolean ascending) {
		requireAdmin(adminId);
		validateRange(fromDate, toDate);
		check(minAmount == null || maxAmount == null
				|| minAmount.compareTo(maxAmount) <= 0,
				"Khoảng tiền không hợp lệ: giá trị nhỏ nhất "
				+ "phải không lớn hơn giá trị lớn nhất.");
		List<Booking> bookings = queryBookingDetails(
				fromDate, toDate, status, tourId, categoryId,
				minAmount, maxAmount, searchText,
				sortField, ascending, first, pageSize);
		List<ReportView.BookingDetailRow> rows = new ArrayList<>();
		BigDecimal totalAmount = BigDecimal.ZERO;
		BigDecimal paidAmount = BigDecimal.ZERO;
		for (Booking booking : bookings) {
			Tour tour = findTourForBooking(booking);
			BigDecimal paid = calculatePaidNet(booking.getBookingId());
			BigDecimal total = booking.getTotalAmount() == null
					? BigDecimal.ZERO : booking.getTotalAmount();
			totalAmount = totalAmount.add(total);
			paidAmount = paidAmount.add(paid);
			rows.add(new ReportView.BookingDetailRow(
					booking.getBookingId(),
					booking.getContactName(),
					tour == null ? "-" : tour.getTourName(),
					booking.getDepartureId() == null
							? "-" : "#" + booking.getDepartureId(),
					booking.getStatus(), total, paid,
					booking.getCreatedAt()));
	 }
	 return new ReportView.BookingDetailPage(
				rows, totalAmount, paidAmount);
	}

	@Override
	public long countBookingDetails(Integer adminId,
			LocalDate fromDate, LocalDate toDate,
			String status, Integer tourId, Integer categoryId,
			BigDecimal minAmount, BigDecimal maxAmount,
			String searchText) {
		requireAdmin(adminId);
		validateRange(fromDate, toDate);
		check(minAmount == null || maxAmount == null
				|| minAmount.compareTo(maxAmount) <= 0,
				"Khoảng tiền không hợp lệ: giá trị nhỏ nhất "
				+ "phải không lớn hơn giá trị lớn nhất.");
		StringBuilder jpql = new StringBuilder(
				"SELECT COUNT(b) FROM Booking b "
				+ "LEFT JOIN Departure d ON b.departureId=d.departureId "
				+ "LEFT JOIN Tour t ON d.tourId=t.tourId "
				+ "WHERE b.createdAt >= :from "
				+ "AND b.createdAt < :toExclusive");
	 if (status != null && !status.isBlank()) jpql.append(
				" AND b.status=:status");
	 if (tourId != null) jpql.append(" AND d.tourId=:tourId");
	 if (categoryId != null) jpql.append(" AND t.categoryId=:categoryId");
	 if (minAmount != null) jpql.append(" AND b.totalAmount>=:minAmount");
	 if (maxAmount != null) jpql.append(" AND b.totalAmount<=:maxAmount");
	 if (searchText != null && !searchText.trim().isEmpty()) jpql.append(
				" AND LOWER(b.contactName) LIKE :search");
	 jakarta.persistence.TypedQuery<Long> query =
				em.createQuery(jpql.toString(), Long.class)
					.setParameter("from", fromDate.atStartOfDay())
					.setParameter("toExclusive",
							toDate.plusDays(1).atStartOfDay());
	 if (status != null && !status.isBlank())
			query.setParameter("status", status);
	 if (tourId != null) query.setParameter("tourId", tourId);
	 if (categoryId != null) query.setParameter("categoryId", categoryId);
	 if (minAmount != null) query.setParameter("minAmount", minAmount);
	 if (maxAmount != null) query.setParameter("maxAmount", maxAmount);
	 if (searchText != null && !searchText.trim().isEmpty())
			query.setParameter("search",
					"%" + searchText.trim().toLowerCase(
							java.util.Locale.ROOT) + "%");
	 Long count = query.getSingleResult();
	 return count == null ? 0 : count;
	}

	@Override
	public List<ReportView.PendingAdminRow> findPendingAdmin(
			Integer adminId) {
		requireAdmin(adminId);
		List<Booking> bookings = em.createQuery(
				"SELECT b FROM Booking b "
				+ "WHERE b.status = :pending "
				+ "ORDER BY b.priority ASC, "
				+ "CASE WHEN b.resentAt IS NOT NULL THEN 0 ELSE 1 END ASC, "
				+ "b.createdAt ASC, b.bookingId ASC",
				Booking.class)
				.setParameter("pending", IConstants.BOOKING_PENDING)
				.getResultList();
		List<ReportView.PendingAdminRow> rows = new ArrayList<>();
		LocalDateTime now = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		for (Booking booking : bookings) {
			Departure departure = booking.getDepartureId() == null
					? null : em.find(Departure.class,
							booking.getDepartureId());
			Tour tour = departure == null || departure.getTourId() == null
					? null : em.find(Tour.class, departure.getTourId());
			LocalDateTime waitingFrom = booking.getResentAt() == null
					? booking.getCreatedAt()
					: booking.getResentAt();
			long waiting = waitingFrom == null ? 0
					: java.time.Duration.between(waitingFrom, now)
							.toMinutes();
			rows.add(new ReportView.PendingAdminRow(
					booking,
					tour == null ? "-" : tour.getTourName(),
					calculatePaidNet(booking.getBookingId()),
					Math.max(0, waiting),
					booking.getResentAt() != null));
	 }
	 return rows;
	}

	private void requireAdmin(Integer adminId) {
		UserAccount user = adminId == null ? null
				: em.find(UserAccount.class, adminId);
		check(user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus())
				&& IConstants.ROLE_ADMIN.equals(user.getRoleName()),
				"Bạn không có quyền xem báo cáo này.");
	}

	private BigDecimal calculateFillRate(LocalDateTime from,
			LocalDateTime toExclusive) {
		try {
			@SuppressWarnings("unchecked")
			List<Object[]> rows = em.createNativeQuery(
					"SELECT COALESCE(SUM(soldCount),0), "
					+ "COALESCE(SUM(soldCount + freeCount),0) "
					+ "FROM vwDepartureSeat")
					.getResultList();
			if (rows.isEmpty()) return BigDecimal.ZERO;
			BigDecimal sold = number(rows.get(0)[0]);
			BigDecimal seat = number(rows.get(0)[1]);
			if (seat.signum() == 0) return BigDecimal.ZERO;
			return sold.multiply(BigDecimal.valueOf(100))
					.divide(seat, 2, RoundingMode.HALF_UP);
	 } catch (RuntimeException e) {
			return BigDecimal.ZERO;
	 }
	}

	private List<ReportView.AmountRow> findTopNearFull() {
		try {
			@SuppressWarnings("unchecked")
			List<Object[]> rows = em.createNativeQuery(
					"SELECT TOP 5 s.departureId, "
					+ "CASE WHEN (s.soldCount+s.freeCount)=0 THEN 0 "
					+ "ELSE (100.0*s.soldCount)/(s.soldCount+s.freeCount) END "
					+ "FROM vwDepartureSeat s "
					+ "ORDER BY "
					+ "(CASE WHEN (s.soldCount+s.freeCount)=0 THEN 0 "
					+ "ELSE (100.0*s.soldCount)/(s.soldCount+s.freeCount) END) DESC")
					.getResultList();
			List<ReportView.AmountRow> result = new ArrayList<>();
			for (Object[] row : rows) {
				result.add(new ReportView.AmountRow(
						"Chuyến #" + row[0],
						String.valueOf(row[0]),
						number(row[1]),
						number(row[1]), BigDecimal.ZERO));
		 }
			return result;
	 } catch (RuntimeException e) {
			return new ArrayList<>();
	 }
	}

	private Tour findTourForBooking(Booking booking) {
		if (booking == null || booking.getDepartureId() == null) {
			return null;
	 }
	 Departure departure = em.find(
				Departure.class, booking.getDepartureId());
	 return departure == null || departure.getTourId() == null
				? null : em.find(Tour.class, departure.getTourId());
	}

	private BigDecimal calculatePaidNet(Integer bookingId) {
		BigDecimal paid = sumCash(bookingId,
				IConstants.CASH_IN, IConstants.ENTRY_BOOKING,
				IConstants.CASH_STATUS_PAID);
		BigDecimal refunded = sumCash(bookingId,
				IConstants.CASH_OUT, IConstants.ENTRY_REFUND,
				IConstants.CASH_STATUS_PAID);
		return paid.subtract(refunded).max(BigDecimal.ZERO)
				.setScale(0, RoundingMode.HALF_UP);
	}

	private BigDecimal sumCash(Integer bookingId, String direction,
			String entryType, String status) {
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

	private List<Booking> queryBookingDetails(
			LocalDate fromDate, LocalDate toDate,
			String status, Integer tourId, Integer categoryId,
			BigDecimal minAmount, BigDecimal maxAmount,
			String searchText, String sortField, boolean ascending,
			int first, int pageSize) {
		String orderField = "b.createdAt";
		if ("bookingId".equals(sortField)) orderField = "b.bookingId";
		else if ("totalAmount".equals(sortField)) orderField = "b.totalAmount";
		else if ("status".equals(sortField)) orderField = "b.status";
		StringBuilder jpql = new StringBuilder(
				"SELECT b FROM Booking b "
				+ "LEFT JOIN Departure d ON b.departureId=d.departureId "
				+ "LEFT JOIN Tour t ON d.tourId=t.tourId "
				+ "WHERE b.createdAt >= :from "
				+ "AND b.createdAt < :toExclusive");
	 if (status != null && !status.isBlank())
			jpql.append(" AND b.status=:status");
	 if (tourId != null) jpql.append(" AND d.tourId=:tourId");
	 if (categoryId != null) jpql.append(" AND t.categoryId=:categoryId");
	 if (minAmount != null) jpql.append(" AND b.totalAmount>=:minAmount");
	 if (maxAmount != null) jpql.append(" AND b.totalAmount<=:maxAmount");
	 if (searchText != null && !searchText.trim().isEmpty())
			jpql.append(" AND LOWER(b.contactName) LIKE :search");
	 jpql.append(" ORDER BY ").append(orderField)
				.append(ascending ? " ASC" : " DESC");
	 jakarta.persistence.TypedQuery<Booking> query =
				em.createQuery(jpql.toString(), Booking.class)
					.setParameter("from", fromDate.atStartOfDay())
					.setParameter("toExclusive",
							toDate.plusDays(1).atStartOfDay())
					.setFirstResult(Math.max(0, first))
					.setMaxResults(Math.max(1, pageSize));
	 if (status != null && !status.isBlank())
			query.setParameter("status", status);
	 if (tourId != null) query.setParameter("tourId", tourId);
	 if (categoryId != null) query.setParameter("categoryId", categoryId);
	 if (minAmount != null) query.setParameter("minAmount", minAmount);
	 if (maxAmount != null) query.setParameter("maxAmount", maxAmount);
	 if (searchText != null && !searchText.trim().isEmpty())
			query.setParameter("search",
					"%" + searchText.trim().toLowerCase(
							java.util.Locale.ROOT) + "%");
	 return query.getResultList();
	}

	@Override
	public List<ReportView.TourReportRow> findTourReport(
			Integer adminId, LocalDate fromDate, LocalDate toDate) {
		requireAdmin(adminId);
		validateRange(fromDate, toDate);
		List<Tour> tours = em.createQuery(
				"SELECT t FROM Tour t ORDER BY t.tourName",
				Tour.class).getResultList();
		List<ReportView.TourReportRow> rows = new ArrayList<>();
		for (Tour tour : tours) {
			List<Departure> departures = em.createQuery(
					"SELECT d FROM Departure d "
					+ "WHERE d.tourId = :tourId "
					+ "AND d.endAt >= :from "
					+ "AND d.endAt < :toExclusive",
					Departure.class)
					.setParameter("tourId", tour.getTourId())
					.setParameter("from", fromDate.atStartOfDay())
					.setParameter("toExclusive",
							toDate.plusDays(1).atStartOfDay())
					.getResultList();
			if (departures.isEmpty()) continue;
			long bookingCount = 0;
			long passengerCount = 0;
			long cancelledCount = 0;
			BigDecimal revenue = BigDecimal.ZERO;
			BigDecimal ratingSum = BigDecimal.ZERO;
			long ratingCount = 0;
			for (Departure departure : departures) {
				List<Booking> bookings = em.createQuery(
						"SELECT b FROM Booking b "
						+ "WHERE b.departureId = :departureId",
						Booking.class)
						.setParameter("departureId",
								departure.getDepartureId())
						.getResultList();
				for (Booking booking : bookings) {
					if (booking.getCreatedAt() != null
							&& (booking.getCreatedAt().toLocalDate()
									.isBefore(fromDate)
								|| booking.getCreatedAt().toLocalDate()
									.isAfter(toDate))) continue;
					bookingCount++;
					passengerCount +=
							(booking.getAdultCount() == null ? 0
									: booking.getAdultCount())
							+ (booking.getChildCount() == null ? 0
									: booking.getChildCount());
					if (IConstants.BOOKING_CANCELLED.equals(
							booking.getStatus())) cancelledCount++;
					revenue = revenue.add(calculatePaidNet(
							booking.getBookingId()));
					TourReview review = em.find(
							TourReview.class, booking.getBookingId());
					if (review != null
							&& IConstants.REVIEW_VISIBLE.equals(
									review.getStatus())
							&& review.getGuideRating() != null) {
						ratingSum = ratingSum.add(BigDecimal.valueOf(
								review.getGuideRating()));
						ratingCount++;
				 }
				}
			}
			BigDecimal cancellationRate = bookingCount == 0
					? BigDecimal.ZERO
					: BigDecimal.valueOf(cancelledCount)
							.multiply(BigDecimal.valueOf(100))
							.divide(BigDecimal.valueOf(bookingCount),
									2, RoundingMode.HALF_UP);
			BigDecimal averageRating = ratingCount == 0
					? BigDecimal.ZERO
					: ratingSum.divide(BigDecimal.valueOf(ratingCount),
							1, RoundingMode.HALF_UP);
			rows.add(new ReportView.TourReportRow(
					tour.getTourId(), tour.getTourName(),
					tour.getTourType(),
					departures.size(), bookingCount,
					passengerCount, revenue,
					cancellationRate, averageRating));
	 }
	 return rows;
	}

	@Override
	public List<ReportView.GuideReportRow> findGuideReport(
			Integer adminId, LocalDate fromDate, LocalDate toDate) {
		requireAdmin(adminId);
		validateRange(fromDate, toDate);
		List<TripAssignment> assignments = em.createQuery(
				"SELECT a FROM TripAssignment a "
				+ "WHERE a.duty = :duty",
				TripAssignment.class)
				.setParameter("duty", IConstants.DUTY_GUIDE)
				.getResultList();
		java.util.Map<Integer, List<TripAssignment>> byGuide =
				new java.util.LinkedHashMap<>();
		for (TripAssignment assignment : assignments) {
			Departure departure = em.find(
					Departure.class, assignment.getDepartureId());
			if (departure == null
					|| departure.getEndAt() == null
					|| departure.getEndAt().toLocalDate()
							.isBefore(fromDate)
					|| departure.getEndAt().toLocalDate()
							.isAfter(toDate)) continue;
			byGuide.computeIfAbsent(assignment.getUserId(),
					key -> new ArrayList<>()).add(assignment);
	 }
	 if (byGuide.isEmpty()) {
			return new ArrayList<>();
	 }
	 List<ReportView.GuideReportRow> result = new ArrayList<>();
	 for (java.util.Map.Entry<Integer, List<TripAssignment>> entry
				: byGuide.entrySet()) {
			UserAccount user = em.find(
					UserAccount.class, entry.getKey());
			BigDecimal revenue = BigDecimal.ZERO;
			long passengerCount = 0;
			long delayCount = 0;
			BigDecimal ratingSum = BigDecimal.ZERO;
			long ratingCount = 0;
			for (TripAssignment assignment : entry.getValue()) {
				Integer departureId = assignment.getDepartureId();
				List<TripAssignment> guideCount =
						em.createQuery(
								"SELECT a FROM TripAssignment a "
								+ "WHERE a.departureId = :departureId "
								+ "AND a.duty = :duty",
								TripAssignment.class)
								.setParameter("departureId", departureId)
								.setParameter("duty", IConstants.DUTY_GUIDE)
								.getResultList();
				BigDecimal departureRevenue = departureRevenue(
						departureId);
				revenue = revenue.add(departureRevenue.divide(
						BigDecimal.valueOf(
								Math.max(1, guideCount.size())),
						0, RoundingMode.HALF_UP));
				List<Booking> bookings = em.createQuery(
						"SELECT b FROM Booking b "
						+ "WHERE b.departureId = :departureId",
						Booking.class)
						.setParameter("departureId", departureId)
						.getResultList();
				for (Booking booking : bookings) {
					passengerCount +=
							(booking.getAdultCount() == null ? 0
									: booking.getAdultCount())
							+ (booking.getChildCount() == null ? 0
									: booking.getChildCount());
					TourReview review = em.find(
							TourReview.class, booking.getBookingId());
					if (review != null
							&& entry.getKey().equals(review.getGuideId())
							&& IConstants.REVIEW_VISIBLE.equals(
									review.getStatus())
							&& review.getGuideRating() != null) {
						ratingSum = ratingSum.add(BigDecimal.valueOf(
								review.getGuideRating()));
						ratingCount++;
				 }
				}
				delayCount += countDelayStops(departureId);
			}
			BigDecimal commissionPaid = sumCommissionPaid(
					entry.getKey());
			BigDecimal averageRating = ratingCount == 0
					? BigDecimal.ZERO
					: ratingSum.divide(BigDecimal.valueOf(ratingCount),
							1, RoundingMode.HALF_UP);
			result.add(new ReportView.GuideReportRow(
					entry.getKey(),
					user == null ? "#" + entry.getKey()
							: user.getFullName(),
					entry.getValue().size(),
					passengerCount, revenue,
					commissionPaid, averageRating, delayCount));
	 }
	 result.sort((a,b) -> b.getRevenue().compareTo(a.getRevenue()));
	 return result;
	}

	@Override
	public List<ReportView.CategoryReportRow> findCategoryReport(
			Integer adminId, LocalDate fromDate, LocalDate toDate) {
		requireAdmin(adminId);
		validateRange(fromDate, toDate);
		List<DmCategory> categories = em.createQuery(
				"SELECT c FROM DmCategory c "
				+ "WHERE c.isHidden = FALSE "
				+ "ORDER BY c.categoryName",
				DmCategory.class).getResultList();
		List<ReportView.CategoryReportRow> rows = new ArrayList<>();
		BigDecimal grand = BigDecimal.ZERO;
		for (DmCategory category : categories) {
			List<Booking> bookings = em.createQuery(
					"SELECT b FROM Booking b "
					+ "LEFT JOIN Departure d ON b.departureId=d.departureId "
					+ "LEFT JOIN Tour t ON d.tourId=t.tourId "
					+ "WHERE t.categoryId = :categoryId "
					+ "AND b.createdAt >= :from "
					+ "AND b.createdAt < :toExclusive",
					Booking.class)
					.setParameter("categoryId",
							category.getCategoryId())
					.setParameter("from", fromDate.atStartOfDay())
					.setParameter("toExclusive",
							toDate.plusDays(1).atStartOfDay())
					.getResultList();
			BigDecimal revenue = BigDecimal.ZERO;
			for (Booking booking : bookings) {
				revenue = revenue.add(calculatePaidNet(
						booking.getBookingId()));
		 }
		 grand = grand.add(revenue);
		 rows.add(new ReportView.CategoryReportRow(
					category.getCategoryId(),
					category.getCategoryName(),
					bookings.size(), revenue, BigDecimal.ZERO));
	 }
	 List<ReportView.CategoryReportRow> withShare =
				new ArrayList<>();
	 for (ReportView.CategoryReportRow row : rows) {
			BigDecimal share = grand.signum() == 0
					? BigDecimal.ZERO
					: row.getRevenue().multiply(BigDecimal.valueOf(100))
							.divide(grand, 2, RoundingMode.HALF_UP);
			withShare.add(new ReportView.CategoryReportRow(
					row.getCategoryId(), row.getCategoryName(),
					row.getBookingCount(), row.getRevenue(), share));
	 }
	 return withShare;
	}

	@Override
	public List<ReportView.DelayReportRow> findDelayReport(
			Integer adminId, LocalDate fromDate, LocalDate toDate) {
		requireAdmin(adminId);
		validateRange(fromDate, toDate);
		List<ReportView.DelayReportRow> result = new ArrayList<>();
		try {
			@SuppressWarnings("unchecked")
			List<Object[]> rows = em.createNativeQuery(
					"SELECT departureId, checkinCount, delayCount, "
					+ "maxDelayMinutes, delayRate "
					+ "FROM vwDelayReport "
					+ "WHERE CONVERT(date, departureEndAt) "
					+ "BETWEEN ? AND ?")
					.setParameter(1, java.sql.Date.valueOf(fromDate))
					.setParameter(2, java.sql.Date.valueOf(toDate))
					.getResultList();
			for (Object[] row : rows) {
				Integer departureId = row[0] == null ? null
						: ((Number) row[0]).intValue();
				Departure departure = departureId == null ? null
						: em.find(Departure.class, departureId);
				String tourName = "-";
				if (departure != null
						&& departure.getTourId() != null) {
					Tour tour = em.find(Tour.class,
							departure.getTourId());
					tourName = tour == null ? "-" : tour.getTourName();
			 }
				long checkins = row[1] == null ? 0
						: ((Number) row[1]).longValue();
				long delays = row[2] == null ? 0
						: ((Number) row[2]).longValue();
				BigDecimal maxDelay = number(row[3]);
				BigDecimal rate = number(row[4]);
				result.add(new ReportView.DelayReportRow(
						departureId, tourName, checkins, delays,
						maxDelay, rate));
		 }
		} catch (RuntimeException e) {
			List<Departure> departures = em.createQuery(
					"SELECT d FROM Departure d "
					+ "WHERE d.endAt >= :from "
					+ "AND d.endAt < :toExclusive",
					Departure.class)
					.setParameter("from", fromDate.atStartOfDay())
					.setParameter("toExclusive",
							toDate.plusDays(1).atStartOfDay())
					.getResultList();
			for (Departure departure : departures) {
				List<StopCheckin> checkins = em.createQuery(
						"SELECT s FROM StopCheckin s "
						+ "WHERE s.departureId = :departureId",
						StopCheckin.class)
						.setParameter("departureId",
								departure.getDepartureId())
						.getResultList();
				long delayed = checkins.stream()
						.filter(s -> s.getDelayMinutes() != null
								&& s.getDelayMinutes() > 10)
						.count();
				if (delayed == 0) continue;
				int max = checkins.stream()
						.map(s -> s.getDelayMinutes() == null
								? 0 : s.getDelayMinutes())
						.max(Integer::compareTo).orElse(0);
				Tour tour = departure.getTourId() == null ? null
						: em.find(Tour.class, departure.getTourId());
				BigDecimal rate = checkins.isEmpty()
						? BigDecimal.ZERO
						: BigDecimal.valueOf(delayed)
								.multiply(BigDecimal.valueOf(100))
								.divide(BigDecimal.valueOf(checkins.size()),
										2, RoundingMode.HALF_UP);
				result.add(new ReportView.DelayReportRow(
						departure.getDepartureId(),
						tour == null ? "-" : tour.getTourName(),
						checkins.size(), delayed,
						BigDecimal.valueOf(max), rate));
		 }
		}
		return result;
	}

	private BigDecimal departureRevenue(Integer departureId) {
		BigDecimal revenue = BigDecimal.ZERO;
		List<Booking> bookings = em.createQuery(
				"SELECT b FROM Booking b "
				+ "WHERE b.departureId = :departureId",
				Booking.class)
				.setParameter("departureId", departureId)
				.getResultList();
		for (Booking booking : bookings) {
			revenue = revenue.add(calculatePaidNet(
					booking.getBookingId()));
	 }
	 return revenue.setScale(0, RoundingMode.HALF_UP);
	}

	private long countDelayStops(Integer departureId) {
		Long count = em.createQuery(
				"SELECT COUNT(s) FROM StopCheckin s "
				+ "WHERE s.departureId = :departureId "
				+ "AND s.delayMinutes > 10",
				Long.class)
				.setParameter("departureId", departureId)
				.getSingleResult();
		return count == null ? 0 : count;
	}

	private BigDecimal sumCommissionPaid(Integer guideId) {
		List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.payeeId = :guideId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status",
				CashEntry.class)
				.setParameter("guideId", guideId)
				.setParameter("direction", IConstants.CASH_OUT)
				.setParameter("entryType", IConstants.ENTRY_COMMISSION)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.getResultList();
	 BigDecimal sum = BigDecimal.ZERO;
	 for (CashEntry entry : entries) {
			if (entry.getAmount() != null) sum = sum.add(entry.getAmount());
	 }
	 return sum.setScale(0, RoundingMode.HALF_UP);
	}

	@Override
	public ReportView.CreatorRevenueReport revenueByCreator(
			Integer creatorUserId, LocalDate fromDate,
			LocalDate toDate, Integer tourId) {
		requireTourCreator(creatorUserId);
		validateRange(fromDate, toDate);

		List<Tour> ownTours = em.createQuery(
				"SELECT t FROM Tour t "
				+ "WHERE t.creatorId = :creatorId "
				+ "ORDER BY t.tourName",
				Tour.class)
				.setParameter("creatorId", creatorUserId)
				.getResultList();
		check(tourId == null
				|| ownTours.stream().anyMatch(
						tour -> tourId.equals(tour.getTourId())),
				"Bạn không có quyền xem tour này.");

		List<ReportView.CreatorTourRow> tourRows = new ArrayList<>();
		List<ReportView.CreatorDepartureRow> departureRows =
				new ArrayList<>();
		BigDecimal totalRevenue = BigDecimal.ZERO;
		long totalBookingCount = 0;
		long totalPassengerCount = 0;
		long cancelledCount = 0;
		for (Tour tour : ownTours) {
			if (tourId != null
					&& !tourId.equals(tour.getTourId())) continue;
			List<Departure> departures = em.createQuery(
					"SELECT d FROM Departure d "
					+ "WHERE d.tourId = :tourId "
					+ "AND d.endAt >= :from "
					+ "AND d.endAt < :toExclusive",
					Departure.class)
					.setParameter("tourId", tour.getTourId())
					.setParameter("from", fromDate.atStartOfDay())
					.setParameter("toExclusive",
							toDate.plusDays(1).atStartOfDay())
					.getResultList();
			if (departures.isEmpty()) continue;

			BigDecimal tourRevenue = BigDecimal.ZERO;
			long tourBookingCount = 0;
			long tourPassengerCount = 0;
			long tourCancelledCount = 0;
			BigDecimal ratingSum = BigDecimal.ZERO;
			long ratingCount = 0;
			for (Departure departure : departures) {
				List<Booking> bookings = em.createQuery(
						"SELECT b FROM Booking b "
						+ "WHERE b.departureId = :departureId "
						+ "AND b.createdAt >= :from "
						+ "AND b.createdAt < :toExclusive",
						Booking.class)
						.setParameter("departureId",
								departure.getDepartureId())
						.setParameter("from", fromDate.atStartOfDay())
						.setParameter("toExclusive",
								toDate.plusDays(1).atStartOfDay())
						.getResultList();
				BigDecimal departureRevenue = BigDecimal.ZERO;
				long departureBookingCount = 0;
				long departurePassengerCount = 0;
				for (Booking booking : bookings) {
					departureBookingCount++;
					tourBookingCount++;
					totalBookingCount++;
					long passengers =
							(booking.getAdultCount() == null ? 0
									: booking.getAdultCount())
							+ (booking.getChildCount() == null ? 0
									: booking.getChildCount());
					departurePassengerCount += passengers;
					tourPassengerCount += passengers;
					totalPassengerCount += passengers;
					if (IConstants.BOOKING_CANCELLED.equals(
							booking.getStatus())) {
						tourCancelledCount++;
						cancelledCount++;
				 }
				 BigDecimal net = calculatePaidNet(
							booking.getBookingId());
					departureRevenue = departureRevenue.add(net);
					tourRevenue = tourRevenue.add(net);
					totalRevenue = totalRevenue.add(net);
					TourReview review = em.find(
							TourReview.class, booking.getBookingId());
					if (review != null
							&& IConstants.REVIEW_VISIBLE.equals(
									review.getStatus())
							&& review.getGuideRating() != null) {
						ratingSum = ratingSum.add(BigDecimal.valueOf(
								review.getGuideRating()));
						ratingCount++;
				 }
				}
				if (tourId != null) {
					departureRows.add(
							new ReportView.CreatorDepartureRow(
									departure.getDepartureId(),
									departure.getStartAt(),
									departure.getEndAt(),
									departureBookingCount,
									departurePassengerCount,
									departureRevenue));
			 }
			}
			BigDecimal averageRating = ratingCount == 0
					? BigDecimal.ZERO
					: ratingSum.divide(BigDecimal.valueOf(ratingCount),
							1, RoundingMode.HALF_UP);
			tourRows.add(new ReportView.CreatorTourRow(
					tour.getTourId(), tour.getTourName(),
					departures.size(), tourBookingCount,
					tourPassengerCount, tourRevenue,
					averageRating));
	 }

		List<ReportView.AmountRow> periodRows =
				revenuePeriodRows(fromDate.atStartOfDay(),
						toDate.plusDays(1).atStartOfDay(),
						tourId, null, "MONTH");
		BigDecimal previousRevenue = comparePreviousRevenue(
				fromDate, toDate, tourId, null);
		BigDecimal percent = percentChange(
				totalRevenue, previousRevenue);
		BigDecimal cancellationRate = totalBookingCount == 0
				? BigDecimal.ZERO
				: BigDecimal.valueOf(cancelledCount)
						.multiply(BigDecimal.valueOf(100))
						.divide(BigDecimal.valueOf(totalBookingCount),
								2, RoundingMode.HALF_UP);
		return new ReportView.CreatorRevenueReport(
				totalRevenue, totalBookingCount,
				totalPassengerCount, cancellationRate,
				previousRevenue, percent,
				periodRows, tourRows, departureRows);
	}

	private void requireTourCreator(Integer creatorUserId) {
		UserAccount user = creatorUserId == null ? null
				: em.find(UserAccount.class, creatorUserId);
		check(user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus())
				&& IConstants.ROLE_TOUR_CREATOR.equals(user.getRoleName()),
				"Bạn không có quyền xem báo cáo này.");
	}
}
