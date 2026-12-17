//--------------------------- MAIN ---------------------------//
//  Filename	:	AiResult.java
//  Purpose		:	Kết quả AI đã chuẩn hóa: tóm tắt, các dòng đề xuất, lưu ý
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
import java.util.ArrayList;
import java.util.List;

/**
 * Kết quả AI đã chuẩn hóa, lưu trong AiSuggestion.response dưới dạng JSON.
 * @author Project Team
 */
public class AiResult implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	private String featureCode = "";
	private String summary = "";
	private List<AiItem> itemList = new ArrayList<AiItem>();
	private List<String> noteList = new ArrayList<String>();


	// Constructors -------------------------------------------------

	public AiResult() {
		// Implementation go here
	}


	// Methods ---------------------------------------------------

	/**
	 * Tổng số tiền của các dòng có amount (dùng cho dự toán, phương án).
	 * @author Project Team
	 * @return Tổng tiền
	 */
	public BigDecimal getTotalAmount() {
		BigDecimal total = BigDecimal.ZERO;

		for (AiItem item : itemList) {
			if (item.getAmount() != null) {
				total = total.add(item.getAmount());
			}
		}
		return total;
	}

	/** @return true nếu có ít nhất một dòng có số tiền */
	public boolean isHasAmount() {
		for (AiItem item : itemList) {
			if (item.getAmount() != null) {
				return true;
			}
		}
		return false;
	}


	// Getters and Setters ----------------------------------------

	public String getFeatureCode() {
		return featureCode;
	}

	public void setFeatureCode(String featureCode) {
		this.featureCode = featureCode;
	}

	public String getSummary() {
		return summary;
	}

	public void setSummary(String summary) {
		this.summary = summary;
	}

	public List<AiItem> getItemList() {
		return itemList;
	}

	public void setItemList(List<AiItem> itemList) {
		this.itemList = itemList;
	}

	public List<String> getNoteList() {
		return noteList;
	}

	public void setNoteList(List<String> noteList) {
		this.noteList = noteList;
	}
}
