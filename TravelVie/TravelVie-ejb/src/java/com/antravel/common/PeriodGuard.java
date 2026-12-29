package com.antravel.common;

import com.antravel.entity.TaxDeclaration;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class PeriodGuard {

	private PeriodGuard() {
	}

	public static void checkOpen(EntityManager em, LocalDateTime entryAt) {
		if (entryAt == null) {
			return;
	 }
	 LocalDate month = entryAt.toLocalDate().withDayOfMonth(1);
	 List<TaxDeclaration> closed = em.createQuery(
				"SELECT t FROM TaxDeclaration t "
				+ "WHERE t.periodMonth = :month "
				+ "AND t.status = :status",
				TaxDeclaration.class)
				.setParameter("month", month)
				.setParameter("status", IConstants.TAX_FILED)
				.setMaxResults(1)
				.getResultList();
	 if (!closed.isEmpty()) {
			throw new BusinessException(
					"Không thể thêm hoặc sửa khoản thuộc tháng "
					+ String.format("%02d", month.getMonthValue())
					+ "/" + month.getYear()
					+ " vì tháng này đã chốt kê khai.");
	 }
	}
}
