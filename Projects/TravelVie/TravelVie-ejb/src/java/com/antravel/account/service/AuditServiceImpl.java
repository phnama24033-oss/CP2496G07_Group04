//--------------------------- MAIN ---------------------------//
//  Filename	:	AuditServiceImpl.java
//  Purpose		:	Cai dat AuditService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.account.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.AuditLog;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cài đặt AuditService. Người phụ trách module account viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class AuditServiceImpl extends AbstractService
		implements AuditService {

	// Methods ---------------------------------------------------

	@Override
	public void writeLog(Integer userId, String moduleName, String actionName,
			String recordId, String oldData, String newData) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<AuditLog> findLogs(Integer userId, String moduleName,
			String actionName, LocalDateTime fromTime, LocalDateTime toTime) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public AuditLog findLog(Long logId) {
		// Implementation go here
		throw notImplemented();
	}
}
