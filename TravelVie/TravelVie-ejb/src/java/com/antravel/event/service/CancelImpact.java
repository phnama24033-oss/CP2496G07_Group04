//--------------------------- MAIN ---------------------------//
//  Filename	:	CancelImpact.java
//  Purpose		:	Ảnh hưởng của việc hủy sự kiện tới các dịch vụ đã xác nhận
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
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Các dịch vụ đã được đối tác xác nhận, cần báo lại khi hủy hoặc dời lịch.
 * @author Nhóm event
 */
public class CancelImpact implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	private int confirmedCount;
	private BigDecimal confirmedTotal = BigDecimal.ZERO;
	private List<String> itemList = new ArrayList<String>();


	// Methods ---------------------------------------------------

	/**
	 * Thêm một dịch vụ đã xác nhận
	 * @author Nhóm event
	 * @param text Mô tả dịch vụ, ví dụ "Âm thanh - Công ty A"
	 * @param amount Số tiền đã xác nhận
	 */
	public void add(String text, BigDecimal amount) {
		confirmedCount++;
		confirmedTotal = confirmedTotal.add(amount);
		itemList.add(text);
	}

	/** @return true nếu có dịch vụ đã xác nhận với đối tác */
	public boolean isAny() {
		return confirmedCount > 0;
	}


	// Getters and Setters ----------------------------------------

	public int getConfirmedCount() {
		return confirmedCount;
	}

	public BigDecimal getConfirmedTotal() {
		return confirmedTotal;
	}

	public List<String> getItemList() {
		return itemList;
	}
}
