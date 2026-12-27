//--------------------------- MAIN ---------------------------//
//  Filename	:	TourText.java
//  Purpose		:	Lấy chữ giao diện theo ngôn ngữ đang chọn
//  Create date	:	26/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.controller;

import com.antravel.common.IConstants;
import jakarta.faces.context.FacesContext;
import java.text.MessageFormat;
import java.util.List;

/**
 * Chữ giao diện cho biểu đồ và số liệu của module tour.
 * @author Project Team
 */
final class TourText {

	static final List<String> TOUR_STATUSES = List.of(
			IConstants.TOUR_APPROVED, IConstants.TOUR_PENDING,
			IConstants.TOUR_DRAFT, IConstants.TOUR_REJECTED,
			IConstants.TOUR_PAUSED, IConstants.TOUR_SUSPENDED);
	static final List<String> DEPARTURE_STATUSES = List.of(
			IConstants.DEPARTURE_SCHEDULED, IConstants.DEPARTURE_RUNNING,
			IConstants.DEPARTURE_FINISHED, IConstants.DEPARTURE_CANCELLED);

	private static final int SHORT_LENGTH = 24;

	private TourText() {
	}

	/**
	 * Lấy chữ theo khóa trong messages.properties.
	 * @param key Khóa
	 * @param values Giá trị điền vào {0}, {1}...
	 * @return Chữ hiển thị
	 */
	static String get(String key, Object... values) {
		FacesContext context = FacesContext.getCurrentInstance();
		String text = context.getApplication()
				.getResourceBundle(context, "msg").getString(key);
		return values.length == 0 ? text : MessageFormat.format(text, values);
	}

	/**
	 * Rút gọn tên dài để làm nhãn trục.
	 * @param text Tên đầy đủ
	 * @return Tên tối đa 24 ký tự
	 */
	static String shorten(String text) {
		return text.length() <= SHORT_LENGTH ? text
				: text.substring(0, SHORT_LENGTH - 1).trim() + "…";
	}
}
