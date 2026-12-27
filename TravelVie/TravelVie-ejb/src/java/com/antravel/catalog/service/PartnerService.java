//--------------------------- MAIN ---------------------------//
//  Filename	:	PartnerService.java
//  Purpose		:	Danh mục đối tác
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

import com.antravel.entity.DmPartner;
import jakarta.ejb.Local;

/**
 * Danh mục đối tác. Module: catalog. Được gọi bởi: Module event, finance.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface PartnerService extends CatalogService<DmPartner> {

	// Dùng các hàm có sẵn của CatalogService
}
