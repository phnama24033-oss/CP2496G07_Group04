//--------------------------- MAIN ---------------------------//
//  Filename	:	PlaceController.java
//  Purpose		:	Backing bean cua kho địa điểm: tham quan, khách
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events
//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.catalog.controller;

// [BỔ SUNG CỦA LOAN - DANH MỤC ĐỊA ĐIỂM/KHÁCH SẠN]
// Bộ lọc theo loại địa điểm/khách sạn, đối tác phù hợp,
// tên/tỉnh/thành/địa chỉ và mức ưu tiên.

import com.antravel.catalog.service.LocationSuggestion;
import com.antravel.catalog.service.PartnerService;
import com.antravel.catalog.service.PlaceGeocodingService;
import com.antravel.catalog.service.PlaceService;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.DmPartner;
import com.antravel.entity.DmPlace;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Backing bean: Kho địa điểm: tham quan, khách sạn, nhà hàng, nơi tổ chức sự
 * kiện.
 *
 * @author Project Team
 */
@Named
@ViewScoped
public class PlaceController extends BaseController {

    private static final long serialVersionUID = 1L;

    @EJB
    private PlaceService placeService;
    @EJB
    private PartnerService partnerService;
    // [LIÊN KẾT CHỨC NĂNG - LOAN] Dùng geocoder hiện có để điền tọa độ địa điểm.
    @EJB
    private PlaceGeocodingService placeGeocodingService;

    private List<DmPlace> itemList;
    private List<DmPartner> partnerList;
    private DmPlace current = new DmPlace();
    private DmPlace mapPlace;
    private boolean showEdit;
    private boolean showHidden;
    private String filterType;
    private String keyword = "";
    private Integer filterPartnerId;
    private Integer filterPriority;
    private boolean hotelCatalog;
    private List<DmPlace> catalogList;
    private String geocodeMessage;
    private String coordinateAddress;

    @PostConstruct
    public void init() {
        partnerList = partnerService.findAll(true);
        loadList();
    }

    public void initHotelCatalog() {
        hotelCatalog = true;
        filterType = IConstants.PLACE_HOTEL;
        loadList();
    }

    public void initLocationCatalog() {
        hotelCatalog = false;
        filterType = "";
        loadList();
    }

    public void loadList() {
        if (hotelCatalog) {
            catalogList = placeService.findByType(IConstants.PLACE_HOTEL,
                    showHidden);
        } else {
            catalogList = filterType == null || filterType.isEmpty()
                    ? placeService.findAll(showHidden).stream()
                            .filter(place -> !IConstants.PLACE_HOTEL
                                    .equals(place.getPlaceType()))
                            .toList()
                    : placeService.findByType(filterType, showHidden);
        }
        applyFilters();
    }

    public void applyFilters() {
        if (catalogList == null) {
            itemList = new java.util.ArrayList<>();
            return;
        }
        String text = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        itemList = catalogList.stream()
                .filter(place -> text.isEmpty()
                        || contains(place.getPlaceName(), text)
                        || contains(place.getProvince(), text)
                        || contains(place.getAddress(), text)
                        || contains(partnerName(place.getPartnerId()), text))
                .filter(place -> filterPartnerId == null
                        || filterPartnerId.equals(place.getPartnerId()))
                .filter(place -> filterPriority == null
                        || (place.getPriority() != null
                            && place.getPriority().intValue() == filterPriority))
                .toList();
    }

    public void clearFilters() {
        keyword = "";
        filterPartnerId = null;
        filterPriority = null;
        loadList();
    }

    private boolean contains(String value, String text) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(text);
    }

    public void preAdd() {
        current = new DmPlace();
        geocodeMessage = null;
        coordinateAddress = null;
        if (hotelCatalog) {
            current.setPlaceType(IConstants.PLACE_HOTEL);
        }
        showEdit = true;
    }

    public void preEdit(DmPlace item) {
        current = placeService.find(item.getPlaceId());
        geocodeMessage = null;
        coordinateAddress = current.getAddress();
        showEdit = true;
    }

    // [LIÊN KẾT CHỨC NĂNG - LOAN] Tọa độ catalog được tour và check-in sử dụng.
    public void geocodeAddress() {
        String query = buildGeocodeQuery();

        geocodeMessage = null;
        if (current.getAddress() == null
                || current.getAddress().trim().isEmpty()) {
            if (!Objects.equals(normalizeAddress(current.getAddress()),
                    normalizeAddress(coordinateAddress))) {
                current.setLatitude(null);
                current.setLongitude(null);
                coordinateAddress = current.getAddress();
            }
            geocodeMessage = "Nhập địa chỉ trước khi tìm tọa độ.";
            return;
        }
        if (!Objects.equals(normalizeAddress(current.getAddress()),
                normalizeAddress(coordinateAddress))) {
            current.setLatitude(null);
            current.setLongitude(null);
            coordinateAddress = current.getAddress();
        }
        try {
            List<LocationSuggestion> suggestions =
                    placeGeocodingService.searchLocations(query);
            if (suggestions == null || suggestions.isEmpty()) {
                geocodeMessage = "Không tìm thấy địa chỉ phù hợp. Hãy bổ sung tỉnh/thành hoặc chọn vị trí trên bản đồ.";
                return;
            }
            LocationSuggestion suggestion = suggestions.get(0);
            if (suggestion.getLatitude() == null
                    || suggestion.getLongitude() == null) {
                addError("Kết quả địa chỉ không có tọa độ hợp lệ.");
                geocodeMessage = "Không thể lấy tọa độ từ kết quả này.";
                return;
            }
            current.setLatitude(suggestion.getLatitude());
            current.setLongitude(suggestion.getLongitude());
            geocodeMessage = "Đã điền tọa độ theo kết quả: "
                    + suggestion.getDisplayName()
                    + ". Hãy kiểm tra ghim bản đồ trước khi lưu.";
        } catch (BusinessException e) {
            addError("Không thể tra cứu tọa độ: " + e.getMessage());
            geocodeMessage = "Tra cứu tọa độ gặp lỗi. Bạn vẫn có thể chọn vị trí trên bản đồ.";
        }
    }

    private String buildGeocodeQuery() {
        StringBuilder query = new StringBuilder();
        appendQueryPart(query, current.getPlaceName());
        appendQueryPart(query, current.getAddress());
        appendQueryPart(query, current.getProvince());
        appendQueryPart(query, current.getCountry());
        if (current.getCountry() == null
                || current.getCountry().trim().isEmpty()) {
            appendQueryPart(query, "Việt Nam");
        }
        return query.toString();
    }

    private void appendQueryPart(StringBuilder query, String value) {
        if (value != null && !value.trim().isEmpty()) {
            if (query.length() > 0) {
                query.append(", ");
            }
            query.append(value.trim());
        }
    }

    private String normalizeAddress(String address) {
        return address == null ? null : address.trim();
    }

    public void actionSave() {
        if (runAction(() -> placeService.savePlace(getCurrentUserId(), current), "Đã lưu.")) {
            showEdit = false;
            geocodeMessage = null;
            loadList();
        }
    }

    public void actionCancel() {
        showEdit = false;
        geocodeMessage = null;
    }

    public void actionChangeHidden(DmPlace item) {
        runAction(() -> placeService.changePlaceHidden(getCurrentUserId(),
                item.getPlaceId(),
                !item.getIsHidden()), "Đã đổi trạng thái.");
        loadList();
    }

    // [BỔ SUNG CỦA LOAN - DANH MỤC]
    // Dùng chung cho khách sạn và địa điểm; xóa khi không còn tham chiếu.
    public void actionDelete(DmPlace item) {
        if (item == null) {
        	addError("Không tìm thấy bản ghi.");
        	return;
        }
        if (runAction(() -> placeService.deletePlace(getCurrentUserId(),
                item.getPlaceId()),
                "Đã xóa bản ghi.")) {
        	loadList();
        }
    }

    public void actionOpenMap(DmPlace place) {
        mapPlace = place;
    }

    public String getMapEmbedUrl() {
        double latitude = 0;
        double longitude = 0;
        double south = 0;
        double north = 0;
        double west = 0;
        double east = 0;
        String bounds = null;
        String marker = null;

        if (mapPlace == null || mapPlace.getLatitude() == null
                || mapPlace.getLongitude() == null) {
            return "";
        }
        latitude = mapPlace.getLatitude().doubleValue();
        longitude = mapPlace.getLongitude().doubleValue();
        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) {
            return "";
        }
        south = Math.max(-90, latitude - 0.01);
        north = Math.min(90, latitude + 0.01);
        west = Math.max(-180, longitude - 0.015);
        east = Math.min(180, longitude + 0.015);
        bounds = String.format(Locale.ROOT, "%.6f,%.6f,%.6f,%.6f",
                west, south, east, north)
                .replace(",", "%2C");
        marker = String.format(Locale.ROOT, "%.6f,%.6f", latitude,
                longitude).replace(",", "%2C");
        return "https://www.openstreetmap.org/export/embed.html?bbox="
                + bounds + "&layer=mapnik&marker=" + marker;
    }

    public String getMapPlaceName() {
        return mapPlace == null ? "" : mapPlace.getPlaceName();
    }

    public String partnerName(Integer id) {
        return partnerList.stream().filter(p -> p.getPartnerId().equals(id))
                .map(DmPartner::getPartnerName).findFirst().orElse("");
    }

    /**
     * Đối tác đang hợp tác, kèm đối tác hiện tại của địa điểm đang sửa.
     */
    public List<DmPartner> getActivePartnerList() {
        String placeType = hotelCatalog ? IConstants.PLACE_HOTEL
                : current.getPlaceType();
        String partnerType = IConstants.PLACE_HOTEL.equals(placeType)
                ? IConstants.PARTNER_HOTEL
                : IConstants.PLACE_ATTRACTION.equals(placeType)
                        ? IConstants.PARTNER_ATTRACTION
                        : IConstants.PLACE_VENUE.equals(placeType)
                                ? IConstants.PARTNER_VENUE
                                : IConstants.PLACE_RESTAURANT.equals(placeType)
                                        ? IConstants.PARTNER_RESTAURANT
                                        : null;
        return partnerList.stream()
                .filter(p -> !p.getIsHidden()
                        || p.getPartnerId().equals(current.getPartnerId()))
                .filter(p -> partnerType == null
                        || partnerType.equals(p.getPartnerType()))
                .toList();
    }

    public String getFilterType() {
        return filterType;
    }

    public void setFilterType(String filterType) {
        if (this.filterType == null
                ? filterType != null
                : !this.filterType.equals(filterType)) {
            this.filterPartnerId = null;
        }
        this.filterType = filterType;
    }

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public Integer getFilterPartnerId() { return filterPartnerId; }
    public void setFilterPartnerId(Integer filterPartnerId) {
        this.filterPartnerId = filterPartnerId;
    }
    public Integer getFilterPriority() { return filterPriority; }
    public void setFilterPriority(Integer filterPriority) {
        this.filterPriority = filterPriority;
    }

    public List<DmPartner> getFilterPartnerList() {
        if (partnerList == null) return java.util.List.of();
        String partnerType = hotelCatalog ? IConstants.PARTNER_HOTEL
                : IConstants.PLACE_ATTRACTION.equals(filterType)
                        ? IConstants.PARTNER_ATTRACTION
                        : IConstants.PLACE_VENUE.equals(filterType)
                                ? IConstants.PARTNER_VENUE
                                : IConstants.PLACE_RESTAURANT.equals(filterType)
                                        ? IConstants.PARTNER_RESTAURANT
                                        : IConstants.PLACE_OTHER.equals(filterType)
                                                ? IConstants.PARTNER_OTHER
                                                : null;
        return partnerList.stream()
                .filter(p -> !Boolean.TRUE.equals(p.getIsHidden()))
                .filter(p -> partnerType == null
                        || partnerType.equals(p.getPartnerType())
                        || (!hotelCatalog
                            && (filterType == null || filterType.isEmpty())
                            && (IConstants.PARTNER_ATTRACTION.equals(p.getPartnerType())
                                || IConstants.PARTNER_VENUE.equals(p.getPartnerType())
                                || IConstants.PARTNER_RESTAURANT.equals(p.getPartnerType())
                                || IConstants.PARTNER_OTHER.equals(p.getPartnerType()))))
                .toList();
    }

    public List<DmPlace> getItemList() {
        return itemList;
    }

    public DmPlace getCurrent() {
        return current;
    }

    public String getGeocodeMessage() {
        return geocodeMessage;
    }

    public boolean getShowEdit() {
        return showEdit;
    }

    public boolean getShowHidden() {
        return showHidden;
    }

    public boolean getHotelCatalog() {
        return hotelCatalog;
    }

    public long getTotalCount() {
        return itemList == null ? 0 : itemList.size();
    }

    public long getActiveCount() {
        if (itemList == null) return 0;
        return itemList.stream()
                .filter(place -> !Boolean.TRUE.equals(place.getIsHidden()))
                .count();
    }

    public long getHiddenCount() {
        if (itemList == null) return 0;
        return itemList.stream()
                .filter(place -> Boolean.TRUE.equals(place.getIsHidden()))
                .count();
    }

    public void setShowHidden(boolean showHidden) {
        this.showHidden = showHidden;
    }
}
