package com.antravel.catalog.controller;

import com.antravel.catalog.service.PlaceService;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.DmPartner;
import com.antravel.entity.DmPlace;
import com.antravel.entity.UserAccount;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Named
@ViewScoped
public class RestaurantController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	@EJB
	private PlaceService placeService;

	@PersistenceContext(unitName = "AnTravelPU")
	private EntityManager em;

	private List<DmPlace> restaurantList = new ArrayList<>();
	private DmPlace updateRestaurant = new DmPlace();
	private List<DmPartner> restaurantPartners = new ArrayList<>();
	private boolean showEdit;
	private Integer partnerFilter;
	private String provinceFilter;
	private String cuisineFilter;
	private String searchText;
	private boolean includeHidden;
	private long itineraryUsage;
	private long eventUsage;

	@PostConstruct
	public void init() {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Bạn không có quyền thực hiện thao tác này.");
			return;
	 }
	 restaurantPartners = placeService.findRestaurantPartners();
	 loadRestaurantList();
	}

	public void preAdd() {
		updateRestaurant = new DmPlace();
		updateRestaurant.setPlaceType(IConstants.PLACE_RESTAURANT);
		updateRestaurant.setCountry("Việt Nam");
		updateRestaurant.setPriority((short) 3);
		updateRestaurant.setIsHidden(false);
		updateRestaurant.setMealPrice(BigDecimal.ZERO);
		updateRestaurant.setVegPrice(BigDecimal.ZERO);
		itineraryUsage = 0;
		eventUsage = 0;
		showEdit = true;
	}

	public void preEdit(DmPlace restaurant) {
		updateRestaurant = copyPlace(restaurant);
		itineraryUsage = placeService.countUsedInItineraries(
				restaurant.getPlaceId());
		eventUsage = placeService.countUsedInEvents(
				restaurant.getPlaceId());
		showEdit = true;
	}

	public void clone(DmPlace restaurant) {
		try {
			DmPlace cloned = placeService.cloneRestaurant(
					getCurrentUserId(), restaurant.getPlaceId());
			updateRestaurant = copyPlace(cloned);
			showEdit = true;
			loadRestaurantList();
			addInfo("Đã nhân bản nhà hàng.");
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void save() {
		try {
			DmPlace saved = placeService.saveRestaurant(
					getCurrentUserId(), updateRestaurant);
			showEdit = false;
			loadRestaurantList();
			addInfo("Đã lưu nhà hàng " + saved.getPlaceName() + ".");
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void changeHidden(DmPlace restaurant) {
		boolean hidden = Boolean.TRUE.equals(
				restaurant.getIsHidden());
		if (!hidden) {
			long itineraries = placeService.countUsedInItineraries(
					restaurant.getPlaceId());
			long events = placeService.countUsedInEvents(
					restaurant.getPlaceId());
			if (itineraries > 0 || events > 0) {
				addError("Nhà hàng này đang được dùng trong "
						+ itineraries + " lịch trình và "
						+ events + " sự kiện. "
						+ "Nhà hàng bị ẩn sẽ không thể chọn cho dữ liệu mới.");
		 }
		}
	 try {
			placeService.hideRestaurant(getCurrentUserId(),
					restaurant.getPlaceId(), hidden);
			loadRestaurantList();
			addInfo("Đã " + (hidden ? "ẩn" : "hiện")
					+ " nhà hàng " + restaurant.getPlaceName() + ".");
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void loadRestaurantList() {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			return;
	 }
	 restaurantList = placeService.findRestaurants(
				partnerFilter, provinceFilter, cuisineFilter,
				searchText, includeHidden);
	}
	public void actionChangeFilter() {
		loadRestaurantList();
	}

	private DmPlace copyPlace(DmPlace source) {
		DmPlace copy = new DmPlace();
		copy.setPlaceId(source.getPlaceId());
		copy.setPartnerId(source.getPartnerId());
		copy.setPlaceType(IConstants.PLACE_RESTAURANT);
		copy.setPlaceName(source.getPlaceName());
		copy.setProvince(source.getProvince());
		copy.setCountry(source.getCountry());
		copy.setAddress(source.getAddress());
		copy.setLatitude(source.getLatitude());
		copy.setLongitude(source.getLongitude());
		copy.setCapacity(source.getCapacity());
		copy.setPhone(source.getPhone());
		copy.setCuisineType(source.getCuisineType());
		copy.setMealPrice(source.getMealPrice());
		copy.setVegPrice(source.getVegPrice());
		copy.setPriority(source.getPriority());
		copy.setIsHidden(source.getIsHidden());
		return copy;
	}

	public List<String> getProvinceOptions() {
		return em.createQuery(
				"SELECT DISTINCT p.province FROM DmPlace p "
				+ "WHERE p.placeType = :placeType "
				+ "AND p.province IS NOT NULL "
				+ "ORDER BY p.province",
				String.class)
				.setParameter("placeType",
						IConstants.PLACE_RESTAURANT)
				.getResultList();
	}
	public String partnerName(DmPlace place) {
		if (place == null || place.getPartnerId() == null) {
			return "-";
	 }
	 DmPartner partner = null;
	 for (DmPartner item : restaurantPartners) {
			if (item.getPartnerId().equals(place.getPartnerId())) {
				partner = item;
				break;
		 }
	 }
	 return partner == null ? "-" : partner.getPartnerName();
	}
	public String formatPhone(DmPlace place) {
		return place == null || place.getPhone() == null
				? "" : place.getPhone();
	}
	public boolean isCoordinatesValid(DmPlace place) {
		return place != null
				&& place.getLatitude() != null
				&& place.getLongitude() != null;
	}
	public boolean getCoordinatesValid() {
		return isCoordinatesValid(updateRestaurant);
	}

	public List<DmPlace> getRestaurantList() { return restaurantList; }
	public List<DmPartner> getRestaurantPartners() {
		return restaurantPartners;
	}
	public DmPlace getUpdateRestaurant() { return updateRestaurant; }
	public boolean getShowEdit() { return showEdit; }
	public Integer getPartnerFilter() { return partnerFilter; }
	public void setPartnerFilter(Integer value) { partnerFilter = value; }
	public String getProvinceFilter() { return provinceFilter; }
	public void setProvinceFilter(String value) { provinceFilter = value; }
	public String getCuisineFilter() { return cuisineFilter; }
	public void setCuisineFilter(String value) { cuisineFilter = value; }
	public String getSearchText() { return searchText; }
	public void setSearchText(String value) { searchText = value; }
	public boolean getIncludeHidden() { return includeHidden; }
	public void setIncludeHidden(boolean value) { includeHidden = value; }
	public long getItineraryUsage() { return itineraryUsage; }
	public long getEventUsage() { return eventUsage; }
}
