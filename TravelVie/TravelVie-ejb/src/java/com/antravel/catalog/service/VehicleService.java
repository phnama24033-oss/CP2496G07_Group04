//--------------------------- MAIN ---------------------------//
//  Filename	:	VehicleService.java
//  Purpose		:	Danh mục phương tiện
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

import com.antravel.entity.DmVehicle;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Danh mục phương tiện. Module: catalog. Được gọi bởi: Module tour
 * (DepartureService).
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface VehicleService extends CatalogService<DmVehicle> {

	/**
	 * Kiểm tra trùng biển số khi nhập
	 * @author Project Team
	 * @param plateNumber Biển số xe
	 * @return true nếu đúng
	 */
	boolean existsPlate(String plateNumber);

	/**
	 * Xe đang hoạt động, xếp theo mức ưu tiên
	 * @author Project Team
	 * @return Danh sách DmVehicle
	 */
	List<DmVehicle> findUsable();
}
