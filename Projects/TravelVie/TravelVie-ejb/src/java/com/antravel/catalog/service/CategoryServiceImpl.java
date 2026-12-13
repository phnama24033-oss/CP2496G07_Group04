//--------------------------- MAIN ---------------------------//
//  Filename	:	CategoryServiceImpl.java
//  Purpose		:	Cai dat CategoryService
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
import jakarta.ejb.Stateless;

/**
 * Cài đặt CategoryService. Người phụ trách module catalog viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class CategoryServiceImpl extends AbstractCatalogImpl<DmCategory>
		implements CategoryService {

	// Methods ---------------------------------------------------

	@Override
	protected Class<DmCategory> getEntityClass() {
		return DmCategory.class;
	}

	@Override
	protected String getIdName() {
		return "categoryId";
	}


}
