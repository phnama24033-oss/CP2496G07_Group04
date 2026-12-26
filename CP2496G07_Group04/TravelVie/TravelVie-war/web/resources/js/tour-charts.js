/* Định dạng biểu đồ của module tour: tooltip, số trên cột, đường ngưỡng.
   Dữ liệu và cấu hình do TourChartJson tạo, đọc tại options.plugins.tourChart. */
var TourCharts = (function () {
	"use strict";

	var TEXT_COLOR = "#33423d";
	var FONT = "'Be Vietnam Pro', 'Segoe UI', sans-serif";

	// Font web tải sau khi biểu đồ đã vẽ: tải xong thì vẽ lại đúng font
	function redrawWithFont(widget) {
		if (!document.fonts || document.fonts.check("12px 'Be Vietnam Pro'", "0ộ")) {
			return;
		}
		Promise.all(["400", "600"].map(function (weight) {
			return document.fonts.load(weight + " 12px 'Be Vietnam Pro'",
					"0aộ");
		})).then(function () {
			if (widget.chart && widget.chart.canvas) {
				widget.chart.update("none");
			}
		}, function () {
			// Không tải được font: giữ font dự phòng
		});
	}

	function format(value, settings) {
		return value + settings.unit;
	}

	// Ghi số ở đầu thanh để đọc được mà không cần rê chuột
	function drawValues(settings) {
		return {
			id: "tourValues",
			afterDatasetsDraw: function (chart) {
				var context = chart.ctx;
				var horizontal = chart.options.indexAxis === "y";
				context.save();
				context.fillStyle = TEXT_COLOR;
				context.font = "600 12px " + Chart.defaults.font.family;
				context.textAlign = horizontal ? "left" : "center";
				context.textBaseline = horizontal ? "middle" : "bottom";
				var bars = chart.getDatasetMeta(0).data;
				var step = bars.length > 1 ? Math.abs(bars[1].x - bars[0].x)
						: Infinity;
				bars.forEach(function (bar, index) {
					var text = format(chart.data.datasets[0].data[index], settings);
					// Cột quá sát thì bỏ số để không đè nhau, xem ở bảng số liệu
					if (!horizontal && context.measureText(text).width + 4 > step) {
						return;
					}
					var x = bar.x;
					if (horizontal) {
						// Thanh chạm mép phải thì ghi số vào bên trong thanh
						if (x + 6 + context.measureText(text).width > chart.width) {
							context.fillStyle = "#ffffff";
							x -= 12 + context.measureText(text).width;
						}
						context.fillText(text, x + 6, bar.y);
						context.fillStyle = TEXT_COLOR;
					} else {
						context.fillText(text, x, bar.y - 4);
					}
				});
				context.restore();
			}
		};
	}

	function drawThreshold(settings) {
		return {
			id: "tourThreshold",
			afterDatasetsDraw: function (chart) {
				var context = chart.ctx;
				var area = chart.chartArea;
				var y = chart.scales.y.getPixelForValue(settings.threshold);
				context.save();
				context.strokeStyle = "#5b6963";
				context.lineWidth = 1.5;
				context.setLineDash([6, 4]);
				context.beginPath();
				context.moveTo(area.left, y);
				context.lineTo(area.right, y);
				context.stroke();
				// Tên ngưỡng nằm trên vùng vẽ để không bị cột che
				context.fillStyle = "#5b6963";
				context.font = "600 12px " + Chart.defaults.font.family;
				context.textAlign = "right";
				context.textBaseline = "middle";
				context.fillText(settings.thresholdLabel, area.right, 8);
				var left = area.right - 8
						- context.measureText(settings.thresholdLabel).width;
				context.beginPath();
				context.moveTo(left - 22, 8);
				context.lineTo(left, 8);
				context.stroke();
				context.restore();
			}
		};
	}

	// Màn hình nhỏ: rút ngắn nhãn, nếu không Chart.js cắt mất phần đầu
	function shortLabel(value) {
		var label = this.getLabelForValue(value);
		return this.chart.width < 380 && label.length > 19
				? label.slice(0, 18) + "…" : label;
	}

	// Chú thích của biểu đồ vòng ghi kèm số lượng, không chỉ dựa vào màu
	function countLegend(settings) {
		return function (chart) {
			return Chart.overrides.doughnut.plugins.legend.labels
					.generateLabels(chart).map(function (item) {
						item.text += ": " + format(
								chart.data.datasets[0].data[item.index], settings);
						return item;
					});
		};
	}

	/* PrimeFaces gọi hàm này với this là widget, trước khi vẽ biểu đồ */
	function extend() {
		var config = this.cfg.config;
		var options = config.options;
		var settings = options.plugins.tourChart;

		config.plugins = [];
		Chart.defaults.font.family = FONT;
		options.font = {family: FONT};
		redrawWithFont(this);
		options.plugins.tooltip = {
			callbacks: {
				title: function (items) {
					return items.length ? settings.titles[items[0].dataIndex] : "";
				},
				label: function (item) {
					return " " + item.dataset.label + ": "
							+ format(item.raw, settings);
				}
			}
		};
		if (options.indexAxis === "y") {
			options.scales.y.ticks.callback = shortLabel;
		}
		options.layout = {padding: {
			top: (settings.valueLabels ? 20 : 0)
					+ (settings.threshold !== undefined ? 20 : 0),
			right: settings.valueLabels ? 34 : 0
		}};
		if (settings.valueLabels) {
			config.plugins.push(drawValues(settings));
		}
		if (settings.threshold !== undefined) {
			config.plugins.push(drawThreshold(settings));
		}
		if (config.type === "doughnut") {
			options.plugins.legend.labels.generateLabels = countLegend(settings);
		}
	}

	return {extend: extend};
}());
