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

import com.antravel.catalog.service.PartnerService;
import com.antravel.catalog.service.PlaceService;
import com.antravel.common.BaseController;
import com.antravel.entity.DmPartner;
import com.antravel.entity.DmPlace;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.util.List;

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

    private List<DmPlace> itemList;
    private List<DmPartner> partnerList;
    private DmPlace current = new DmPlace();
    private boolean showEdit;
    private boolean showHidden;
    private String filterType;

    @PostConstruct
    public void init() {
        partnerList = partnerService.findAll(true);
        loadList();
    }

    public void loadList() {
        itemList = filterType == null || filterType.isEmpty()
                ? placeService.findAll(showHidden)
                : placeService.findByType(filterType, showHidden);
    }

    public void preAdd() {
        current = new DmPlace();
        showEdit = true;
    }

    public void preEdit(DmPlace item) {
        current = placeService.find(item.getPlaceId());
        showEdit = true;
    }

    public void actionSave() {
        if (runAction(() -> placeService.save(current), "Đã lưu.")) {
            showEdit = false;
            loadList();
        }
    }

    public void actionCancel() {
        showEdit = false;
    }

    public void actionChangeHidden(DmPlace item) {
        runAction(() -> placeService.changeHidden(item.getPlaceId(),
                !item.getIsHidden()), "Đã đổi trạng thái.");
        loadList();
    }

    public String partnerName(Integer id) {
        return partnerList.stream().filter(p -> p.getPartnerId().equals(id))
                .map(DmPartner::getPartnerName).findFirst().orElse("");
    }

    /**
     * Đối tác đang hợp tác, kèm đối tác hiện tại của địa điểm đang sửa.
     */
    public List<DmPartner> getActivePartnerList() {
        return partnerList.stream()
                .filter(p -> !p.getIsHidden()
                        || p.getPartnerId().equals(current.getPartnerId()))
                .toList();
    }

    public String getFilterType() {
        return filterType;
    }

    public void setFilterType(String filterType) {
        this.filterType = filterType;
    }

    public List<DmPlace> getItemList() {
        return itemList;
    }

    public DmPlace getCurrent() {
        return current;
    }

    public boolean getShowEdit() {
        return showEdit;
    }

    public boolean getShowHidden() {
        return showHidden;
    }

    public void setShowHidden(boolean showHidden) {
        this.showHidden = showHidden;
    }
}
