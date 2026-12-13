//--------------------------- MAIN ---------------------------//
//  Filename	:	PlaceService.java
//  Purpose		:	Kho địa điểm: tham quan, khách sạn, nhà hàng,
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
import jakarta.ejb.Local;
import java.util.List;

/**
 * Kho địa điểm: tham quan, khách sạn, nhà hàng, nơi tổ chức sự kiện. Module:
 * catalog. Được gọi bởi: Module tour, event.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface PlaceService extends CatalogService<DmPlace> {

	/**
	 * Danh sách địa điểm theo loại
	 * @author Project Team
	 * @param placeType Loại địa điểm
	 * @param includeHidden true để lấy cả mục đã ẩn
	 * @return Danh sách DmPlace
	 */
	List<DmPlace> findByType(String placeType, boolean includeHidden);
}
