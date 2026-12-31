//--------------------------- MAIN ---------------------------//
//  Filename	:	TourPlanLine.java
//  Purpose		:	Một khoản chi trong giá vốn của phương án tour
//  Create date	:	31/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Khoản chi, cách tính và nguồn đơn giá.
 * @author Project Team
 */
public final class TourPlanLine implements Serializable {

	private static final long serialVersionUID = 1L;

	private final String label;
	private final String detail;
	private final BigDecimal total;
	private final boolean estimated;

	/**
	 * @param label Tên khoản chi
	 * @param detail Cách tính
	 * @param total Tổng tiền cho cả đoàn
	 * @param estimated true nếu dùng đơn giá ước tính, false nếu lấy từ
	 * danh mục
	 */
	TourPlanLine(String label, String detail, BigDecimal total,
			boolean estimated) {
		this.label = label;
		this.detail = detail;
		this.total = total;
		this.estimated = estimated;
	}

	public String getLabel() {
		return label;
	}

	public String getDetail() {
		return detail;
	}

	public BigDecimal getTotal() {
		return total;
	}

	public boolean isEstimated() {
		return estimated;
	}
}
