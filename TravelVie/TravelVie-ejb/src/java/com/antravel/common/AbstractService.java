//--------------------------- MAIN ---------------------------//
//  Filename	:	AbstractService.java
//  Purpose		:	Lop cha cua moi EJB service
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.common;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Lớp cha của mọi service: có sẵn EntityManager và các hàm kiểm tra.
 * @author Project Team
 */
public abstract class AbstractService {

	@PersistenceContext(unitName = "AnTravelPU")
	protected EntityManager em;

	/**
	 * Dùng trong các hàm chưa cài đặt: throw notImplemented();
	 * @return Lỗi báo hàm chưa được viết
	 */
	protected RuntimeException notImplemented() {
		return new UnsupportedOperationException("Chưa cài đặt");
	}

	/**
	 * Ném BusinessException khi điều kiện không đúng.
	 * @param valid Điều kiện cần đúng
	 * @param message Nội dung báo cho người dùng
	 */
	protected void check(boolean valid, String message) {
		if (!valid) {
			throw new BusinessException(message);
		}
	}

	/**
	 * Tìm bản ghi theo khóa, không có thì ném BusinessException.
	 * @param entityClass Lớp entity
	 * @param id Khóa chính
	 * @param message Nội dung báo khi không thấy
	 * @return Bản ghi tìm được
	 */
	protected <T> T require(Class<T> entityClass, Object id,
			String message) {
		T entity = em.find(entityClass, id);

		check(entity != null, message);
		return entity;
	}
}
