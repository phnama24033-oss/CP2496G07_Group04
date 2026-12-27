/*
 * Service worker: hiện thông báo khi web đang đóng và mở đúng màn hình.
 * @author Project Team
 */
self.addEventListener('push', function (event) {
	var data = event.data ? event.data.json() : {};
	var icon = new URL('resources/images/pwa-192.png',
			self.registration.scope).href;

	event.waitUntil(self.registration.showNotification(
			data.title || 'An Travel and Events', {
				body: data.body || '',
				icon: icon,
				tag: data.tag,
				data: {url: data.url || '/index.xhtml'},
				requireInteraction: data.urgent === true,
				vibrate: data.urgent ? [300, 100, 300, 100, 300] : [150]
			}));
});

self.addEventListener('notificationclick', function (event) {
	var path = event.notification.data.url.replace(/^\//, '');
	var target = new URL(path, self.registration.scope);

	// Để AuthFilter nhớ trang đích nếu phiên đăng nhập đã hết
	target.searchParams.set('from', 'push');
	event.notification.close();
	event.waitUntil(clients.openWindow(target.href));
});
