//--------------------------- MAIN ---------------------------//
//  Filename	:	PushDispatcher.java
//  Purpose		:	Dinh ky day thong bao moi toi thiet bi
//  Create date	:	26/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.service;

import jakarta.ejb.EJB;
import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Cứ 5 giây gửi các thông báo mới. Việc gọi mạng nằm ngoài giao dịch để
 * không khóa bảng Notification.
 * @author Project Team
 */
@Singleton
@Startup
public class PushDispatcher {

	private static final Logger LOG =
			Logger.getLogger(PushDispatcher.class.getName());

	@EJB
	private PushQueue pushQueue;


	// Methods ---------------------------------------------------

	/**
	 * Chưa cấu hình khóa VAPID thì không làm gì.
	 * @author Project Team
	 */
	@Schedule(hour = "*", minute = "*", second = "*/5", persistent = false)
	@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
	public void dispatch() {
		List<PushMessage> messageList = null;

		if (WebPushClient.findPublicKey() == null) {
			return;
		}
		try {
			messageList = pushQueue.takePending();
			if (!messageList.isEmpty()) {
				pushQueue.removeExpired(WebPushClient.send(messageList));
			}
		} catch (RuntimeException e) {
			LOG.log(Level.WARNING, "Khong day duoc thong bao", e);
		}
	}
}
