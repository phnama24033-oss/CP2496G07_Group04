//--------------------------- MAIN ---------------------------//
//  Filename	:	ChatSweeper.java
//  Purpose		:	Tự đóng phiên chat và trả phiên bị kẹt về hàng chờ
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

import com.antravel.entity.SupportRequest;
import com.antravel.support.service.ChatPresenceBean;
import com.antravel.support.service.SupportService;
import jakarta.annotation.Resource;
import jakarta.ejb.EJB;
import jakarta.enterprise.concurrent.ManagedScheduledExecutorService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Mỗi phút kiểm tra một lần. Đổi thời gian bằng tùy chọn JVM, ví dụ
 * -Dchat.idleMinutes=2 -Dchat.releaseMinutes=1 khi cần thử nhanh.
 * @author Project Team
 */
@WebListener
public class ChatSweeper implements ServletContextListener {

	/** Không có tin mới trong 24 giờ thì tự đóng phiên */
	private static final int IDLE_MINUTES = Integer.getInteger(
			"chat.idleMinutes", 24 * 60);
	/** Người phụ trách offline và khách chờ quá 3 phút thì trả về hàng chờ */
	private static final int RELEASE_MINUTES = Integer.getInteger(
			"chat.releaseMinutes", 3);
	private static final Logger LOG =
			Logger.getLogger(ChatSweeper.class.getName());

	@Resource
	private ManagedScheduledExecutorService executor;

	@EJB
	private SupportService supportService;

	@EJB
	private ChatPresenceBean presence;

	private ScheduledFuture<?> task;

	@Override
	public void contextInitialized(ServletContextEvent event) {
		task = executor.scheduleWithFixedDelay(this::sweep, 1, 1,
				TimeUnit.MINUTES);
	}

	@Override
	public void contextDestroyed(ServletContextEvent event) {
		if (task != null) {
			task.cancel(false);
		}
	}

	private void sweep() {
		try {
			List<SupportRequest> released = supportService.releaseUnanswered(
					presence.findOnlineIds(), RELEASE_MINUTES);
			List<SupportRequest> closed = supportService.closeIdle(IDLE_MINUTES);
			if (!released.isEmpty() || !closed.isEmpty()) {
				ChatEndpoint.afterSweep(closed, released);
			}
		} catch (RuntimeException e) {
			// Lỗi một lần không được làm dừng các lần sau
			LOG.log(Level.WARNING, "Lỗi dọn phiên chat", e);
		}
	}
}
