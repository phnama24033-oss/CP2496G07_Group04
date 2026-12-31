//--------------------------- MAIN ---------------------------//
//  Filename	:	TourPlanWarning.java
//  Purpose		:	Một cảnh báo của phương án tour
//  Create date	:	31/12/2026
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

/**
 * Cảnh báo kèm mức độ để người tạo tour biết việc nào phải xử lý trước.
 * @author Project Team
 */
public final class TourPlanWarning implements Serializable {

	private static final long serialVersionUID = 1L;

	/** Mức độ, khai báo từ nặng đến nhẹ để sắp xếp theo thứ tự enum. */
	public enum Level {
		/** Không bán được, lỗ tiền hoặc không gửi duyệt được. */
		DANGER,
		/** Nên xem lại trước khi gửi duyệt. */
		WARNING,
		/** Thông tin để biết. */
		INFO
	}

	private final Level level;
	private final String message;

	TourPlanWarning(Level level, String message) {
		this.level = level;
		this.message = message;
	}

	public Level getLevel() {
		return level;
	}

	public String getMessage() {
		return message;
	}
}
