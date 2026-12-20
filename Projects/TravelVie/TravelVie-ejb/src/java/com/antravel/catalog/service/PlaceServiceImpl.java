//--------------------------- MAIN ---------------------------//
//  Filename	:	PlaceServiceImpl.java
//  Purpose		:	Cai dat PlaceService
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

import com.antravel.entity.DmPlace;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt PlaceService. Người phụ trách module catalog viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class PlaceServiceImpl extends AbstractCatalogImpl<DmPlace>
		implements PlaceService {

	@Override
	public DmPlace save(DmPlace p) {
		check(!blank(p.getPlaceType()), "Hãy chọn loại.");
		check(!blank(p.getPlaceName()), "Hãy nhập tên.");
		check(!blank(p.getProvince()), "Hãy nhập tỉnh/thành.");
		check(p.getLatitude() != null && p.getLatitude().abs().doubleValue() <= 90,
				"Vĩ độ phải từ -90 đến 90.");
		check(p.getLongitude() != null && p.getLongitude().abs().doubleValue() <= 180,
				"Kinh độ phải từ -180 đến 180.");
		check(p.getCapacity() == null || p.getCapacity() > 0,
				"Sức chứa phải lớn hơn 0.");
		return super.save(p);
	}

	@Override
	public List<DmPlace> findByType(String placeType, boolean includeHidden) {
		return em.createQuery("SELECT e FROM DmPlace e WHERE e.placeType = :type "
				+ (includeHidden ? "" : "AND e.isHidden = false ")
				+ "ORDER BY e.priority DESC, e.placeId", DmPlace.class)
				.setParameter("type", placeType).getResultList();
	}

	private boolean blank(String text) {
		return text == null || text.trim().isEmpty();
	}

	@Override
	protected Class<DmPlace> getEntityClass() {
		return DmPlace.class;
	}

	@Override
	protected String getIdName() {
		return "placeId";
	}
}