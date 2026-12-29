package com.antravel.event.service;

import java.io.Serializable;
import java.time.LocalDateTime;

public final class EventArticleOption implements Serializable {

	private static final long serialVersionUID = 1L;

	private final Integer eventId;
	private final String eventName;
	private final String eventType;
	private final LocalDateTime startAt;
	private final String status;

	public EventArticleOption(Integer eventId, String eventName,
			String eventType, LocalDateTime startAt, String status) {
		this.eventId = eventId;
		this.eventName = eventName;
		this.eventType = eventType;
		this.startAt = startAt;
		this.status = status;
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

	public LocalDateTime getStartAt() {
		return startAt;
	}

	public String getStatus() {
		return status;
	}

	public String getStatusLabel() {
		switch (status) {
		case "DRAFT":
			return "Bản nháp";
		case "PENDING":
			return "Chờ duyệt";
		case "APPROVED":
			return "Đã duyệt";
		case "REJECTED":
			return "Bị từ chối";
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

	public boolean isLinkable() {
		return !"CANCELLED".equals(status);
	}
}
