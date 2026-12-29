//--------------------------- MAIN ---------------------------//
//  Filename	:	AiItem.java
//  Purpose		:	Một dòng kết quả do AI đề xuất (hạng mục, công việc, rủi ro...)
//  Create date	:	16/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	16/12/2026
//  Content		:	Tích hợp AI Gemini hỗ trợ tổ chức sự kiện
//  ChangedSign	:	@event
package com.antravel.event.service;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Một dòng kết quả AI đề xuất. Tùy tác vụ mà dùng các trường khác nhau:
 * dự toán dùng amount, timeline dùng startAt/endAt/assigneeId, rủi ro dùng
 * priority.
 * @author Project Team
 */
public class AiItem implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	private String title = "";
	private String detail = "";
	private String groupName = "";
	private String partnerName = "";
	private int priority = 3;
	private Integer assigneeId;
	private BigDecimal amount;
	private LocalDateTime startAt;
	private LocalDateTime endAt;


	// Constructors -------------------------------------------------

	public AiItem() {
		// Implementation go here
	}


	// Getters and Setters ----------------------------------------

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getDetail() {
		return detail;
	}

	public void setDetail(String detail) {
		this.detail = detail;
	}

	public String getGroupName() {
		return groupName;
	}

	public void setGroupName(String groupName) {
		this.groupName = groupName;
	}

	public String getPartnerName() {
		return partnerName;
	}

	public void setPartnerName(String partnerName) {
		this.partnerName = partnerName;
	}

	public int getPriority() {
		return priority;
	}

	public void setPriority(int priority) {
		this.priority = priority;
	}

	public Integer getAssigneeId() {
		return assigneeId;
	}

	public void setAssigneeId(Integer assigneeId) {
		this.assigneeId = assigneeId;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public LocalDateTime getStartAt() {
		return startAt;
	}

	public void setStartAt(LocalDateTime startAt) {
		this.startAt = startAt;
	}

	public LocalDateTime getEndAt() {
		return endAt;
	}

	public void setEndAt(LocalDateTime endAt) {
		this.endAt = endAt;
	}
}
