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
import java.util.List;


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
		if (runAction(() -> partnerService.save(updatePartner),
				"Đã lưu đối tác.")) {
			showEdit = false;
			loadPartnerList();
		}
	}

	public void actionCancel() {
		showEdit = false;
	}

	public void actionChangeHidden(DmPartner partner) {
		runAction(() -> partnerService.changeHidden(partner.getPartnerId(),
				!partner.getIsHidden()), "Đã đổi trạng thái.");
		loadPartnerList();
	}

	public void loadPartnerList() {
		partnerList = partnerService.findAll(showHidden);
	}

	public List<DmPartner> getPartnerList() {
		return partnerList;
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


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
