//--------------------------- MAIN ---------------------------//
//  Filename	:	LookupService.java
//  Purpose		:	Tra cuu danh sach chon va ban ghi don gian cho Controller
//  Create date	:	19/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.common;

import com.antravel.entity.Booking;
import com.antravel.entity.DmCategory;
import com.antravel.entity.Tour;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Tra cứu dữ liệu chỉ đọc cho tầng giao diện. Controller (module WAR) không
 * được dùng EntityManager trực tiếp vì persistence unit nằm trong module EJB.
 * @author Project Team
 */
@Local
public interface LookupService {

	/**
	 * Tour do một người tạo, sắp theo tên.
	 * @param creatorId Mã người tạo
	 * @return Danh sách tour
	 */
	List<Tour> findToursByCreator(Integer creatorId);

	/**
	 * Mọi tour, sắp theo tên.
	 * @return Danh sách tour
	 */
	List<Tour> findAllTours();

	/**
	 * Danh mục chưa bị ẩn, sắp theo tên.
	 * @return Danh sách danh mục
	 */
	List<DmCategory> findVisibleCategories();

	/**
	 * Các tỉnh đang có địa điểm thuộc một loại.
	 * @param placeType Loại địa điểm
	 * @return Danh sách tỉnh, không trùng, sắp theo tên
	 */
	List<String> findProvincesByPlaceType(String placeType);

	/**
	 * Tìm tài khoản theo khóa.
	 * @param userId Mã tài khoản
	 * @return Tài khoản hoặc null
	 */
	UserAccount findUser(Integer userId);

	/**
	 * Tìm booking theo khóa.
	 * @param bookingId Mã booking
	 * @return Booking hoặc null
	 */
	Booking findBooking(Integer bookingId);
}
