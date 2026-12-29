package com.antravel.finance.service;

import com.antravel.entity.Departure;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

public final class CommissionView {
	private CommissionView() {}

	public static final class GuideCommission implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Integer guideId;
		private final String guideName;
		private final BigDecimal suggestedAmount;
		private final BigDecimal savedAmount;

		public GuideCommission(Integer guideId, String guideName,
				BigDecimal suggestedAmount, BigDecimal savedAmount) {
			this.guideId = guideId;
			this.guideName = guideName;
			this.suggestedAmount = suggestedAmount;
			this.savedAmount = savedAmount;
	 }
		public Integer getGuideId() { return guideId; }
		public String getGuideName() { return guideName; }
		public BigDecimal getSuggestedAmount() { return suggestedAmount; }
		public BigDecimal getSavedAmount() { return savedAmount; }
	}

	public static final class CommissionSuggestion implements Serializable {
		private static final long serialVersionUID = 1L;
		private final BigDecimal revenue;
		private final BigDecimal rate;
		private final List<GuideCommission> guides;

		public CommissionSuggestion(BigDecimal revenue, BigDecimal rate,
				List<GuideCommission> guides) {
			this.revenue = revenue;
			this.rate = rate;
			this.guides = List.copyOf(guides);
	 }
		public BigDecimal getRevenue() { return revenue; }
		public BigDecimal getRate() { return rate; }
		public List<GuideCommission> getGuides() { return guides; }
	}

	public static final class GuideCommissionResult implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Integer guideId;
		private final String guideName;
		private final BigDecimal amount;

		public GuideCommissionResult(Integer guideId, String guideName,
				BigDecimal amount) {
			this.guideId = guideId;
			this.guideName = guideName;
			this.amount = amount;
	 }
		public Integer getGuideId() { return guideId; }
		public String getGuideName() { return guideName; }
		public BigDecimal getAmount() { return amount; }
	}

	public static final class DepartureCommissionRow implements Serializable {
		private static final long serialVersionUID = 1L;
		private final Departure departure;
		private final String tourName;
		private final BigDecimal revenue;
		private final List<GuideCommissionResult> guides;
		private final String status;

		public DepartureCommissionRow(Departure departure, String tourName,
				BigDecimal revenue, List<GuideCommissionResult> guides,
				String status) {
			this.departure = departure;
			this.tourName = tourName;
			this.revenue = revenue;
			this.guides = List.copyOf(guides);
			this.status = status;
	 }
		public Departure getDeparture() { return departure; }
		public String getTourName() { return tourName; }
		public BigDecimal getRevenue() { return revenue; }
		public List<GuideCommissionResult> getGuides() { return guides; }
		public String getStatus() { return status; }
	}
}
