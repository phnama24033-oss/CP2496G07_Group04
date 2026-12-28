//--------------------------- MAIN ---------------------------//
//  Filename	:	TripMessage.java
//  Purpose		:	Một tin nhắn giữa quản lý và hướng dẫn viên
//  Create date	:	28/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Một tin nhắn trong cuộc trò chuyện của chuyến, đã sẵn sàng để hiển thị.
 * @author Project Team
 */
public final class TripMessage implements Serializable {

	private static final long serialVersionUID = 1L;

	private final String senderName;
	private final String content;
	private final LocalDateTime sentAt;
	private final boolean mine;

	/**
	 * @param senderName Tên người gửi
	 * @param content Nội dung
	 * @param sentAt Thời điểm gửi
	 * @param mine true nếu do phía người đang xem gửi
	 */
	TripMessage(String senderName, String content, LocalDateTime sentAt,
			boolean mine) {
		this.senderName = senderName;
		this.content = content;
		this.sentAt = sentAt;
		this.mine = mine;
	}

	public String getSenderName() {
		return senderName;
	}

	public String getContent() {
		return content;
	}

	public LocalDateTime getSentAt() {
		return sentAt;
	}

	public boolean isMine() {
		return mine;
	}
}
