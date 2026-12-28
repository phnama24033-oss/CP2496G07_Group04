//--------------------------- MAIN ---------------------------//
//  Filename	:	CatalogService.java
//  Purpose		:	Hop dong chung cua cac danh muc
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

import java.util.List;

/**
 * Hợp đồng chung của các danh mục (có mức ưu tiên 1 đến 5 và ẩn thay vì xóa).
 * @author Project Team
 */
public interface CatalogService<T> {

	/**
	 * Danh sách danh mục, xếp mức ưu tiên cao lên trước.
	 * @author Project Team
	 * @param includeHidden true để lấy cả mục đã ẩn
	 * @return Danh sách danh mục
	 */
	List<T> findAll(boolean includeHidden);

	/**
	 * Lấy một mục theo mã.
	 * @author Project Team
	 * @param id Mã bản ghi
	 * @return Mục tìm được, null nếu không có
	 */
	T find(Integer id);

	/**
	 * Thêm mới (mã rỗng) hoặc cập nhật.
	 * @author Project Team
	 * @param entity Đối tượng cần lưu
	 * @return Đối tượng đã lưu
	 */
	T save(T entity);

	/**
	 * Ẩn hoặc hiện lại, không xóa khỏi CSDL.
	 * @author Project Team
	 * @param id Mã bản ghi
	 * @param hidden true để ẩn
	 */
	void changeHidden(Integer id, boolean hidden);

	/**
	 * Đặt mức ưu tiên.
	 * @author Project Team
	 * @param id Mã bản ghi
	 * @param priority Mức ưu tiên 1 đến 5
	 */
	void changePriority(Integer id, int priority);

	/**
	 * Xóa bản ghi khỏi CSDL khi không còn dữ liệu tham chiếu.
	 * Danh mục đang được sử dụng phải dùng changeHidden thay vì xóa.
	 */
	void delete(Integer id);
}
