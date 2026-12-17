package com.antravel.booking.service;

import jakarta.ejb.Local;
import java.math.BigDecimal;

@Local
public interface DepartureCancellationWorker {

	DepartureOutcomeResult cancelBooking(Integer bookingId,
			Integer departureId, Integer actorId, String reason);

	enum DepartureOutcome {
		CANCELLED,
		SKIPPED,
		ERROR
	}

	final class DepartureOutcomeResult implements java.io.Serializable {
		private static final long serialVersionUID = 1L;
		private final DepartureOutcome outcome;
		private final BigDecimal refundAmount;
		private final String errorReason;

		public DepartureOutcomeResult(DepartureOutcome outcome,
				BigDecimal refundAmount, String errorReason) {
			this.outcome = outcome;
			this.refundAmount = refundAmount == null
					? BigDecimal.ZERO : refundAmount;
			this.errorReason = errorReason;
		}

		public DepartureOutcome getOutcome() { return outcome; }
		public BigDecimal getRefundAmount() { return refundAmount; }
		public String getErrorReason() { return errorReason; }
	}
}
