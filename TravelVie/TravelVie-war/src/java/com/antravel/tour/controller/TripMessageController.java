//--------------------------- MAIN ---------------------------//
//  Filename	:	TripMessageController.java
//  Purpose		:	Backing bean khung nhắn tin với hướng dẫn viên
//  Create date	:	28/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.controller;

import com.antravel.common.BaseController;
import com.antravel.tour.service.TripMessage;
import com.antravel.tour.service.TripMessageService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import org.primefaces.PrimeFaces;

/**
 * Backing bean: Quản lý nhắn tin với hướng dẫn viên của chuyến đang chạy.
 * @author Project Team
 */
@Named
@ViewScoped
public class TripMessageController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private TripMessageService tripMessageService;

	private List<TripMessage> messages = new ArrayList<TripMessage>();
	private Integer departureId;
	private Integer guideId;
	private String guideName;
	private String tourName;
	private String content;

	// Listeners -------------------------------------------------

	/**
	 * Mở cuộc trò chuyện với một hướng dẫn viên.
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên
	 * @param guideName Tên hướng dẫn viên
	 * @param tourName Tên tour
	 */
	public void actionOpen(Integer departureId, Integer guideId,
			String guideName, String tourName) {
		this.departureId = departureId;
		this.guideId = guideId;
		this.guideName = guideName;
		this.tourName = tourName;
		content = null;
		messages = new ArrayList<TripMessage>();
		PrimeFaces.current().ajax().addCallbackParam("messageReady",
				runAction(this::loadMessages, null));
	}

	/**
	 * Tải tin mới khi khung nhắn tin đang mở.
	 */
	public void refresh() {
		if (guideId != null) {
			runAction(this::loadMessages, null);
		}
	}

	/**
	 * Gửi tin nhắn, giữ nguyên nội dung đang soạn nếu gửi không được.
	 */
	public void actionSend() {
		if (runAction(() -> tripMessageService.send(departureId, guideId,
				getCurrentUserId(), content), null)) {
			content = null;
			refresh();
		}
	}

	// Methods ---------------------------------------------------

	private void loadMessages() {
		messages = tripMessageService.openThread(departureId, guideId,
				getCurrentUserId());
	}

	// Getters and Setters ----------------------------------------

	public List<TripMessage> getMessages() {
		return messages;
	}

	public Integer getDepartureId() {
		return departureId;
	}

	public String getGuideName() {
		return guideName;
	}

	public String getTourName() {
		return tourName;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}
}
