package com.antravel.finance.service;

import java.util.List;

import jakarta.ejb.Local;

@Local
public interface ReconciliationService {

	ReconciliationView.ReconciliationResult parseStatement(
			Integer accountantId, byte[] csvBytes, String fileName);

	ReconciliationView.ReconciliationResult match(
			Integer accountantId, List<ReconciliationView.StatementLine> lines,
			java.time.LocalDate fromDate, java.time.LocalDate toDate);

	int confirmMatched(Integer accountantId,
			List<Integer> cashEntryIds);

	int reconcileCashEntries(Integer accountantId,
			List<Integer> entryIds);

	List<com.antravel.entity.CashEntry> findUnreconciledCash(
			Integer accountantId);

	int confirmEntry(Integer accountantId, Integer entryId,
			String note);

	com.antravel.entity.CashEntry reportMistake(
			Integer accountantId, Integer entryId, String reason);
}
