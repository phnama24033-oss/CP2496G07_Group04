//--------------------------- MAIN ---------------------------//
//  Filename	:	PartnerController.java
//  Purpose		:	Backing bean cua danh mục đối tác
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
import com.antravel.common.BaseController;
import com.antravel.entity.DmPartner;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;


/**
 * Backing bean: Danh mục đối tác.
 * @author Project Team
 */
@Named
@ViewScoped
public class PartnerController extends BaseController {

	private static final long serialVersionUID = 1L;

	@EJB
	private PartnerService partnerService;

	private List<DmPartner> partnerList;
	private DmPartner updatePartner = new DmPartner();
	private boolean showEdit;
	private boolean showHidden;
	private String keyword = "";
	private String filterType = "";
	private Integer filterPriority;

	@PostConstruct
	public void init() {
		loadPartnerList();
	}

	public void preAddPartner() {
		updatePartner = new DmPartner();
		showEdit = true;
	}

	public void preEditPartner(DmPartner partner) {
		updatePartner = partnerService.find(partner.getPartnerId());
		showEdit = true;
	}

	public void actionSavePartner() {
		if (runAction(() -> partnerService.save(getCurrentUserId(), updatePartner),
				"Đã lưu đối tác.")) {
			showEdit = false;
			loadPartnerList();
		}
	}

	public void actionCancel() {
		showEdit = false;
	}

	public void actionChangeHidden(DmPartner partner) {
		runAction(() -> partnerService.changeHidden(getCurrentUserId(),
				partner.getPartnerId(),
				!partner.getIsHidden()), "Đã đổi trạng thái.");
		loadPartnerList();
	}

	// [BỔ SUNG CỦA LOAN - DANH MỤC] Xóa khi không còn tham chiếu.
	public void actionDelete(DmPartner partner) {
		if (partner == null) {
			addError("Không tìm thấy đối tác.");
			return;
		}
		if (runAction(() -> partnerService.delete(getCurrentUserId(), partner.getPartnerId()),
				"Đã xóa đối tác.")) {
			loadPartnerList();
		}
	}

	public void loadPartnerList() {
		partnerList = partnerService.findAll(showHidden);
	}

	public void applyFilters() {
		// The backing list is loaded by loadPartnerList; filter locally for
		// immediate search/type/priority feedback.
		loadPartnerList();
	}

	public void clearFilters() {
		keyword = "";
		filterType = "";
		filterPriority = null;
		loadPartnerList();
	}

	public long getTotalCount() {
		return getFilteredPartnerList().size();
	}

	public long getActiveCount() {
		return getFilteredPartnerList().stream()
				.filter(p -> !Boolean.TRUE.equals(p.getIsHidden())).count();
	}

	public long getHiddenCount() {
		return getFilteredPartnerList().stream()
				.filter(p -> Boolean.TRUE.equals(p.getIsHidden())).count();
	}

	public List<DmPartner> getPartnerList() {
		return getFilteredPartnerList();
	}

	public List<DmPartner> getFilteredPartnerList() {
		if (partnerList == null) return new ArrayList<>();
		String text = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
		return partnerList.stream()
				.filter(p -> text.isEmpty()
						|| contains(p.getPartnerName(), text)
						|| contains(p.getPhone(), text)
						|| contains(p.getEmail(), text)
						|| contains(p.getTaxCode(), text)
						|| contains(p.getAddress(), text))
				.filter(p -> filterType == null || filterType.isEmpty()
						|| filterType.equals(p.getPartnerType()))
				.filter(p -> filterPriority == null
						|| (p.getPriority() != null
							&& p.getPriority().intValue() == filterPriority))
				.collect(Collectors.toList());
	}

	private boolean contains(String value, String text) {
		return value != null
				&& value.toLowerCase(Locale.ROOT).contains(text);
	}

	public DmPartner getUpdatePartner() {
		return updatePartner;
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

	public String getKeyword() { return keyword; }

	public void setKeyword(String keyword) { this.keyword = keyword; }

	public String getFilterType() { return filterType; }

	public void setFilterType(String filterType) { this.filterType = filterType; }

	public Integer getFilterPriority() { return filterPriority; }

	public void setFilterPriority(Integer filterPriority) {
		this.filterPriority = filterPriority;
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
