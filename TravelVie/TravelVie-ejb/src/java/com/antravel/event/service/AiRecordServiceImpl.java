//--------------------------- MAIN ---------------------------//
//  Filename	:	AiRecordServiceImpl.java
//  Purpose		:	Cài đặt AiRecordService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	16/12/2026
//  Content		:	Tạo mới
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.AiSuggestion;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;

/**
 * Cài đặt AiRecordService.
 * @author Project Team
 */
@Stateless
public class AiRecordServiceImpl extends AbstractService
		implements AiRecordService {

	// Methods ---------------------------------------------------

	@Override
	public AiSuggestion save(AiSuggestion suggestion) {
		em.persist(suggestion);
		em.flush();
		return suggestion;
	}

	@Override
	public long countRecent(Integer userId, LocalDateTime since) {
		return em.createQuery("SELECT COUNT(a) FROM AiSuggestion a "
				+ "WHERE a.userId = :userId AND a.createdAt >= :since",
				Long.class)
				.setParameter("userId", userId)
				.setParameter("since", since).getSingleResult();
	}
}
