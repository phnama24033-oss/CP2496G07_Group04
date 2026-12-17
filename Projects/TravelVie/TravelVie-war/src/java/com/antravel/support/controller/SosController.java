//--------------------------- MAIN ---------------------------//
//  Filename	:	SosController.java
//  Purpose		:	Backing bean cua cảnh báo khẩn cấp sos
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:	16/12/2026
//  Content		:	Backing bean các trang SOS
//  ChangedSign	:
package com.antravel.support.controller;

import com.antravel.account.service.AccountService;
import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.SosAlert;
import com.antravel.support.service.SosService;
import com.antravel.support.socket.ChatEndpoint;
import com.antravel.tour.service.DepartureService;
import com.antravel.tour.service.RosterService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Backing bean: Cảnh báo khẩn cấp SOS.
 * @author Project Team
 */
@Named
@ViewScoped
public class SosController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final DateTimeFormatter TIME_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	// Private variables ---------------------------------------------

	@EJB
	private SosService sosService;

	@EJB
	private AccountService accountService;

	@EJB
	private DepartureService departureService;

	@EJB
	private RosterService rosterService;

	private List<Departure> tripList = new ArrayList<Departure>();
	private List<SosAlert> alertList = new ArrayList<SosAlert>();
	private Map<Integer, String> nameMap = new HashMap<Integer, String>();
	private Integer departureId;
	private String message;
	private String latitude;
	private String longitude;
	private SosAlert selected;
	private String resultNote;
	private String noticeContent;
	private LocalDateTime fromTime;
	private LocalDateTime toTime;

	// Constructors -------------------------------------------------

	public SosController() {
		// Implementation go here
	}

	// Listeners -------------------------------------------------

	/** Tải dữ liệu theo vai trò của người đang đăng nhập */
	@PostConstruct
	public void init() {
		String role = getCurrentRole();
		Integer userId = getCurrentUserId();
		if (userId == null || role == null) {
			return;
		}
		toTime = LocalDateTime.now();
		fromTime = toTime.minusDays(30);
		if (IConstants.ROLE_CUSTOMER.equals(role)) {
			loadCustomer();
		} else if (IConstants.ROLE_GUIDE.equals(role)) {
			loadTrips();
			loadOpen();
		} else if (IConstants.ROLE_ADMIN.equals(role)) {
			loadOpen();
			actionSearch();
		} else {
			loadOpen();
		}
	}

	/** Khách gửi SOS */
	public void actionSend() {
		Integer userId = getCurrentUserId();
		if (runAction(() -> sosService.sendAlert(userId, departureId, message,
				parse(latitude), parse(longitude)),
				"Đã gửi SOS. Nhân viên sẽ liên hệ với bạn ngay.")) {
			message = null;
			latitude = null;
			longitude = null;
			ChatEndpoint.refresh(userId);
		}
		loadCustomer();
	}

	public void actionAccept(SosAlert alert) {
		if (runAction(() -> sosService.acceptAlert(getCurrentUserId(),
				alert.getSosId()), "Đã tiếp nhận cảnh báo")) {
			ChatEndpoint.refresh(alert.getCustomerId());
		}
		loadOpen();
	}

	public void preResolve(SosAlert alert) {
		selected = alert;
		resultNote = null;
	}

	public void actionCancelResolve() {
		selected = null;
	}

	public void actionResolve() {
		SosAlert alert = selected;
		if (runAction(() -> sosService.resolveAlert(getCurrentUserId(),
				alert.getSosId(), resultNote), "Đã đóng cảnh báo")) {
			selected = null;
			ChatEndpoint.refresh(alert.getCustomerId());
		}
		loadOpen();
	}

	/** Hướng dẫn viên gửi thông báo khẩn cho cả đoàn */
	public void actionSendNotice() {
		if (runAction(() -> sosService.sendEmergencyNotice(getCurrentUserId(),
				departureId, noticeContent), "Đã gửi thông báo khẩn cho đoàn")) {
			noticeContent = null;
		}
	}

	public void actionSearch() {
		runAction(() -> {
			alertList = sosService.findAlerts(fromTime, toTime);
			cacheNames();
		}, null);
	}

	/** Làm mới danh sách khi p:poll gọi */
	public void actionRefresh() {
		loadOpen();
	}

	// Methods ---------------------------------------------------

	private void loadCustomer() {
		Integer userId = getCurrentUserId();
		runAction(() -> {
			tripList = departureService.findRunningTrips(userId);
			alertList = sosService.findAlertsOfCustomer(userId);
		}, null);
	}

	private void loadOpen() {
		runAction(() -> {
			alertList = sosService.findOpenAlerts(getCurrentUserId());
			cacheNames();
		}, null);
	}

	/** Chuyến đang chạy mà hướng dẫn viên được phân công */
	private void loadTrips() {
		tripList = new ArrayList<Departure>();
		for (Departure d : rosterService.findSchedule(getCurrentUserId())) {
			if (IConstants.DEPARTURE_RUNNING.equals(d.getStatus())) {
				tripList.add(d);
			}
		}
	}

	private void cacheNames() {
		for (SosAlert a : alertList) {
			cacheName(a.getCustomerId());
			cacheName(a.getHandlerId());
		}
	}

	private void cacheName(Integer userId) {
		if (userId != null && !nameMap.containsKey(userId)) {
			nameMap.put(userId, accountService.findUser(userId).getFullName());
		}
	}

	private BigDecimal parse(String text) {
		try {
			return text == null || text.isBlank() ? null
					: new BigDecimal(text.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

	public String userName(Integer userId) {
		return userId == null ? "" : nameMap.getOrDefault(userId, "");
	}

	public String tripLabel(Departure d) {
		return "Chuyến #" + d.getDepartureId() + " - khởi hành "
				+ d.getStartAt().format(TIME_FORMAT);
	}

	public String mapUrl(SosAlert alert) {
		return "https://www.google.com/maps?q=" + alert.getLatitude()
				.toPlainString() + "," + alert.getLongitude().toPlainString();
	}

	public boolean hasLocation(SosAlert alert) {
		return alert.getLatitude() != null && alert.getLongitude() != null;
	}

	public String statusLabel(String status) {
		if (IConstants.SOS_NEW.equals(status)) {
			return "Mới";
		}
		return IConstants.SOS_ACCEPTED.equals(status) ? "Đang xử lý"
				: "Đã xử lý xong";
	}

	/** Chỉ điều hành và admin được đóng cảnh báo */
	public boolean isCanResolve() {
		return IConstants.ROLE_OPERATOR.equals(getCurrentRole())
				|| IConstants.ROLE_ADMIN.equals(getCurrentRole());
	}

	public long countByStatus(String status) {
		return alertList.stream().filter(a -> status.equals(a.getStatus()))
				.count();
	}

	// Getters and Setters ----------------------------------------

	public List<Departure> getTripList() {
		return tripList;
	}

	public List<SosAlert> getAlertList() {
		return alertList;
	}

	public Integer getDepartureId() {
		return departureId;
	}

	public void setDepartureId(Integer departureId) {
		this.departureId = departureId;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public String getLatitude() {
		return latitude;
	}

	public void setLatitude(String latitude) {
		this.latitude = latitude;
	}

	public String getLongitude() {
		return longitude;
	}

	public void setLongitude(String longitude) {
		this.longitude = longitude;
	}

	public SosAlert getSelected() {
		return selected;
	}

	public String getResultNote() {
		return resultNote;
	}

	public void setResultNote(String resultNote) {
		this.resultNote = resultNote;
	}

	public String getNoticeContent() {
		return noticeContent;
	}

	public void setNoticeContent(String noticeContent) {
		this.noticeContent = noticeContent;
	}

	public LocalDateTime getFromTime() {
		return fromTime;
	}

	public void setFromTime(LocalDateTime fromTime) {
		this.fromTime = fromTime;
	}

	public LocalDateTime getToTime() {
		return toTime;
	}

	public void setToTime(LocalDateTime toTime) {
		this.toTime = toTime;
	}
}
