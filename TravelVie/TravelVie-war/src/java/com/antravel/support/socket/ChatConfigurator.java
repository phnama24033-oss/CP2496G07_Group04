//--------------------------- MAIN ---------------------------//
//  Filename	:	ChatConfigurator.java
//  Purpose		:	Lấy phiên đăng nhập khi mở WebSocket
//  Create date	:	14/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.socket;

import jakarta.servlet.http.HttpSession;
import jakarta.websocket.HandshakeResponse;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpointConfig;
import java.net.URI;
import java.util.List;

/**
 * Chỉ nhận kết nối cùng nguồn (chống trang khác mượn cookie của người dùng).
 * @author Project Team
 */
public class ChatConfigurator extends ServerEndpointConfig.Configurator {

	@Override
	public void modifyHandshake(ServerEndpointConfig config,
			HandshakeRequest request, HandshakeResponse response) {
		HttpSession session = (HttpSession) request.getHttpSession();
		String origin = first(request, "origin");
		String host = first(request, "host");
		config.getUserProperties().remove("httpSession");
		if (session != null && origin != null && host != null
				&& host.equalsIgnoreCase(URI.create(origin).getAuthority())) {
			config.getUserProperties().put("httpSession", session);
		}
	}

	private String first(HandshakeRequest request, String name) {
		for (String key : request.getHeaders().keySet()) {
			List<String> values = request.getHeaders().get(key);
			if (key.equalsIgnoreCase(name) && !values.isEmpty()) {
				return values.get(0);
			}
		}
		return null;
	}
}
