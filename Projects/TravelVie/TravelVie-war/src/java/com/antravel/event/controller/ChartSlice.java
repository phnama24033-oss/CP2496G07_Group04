//--------------------------- MAIN ---------------------------//
//  Filename	:	ChartSlice.java
//  Purpose		:	Một phần của biểu đồ tròn hoặc cột (không cần thư viện)
//  Create date	:	20/12/2026
//  Author		:	Nhóm event
//  Version		:	1.0
//  Copyright	:	An Travel and Events
package com.antravel.event.controller;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

/**
 * Dữ liệu vẽ một phần của biểu đồ: controller tính sẵn tỷ lệ, trang chỉ
 * việc đưa vào thuộc tính SVG hoặc chiều rộng của thanh.
 * @author Nhóm event
 */
public class ChartSlice implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final BigDecimal HUNDRED = new BigDecimal("100");

	// Private variables ---------------------------------------------

	private String label;
	private String styleName;
	private String tooltip;
	private String filterCode;
	private BigDecimal value = BigDecimal.ZERO;
	private double percent;
	private double offset;


	// Constructors -------------------------------------------------

	/**
	 * Tạo một phần biểu đồ
	 * @author Nhóm event
	 * @param label Tên hiển thị
	 * @param styleName Tên lớp CSS quyết định màu
	 * @param value Giá trị
	 */
	public ChartSlice(String label, String styleName, BigDecimal value) {
		this.label = label;
		this.styleName = styleName;
		this.value = value == null ? BigDecimal.ZERO : value;
	}


	// Methods ---------------------------------------------------

	/**
	 * Tính tỷ lệ và vị trí bắt đầu cho biểu đồ tròn (tổng là 100%).
	 * @author Nhóm event
	 * @param sliceList Các phần của biểu đồ
	 */
	public static void layoutDonut(List<ChartSlice> sliceList) {
		BigDecimal total = BigDecimal.ZERO;
		double start = 0;

		for (ChartSlice slice : sliceList) {
			total = total.add(slice.value);
		}
		for (ChartSlice slice : sliceList) {
			slice.percent = total.signum() <= 0 ? 0 : slice.value
					.multiply(HUNDRED)
					.divide(total, 4, java.math.RoundingMode.HALF_UP)
					.doubleValue();
			slice.offset = start;
			start += slice.percent;
		}
	}

	/**
	 * Tính tỷ lệ cho biểu đồ cột (cột lớn nhất là 100%).
	 * @author Nhóm event
	 * @param sliceList Các phần của biểu đồ
	 */
	public static void layoutBars(List<ChartSlice> sliceList) {
		BigDecimal max = BigDecimal.ZERO;

		for (ChartSlice slice : sliceList) {
			if (slice.value.compareTo(max) > 0) {
				max = slice.value;
			}
		}
		for (ChartSlice slice : sliceList) {
			slice.percent = max.signum() <= 0 ? 0 : slice.value
					.multiply(HUNDRED)
					.divide(max, 4, java.math.RoundingMode.HALF_UP)
					.doubleValue();
			slice.offset = 0;
		}
	}


	// Getters and Setters ----------------------------------------

	/** @return Giá trị nét đứt của vòng tròn, dạng "phần trống" */
	public String getDashText() {
		return String.format(Locale.ROOT, "%.2f %.2f", percent,
				100 - percent);
	}

	/** @return Độ lệch nét đứt của vòng tròn (âm để đi theo chiều kim) */
	public String getOffsetText() {
		return String.format(Locale.ROOT, "%.2f",
				offset < 0.005 ? 0.0 : -offset);
	}

	/** @return Chiều rộng thanh, ví dụ "42.5%" (tối thiểu 2% nếu có giá trị) */
	public String getWidthText() {
		double shown = value.signum() > 0 && percent < 2 ? 2 : percent;

		return String.format(Locale.ROOT, "%.1f%%", shown);
	}

	/** @return true nếu phần này có giá trị lớn hơn 0 */
	public boolean isPositive() {
		return value.signum() > 0;
	}

	public String getLabel() {
		return label;
	}

	public String getStyleName() {
		return styleName;
	}

	public String getTooltip() {
		return tooltip;
	}

	public void setTooltip(String tooltip) {
		this.tooltip = tooltip;
	}

	public String getFilterCode() {
		return filterCode;
	}

	public void setFilterCode(String filterCode) {
		this.filterCode = filterCode;
	}

	public BigDecimal getValue() {
		return value;
	}

	public double getPercent() {
		return percent;
	}
}
