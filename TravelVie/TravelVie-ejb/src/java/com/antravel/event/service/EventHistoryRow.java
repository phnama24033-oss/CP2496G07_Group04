//--------------------------- MAIN ---------------------------//
//  Filename	:	EventHistoryRow.java
//  Purpose		:	Một dòng lịch sử thay đổi của sự kiện (đọc từ AuditLog)
//  Create date	:	20/12/2026
//  Author		:	Nhóm event
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.event.service;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Một dòng lịch sử của sự kiện: ai làm gì, lúc nào.
 * @author Nhóm event
 */
public class EventHistoryRow implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	private LocalDateTime at;
	private String userName = "";
	private String title = "";
	private String detail = "";


	// Constructors -------------------------------------------------

	public EventHistoryRow() {
		// Implementation go here
	}

	public EventHistoryRow(LocalDateTime at, String userName, String title,
			String detail) {
		this.at = at;
		this.userName = userName;
		this.title = title;
		this.detail = detail;
	}


	// Getters and Setters ----------------------------------------

	public LocalDateTime getAt() {
		return at;
	}

	public String getUserName() {
		return userName;
	}

	public String getTitle() {
		return title;
	}

	public String getDetail() {
		return detail;
	}
}
