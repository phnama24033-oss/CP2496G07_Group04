//--------------------------- MAIN ---------------------------//
//  Filename	:	AbstractCatalogImpl.java
//  Purpose		:	Cai dat chung cua cac danh muc
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.catalog.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.common.BusinessException;
import jakarta.persistence.PersistenceException;
import java.util.List;

/**
 * Cài đặt sẵn CatalogService cho mọi danh mục có cột priority và isHidden.
 * Lớp con chỉ khai báo lớp entity và tên cột khóa chính.
 * @author Project Team
 */
public abstract class AbstractCatalogImpl<T> extends AbstractService
		implements CatalogService<T> {

	// Methods ---------------------------------------------------

	protected abstract Class<T> getEntityClass();

	protected abstract String getIdName();

	@Override
	public List<T> findAll(boolean includeHidden) {
		String jpql = "SELECT e FROM " + getEntityClass().getSimpleName()
				+ " e " + (includeHidden ? "" : "WHERE e.isHidden = false ")
				+ "ORDER BY e.priority DESC, e." + getIdName();

		return em.createQuery(jpql, getEntityClass()).getResultList();
	}

	@Override
	public T find(Integer id) {
		return em.find(getEntityClass(), id);
	}

	@Override
	public T save(T entity) {
		return em.merge(entity);
	}

	@Override
	public void changeHidden(Integer id, boolean hidden) {
		updateField("isHidden", hidden, id);
	}

	@Override
	public void changePriority(Integer id, int priority) {
		check(priority >= IConstants.MIN_PRIORITY
				&& priority <= IConstants.MAX_PRIORITY,
				"Mức ưu tiên phải từ 1 đến 5.");
		updateField("priority", (short) priority, id);
	}

	@Override
	public void delete(Integer id) {
		T entity = em.find(getEntityClass(), id);
		check(entity != null, "Không tìm thấy bản ghi.");
		try {
			em.remove(entity);
			em.flush();
		} catch (PersistenceException e) {
			throw new BusinessException(
					"Không thể xóa vì danh mục đang được dữ liệu khác tham chiếu. Hãy chọn Ẩn.");
		}
	}

	private void updateField(String field, Object value, Integer id) {
		String jpql = "UPDATE " + getEntityClass().getSimpleName()
				+ " e SET e." + field + " = :value WHERE e." + getIdName()
				+ " = :id";

		check(em.createQuery(jpql).setParameter("value", value)
				.setParameter("id", id).executeUpdate() == 1,
				"Không tìm thấy bản ghi.");
	}
}
