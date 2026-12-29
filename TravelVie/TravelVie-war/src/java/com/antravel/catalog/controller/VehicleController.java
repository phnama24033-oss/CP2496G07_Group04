//--------------------------- MAIN ---------------------------//
//  Filename	:	VehicleController.java
//  Purpose		:	Backing bean cua danh mục phương tiện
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

// [BỔ SUNG CỦA LOAN - DANH MỤC PHƯƠNG TIỆN]
// Bộ lọc tìm kiếm theo dòng xe/biển số/số ghế/tên nhà xe,
// lọc nhà xe và mức ưu tiên.
import com.antravel.catalog.service.PartnerService;
import com.antravel.catalog.service.VehicleService;
import com.antravel.common.BaseController;
import com.antravel.entity.DmPartner;
import com.antravel.entity.DmVehicle;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.util.Locale;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Backing bean: Danh mục phương tiện-dã bo sung Loan
 *
 * @author Project Team
 */
@Named
@ViewScoped
public class VehicleController extends BaseController {

    private static final long serialVersionUID = 1L;

    @EJB
    private VehicleService vehicleService;
    @EJB
    private PartnerService partnerService;

    private List<DmVehicle> itemList;
    private List<DmPartner> partnerList;
    private DmVehicle current = new DmVehicle();
    private boolean showEdit;
    private boolean showHidden;
    private String keyword = "";
    private Integer filterPartnerId;
    private Integer filterPriority;

    @PostConstruct
    public void init() {
        partnerList = partnerService.findAll(true);
        loadList();
    }

    public void loadList() {
        List<DmVehicle> loaded = vehicleService.findAll(showHidden);
        String text = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        itemList = loaded.stream()
                .filter(v -> text.isEmpty()
                        || contains(v.getVehicleName(), text)
                        || contains(v.getPlateNumber(), text)
                        || contains(partnerName(v.getPartnerId()), text)
                        || v.getSeatCount() != null
                        && String.valueOf(v.getSeatCount()).contains(text))
                .filter(v -> filterPartnerId == null
                        || filterPartnerId.equals(v.getPartnerId()))
                .filter(v -> filterPriority == null
                        || (v.getPriority() != null
                        && v.getPriority().intValue() == filterPriority))
                .collect(Collectors.toList());
    }

    public void clearFilters() {
        keyword = "";
        filterPartnerId = null;
        filterPriority = null;
        loadList();
    }

    public void applyFilters() {
        loadList();
    }

    private boolean contains(String value, String text) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(text);
    }

    public long getTotalCount() {
        return itemList == null ? 0 : itemList.size();
    }

    public long getActiveCount() {
        return itemList == null ? 0 : itemList.stream()
                .filter(v -> !Boolean.TRUE.equals(v.getIsHidden())).count();
    }

    public long getHiddenCount() {
        return itemList == null ? 0 : itemList.stream()
                .filter(v -> Boolean.TRUE.equals(v.getIsHidden())).count();
    }

    public void preAdd() {
        current = new DmVehicle();
        showEdit = true;
    }

    public void preEdit(DmVehicle item) {
        current = vehicleService.find(item.getVehicleId());
        showEdit = true;
    }

    public void actionSave() {
        if (runAction(() -> vehicleService.save(current), "Đã lưu.")) {
            showEdit = false;
            loadList();
        }
    }

    public void actionCancel() {
        showEdit = false;
    }

    public void actionChangeHidden(DmVehicle item) {
        runAction(() -> vehicleService.changeHidden(item.getVehicleId(),
                !item.getIsHidden()), "Đã đổi trạng thái.");
        loadList();
    }

    // [BỔ SUNG CỦA LOAN - DANH MỤC] Xóa xe khi không còn tham chiếu.
    public void actionDelete(DmVehicle item) {
        if (item == null) {
            addError("Không tìm thấy phương tiện.");
            return;
        }
        if (runAction(() -> vehicleService.delete(item.getVehicleId()),
                "Đã xóa phương tiện.")) {
            loadList();
        }
    }

    public String partnerName(Integer id) {
        return partnerList.stream().filter(p -> p.getPartnerId().equals(id))
                .map(DmPartner::getPartnerName).findFirst().orElse("");
    }

    /**
     * Nhà xe đang hợp tác, kèm nhà xe hiện tại của xe đang sửa.
     */
    public List<DmPartner> getVehiclePartnerList() {
        return partnerList.stream()
                .filter(p -> "VEHICLE".equals(p.getPartnerType()))
                .filter(p -> !p.getIsHidden()
                        || p.getPartnerId().equals(current.getPartnerId()))
                .toList();
    }

    public List<DmVehicle> getItemList() {
        return itemList;
    }

    public DmVehicle getCurrent() {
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

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Integer getFilterPartnerId() {
        return filterPartnerId;
    }

    public void setFilterPartnerId(Integer filterPartnerId) {
        this.filterPartnerId = filterPartnerId;
    }

    public Integer getFilterPriority() {
        return filterPriority;
    }

    public void setFilterPriority(Integer filterPriority) {
        this.filterPriority = filterPriority;
    }
}
