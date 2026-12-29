/*
 * Đăng ký Web Push. Được nạp ở mọi trang dùng layout.xhtml.
 * @author Project Team
 */
(function () {
	'use strict';

	function start() {
		var box = document.getElementById('pushBox');
		var link = document.querySelector('link[rel="manifest"]');
		var context = link ? link.getAttribute('data-context') : '';
		var loggedIn = link && link.getAttribute('data-logged') === 'true';
		var supported = 'serviceWorker' in navigator
				&& 'PushManager' in window && 'Notification' in window;

		function show(name) {
			if (box) {
				document.getElementById('pushStatus').textContent =
						box.getAttribute('data-' + name);
			}
		}

		function post(data) {
			return fetch(context + '/push', {
				method: 'POST',
				headers: {'X-Requested-With': 'push'},
				body: new URLSearchParams(data),
				redirect: 'error'
			}).then(function (response) {
				if (!response.ok) {
					throw new Error('push ' + response.status);
				}
			});
		}

		function toBytes(value) {
			var text = atob(value.replace(/-/g, '+').replace(/_/g, '/'));
			return Uint8Array.from(text, function (c) {
				return c.charCodeAt(0);
			});
		}

		function register() {
			return navigator.serviceWorker.register(
					context + '/pushWorker.js', {scope: context + '/'})
					.then(function () {
						return navigator.serviceWorker.ready;
					});
		}

		function subscribe() {
			return fetch(context + '/push', {redirect: 'error'})
					.then(function (response) {
						if (!response.ok) {
							throw new Error('push ' + response.status);
						}
						return response.text();
					})
					.then(function (key) {
						if (!key) {
							show('unconfigured');
							return null;
						}
						return register().then(function (worker) {
							return worker.pushManager.subscribe({
								userVisibleOnly: true,
								applicationServerKey: toBytes(key)
							});
						}).then(function (subscription) {
							var keys = subscription.toJSON().keys;
							return post({
								endpoint: subscription.endpoint,
								publicKey: keys.p256dh,
								authKey: keys.auth
							}).then(function () {
								show('on');
							});
						});
					});
		}

		function unsubscribe() {
			return register().then(function (worker) {
				return worker.pushManager.getSubscription();
			}).then(function (subscription) {
				if (!subscription) {
					return null;
				}
				return post({action: 'remove',
					endpoint: subscription.endpoint})
						.then(function () {
							return subscription.unsubscribe();
						});
			}).then(function () {
				show('off');
			});
		}

		function fail() {
			show('error');
		}

		// iPhone/iPad chỉ cho xin quyền khi web mở từ Màn hình chính, nên
		// mở bằng trình duyệt thì hướng dẫn thêm, mỗi lần đăng nhập một lần.
		function remindIos() {
			var info = document.getElementById('pushPrompt');
			var apple = /iPad|iPhone|iPod/.test(navigator.userAgent)
					|| (navigator.platform === 'MacIntel'
					&& navigator.maxTouchPoints > 1);
			var key = null;
			var session = null;
			var dialog = null;
			var actions = null;
			var close = null;

			function add(parent, tag, name, css) {
				var node = document.createElement(tag);
				node.className = css || '';
				node.textContent = info.getAttribute('data-' + name) || '';
				parent.appendChild(node);
				return node;
			}

			if (!info || box || !apple || navigator.standalone) {
				return;
			}
			key = 'pushIos:' + info.getAttribute('data-user');
			session = info.getAttribute('data-session');
			try {
				if (localStorage.getItem(key) === session) {
					return;
				}
				localStorage.setItem(key, session);
			} catch (e) {
				// Trình duyệt chặn lưu trữ: chỉ là sẽ bị nhắc lại
			}
			dialog = document.createElement('dialog');
			dialog.className = 'push-prompt';
			add(dialog, 'h2', 'title');
			add(dialog, 'p', 'ios');
			actions = document.createElement('div');
			actions.className = 'push-prompt-actions';
			dialog.appendChild(actions);
			close = add(actions, 'button', 'skip', 'push-prompt-skip');
			close.type = 'button';
			close.onclick = function () {
				dialog.close();
				dialog.remove();
			};
			document.body.appendChild(dialog);
			dialog.showModal();
		}

		// Hỏi quyền sau khi đăng nhập: lần đầu trên trình duyệt này thì xin
		// quyền ngay, các phiên sau mà chưa cấp thì hiện hộp thoại nhắc.
		function askAfterLogin() {
			var info = document.getElementById('pushPrompt');
			// Trang cài đặt đã có sẵn nút Bật nên không cần nhắc
			if (!info || box || Notification.permission === 'granted') {
				return;
			}
			var user = info.getAttribute('data-user');
			var askedKey = 'pushAsked:' + user;
			var skipKey = 'pushSkipped:' + user;
			var session = info.getAttribute('data-session');

			function read(key) {
				try {
					return localStorage.getItem(key);
				} catch (e) {
					return null;
				}
			}

			function write(key, value) {
				try {
					localStorage.setItem(key, value);
				} catch (e) {
					// Trình duyệt chặn lưu trữ: chỉ là sẽ bị nhắc lại
				}
			}

			function skip() {
				write(skipKey, session);
			}

			function openDialog() {
				var dialog = document.createElement('dialog');
				var actions = document.createElement('div');

				function add(parent, tag, name, css) {
					var node = document.createElement(tag);
					node.className = css || '';
					node.textContent = name ? info.getAttribute('data-' + name) : '';
					parent.appendChild(node);
					return node;
				}

				function close() {
					skip();
					dialog.close();
					dialog.remove();
				}

				dialog.className = 'push-prompt';
				add(dialog, 'h2', 'title');
				var text = add(dialog, 'p', 'text');
				add(dialog, 'p', 'hint', 'push-prompt-hint');
				actions.className = 'push-prompt-actions';
				dialog.appendChild(actions);

				var skipButton = add(actions, 'button', 'skip', 'push-prompt-skip');
				var onButton = add(actions, 'button', 'on', 'push-prompt-on');
				skipButton.type = onButton.type = 'button';
				skipButton.onclick = close;
				// Phím Esc cũng tính là bỏ qua
				dialog.addEventListener('cancel', skip);

				function blocked() {
					// Đã chặn thì trình duyệt không cho hỏi lại nữa
					text.textContent = info.getAttribute('data-denied');
					onButton.remove();
				}

				if (Notification.permission === 'denied') {
					blocked();
				}
				onButton.onclick = function () {
					Notification.requestPermission().then(function (result) {
						if (result === 'granted') {
							return subscribe().then(close);
						}
						if (result === 'denied') {
							blocked();
						}
						return null;
					}).catch(function () {
						text.textContent = info.getAttribute('data-error');
					});
				};
				document.body.appendChild(dialog);
				dialog.showModal();
			}

			function remind() {
				if (read(skipKey) !== session) {
					openDialog();
				}
			}

			fetch(context + '/push', {redirect: 'error'}).then(function (response) {
				return response.ok ? response.text() : '';
			}).then(function (key) {
				// Máy chủ chưa có khóa thì bật cũng không nhận được gì
				if (!key) {
					return null;
				}
				if (read(askedKey) || Notification.permission !== 'default') {
					remind();
					return null;
				}
				write(askedKey, '1');
				return Notification.requestPermission().then(function (result) {
					if (result === 'granted') {
						return subscribe();
					}
					if (result === 'denied') {
						skip();
					} else {
						// Safari, Firefox không cho tự hỏi: cần người dùng bấm nút
						remind();
					}
					return null;
				}, remind);
			}).catch(fail);
		}

		if (!loggedIn) {
			return;
		}
		if (!supported) {
			show('unsupported');
			remindIos();
			return;
		}
		if (Notification.permission === 'denied') {
			show('denied');
		} else if (Notification.permission === 'granted') {
			// Đăng nhập lại thì tự gắn thiết bị cho đúng tài khoản
			register().then(function (worker) {
				return worker.pushManager.getSubscription();
			}).then(function (subscription) {
				if (subscription) {
					return subscribe();
				}
				show('off');
				return null;
			}).catch(fail);
		} else {
			show('off');
		}
		askAfterLogin();
		if (box) {
			document.getElementById('pushOn').onclick = function () {
				// Trình duyệt chỉ cho xin quyền khi người dùng bấm nút
				Notification.requestPermission().then(function (result) {
					if (result !== 'granted') {
						show('denied');
						return null;
					}
					return subscribe();
				}).catch(fail);
			};
			document.getElementById('pushOff').onclick = function () {
				unsubscribe().catch(fail);
			};
		}
	}

	if (document.readyState === 'loading') {
		document.addEventListener('DOMContentLoaded', start);
	} else {
		start();
	}
})();
