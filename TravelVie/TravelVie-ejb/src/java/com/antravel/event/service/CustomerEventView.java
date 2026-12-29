//--------------------------- MAIN ---------------------------//
//  Filename	:	CustomerEventView.java
//  Purpose		:	Du lieu su kien duoc phep hien thi cho khach hang
//  Create date	:	22/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events
package com.antravel.event.service;

import com.antravel.entity.DmPlace;
import com.antravel.entity.EventCustomerAccess;
import com.antravel.entity.EventPlan;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Chỉ chứa thông tin công khai; không trả dự toán hay dữ liệu điều hành.
 * @author Project Team
 */
public class CustomerEventView implements Serializable {

	private static final long serialVersionUID = 1L;

	private final Integer accessId;
	private final Integer eventId;
	private final String eventName;
	private final String eventType;
	private final String status;
	private final Integer guestCount;
	private final LocalDateTime startAt;
	private final LocalDateTime endAt;
	private final String placeName;
	private final String placeAddress;
	private final String accessRole;
	private final String accessStatus;
	private final boolean published;

	public CustomerEventView(EventPlan event, EventCustomerAccess access,
			DmPlace place) {
		accessId = access.getAccessId();
		eventId = event.getEventId();
		eventName = event.getEventName();
		eventType = event.getEventType();
		status = event.getStatus();
		guestCount = event.getGuestCount();
		startAt = event.getStartAt();
		endAt = event.getEndAt();
		accessRole = access.getAccessRole();
		accessStatus = access.getAccessStatus();
		published = event.getCustomerPublishedAt() != null;
		placeName = published && place != null ? place.getPlaceName() : null;
		placeAddress = published && place != null
				? locationAddress(place) : null;
	}

	private static String locationAddress(DmPlace place) {
		String address = place.getAddress() == null ? ""
				: place.getAddress().trim();
		String province = place.getProvince() == null ? ""
				: place.getProvince().trim();

		if (address.isEmpty()) {
			return province;
		}
		return province.isEmpty() ? address : address + ", " + province;
	}

	public Integer getAccessId() {
		return accessId;
	}

	public Integer getEventId() {
		return eventId;
	}

	public String getEventName() {
		return eventName;
	}

	public String getEventType() {
		return eventType;
	}

	public String getStatus() {
		return status;
	}

	public String getStatusLabel() {
		switch (status) {
		case "APPROVED":
			return "Đã xác nhận";
		case "PREPARING":
			return "Đang chuẩn bị";
		case "RUNNING":
			return "Đang diễn ra";
		case "COMPLETED":
			return "Đã hoàn thành";
		case "CANCELLED":
			return "Đã hủy";
		default:
			return "Đang cập nhật";
		}
	}

	public Integer getGuestCount() {
		return guestCount;
	}

	public LocalDateTime getStartAt() {
		return startAt;
	}

	public LocalDateTime getEndAt() {
		return endAt;
	}

	public String getPlaceName() {
		return placeName;
	}

	public String getPlaceAddress() {
		return placeAddress;
	}

	public String getAccessRole() {
		return accessRole;
	}

	public String getAccessStatus() {
		return accessStatus;
	}

	public boolean isPublished() {
		return published;
	}
}
