//--------------------------- MAIN ---------------------------//
//  Filename	:	CategoryService.java
//  Purpose		:	Danh mục tour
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

import com.antravel.entity.DmCategory;
import jakarta.ejb.Local;

/**
 * Danh mục tour. Module: catalog. Được gọi bởi: Module tour, Admin.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface CategoryService extends CatalogService<DmCategory> {

	// Dùng các hàm có sẵn của CatalogService
}
