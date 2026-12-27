//--------------------------- MAIN ---------------------------//
//  Filename	:	ChatEndpoint.java
//  Purpose		:	WebSocket chat với điều hành viên
//  Create date	:	14/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	24/12/2026
//  Content		:	Cho khách vãng lai kết nối vào đúng phiên của mình
//  ChangedSign	:	@guestchat
package com.antravel.support.socket;

import com.antravel.account.service.AccountService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.SupportMessage;
import com.antravel.entity.SupportRequest;
import com.antravel.entity.UserAccount;
import com.antravel.support.service.ChatPresenceBean;
import com.antravel.support.service.SosService;
import com.antravel.support.service.SupportService;
import com.antravel.support.servlet.ChatImageServlet;
import com.antravel.support.servlet.GuestChatServlet;
import jakarta.ejb.EJB;
import jakarta.json.Json;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObject;
import jakarta.json.JsonObjectBuilder;
import jakarta.servlet.http.HttpSession;
import jakarta.websocket.CloseReason;
import jakarta.websocket.EndpointConfig;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.io.StringReader;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Nhận lệnh từ client và đẩy tin nhắn tức thời.
 * @author Project Team
 */
@ServerEndpoint(value = "/ws/chat", configurator = ChatConfigurator.class)
public class ChatEndpoint {

	private static final int HISTORY_LIMIT = 200;
	private static final String ROLE_GUEST = "GUEST";
	private static final Logger LOG =
			Logger.getLogger(ChatEndpoint.class.getName());
	private static final Object ASSIGN_LOCK = new Object();
	private static final Map<Integer, Set<Session>> SESSION_MAP =
			new ConcurrentHashMap<Integer, Set<Session>>();

	private static volatile ChatEndpoint lastInstance;

	@EJB
	private SupportService supportService;

	@EJB
	private AccountService accountService;

	@EJB
	private SosService sosService;

	@EJB
	private ChatPresenceBean presence;

	// Listeners -------------------------------------------------

	@OnOpen
	public void onOpen(Session session, EndpointConfig config)
			throws IOException {
		HttpSession http = (HttpSession) config.getUserProperties()
				.get("httpSession");
		Integer userId = http == null ? null
				: (Integer) http.getAttribute("userId");
		String role = userId == null ? null
				: (String) http.getAttribute("roleName");
		if (userId == null && openGuest(session, http)) {
			return;
		}
		if (!IConstants.ROLE_CUSTOMER.equals(role) && !isStaff(role)) {
			session.close(new CloseReason(
					CloseReason.CloseCodes.VIOLATED_POLICY, "Chưa đăng nhập"));
			return;
		}
		session.getUserProperties().put("http", http);
		session.getUserProperties().put("userId", userId);
		session.getUserProperties().put("role", role);
		session.getUserProperties().put("key", userId);
		SESSION_MAP.computeIfAbsent(userId,
				k -> ConcurrentHashMap.newKeySet()).add(session);
		lastInstance = this;
		presence.connect(userId);
		run(session, () -> {
			if (isStaff(role)) {
				assignWaiting();
				pushLists();
			} else {
				// Gửi lại lịch sử; phiên mới chỉ tạo khi khách gửi tin
				SupportRequest last = supportService.findLastChat(userId);
				if (last == null) {
					return;
				}
				if (IConstants.REQUEST_CLOSED.equals(last.getStatus())) {
					sendHistory(session, last.getRequestId(), userId);
				} else {
					attach(session, last, userId);
				}
			}
		});
	}

	@OnMessage
	public void onMessage(String text, Session session) throws IOException {
		Integer userId = (Integer) session.getUserProperties().get("userId");
		String role = (String) session.getUserProperties().get("role");
		if (ROLE_GUEST.equals(role)) {
			onGuestMessage(text, session);
			return;
		}
		if (userId == null || !isLoggedIn(session, userId)) {
			session.close(new CloseReason(
					CloseReason.CloseCodes.VIOLATED_POLICY, "Hết phiên"));
			return;
		}
		run(session, () -> {
			JsonObject data = Json.createReader(new StringReader(text))
					.readObject();
			String type = data.getString("type", "");
			int id = data.getInt("requestId", 0);
			switch (type) {
				case "open" -> {
					if (!isStaff(role)) {
						openForCustomer(session, userId);
					}
				}
				case "send" -> {
					String content = data.getString("content", "");
					deliver(supportService.sendMessage(id, userId, content));
					if (!isStaff(role)) {
						autoReply(id, content);
					}
				}
				case "location" -> deliver(supportService.sendAttachment(id,
						userId, IConstants.MESSAGE_LOCATION,
						data.getString("content", "")));
				case "image" -> {
					String name = data.getString("content", "");
					if (ChatImageServlet.isUploaded(id, name)) {
						deliver(supportService.sendAttachment(id, userId,
								IConstants.MESSAGE_IMAGE, name));
					}
				}
				case "history" -> sendHistory(session, id, userId);
				case "take" -> {
					SupportRequest target = supportService.findRequests(userId)
							.stream().filter(r -> r.getRequestId() == id)
							.findFirst().orElse(null);
					if (target != null && IConstants.REQUEST_TYPE_SOS
							.equals(target.getRequestType())) {
						sosService.acceptAlert(userId,
								sosService.findAlertByRequest(id).getSosId());
					} else {
						supportService.takeRequest(id, userId);
					}
					sendHistory(session, id, userId);
					notifyCustomer(id, "assigned");
					pushLists();
				}
				case "typing" -> {
					supportService.findMessages(id, userId, 1);
					relayTyping(session, id);
				}
				default -> {
					// ping: chỉ để giữ kết nối
				}
			}
		});
	}

	@OnClose
	public void onClose(Session session) {
		Integer key = (Integer) session.getUserProperties().get("key");
		if (key == null) {
			return;
		}
		SESSION_MAP.computeIfPresent(key, (k, set) -> {
			set.remove(session);
			return set.isEmpty() ? null : set;
		});
		// Khách vãng lai không tính vào danh sách người đang online
		if (!ROLE_GUEST.equals(session.getUserProperties().get("role"))) {
			presence.disconnect(key);
		}
	}

	// Methods ---------------------------------------------------

	/** Khách chưa đăng nhập chỉ được vào phiên đã lưu trong HttpSession */
	private boolean openGuest(Session session, HttpSession http)
			throws IOException {
		Integer requestId = guestRequestId(http);
		SupportRequest request = supportService.findGuestChat(requestId);
		if (request == null
				|| IConstants.REQUEST_CLOSED.equals(request.getStatus())) {
			return false;
		}
		session.getUserProperties().put("http", http);
		session.getUserProperties().put("userId", request.getCustomerId());
		session.getUserProperties().put("role", ROLE_GUEST);
		session.getUserProperties().put("requestId", requestId);
		// Khóa âm theo mã phiên để không trùng với mã người dùng
		session.getUserProperties().put("key", -requestId);
		SESSION_MAP.computeIfAbsent(-requestId,
				k -> ConcurrentHashMap.newKeySet()).add(session);
		lastInstance = this;
		run(session, () -> {
			synchronized (ASSIGN_LOCK) {
				if (request.getAssigneeId() == null) {
					assign(requestId);
				}
			}
			attach(session, supportService.findGuestChat(requestId),
					request.getCustomerId());
			pushLists();
		});
		return true;
	}

	/** Bỏ qua requestId do trình duyệt gửi, chỉ dùng phiên đã xác thực */
	private void onGuestMessage(String text, Session session)
			throws IOException {
		Integer requestId = (Integer) session.getUserProperties()
				.get("requestId");
		Integer guestId = (Integer) session.getUserProperties().get("userId");
		HttpSession http = (HttpSession) session.getUserProperties()
				.get("http");
		if (!requestId.equals(guestRequestId(http))) {
			session.close(new CloseReason(
					CloseReason.CloseCodes.VIOLATED_POLICY, "Hết phiên"));
			return;
		}
		run(session, () -> {
			JsonObject data = Json.createReader(new StringReader(text))
					.readObject();
			switch (data.getString("type", "")) {
				case "send" -> {
					String content = data.getString("content", "");
					if (content.length() > GuestLimiter.MAX_LENGTH) {
						sendError(session, "Tin nhắn tối đa 500 ký tự");
					} else if (!GuestLimiter.allowMessage(requestId)) {
						sendError(session, "Bạn gửi quá nhanh, hãy đợi một chút");
					} else {
						deliver(supportService.sendMessage(requestId, guestId,
								content));
						autoReply(requestId, content);
					}
				}
				case "typing" -> relayTyping(session, requestId);
				default -> {
					// ping; khách vãng lai không có lệnh nào khác
				}
			}
		});
	}

	private Integer guestRequestId(HttpSession http) {
		try {
			return http == null || http.getAttribute("userId") != null ? null
					: (Integer) http.getAttribute(
							GuestChatServlet.SESSION_KEY);
		} catch (IllegalStateException e) {
			return null;
		}
	}

	private void openForCustomer(Session session, Integer userId) {
		SupportRequest request;
		synchronized (ASSIGN_LOCK) {
			request = supportService.openChat(userId);
			if (request.getAssigneeId() == null && IConstants.REQUEST_TYPE_CHAT
					.equals(request.getRequestType())) {
				assign(request.getRequestId());
				request = supportService.openChat(userId);
			}
		}
		// Đồng bộ mọi tab của khách sang phiên hiện tại
		for (Session s : SESSION_MAP.getOrDefault(userId, Set.of())) {
			attach(s, request, userId);
		}
		pushLists();
	}

	private void attach(Session session, SupportRequest request,
			Integer userId) {
		session.getUserProperties().put("requestId",
				request.getRequestId());
		send(session, Json.createObjectBuilder()
				.add("type", "state")
				.add("me", userId)
				.add("requestId", request.getRequestId())
				.add("assigned", request.getAssigneeId() != null).build());
		sendHistory(session, request.getRequestId(), userId);
	}

	/** Gán cho điều hành viên online đang giữ ít cuộc chat nhất */
	private boolean assign(Integer requestId) {
		Integer best = null;
		long bestCount = Long.MAX_VALUE;
		for (Integer id : presence.findOnlineIds()) {
			if (!IConstants.ROLE_OPERATOR.equals(
					accountService.findUser(id).getRoleName())) {
				continue;
			}
			long count = supportService.findRequests(id).stream()
					.filter(r -> id.equals(r.getAssigneeId())).count();
			if (count < bestCount) {
				best = id;
				bestCount = count;
			}
		}
		// Ưu tiên người đã hỗ trợ khách này lần trước
		Integer last = supportService.findLastAssignee(requestId);
		if (last != null && presence.isOnline(last) && IConstants.ROLE_OPERATOR
				.equals(accountService.findUser(last).getRoleName())) {
			best = last;
		}
		if (best == null) {
			return false;
		}
		supportService.takeRequest(requestId, best);
		return true;
	}

	private void assignWaiting() {
		synchronized (ASSIGN_LOCK) {
			for (Integer id : presence.findOnlineIds()) {
				if (!IConstants.ROLE_OPERATOR.equals(
						accountService.findUser(id).getRoleName())) {
					continue;
				}
				for (SupportRequest r : supportService.findRequests(id)) {
					// Phòng SOS do người xử lý tự tiếp nhận, không tự gán
					if (r.getAssigneeId() == null && IConstants.REQUEST_TYPE_CHAT
							.equals(r.getRequestType())
							&& assign(r.getRequestId())) {
						notifyCustomer(r.getRequestId(), "assigned",
								r.getCustomerId());
					}
				}
				return;
			}
		}
	}

	private void deliver(SupportMessage message) {
		JsonObject data = Json.createObjectBuilder()
				.add("type", "message")
				.add("requestId", message.getRequestId())
				.add("message", toJson(message)).build();
		// Gửi cho mọi tab của khách và nhân viên; client tự lọc theo requestId
		for (Set<Session> set : SESSION_MAP.values()) {
			for (Session s : set) {
				if (canReceive(s, message.getRequestId())) {
					send(s, data);
				}
			}
		}
		pushLists();
	}

	private void autoReply(Integer requestId, String question) {
		SupportMessage reply = supportService.autoReply(requestId, question);
		if (reply != null) {
			deliver(reply);
		}
	}

	private boolean canReceive(Session s, Integer requestId) {
		Integer userId = (Integer) s.getUserProperties().get("userId");
		if (isStaff((String) s.getUserProperties().get("role"))) {
			return supportService.findRequests(userId).stream()
					.anyMatch(r -> r.getRequestId().equals(requestId));
		}
		return requestId.equals(s.getUserProperties().get("requestId"));
	}

	/** Gọi từ trang SOS: đưa khách vào phòng SOS hoặc báo đã đóng, làm mới danh sách */
	public static void refresh(Integer customerId) {
		ChatEndpoint endpoint = lastInstance;
		if (endpoint != null) {
			endpoint.handleRefresh(customerId);
		}
	}

	private void handleRefresh(Integer customerId) {
		SupportRequest last = supportService.findLastChat(customerId);
		if (last != null) {
			if (IConstants.REQUEST_CLOSED.equals(last.getStatus())) {
				notifyCustomer(last.getRequestId(), "closed");
			} else {
				for (Session s : SESSION_MAP.getOrDefault(customerId, Set.of())) {
					attach(s, last, customerId);
				}
			}
		}
		pushLists();
	}

	/** Làm mới danh sách của nhân viên sau khi chuyển phiên vãng lai */
	public static void refreshLists() {
		ChatEndpoint endpoint = lastInstance;
		if (endpoint != null) {
			endpoint.pushLists();
		}
	}

	/** Gọi từ ChatSweeper sau khi hệ thống tự đóng hoặc trả phiên về hàng chờ */
	public static void afterSweep(List<SupportRequest> closed,
			List<SupportRequest> released) {
		ChatEndpoint endpoint = lastInstance;
		if (endpoint != null) {
			endpoint.handleSweep(closed, released);
		}
	}

	private void handleSweep(List<SupportRequest> closed,
			List<SupportRequest> released) {
		for (SupportRequest r : closed) {
			notifyCustomer(r.getRequestId(), "closed");
		}
		for (SupportRequest r : released) {
			notifyCustomer(r.getRequestId(), "queued");
		}
		assignWaiting();
		pushLists();
	}

	/** Báo "đang nhập" cho phía bên kia, không lưu gì */
	private void relayTyping(Session from, int requestId) {
		boolean fromStaff = isStaff((String) from.getUserProperties().get("role"));
		JsonObject data = Json.createObjectBuilder()
				.add("type", "typing").add("requestId", requestId).build();
		for (Set<Session> set : SESSION_MAP.values()) {
			for (Session s : set) {
				boolean toStaff = isStaff((String) s.getUserProperties().get("role"));
				if (s != from && (toStaff ? canReceive(s, requestId)
						: fromStaff && Integer.valueOf(requestId).equals(
						s.getUserProperties().get("requestId")))) {
					send(s, data);
				}
			}
		}
	}

	private void notifyCustomer(Integer requestId, String type) {
		notifyCustomer(requestId, type, null);
	}

	private void notifyCustomer(Integer requestId, String type,
			Integer customerId) {
		JsonObject data = Json.createObjectBuilder()
				.add("type", type).add("requestId", requestId).build();
		for (Set<Session> set : SESSION_MAP.values()) {
			for (Session s : set) {
				if (requestId.equals(s.getUserProperties().get("requestId"))) {
					send(s, data);
				}
			}
		}
	}

	private void pushLists() {
		SESSION_MAP.forEach((userId, set) -> {
			for (Session s : set) {
				if (!isStaff((String) s.getUserProperties().get("role"))) {
					continue;
				}
				JsonArrayBuilder items = Json.createArrayBuilder();
				Set<Integer> shown = new HashSet<Integer>();
				for (SupportRequest r : supportService.findRequests(userId)) {
					shown.add(r.getCustomerId());
					items.add(toItem(r, userId));
				}
				// Phiên đã đóng: mỗi khách một dòng, bỏ khách đang có phiên mở
				for (SupportRequest r
						: supportService.findClosedRequests(userId)) {
					// Mỗi phiên vãng lai là một người khác nhau, không gộp
					if (shown.add(r.getCustomerId()) || isGuestRoom(r)) {
						items.add(toItem(r, userId));
					}
				}
				send(s, Json.createObjectBuilder()
						.add("type", "list").add("items", items).build());
			}
		});
	}

	private JsonObjectBuilder toItem(SupportRequest r, Integer staffId) {
		boolean closed = IConstants.REQUEST_CLOSED.equals(r.getStatus());
		UserAccount customer = accountService.findUser(r.getCustomerId());
		return Json.createObjectBuilder()
				.add("requestId", r.getRequestId())
				.add("name", isGuestRoom(r)
						? supportService.findGuestLabel(r.getRequestId())
						+ " (vãng lai #" + r.getRequestId() + ")"
						: String.valueOf(customer.getFullName()))
				.add("closed", closed)
				.add("sos", IConstants.REQUEST_TYPE_SOS.equals(r.getRequestType()))
				.add("mine", !closed && staffId.equals(r.getAssigneeId()))
				.add("waiting", !closed && r.getAssigneeId() == null);
	}

	private boolean isGuestRoom(SupportRequest r) {
		return supportService.findGuestChat(r.getRequestId()) != null;
	}

	private void sendHistory(Session session, Integer requestId,
			Integer userId) {
		JsonArrayBuilder items = Json.createArrayBuilder();
		for (SupportMessage m : supportService.findHistory(requestId, userId,
				HISTORY_LIMIT)) {
			items.add(toJson(m));
		}
		send(session, Json.createObjectBuilder()
				.add("type", "history").add("requestId", requestId)
				.add("messages", items).build());
	}

	private JsonObjectBuilder toJson(SupportMessage m) {
		return Json.createObjectBuilder()
				.add("id", m.getMessageId())
				.add("requestId", m.getRequestId())
				.add("senderId", m.getSenderId())
				.add("content", m.getContent())
				.add("messageType", m.getMessageType())
				.add("sentAt", m.getSentAt().toString());
	}

	private void send(Session session, JsonObject data) {
		synchronized (session) {
			try {
				if (session.isOpen()) {
					session.getBasicRemote().sendText(data.toString());
				}
			} catch (IOException e) {
				// Client sẽ kết nối lại và tải lại lịch sử
				LOG.log(Level.FINE, "Không gửi được", e);
			}
		}
	}

	private void run(Session session, Runnable action) {
		try {
			action.run();
		} catch (BusinessException e) {
			sendError(session, e.getMessage());
		} catch (RuntimeException e) {
			LOG.log(Level.SEVERE, "Lỗi chat", e);
			sendError(session, "Có lỗi, vui lòng thử lại");
		}
	}

	private void sendError(Session session, String text) {
		send(session, Json.createObjectBuilder()
				.add("type", "error").add("text", text).build());
	}

	private boolean isLoggedIn(Session session, Integer userId) {
		try {
			HttpSession http = (HttpSession) session.getUserProperties()
					.get("http");
			return userId.equals(http.getAttribute("userId"));
		} catch (IllegalStateException e) {
			return false;
		}
	}

	private boolean isStaff(String role) {
		return IConstants.ROLE_OPERATOR.equals(role)
				|| IConstants.ROLE_ADMIN.equals(role)
				|| IConstants.ROLE_GUIDE.equals(role);
	}
}
