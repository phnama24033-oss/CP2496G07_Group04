//--------------------------- MAIN ---------------------------//
//  Filename	:	TourSearchController.java
//  Purpose		:	Tìm kiếm và lọc tour dành cho khách
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.controller;

import com.antravel.catalog.service.CategoryService;
import com.antravel.catalog.service.PlaceService;
import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.entity.DmCategory;
import com.antravel.entity.DmPlace;
import com.antravel.entity.Tour;
import com.antravel.tour.service.TourService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Backing bean cho trang tìm kiếm tour dành cho khách hàng.
 * @author Project Team
 */
@Named
@ViewScoped
public class TourSearchController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private TourService tourService;

	@EJB
	private CategoryService categoryService;

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Lấy tỉnh/thành từ DmPlace làm bộ lọc tìm tour.
	@EJB
	private PlaceService placeService;

	private List<Tour> tourList = new ArrayList<Tour>();
	private List<DmCategory> categoryList = new ArrayList<DmCategory>();
	private List<String> provinceList = new ArrayList<String>();
	private String tourType;
	private Integer categoryId;
	private String province;
	private BigDecimal maxPrice;
	private String keyword;
	private boolean initialized;

	// Listeners -------------------------------------------------

	/**
	 * Tải bộ lọc và danh sách tour đã được duyệt.
	 */
	public void initialize() {
		if (initialized) {
			return;
		}
		initialized = true;
		runAction(() -> {
			categoryList = categoryService.findAll(false);
			provinceList = placeService.findAll(false).stream()
					.map(DmPlace::getProvince)
					.filter(value -> value != null
							&& !value.trim().isEmpty())
					.distinct()
					.sorted(String.CASE_INSENSITIVE_ORDER)
					.collect(java.util.stream.Collectors.toList());
			loadTours();
		}, null);
	}

	/**
	 * Áp dụng bộ lọc tìm tour.
	 */
	public void search() {
		runAction(this::loadTours, null);
	}

	/**
	 * Xóa bộ lọc và tải lại toàn bộ tour đang mở bán.
	 */
	public void clearFilters() {
		tourType = null;
		categoryId = null;
		province = null;
		maxPrice = null;
		keyword = null;
		search();
	}

	/**
	 * Mở trang chi tiết tour đã chọn.
	 * @param tour Tour được chọn
	 * @return Outcome đến trang chi tiết
	 */
	public String openDetail(Tour tour) {
		if (tour == null || tour.getTourId() == null) {
			addError("Không tìm thấy tour cần xem.");
			return null;
		}
		return "TR_ChiTietTour?faces-redirect=true&tourId="
				+ tour.getTourId();
	}

	// Methods ---------------------------------------------------

	/**
	 * Tìm tour bằng các bộ lọc hiện tại.
	 */
	private void loadTours() {
		tourList = tourService.findTours(tourType, categoryId, province,
				maxPrice, keyword);
		for (Tour tour : tourList) {
			tour.setImageUrl(TourImageStorage.normalizeImageUrl(
					tour.getImageUrl()));
		}
	}

	/**
	 * Lấy tên danh mục để hiển thị trên thẻ tour.
	 * @param id Mã danh mục
	 * @return Tên danh mục
	 */
	public String categoryName(Integer id) {
		return categoryList.stream()
				.filter(category -> Objects.equals(
						category.getCategoryId(), id))
				.map(DmCategory::getCategoryName)
				.findFirst().orElse("Chưa phân loại");
	}

	/**
	 * Nhãn tiếng Việt cho loại tour.
	 * @param value Loại tour lưu trong cơ sở dữ liệu
	 * @return Nhãn hiển thị
	 */
	public String tourTypeLabel(String value) {
		if (IConstants.TOUR_TYPE_GROUP.equals(value)) {
			return "Tour đoàn";
		}
		if (IConstants.TOUR_TYPE_FAMILY.equals(value)) {
			return "Tour gia đình";
		}
		return value == null ? "" : value.toLowerCase(Locale.ROOT);
	}

	/**
	 * @return Các tour đã được duyệt phù hợp bộ lọc
	 */
	public List<Tour> getTourList() {
		return tourList;
	}

	/**
	 * @return Danh mục đang hiển thị
	 */
	public List<DmCategory> getCategoryList() {
		return categoryList;
	}

	/**
	 * @return Tỉnh thành có địa điểm đang hoạt động
	 */
	public List<String> getProvinceList() {
		return provinceList;
	}

	/**
	 * @return Loại tour cần lọc
	 */
	public String getTourType() {
		return tourType;
	}

	/**
	 * Gán loại tour cần lọc.
	 * @param tourType Loại tour
	 */
	public void setTourType(String tourType) {
		this.tourType = tourType;
	}

	/**
	 * @return Mã danh mục cần lọc
	 */
	public Integer getCategoryId() {
		return categoryId;
	}

	/**
	 * Gán mã danh mục cần lọc.
	 * @param categoryId Mã danh mục
	 */
	public void setCategoryId(Integer categoryId) {
		this.categoryId = categoryId;
	}

	/**
	 * @return Tỉnh thành cần lọc
	 */
	public String getProvince() {
		return province;
	}

	/**
	 * Gán tỉnh thành cần lọc.
	 * @param province Tỉnh thành
	 */
	public void setProvince(String province) {
		this.province = province;
	}

	/**
	 * @return Giá tối đa cần lọc
	 */
	public BigDecimal getMaxPrice() {
		return maxPrice;
	}

	/**
	 * Gán giá tối đa cần lọc.
	 * @param maxPrice Giá tối đa
	 */
	public void setMaxPrice(BigDecimal maxPrice) {
		this.maxPrice = maxPrice;
	}

	/**
	 * @return Từ khóa tìm kiếm
	 */
	public String getKeyword() {
		return keyword;
	}

	/**
	 * Gán từ khóa tìm kiếm.
	 * @param keyword Từ khóa
	 */
	public void setKeyword(String keyword) {
		this.keyword = keyword;
	}
}
