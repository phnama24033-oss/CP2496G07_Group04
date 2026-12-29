//--------------------------- MAIN ---------------------------//
//  Filename	:	TripEndpoint.java
//  Purpose		:	Kenh WebSocket day su kien chuyen thoi gian thuc
//  Create date	:	23/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.socket;

import com.antravel.common.BusinessException;
import com.antravel.support.socket.ChatConfigurator;
import com.antravel.tour.service.ShareLinkService;
import com.antravel.tour.service.TripEvent;
import com.antravel.tour.service.TripEventPublisher;
import jakarta.ejb.EJB;
import jakarta.json.Json;
import jakarta.json.JsonException;
import jakarta.json.JsonObject;
import jakarta.json.JsonObjectBuilder;
import jakarta.servlet.http.HttpSession;
import jakarta.websocket.CloseReason;
import jakarta.websocket.EndpointConfig;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.io.StringReader;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Đẩy sự kiện chuyến tới người có quyền xem. Người đăng nhập được nhận theo
 * tài khoản; người xem link chia sẻ phải gửi mã bảo mật còn hiệu lực.
 * @author Project Team
 */
@ServerEndpoint(value = "/ws/trip", configurator = ChatConfigurator.class)
public class TripEndpoint {

	private static final Logger LOGGER =
			Logger.getLogger(TripEndpoint.class.getName());
	private static final int MAX_MESSAGE_LENGTH = 256;
	private static final long ANONYMOUS_TIMEOUT = 30_000L;
	private static final long ACTIVE_TIMEOUT = 90_000L;
	private static final Set<Session> SESSIONS =
			ConcurrentHashMap.newKeySet();
	private static final AtomicBoolean REGISTERED = new AtomicBoolean();

	@EJB
	private TripEventPublisher publisher;

	@EJB
	private ShareLinkService shareLinkService;

	// Listeners -------------------------------------------------

	@OnOpen
	public void onOpen(Session session, EndpointConfig config) {
		HttpSession http = (HttpSession) config.getUserProperties()
				.get("httpSession");
		Integer userId = http == null ? null
				: (Integer) http.getAttribute("userId");
		session.setMaxTextMessageBufferSize(MAX_MESSAGE_LENGTH);
		session.setMaxIdleTimeout(userId == null
				? ANONYMOUS_TIMEOUT : ACTIVE_TIMEOUT);
		if (userId != null) {
			session.getUserProperties().put("http", http);
			session.getUserProperties().put("userId", userId);
		}
		if (REGISTERED.compareAndSet(false, true)) {
			publisher.addListener(this::broadcast);
		}
		SESSIONS.add(session);
	}

	@OnMessage
	public void onMessage(String text, Session session) {
		String code = null;

		try {
			code = Json.createReader(new StringReader(text)).readObject()
					.getString("code", null);
		} catch (JsonException | ClassCastException e) {
			close(session, "Tin nhắn không hợp lệ");
			return;
		}
		if (code == null) {
			// ping: chỉ để giữ kết nối
			return;
		}
		Integer departureId = findSharedDeparture(code);
		if (departureId == null) {
			close(session, "Link không còn hiệu lực");
			return;
		}
		session.getUserProperties().put("code", code);
		session.getUserProperties().put("departureId", departureId);
		session.setMaxIdleTimeout(ACTIVE_TIMEOUT);
	}

	@OnClose
	public void onClose(Session session) {
		SESSIONS.remove(session);
	}

	@OnError
	public void onError(Session session, Throwable error) {
		SESSIONS.remove(session);
		LOGGER.log(Level.FINE, "Kết nối theo dõi chuyến bị ngắt", error);
	}

	// Methods ---------------------------------------------------

	/**
	 * Gửi sự kiện cho các kết nối được phép.
	 * @param event Sự kiện chuyến
	 */
	private void broadcast(TripEvent event) {
		String message = toJson(event);
		// Người xem link không được nhận nhắc nhở nội bộ của nhân sự
		for (Session session : SESSIONS) {
			try {
				if (!event.isInternalOnly() && isShareViewer(session, event)
						|| isAudience(session, event)) {
					session.getAsyncRemote().sendText(message);
				}
			} catch (RuntimeException e) {
				SESSIONS.remove(session);
				LOGGER.log(Level.FINE, "Bỏ kết nối đã đóng", e);
			}
		}
	}

	private boolean isAudience(Session session, TripEvent event) {
		Integer userId = (Integer) session.getUserProperties().get("userId");
		HttpSession http = (HttpSession) session.getUserProperties()
				.get("http");

		if (userId == null || !event.getUserIds().contains(userId)) {
			return false;
		}
		try {
			if (userId.equals(http.getAttribute("userId"))) {
				return true;
			}
		} catch (IllegalStateException e) {
			LOGGER.log(Level.FINE, "Phiên đăng nhập đã hết hạn", e);
		}
		close(session, "Hết phiên");
		return false;
	}

	/**
	 * Mỗi lần gửi đều kiểm tra lại mã. Khi mã vừa hết hiệu lực, người xem
	 * nhận tín hiệu làm mới không kèm nội dung rồi bị ngắt kết nối.
	 */
	private boolean isShareViewer(Session session, TripEvent event) {
		Object code = session.getUserProperties().get("code");

		if (code == null || !event.getDepartureId().equals(
				session.getUserProperties().get("departureId"))) {
			return false;
		}
		if (findSharedDeparture((String) code) != null) {
			return true;
		}
		session.getAsyncRemote().sendText("{\"type\":\"LINK\"}",
				result -> close(session, "Link không còn hiệu lực"));
		session.getUserProperties().remove("code");
		return false;
	}

	private Integer findSharedDeparture(String code) {
		try {
			return shareLinkService.findByCode(code).getDepartureId();
		} catch (BusinessException e) {
			return null;
		}
	}

	private String toJson(TripEvent event) {
		JsonObjectBuilder builder = Json.createObjectBuilder()
				.add("type", event.getType())
				.add("departureId", event.getDepartureId());

		if (event.getTitle() != null) {
			builder.add("title", event.getTitle());
			builder.add("content", event.getContent() == null
					? "" : event.getContent());
		}
		JsonObject json = builder.build();
		return json.toString();
	}

	private void close(Session session, String reason) {
		SESSIONS.remove(session);
		try {
			session.close(new CloseReason(
					CloseReason.CloseCodes.VIOLATED_POLICY, reason));
		} catch (IOException | IllegalStateException e) {
			LOGGER.log(Level.FINE, "Kết nối đã đóng trước đó", e);
		}
	}
}
