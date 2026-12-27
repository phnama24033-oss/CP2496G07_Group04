package com.antravel.finance.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import jakarta.ejb.Local;

@Local
public interface FinanceQueryService {

	List<FinancePaymentView.BookingPaymentRow> findBookingPayments(
			Integer userId, String bookingStatus, String paymentStatus,
			String reconciliationStatus, LocalDate fromDate, LocalDate toDate,
			Integer tourId, String searchText, int first, int pageSize,
			String sortField, boolean ascending);

	long countBookingPayments(Integer userId, String bookingStatus,
			String paymentStatus, String reconciliationStatus,
			LocalDate fromDate, LocalDate toDate, Integer tourId,
			String searchText);

	FinancePaymentView.PaymentTotals findBookingPaymentTotals(
			Integer userId, String bookingStatus, String paymentStatus,
			String reconciliationStatus, LocalDate fromDate, LocalDate toDate,
			Integer tourId, String searchText);

	Map<String, Long> countBookingPaymentChips(Integer userId);

	FinancePaymentView.BookingPaymentDetail getBookingPaymentDetail(
			Integer bookingId, Integer userId);

	byte[] exportBookingPayments(Integer userId, String bookingStatus,
			String paymentStatus, String reconciliationStatus,
			LocalDate fromDate, LocalDate toDate, Integer tourId,
			String searchText);

	Map<Integer, String> findTourOptions(Integer userId);
}
