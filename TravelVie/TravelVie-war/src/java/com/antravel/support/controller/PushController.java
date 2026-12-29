//--------------------------- MAIN ---------------------------//
//  Filename	:	PushController.java
//  Purpose		:	Backing bean trang cai dat thong bao (HT_CNThongBao)
//  Create date	:	26/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.controller;

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.support.service.NoticeService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Bật, tắt từng loại thông báo đẩy. SOS luôn bật.
 * @author Project Team
 */
@Named
@ViewScoped
public class PushController extends BaseController implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final List<String> TYPE_LIST = List.of(
			IConstants.NOTICE_CHAT, IConstants.NOTICE_EVENT,
			IConstants.NOTICE_BOOKING_INFO, IConstants.NOTICE_DELAY,
			IConstants.NOTICE_SCHEDULE_CHANGE, IConstants.NOTICE_WEATHER,
			IConstants.NOTICE_EMERGENCY, IConstants.NOTICE_CANCEL,
			IConstants.NOTICE_REVIEW_REMINDER, IConstants.NOTICE_GENERAL);

	// Private variables ---------------------------------------------

	@EJB
	private NoticeService noticeService;

	private List<String> enabledList = new ArrayList<String>();


	// Constructors -------------------------------------------------

	public PushController() {
	}


	// Listeners -------------------------------------------------

	/**
	 * Nạp lựa chọn hiện tại của người dùng.
	 * @author Project Team
	 */
	@PostConstruct
	public void initialize() {
		enabledList = new ArrayList<String>(TYPE_LIST);
		runAction(() -> enabledList.removeAll(
				noticeService.findMutedTypes(getCurrentUserId())), null);
	}

	/**
	 * Khi người dùng nhấn Lưu.
	 * @author Project Team
	 */
	public void actionSave() {
		List<String> mutedList = new ArrayList<String>(TYPE_LIST);

		mutedList.removeAll(enabledList);
		runAction(() -> noticeService.saveMutedTypes(getCurrentUserId(),
				mutedList), "Đã lưu cài đặt thông báo.");
	}


	// Getters and Setters ----------------------------------------

	public List<String> getTypeList() {
		return TYPE_LIST;
	}

	public List<String> getEnabledList() {
		return enabledList;
	}

	public void setEnabledList(List<String> enabledList) {
		this.enabledList = enabledList;
	}
}
