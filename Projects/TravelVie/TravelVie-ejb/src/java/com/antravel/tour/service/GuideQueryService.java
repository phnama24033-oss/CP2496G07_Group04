package com.antravel.tour.service;

import jakarta.ejb.Local;
import java.time.LocalDate;
import java.util.List;

@Local
public interface GuideQueryService {

	List<GuideQueryView.CommissionRow> findMyCommissions(
			Integer guideId, LocalDate month,
			String status);

	GuideQueryView.CommissionSummary getMyCommissionSummary(
			Integer guideId, LocalDate month,
			String status);

	List<GuideQueryView.MonthCommission> findMonthlyCommissionChart(
			Integer guideId);

	List<GuideQueryView.HistoryRow> findMyHistory(
			Integer guideId, LocalDate fromDate,
			LocalDate toDate, String tourName);

	GuideQueryView.HistoryDetail getHistoryDetail(
			Integer guideId, Integer departureId);
}
