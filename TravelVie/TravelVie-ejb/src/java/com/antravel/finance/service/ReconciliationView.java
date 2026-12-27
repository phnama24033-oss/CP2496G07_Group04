package com.antravel.finance.service;

import com.antravel.entity.CashEntry;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ReconciliationView {

	private ReconciliationView() {}

	public static final class StatementLine implements Serializable {
		private static final long serialVersionUID = 1L;
		private final int lineNumber;
		private final String referenceCode;
		private final BigDecimal amount;
		private final LocalDate date;
		private final String error;

		public StatementLine(int lineNumber, String referenceCode,
				BigDecimal amount, LocalDate date, String error) {
			this.lineNumber = lineNumber;
			this.referenceCode = referenceCode;
			this.amount = amount;
			this.date = date;
			this.error = error;
		}

		public int getLineNumber() { return lineNumber; }
		public String getReferenceCode() { return referenceCode; }
		public BigDecimal getAmount() { return amount; }
		public LocalDate getDate() { return date; }
		public String getError() { return error; }
	}

	public static final class MatchedLine implements Serializable {
		private static final long serialVersionUID = 1L;
		private final StatementLine statementLine;
		private final CashEntry cashEntry;
		private final BigDecimal systemAmount;
		private final BigDecimal difference;
		private final String groupName;

		public MatchedLine(StatementLine statementLine, CashEntry cashEntry,
				BigDecimal systemAmount, String groupName) {
			this.statementLine = statementLine;
			this.cashEntry = cashEntry;
			this.systemAmount = systemAmount;
			this.difference = statementLine.getAmount() == null
					|| systemAmount == null ? BigDecimal.ZERO
					: statementLine.getAmount().subtract(systemAmount);
			this.groupName = groupName;
		}

		public StatementLine getStatementLine() { return statementLine; }
		public CashEntry getCashEntry() { return cashEntry; }
		public BigDecimal getSystemAmount() { return systemAmount; }
		public BigDecimal getDifference() { return difference; }
		public String getGroupName() { return groupName; }
	}

	public static final class ReconciliationResult implements Serializable {
		private static final long serialVersionUID = 1L;
		private final List<MatchedLine> matched;
		private final List<MatchedLine> amountMismatch;
		private final List<StatementLine> missingInSystem;
		private final List<CashEntry> missingInStatement;
		private final List<StatementLine> previewLines;

		public ReconciliationResult(List<MatchedLine> matched,
				List<MatchedLine> amountMismatch,
				List<StatementLine> missingInSystem,
				List<CashEntry> missingInStatement,
				List<StatementLine> previewLines) {
			this.matched = Collections.unmodifiableList(
					new ArrayList<>(matched));
			this.amountMismatch = Collections.unmodifiableList(
					new ArrayList<>(amountMismatch));
			this.missingInSystem = Collections.unmodifiableList(
					new ArrayList<>(missingInSystem));
			this.missingInStatement = Collections.unmodifiableList(
					new ArrayList<>(missingInStatement));
			this.previewLines = Collections.unmodifiableList(
					new ArrayList<>(previewLines));
		}

		public List<MatchedLine> getMatched() { return matched; }
		public List<MatchedLine> getAmountMismatch() { return amountMismatch; }
		public List<StatementLine> getMissingInSystem() {
			return missingInSystem;
		}
		public List<CashEntry> getMissingInStatement() {
			return missingInStatement;
		}
		public List<StatementLine> getPreviewLines() { return previewLines; }

		public BigDecimal matchedTotal() {
			return sumStatement(matched);
		}

		public BigDecimal mismatchTotal() {
			return sumStatement(amountMismatch);
		}

		public BigDecimal missingSystemTotal() {
			BigDecimal sum = BigDecimal.ZERO;
			for (StatementLine line : missingInSystem) {
				if (line.getAmount() != null) {
					sum = sum.add(line.getAmount());
				}
			}
			return sum;
		}

		public BigDecimal missingStatementTotal() {
			BigDecimal sum = BigDecimal.ZERO;
			for (CashEntry entry : missingInStatement) {
				if (entry.getAmount() != null) {
					sum = sum.add(entry.getAmount());
				}
			}
			return sum;
		}

		private BigDecimal sumStatement(List<MatchedLine> lines) {
			BigDecimal sum = BigDecimal.ZERO;
			for (MatchedLine line : lines) {
				if (line.getStatementLine().getAmount() != null) {
					sum = sum.add(line.getStatementLine().getAmount());
				}
			}
			return sum;
		}
	}
}
