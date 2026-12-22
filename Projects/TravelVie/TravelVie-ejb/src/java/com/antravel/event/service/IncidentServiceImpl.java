//--------------------------- MAIN ---------------------------//
//  Filename	:	IncidentServiceImpl.java
//  Purpose		:	Cai dat IncidentService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	14/12/2026
//  Content		:	Cài đặt ghi nhận và xử lý sự cố
//  ChangedSign	:	@event

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Kiểm tra người ghi nhận, người xử lý có tham gia sự kiện
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.entity.EventIncident;
import com.antravel.entity.EventPlan;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt IncidentService: ghi nhận sự cố phát sinh và cách xử lý trong lúc
 * chuẩn bị, tổ chức sự kiện.
 * @author Project Team
 */
@Stateless
public class IncidentServiceImpl extends AbstractEventService
		implements IncidentService {

	private static final int MAX_TEXT_LENGTH = 1000;


	// Methods ---------------------------------------------------

	@Override
	public EventIncident recordIncident(EventIncident incident) {
		EventIncident target = new EventIncident();
		EventPlan plan = null;
		String description = null;
		String resolution = null;

		check(incident != null, "Thiếu thông tin sự cố.");
		plan = requireEvent(incident.getEventId());
		checkStatus(plan, LIVE_STATUS_LIST,
				"Chỉ ghi nhận sự cố khi sự kiện đang chuẩn bị hoặc đang "
				+ "tổ chức.");
		check(incident.getReporterId() != null, "Thiếu người ghi nhận.");
		check(isParticipant(plan, incident.getReporterId()),
				"Chỉ điều hành phụ trách hoặc người được giao việc của "
				+ "sự kiện mới ghi nhận được sự cố.");
		description = incident.getDescription() == null ? ""
				: incident.getDescription().trim();
		resolution = incident.getResolution() == null ? ""
				: incident.getResolution().trim();
		check(!description.isEmpty() && description.length() <= MAX_TEXT_LENGTH,
				"Mô tả sự cố không được trống và tối đa " + MAX_TEXT_LENGTH
				+ " ký tự.");
		check(resolution.length() <= MAX_TEXT_LENGTH,
				"Cách xử lý tối đa " + MAX_TEXT_LENGTH + " ký tự.");
		target.setEventId(incident.getEventId());
		target.setReporterId(incident.getReporterId());
		target.setDescription(description);
		target.setResolution(resolution.isEmpty() ? null : resolution);
		em.persist(target);
		return target;
	}

	@Override
	public void resolveIncident(Integer incidentId, String resolution,
			Integer actorId) {
		EventIncident incident = null;
		EventPlan plan = null;
		String text = resolution == null ? "" : resolution.trim();

		check(incidentId != null, "Thiếu mã sự cố.");
		incident = require(EventIncident.class, incidentId,
				"Không tìm thấy sự cố.");
		plan = requireEvent(incident.getEventId());
		checkStatus(plan, LIVE_STATUS_LIST,
				"Chỉ ghi cách xử lý khi sự kiện đang chuẩn bị hoặc đang "
				+ "tổ chức.");
		check(isParticipant(plan, actorId),
				"Chỉ điều hành phụ trách hoặc người được giao việc của "
				+ "sự kiện mới ghi được cách xử lý.");
		check(!text.isEmpty() && text.length() <= MAX_TEXT_LENGTH,
				"Cách xử lý không được trống và tối đa " + MAX_TEXT_LENGTH
				+ " ký tự.");
		incident.setResolution(text);
	}

	@Override
	public List<EventIncident> findIncidents(Integer eventId) {
		return em.createQuery("SELECT i FROM EventIncident i "
				+ "WHERE i.eventId = :eventId "
				+ "ORDER BY i.createdAt, i.incidentId", EventIncident.class)
				.setParameter("eventId", eventId).getResultList();
	}
}
