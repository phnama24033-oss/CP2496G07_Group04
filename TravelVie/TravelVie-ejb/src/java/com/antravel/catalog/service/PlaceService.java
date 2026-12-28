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

	/**
	 * Thêm hoặc cập nhật địa điểm, chỉ dành cho quản trị viên.
	 * @author Project Team
	 * @param adminId Mã quản trị viên đang thao tác
	 * @param place Địa điểm cần lưu
	 * @return Địa điểm đã lưu
	 */
	DmPlace savePlace(Integer adminId, DmPlace place);

	/**
	 * Ẩn hoặc hiện lại địa điểm, chỉ dành cho quản trị viên.
	 * @author Project Team
	 * @param adminId Mã quản trị viên đang thao tác
	 * @param placeId Mã địa điểm
	 * @param hidden true để ẩn
	 */
	void changePlaceHidden(Integer adminId, Integer placeId, boolean hidden);

	/** Xóa địa điểm không còn được tham chiếu, chỉ dành cho quản trị viên. */
	void deletePlace(Integer adminId, Integer placeId);

	List<DmPlace> findRestaurants(Integer partnerId,
			String province, String cuisineType,
			String searchText, boolean includeHidden);

	List<com.antravel.entity.DmPartner> findRestaurantPartners();

	DmPlace saveRestaurant(Integer adminId, DmPlace restaurant);

	void hideRestaurant(Integer adminId, Integer placeId,
			boolean hidden);

	DmPlace cloneRestaurant(Integer adminId, Integer placeId);

	long countUsedInItineraries(Integer placeId);

	long countUsedInEvents(Integer placeId);

	String checkCapacity(Integer placeId, Integer seatCount);
}
