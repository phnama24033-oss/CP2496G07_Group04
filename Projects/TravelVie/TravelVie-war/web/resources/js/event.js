/* Quản lý sự kiện — hiệu ứng giao diện (đếm số, lớp phủ AI, sao chép) */
(function () {
	'use strict';
	var lastValue = {};
	var timerId = null;
	var busyTimeout = null;
	var reduce = window.matchMedia
			&& window.matchMedia('(prefers-reduced-motion: reduce)').matches;
	var format = function (n) {
		return new Intl.NumberFormat('vi-VN').format(Math.round(n));
	};

	/* Đếm số chạy từ giá trị cũ (hoặc 0) tới giá trị mới */
	function countUp(el) {
		var target = parseFloat(el.getAttribute('data-value'));
		var key = el.getAttribute('data-key') || el.id;
		var from = key && lastValue[key] !== undefined ? lastValue[key] : 0;
		var begin = null;
		var span = 900;

		if (isNaN(target)) {
			return;
		}
		if (key) {
			lastValue[key] = target;
		}
		if (reduce || from === target) {
			el.textContent = format(target);
			return;
		}
		function step(now) {
			var t;
			if (begin === null) {
				begin = now;
			}
			t = Math.min(1, (now - begin) / span);
			t = 1 - Math.pow(1 - t, 3);
			el.textContent = format(from + (target - from) * t);
			if (t < 1) {
				window.requestAnimationFrame(step);
			}
		}
		window.requestAnimationFrame(step);
	}

	function run() {
		var list = document.querySelectorAll('.ev-count');
		for (var i = 0; i < list.length; i++) {
			countUp(list[i]);
		}
	}

	/* Lớp phủ khi chờ AI */
	var messages = ['Đang đọc dữ liệu sự kiện...', 'Đang gửi yêu cầu cho Gemini...',
		'AI đang phân tích và soạn nội dung...', 'Đang kiểm tra và chuẩn hóa kết quả...',
		'Sắp xong, cảm ơn bạn đã chờ...'];

	function overlay() {
		var box = document.getElementById('evAiBusy');
		if (!box) {
			box = document.createElement('div');
			box.id = 'evAiBusy';
			box.className = 'ai-busy';
			box.setAttribute('role', 'status');
			box.setAttribute('aria-live', 'polite');
			box.innerHTML = '<div class="ai-orb"></div><div class="ai-busy-title"></div>'
					+ '<div class="ai-busy-step"></div>'
					+ '<div class="ai-busy-bar"><span></span></div>';
			document.body.appendChild(box);
		}
		return box;
	}

	window.EvAi = {
		start: function (label, model) {
			var box = overlay();
			var index = 0;
			var stepEl = box.querySelector('.ai-busy-step');

			box.querySelector('.ai-busy-title').textContent =
					'AI đang soạn: ' + (label || 'gợi ý') + (model ? ' · ' + model : '');
			stepEl.textContent = messages[0];
			box.classList.add('on');
			window.clearInterval(timerId);
			timerId = window.setInterval(function () {
				index = Math.min(index + 1, messages.length - 1);
				stepEl.textContent = messages[index];
			}, 3000);
			window.clearTimeout(busyTimeout);
			busyTimeout = window.setTimeout(window.EvAi.stop, 160000);
		},
		stop: function () {
			var box = document.getElementById('evAiBusy');
			window.clearInterval(timerId);
			window.clearTimeout(busyTimeout);
			if (box) {
				box.classList.remove('on');
			}
		},
		copy: function (button) {
			var source = button.parentNode.parentNode.querySelector('.ai-detail');
			var text = source ? source.textContent : '';
			var done = function () {
				var old = button.textContent;
				button.textContent = 'Đã chép';
				window.setTimeout(function () { button.textContent = old; }, 1500);
			};
			if (navigator.clipboard && navigator.clipboard.writeText) {
				navigator.clipboard.writeText(text).then(done);
			} else {
				var area = document.createElement('textarea');
				area.value = text;
				document.body.appendChild(area);
				area.select();
				document.execCommand('copy');
				document.body.removeChild(area);
				done();
			}
		}
	};

	document.addEventListener('DOMContentLoaded', run);
	if (window.jQuery) {
		window.jQuery(document).on('pfAjaxComplete', run);
	}
})();
