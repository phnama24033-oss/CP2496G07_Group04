//--------------------------- MAIN ---------------------------//
//  Filename	:	TourChartJson.java
//  Purpose		:	Tạo cấu hình Chart.js cho p:chart
//  Create date	:	26/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.controller;

import jakarta.json.Json;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObjectBuilder;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Một biểu đồ: giữ nhãn và dãy số, sinh JSON cho p:chart và bảng số liệu đi
 * kèm. Hai phần dùng chung dữ liệu nên luôn khớp nhau. Phần định dạng tooltip
 * và đường ngưỡng nằm ở js/tour-charts.js (thuộc tính extender).
 * @author Project Team
 */
public final class TourChartJson implements Serializable {

	private static final long serialVersionUID = 1L;

	/** Màu chủ đạo cho biểu đồ một dãy số. */
	public static final String COLOR_MAIN = "#287166";
	/** Phần còn lại của một tổng, ví dụ chỗ chưa bán. */
	static final String COLOR_REST = "#b9d6ce";
	// Màu trạng thái, trùng với --tour-mark-* trong tour-manage.css
	public static final String COLOR_GOOD = "#2e9a63";
	public static final String COLOR_WARNING = "#e0a020";
	public static final String COLOR_DANGER = "#c43c35";
	public static final String COLOR_NEUTRAL = "#a3ada8";
	static final String COLOR_UPCOMING = "#3f8fd2";
	/** Màu theo thứ tự: lên lịch, đang chạy, kết thúc, đã hủy. */
	static final List<String> COLORS_DEPARTURE = List.of(COLOR_UPCOMING,
			COLOR_GOOD, COLOR_NEUTRAL, COLOR_DANGER);

	private static final String COLOR_TEXT = "#5b6963";
	private static final String COLOR_GRID = "#e6e3d9";
	private static final String COLOR_SURFACE = "#ffffff";
	private static final int DEFAULT_HEIGHT = 280;
	private static final int ROW_HEIGHT = 34;

	private final String type;
	private final boolean horizontal;
	private final String labelHeader;
	private final List<String> labels = new ArrayList<String>();
	private final List<String> titles = new ArrayList<String>();
	private final List<Series> seriesList = new ArrayList<Series>();
	private String unit = "";
	private String measure;
	private String thresholdLabel;
	private Integer threshold;
	private Integer maximum;
	private boolean stacked;
	private boolean zeroMeaningful;

	private TourChartJson(String type, boolean horizontal,
			String labelHeader) {
		this.type = type;
		this.horizontal = horizontal;
		this.labelHeader = labelHeader;
	}

	/**
	 * Biểu đồ cột đứng.
	 * @param labelHeader Tên cột nhãn trong bảng số liệu
	 * @return Biểu đồ
	 */
	public static TourChartJson columns(String labelHeader) {
		return new TourChartJson("bar", false, labelHeader);
	}

	/**
	 * Biểu đồ thanh ngang.
	 * @param labelHeader Tên cột nhãn trong bảng số liệu
	 * @return Biểu đồ
	 */
	static TourChartJson bars(String labelHeader) {
		return new TourChartJson("bar", true, labelHeader);
	}

	/**
	 * Biểu đồ đường.
	 * @param labelHeader Tên cột nhãn trong bảng số liệu
	 * @return Biểu đồ
	 */
	static TourChartJson line(String labelHeader) {
		return new TourChartJson("line", false, labelHeader);
	}

	/**
	 * Biểu đồ vòng.
	 * @param labelHeader Tên cột nhãn trong bảng số liệu
	 * @return Biểu đồ
	 */
	public static TourChartJson doughnut(String labelHeader) {
		return new TourChartJson("doughnut", false, labelHeader);
	}

	/**
	 * Thêm một nhãn trên trục.
	 * @param label Nhãn ngắn trên trục
	 * @param title Tên đầy đủ trong tooltip và bảng số liệu
	 * @return Chính biểu đồ này
	 */
	public TourChartJson label(String label, String title) {
		labels.add(label);
		titles.add(title);
		return this;
	}

	/**
	 * Thêm một dãy số.
	 * @param name Tên dãy
	 * @param values Giá trị theo thứ tự nhãn, null nếu không có dữ liệu
	 * @param colors Một màu cho cả dãy, hoặc mỗi giá trị một màu
	 * @return Chính biểu đồ này
	 */
	public TourChartJson series(String name, List<? extends Number> values,
			String... colors) {
		seriesList.add(new Series(name, new ArrayList<Number>(values),
				List.of(colors)));
		return this;
	}

	TourChartJson unit(String value) {
		this.unit = value;
		return this;
	}

	/**
	 * Đơn vị đếm của biểu đồ không có hậu tố, ví dụ "chuyến".
	 * @param value Tên đơn vị
	 * @return Chính biểu đồ này
	 */
	public TourChartJson measure(String value) {
		this.measure = value;
		return this;
	}

	/**
	 * Vẽ đường ngưỡng nét đứt.
	 * @param value Giá trị ngưỡng
	 * @param label Tên ngưỡng
	 * @return Chính biểu đồ này
	 */
	TourChartJson threshold(int value, String label) {
		this.threshold = value;
		this.thresholdLabel = label;
		return this;
	}

	TourChartJson maximum(int value) {
		this.maximum = value;
		return this;
	}

	TourChartJson stacked() {
		this.stacked = true;
		return this;
	}

	/**
	 * Số 0 là dữ liệu thật (ví dụ trễ 0 phút), không phải biểu đồ rỗng.
	 * @return Chính biểu đồ này
	 */
	TourChartJson keepZero() {
		this.zeroMeaningful = true;
		return this;
	}

	/**
	 * @return true nếu không có gì để vẽ
	 */
	public boolean isBlank() {
		if (labels.isEmpty()) {
			return true;
		}
		return seriesList.stream().flatMap(item -> item.values.stream())
				.noneMatch(value -> value != null
						&& (zeroMeaningful || value.doubleValue() != 0));
	}

	/**
	 * @return Đơn vị ghi dưới tiêu đề biểu đồ
	 */
	public String getMeasure() {
		return measure == null ? unit.trim() : measure;
	}

	/**
	 * @return Chiều cao vùng vẽ; thanh ngang cao theo số dòng
	 */
	public String getCanvasStyle() {
		return "height: " + (horizontal ? Math.max(180, 80 + ROW_HEIGHT
				* labels.size()) : DEFAULT_HEIGHT) + "px;";
	}

	/**
	 * @return Tiêu đề cột của bảng số liệu
	 */
	public List<String> getHeaders() {
		List<String> headers = new ArrayList<String>();
		headers.add(labelHeader);
		for (Series item : seriesList) {
			headers.add(item.name);
		}
		return headers;
	}

	/**
	 * @return Các dòng của bảng số liệu, cùng dữ liệu với biểu đồ
	 */
	public List<List<String>> getRows() {
		List<List<String>> rows = new ArrayList<List<String>>();
		for (int i = 0; i < labels.size(); i++) {
			List<String> row = new ArrayList<String>();
			row.add(titles.get(i));
			for (Series item : seriesList) {
				Number value = item.values.get(i);
				row.add(value == null ? "–" : value + unit);
			}
			rows.add(row);
		}
		return rows;
	}

	/**
	 * @return Cấu hình Chart.js dạng JSON
	 */
	public String getJson() {
		JsonArrayBuilder datasets = Json.createArrayBuilder();
		for (Series item : seriesList) {
			datasets.add(dataset(item));
		}
		return Json.createObjectBuilder().add("type", type)
				.add("data", Json.createObjectBuilder()
						.add("labels", array(labels))
						.add("datasets", datasets))
				.add("options", options()).build().toString();
	}

	private JsonObjectBuilder dataset(Series item) {
		JsonArrayBuilder values = Json.createArrayBuilder();
		for (Number value : item.values) {
			if (value == null) {
				values.addNull();
			} else {
				values.add(new BigDecimal(value.toString()));
			}
		}
		JsonObjectBuilder result = Json.createObjectBuilder()
				.add("label", item.name).add("data", values);
		if (item.colors.size() == 1) {
			result.add("backgroundColor", item.colors.get(0));
		} else {
			result.add("backgroundColor", array(item.colors));
		}
		if ("line".equals(type)) {
			return result.add("borderColor", item.colors.get(0))
					.add("borderWidth", 2).add("pointRadius", 4)
					.add("pointHoverRadius", 6);
		}
		// Viền màu nền tạo khe hở giữa các phần chạm nhau
		result.add("borderColor", COLOR_SURFACE)
				.add("borderWidth", stacked || "doughnut".equals(type)
						? 1 : 0);
		return "bar".equals(type)
				? result.add("maxBarThickness", 24).add("borderRadius", 4)
				: result;
	}

	private JsonObjectBuilder options() {
		boolean doughnut = "doughnut".equals(type);
		JsonObjectBuilder format = Json.createObjectBuilder()
				.add("titles", array(titles)).add("unit", unit)
				.add("valueLabels", "bar".equals(type) && !stacked);
		if (threshold != null) {
			format.add("threshold", threshold)
					.add("thresholdLabel", thresholdLabel);
		}
		JsonObjectBuilder result = Json.createObjectBuilder()
				.add("responsive", true)
				.add("maintainAspectRatio", false)
				// Không hiệu ứng: trang tự làm mới không nhấp nháy
				.add("animation", false)
				.add("plugins", Json.createObjectBuilder()
						.add("legend", Json.createObjectBuilder()
								.add("display", doughnut
										|| seriesList.size() > 1)
								.add("position", "bottom")
								.add("labels", Json.createObjectBuilder()
										.add("color", COLOR_TEXT)
										.add("boxWidth", 12)
										.add("boxHeight", 12)))
						.add("tourChart", format));
		if (doughnut) {
			return result.add("cutout", "62%");
		}
		result.add("indexAxis", horizontal ? "y" : "x");
		return result.add("scales", Json.createObjectBuilder()
				.add("x", axis(horizontal)).add("y", axis(!horizontal)));
	}

	private JsonObjectBuilder axis(boolean valueAxis) {
		JsonObjectBuilder ticks = Json.createObjectBuilder()
				.add("color", COLOR_TEXT);
		JsonObjectBuilder axis = Json.createObjectBuilder()
				.add("stacked", stacked);
		if (!valueAxis) {
			// Không bỏ bớt tên trên thanh ngang vì đã chừa đủ chiều cao
			return axis.add("ticks", horizontal
					? ticks.add("autoSkip", false) : ticks)
					.add("grid", Json.createObjectBuilder()
							.add("display", false));
		}
		axis.add("beginAtZero", true)
				.add("ticks", ticks.add("precision", 0))
				.add("grid", Json.createObjectBuilder()
						.add("color", COLOR_GRID));
		if (maximum != null) {
			axis.add("max", maximum);
		} else if (threshold != null) {
			// Luôn chừa chỗ để thấy đường ngưỡng
			axis.add("suggestedMax", threshold * 2);
		}
		return axis;
	}

	private static JsonArrayBuilder array(List<String> values) {
		JsonArrayBuilder result = Json.createArrayBuilder();
		values.forEach(result::add);
		return result;
	}

	/**
	 * Một dãy số trên biểu đồ.
	 */
	private static final class Series implements Serializable {

		private static final long serialVersionUID = 1L;
		private final String name;
		private final ArrayList<Number> values;
		private final List<String> colors;

		Series(String name, ArrayList<Number> values, List<String> colors) {
			this.name = name;
			this.values = values;
			this.colors = colors;
		}
	}
}
