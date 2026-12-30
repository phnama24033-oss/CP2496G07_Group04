package com.antravel.catalog.controller;

import com.antravel.catalog.service.PlaceService;
import com.antravel.catalog.service.RestaurantLocationService;
import com.antravel.catalog.service.RestaurantPlaceSuggestion;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.common.LookupService;
import com.antravel.entity.DmPartner;
import com.antravel.entity.DmPlace;
import com.antravel.entity.UserAccount;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Named
@ViewScoped
public class RestaurantController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Nhà hàng dùng chung DmPlace và dữ liệu đối tác của danh mục địa điểm.
	@EJB
	private PlaceService placeService;

	@EJB
	private LookupService lookupService;

	@EJB
	private RestaurantLocationService restaurantLocationService;

	private List<DmPlace> restaurantList = new ArrayList<>();
	private List<DmPlace> restaurantSummaryList = new ArrayList<>();
	private DmPlace updateRestaurant = new DmPlace();
	private List<DmPartner> restaurantPartners = new ArrayList<>();
	private List<RestaurantPlaceSuggestion> placeSuggestions =
			new ArrayList<>();
	private boolean showEdit;
	private Integer partnerFilter;
	private String provinceFilter;
	private String cuisineFilter;
	private String searchText;
	private String placeSearchQuery;
	private String locationStatus;
	private boolean placeSearchAttempted;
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
	 refreshSummary();
	}

	public void preAdd() {
		clearLocationSearch();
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
		clearLocationSearch();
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
			clearLocationSearch();
			updateRestaurant = copyPlace(cloned);
			showEdit = true;
			loadRestaurantList();
			refreshSummary();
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
			refreshSummary();
			clearLocationSearch();
			addInfo("Đã lưu nhà hàng " + saved.getPlaceName() + ".");
	 } catch (BusinessException e) {
			addError(e.getMessage());
			jakarta.faces.context.FacesContext.getCurrentInstance()
					.validationFailed();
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
			refreshSummary();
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

	public void resetFilters() {
		partnerFilter = null;
		provinceFilter = null;
		cuisineFilter = null;
		searchText = null;
		includeHidden = false;
		loadRestaurantList();
	}

	public void cancelEdit() {
		showEdit = false;
		clearLocationSearch();
	}

	public void searchPlaces() {
		placeSearchAttempted = true;
		placeSuggestions = new ArrayList<>();
		try {
			placeSuggestions = restaurantLocationService
					.searchRestaurants(placeSearchQuery);
			if (placeSuggestions.isEmpty()) {
				locationStatus = "Không tìm thấy nhà hàng phù hợp. "
						+ "Thử thêm tên quận hoặc tỉnh/thành.";
			} else {
				locationStatus = "Chọn một kết quả để điền thông tin "
						+ "địa điểm. Hãy kiểm tra trước khi lưu.";
			}
		} catch (BusinessException e) {
			locationStatus = e.getMessage();
			addError(e.getMessage());
		}
	}

	public void selectPlace(RestaurantPlaceSuggestion suggestion) {
		if (suggestion == null) {
			addError("Không tìm thấy thông tin địa điểm đã chọn.");
			return;
		}
		if (notBlank(suggestion.getName())) {
			updateRestaurant.setPlaceName(suggestion.getName());
		}
		if (notBlank(suggestion.getAddress())) {
			updateRestaurant.setAddress(suggestion.getAddress());
		}
		if (notBlank(suggestion.getProvince())) {
			updateRestaurant.setProvince(suggestion.getProvince());
		}
		if (notBlank(suggestion.getCountry())) {
			updateRestaurant.setCountry(suggestion.getCountry());
		}
		if (notBlank(suggestion.getPhone())) {
			updateRestaurant.setPhone(suggestion.getPhone());
		}
		if (notBlank(suggestion.getCuisineType())) {
			updateRestaurant.setCuisineType(suggestion.getCuisineType());
		}
		if (suggestion.getLatitude() != null
				&& suggestion.getLongitude() != null) {
			updateRestaurant.setLatitude(suggestion.getLatitude());
			updateRestaurant.setLongitude(suggestion.getLongitude());
		}
		placeSearchQuery = "";
		placeSuggestions = new ArrayList<>();
		placeSearchAttempted = false;
		locationStatus = "Đã điền thông tin từ OpenStreetMap. "
				+ "Vui lòng xác nhận lại trước khi lưu.";
	}

	public void applyCurrentPosition() {
		applyPosition("Đã lấy tọa độ thiết bị. Tọa độ được gửi "
				+ "đến TravelVie để điền vào biểu mẫu, không gửi đến "
				+ "OpenStreetMap.");
	}

	public void applyMapPosition() {
		applyPosition("Đã chọn vị trí trên bản đồ. Tọa độ được gửi "
				+ "đến TravelVie để điền vào biểu mẫu, không gửi đến "
				+ "OpenStreetMap.");
	}

	private void applyPosition(String successMessage) {
		Map<String, String> parameters = jakarta.faces.context.FacesContext
				.getCurrentInstance().getExternalContext()
				.getRequestParameterMap();
		try {
			BigDecimal latitude = new BigDecimal(
					parameters.get("latitude"));
			BigDecimal longitude = new BigDecimal(
					parameters.get("longitude"));
			if (latitude.abs().compareTo(new BigDecimal("90")) > 0
					|| longitude.abs().compareTo(
							new BigDecimal("180")) > 0) {
				addError("Tọa độ hiện tại không hợp lệ.");
				return;
			}
			updateRestaurant.setLatitude(latitude);
			updateRestaurant.setLongitude(longitude);
			locationStatus = successMessage;
		} catch (NumberFormatException | NullPointerException e) {
			addError("Không đọc được tọa độ hợp lệ.");
		}
	}

	private void refreshSummary() {
		restaurantSummaryList = placeService.findRestaurants(
				null, null, null, null, true);
	}

	private void clearLocationSearch() {
		placeSearchQuery = "";
		placeSuggestions = new ArrayList<>();
		placeSearchAttempted = false;
		locationStatus = null;
	}

	private boolean notBlank(String value) {
		return value != null && !value.trim().isEmpty();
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
		return lookupService.findProvincesByPlaceType(
				IConstants.PLACE_RESTAURANT);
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

	public String cuisineLabel(String cuisineType) {
		if (cuisineType == null) {
			return "";
		}
		switch (cuisineType) {
		case "LOCAL":
			return "Đặc sản địa phương";
		case "ASIAN":
			return "Ẩm thực Á";
		case "EUROPEAN":
			return "Ẩm thực Âu";
		case "VEGETARIAN":
			return "Món chay";
		case "BUFFET":
			return "Buffet";
		default:
			return cuisineType;
		}
	}

	public String formatMoney(BigDecimal amount) {
		NumberFormat formatter =
				NumberFormat.getNumberInstance(new Locale("vi", "VN"));
		formatter.setMaximumFractionDigits(0);
		return formatter.format(amount == null ? BigDecimal.ZERO : amount)
				+ " ₫";
	}

	public long getVisibleRestaurantCount() {
		return restaurantSummaryList.stream()
				.filter(place -> !Boolean.TRUE.equals(place.getIsHidden()))
				.count();
	}

	public long getProvinceCount() {
		Set<String> provinces = new HashSet<>();
		for (DmPlace place : restaurantSummaryList) {
			if (notBlank(place.getProvince())) {
				provinces.add(place.getProvince().trim().toLowerCase(
						Locale.ROOT));
			}
		}
		return provinces.size();
	}

	public List<DmPlace> getRestaurantList() { return restaurantList; }
	public List<DmPlace> getRestaurantSummaryList() {
		return restaurantSummaryList;
	}
	public List<DmPartner> getRestaurantPartners() {
		return restaurantPartners;
	}
	public List<RestaurantPlaceSuggestion> getPlaceSuggestions() {
		return placeSuggestions;
	}
	public DmPlace getUpdateRestaurant() { return updateRestaurant; }
	public boolean getShowEdit() { return showEdit; }
	public boolean getPlaceSearchAttempted() {
		return placeSearchAttempted;
	}
	public Integer getPartnerFilter() { return partnerFilter; }
	public void setPartnerFilter(Integer value) { partnerFilter = value; }
	public String getProvinceFilter() { return provinceFilter; }
	public void setProvinceFilter(String value) { provinceFilter = value; }
	public String getCuisineFilter() { return cuisineFilter; }
	public void setCuisineFilter(String value) { cuisineFilter = value; }
	public String getSearchText() { return searchText; }
	public void setSearchText(String value) { searchText = value; }
	public String getPlaceSearchQuery() { return placeSearchQuery; }
	public void setPlaceSearchQuery(String value) {
		placeSearchQuery = value;
	}
	public String getLocationStatus() { return locationStatus; }
	public boolean getIncludeHidden() { return includeHidden; }
	public void setIncludeHidden(boolean value) { includeHidden = value; }
	public long getItineraryUsage() { return itineraryUsage; }
	public long getEventUsage() { return eventUsage; }
}
