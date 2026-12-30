//  Filename	:	EventPackageController.java
//  Purpose	:	Backing bean trang goi su kien
//  Create date	:	29/12/2026
//  Author	:	Project Team
//  Version	:	1.0
//  Copyright	:	An Travel and Events
//  ChangedSign	:	
package com.antravel.event.controller;

import com.antravel.account.controller.AvatarStorage;
import com.antravel.account.service.AccountService;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.catalog.service.PlaceService;
import com.antravel.entity.DmPlace;
import com.antravel.entity.EventPackage;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.EventPackageService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.primefaces.PrimeFaces;
import org.primefaces.event.FileUploadEvent;

/** Backing bean của EV_DSEventPackage.xhtml. */
@Named
@ViewScoped
public class EventPackageController extends BaseController {

	private static final long serialVersionUID = 1L;

	@EJB
	private EventPackageService packageService;

	@EJB
	private PlaceService placeService;

	private List<EventPackage> packageList;
	private List<DmPlace> placeList;
	private Integer placeId;
	private EventPackage current;
	private String note;
	private EventPackage viewed;
	private UserAccount creator;

	@EJB
	private AccountService accountService;

	@PostConstruct
	public void init() {
		packageList = packageService.findAll(getCurrentUserId());
		placeList = new ArrayList<DmPlace>();
		for (String type : new String[] {"VENUE", "HOTEL", "RESTAURANT",
				"ATTRACTION", "OTHER"}) {
			placeList.addAll(placeService.findByType(type, false));
		}
	}

	public void actionNew() {
		current = new EventPackage();
		placeId = null;
	}

	/** Đọc lại từ database để bỏ những sửa đổi chưa lưu lần trước. */
	public void actionEdit(EventPackage item) {
		init();
		for (EventPackage fresh : packageList) {
			if (fresh.getPackageId().equals(item.getPackageId())) {
				current = fresh;
			}
		}
		placeId = null;
	}

	/** Lấy tên và tọa độ từ địa điểm trong danh mục. */
	public void actionPickPlace() {
		for (DmPlace place : placeList) {
			if (place.getPlaceId().equals(placeId)) {
				String address = place.getAddress();
				String name = address == null || address.isBlank()
						? place.getPlaceName() + ", " + place.getProvince()
						: place.getPlaceName() + ", " + address;
				current.setLocationName(name.length() > 255
						? name.substring(0, 255) : name);
				current.setLatitude(place.getLatitude());
				current.setLongitude(place.getLongitude());
			}
		}
	}

	public List<DmPlace> getPlaceList() {
		return placeList;
	}

	public Integer getPlaceId() {
		return placeId;
	}

	public void setPlaceId(Integer placeId) {
		this.placeId = placeId;
	}

	public void actionCancel() {
		current = null;
		init();
	}

	public void actionSave() {
		if (current == null) {
			addError("Không có dữ liệu gói sự kiện.");
			return;
		}
		if (runAction(() -> packageService.save(current, getCurrentUserId()),
				"Đã lưu gói sự kiện.")) {
			actionCancel();
			PrimeFaces.current().ajax().addCallbackParam("saved", true);
		}
	}

	public void actionStatus(Integer packageId, String status) {
		if (runAction(() -> packageService.changeStatus(packageId, status,
				note, getCurrentUserId()), "Đã cập nhật trạng thái.")) {
			note = null;
		}
		init();
		if (viewed != null) {
			for (EventPackage fresh : packageList) {
				if (fresh.getPackageId().equals(viewed.getPackageId())) {
					viewed = fresh;
				}
			}
		}
	}

	/** Dùng chung kho ảnh với ảnh đại diện. */
	public void handleUpload(FileUploadEvent event) {
		try {
			current.setImageUrl("/avatar-image/"
					+ AvatarStorage.store(event.getFile().getContent()));
		} catch (BusinessException e) {
			addError(e.getMessage());
		} catch (IOException e) {
			addError("Không thể lưu ảnh. Vui lòng thử lại.");
		}
	}

	public void actionView(EventPackage item) {
		viewed = item;
		creator = accountService.findUser(item.getCreatorId());
		note = null;
	}

	public UserAccount getCreator() {
		return creator;
	}

	public String statusLabel(String status) {
		switch (status == null ? "" : status) {
			case "DRAFT":
				return "Nháp";
			case "PENDING":
				return "Chờ duyệt";
			case "APPROVED":
				return "Đã duyệt";
			case "REJECTED":
				return "Bị từ chối";
			case "HIDDEN":
				return "Đang ẩn";
			default:
				return status;
		}
	}

	public EventPackage getViewed() {
		return viewed;
	}

	public List<EventPackage> getPackageList() {
		return packageList;
	}

	public EventPackage getCurrent() {
		return current;
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}
}
