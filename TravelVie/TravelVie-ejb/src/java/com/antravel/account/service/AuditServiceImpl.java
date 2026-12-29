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
import com.antravel.common.IConstants;
import com.antravel.entity.AuditLog;
import jakarta.ejb.Stateless;
import jakarta.persistence.TypedQuery;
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

	private static final int MAX_RESULT = 500;


	// Methods ---------------------------------------------------

	@Override
	public void writeLog(Integer userId, String moduleName, String actionName,
			String recordId, String oldData, String newData) {
		AuditLog log = new AuditLog();

		check(userId != null, "Thiếu người thực hiện.");
		check(moduleName != null && !moduleName.trim().isEmpty()
				&& moduleName.length() <= 50, "Tên module không hợp lệ.");
		check(IConstants.ACTION_INSERT.equals(actionName)
				|| IConstants.ACTION_UPDATE.equals(actionName)
				|| IConstants.ACTION_DELETE.equals(actionName),
				"Hành động không hợp lệ.");
		check(recordId != null && !recordId.trim().isEmpty(),
				"Thiếu mã bản ghi.");
		log.setUserId(userId);
		log.setModuleName(moduleName.trim());
		log.setActionName(actionName);
		log.setRecordId(recordId.trim());
		log.setOldData(oldData);
		log.setNewData(newData);
		em.persist(log);
	}

	/** Mới nhất trước, tối đa 500 dòng. Tham số null thì không lọc. */
	@Override
	public List<AuditLog> findLogs(Integer userId, String moduleName,
			String actionName, LocalDateTime fromTime, LocalDateTime toTime) {
		StringBuilder jpql = new StringBuilder(
				"SELECT l FROM AuditLog l WHERE 1 = 1");
		TypedQuery<AuditLog> query = null;

		if (userId != null) {
			jpql.append(" AND l.userId = :userId");
		}
		if (moduleName != null && !moduleName.trim().isEmpty()) {
			jpql.append(" AND l.moduleName = :moduleName");
		}
		if (actionName != null && !actionName.trim().isEmpty()) {
			jpql.append(" AND l.actionName = :actionName");
		}
		if (fromTime != null) {
			jpql.append(" AND l.createdAt >= :fromTime");
		}
		if (toTime != null) {
			jpql.append(" AND l.createdAt <= :toTime");
		}
		jpql.append(" ORDER BY l.createdAt DESC, l.logId DESC");
		query = em.createQuery(jpql.toString(), AuditLog.class);
		if (userId != null) {
			query.setParameter("userId", userId);
		}
		if (moduleName != null && !moduleName.trim().isEmpty()) {
			query.setParameter("moduleName", moduleName.trim());
		}
		if (actionName != null && !actionName.trim().isEmpty()) {
			query.setParameter("actionName", actionName.trim());
		}
		if (fromTime != null) {
			query.setParameter("fromTime", fromTime);
		}
		if (toTime != null) {
			query.setParameter("toTime", toTime);
		}
		return query.setMaxResults(MAX_RESULT).getResultList();
	}

	/** Mới nhất trước, tối đa 200 dòng */
	@Override
	public List<AuditLog> findLogsByRecord(String moduleName,
			String recordId) {
		check(moduleName != null && recordId != null,
				"Thiếu module hoặc mã bản ghi.");
		return em.createQuery("SELECT l FROM AuditLog l "
				+ "WHERE l.moduleName = :moduleName AND l.recordId = :recordId "
				+ "ORDER BY l.createdAt DESC, l.logId DESC", AuditLog.class)
				.setParameter("moduleName", moduleName.trim())
				.setParameter("recordId", recordId.trim())
				.setMaxResults(200).getResultList();
	}

	@Override
	public AuditLog findLog(Long logId) {
		return require(AuditLog.class, logId,
				"Không tìm thấy dòng nhật ký.");
	}

	/** @return Danh sách tên module đã có trong nhật ký, để lọc */
	@Override
	public List<String> findModuleNames() {
		return em.createQuery("SELECT DISTINCT l.moduleName FROM AuditLog l "
				+ "ORDER BY l.moduleName", String.class).getResultList();
	}
}
