//--------------------------- MAIN ---------------------------//
//  Filename	:	ReadinessItem.java
//  Purpose		:	Một điều kiện để sự kiện sang bước kế tiếp
//  Create date	:	20/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events
package com.antravel.event.service;

import java.io.Serializable;


/**
 * Một dòng trong danh sách "việc cần xong" trước khi sự kiện sang bước kế
 * tiếp. Giao diện dùng để hiện dấu tích, service dùng để chặn chuyển bước,
 * nên hai bên luôn dùng chung một luật và không bao giờ lệch nhau.
 * @author Project Team
 */
public class ReadinessItem implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	private final String label;
	private final boolean done;
	private final String message;


	// Constructors -------------------------------------------------

	/**
	 * Tạo một điều kiện
	 * @author Project Team
	 * @param label Câu mô tả điều kiện, hiện cho người dùng
	 * @param done true nếu điều kiện đã đạt
	 * @param message Câu báo khi chưa đạt mà vẫn chuyển bước
	 */
	public ReadinessItem(String label, boolean done, String message) {
		this.label = label;
		this.done = done;
		this.message = message;
	}


	// Getters and Setters ----------------------------------------

	public String getLabel() {
		return label;
	}

	public boolean isDone() {
		return done;
	}

	public String getMessage() {
		return message;
	}
}
