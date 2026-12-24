//--------------------------- MAIN ---------------------------//
//  Filename	:	PartnerServiceImpl.java
//  Purpose		:	Cai dat PartnerService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.catalog.service;

import com.antravel.entity.DmPartner;
import jakarta.ejb.Stateless;

/**
 * Cài đặt PartnerService. Người phụ trách module catalog viết code trong file
 * này.
 * @author Project Team
 */
/** Cài đặt PartnerService: kiểm tra dữ liệu trước khi lưu đối tác.-DM đối tác*/
@Stateless
public class PartnerServiceImpl extends AbstractCatalogImpl<DmPartner>
		implements PartnerService {

	@Override
	public DmPartner save(DmPartner partner) {
		partner.setPartnerName(trim(partner.getPartnerName()));
		partner.setPhone(trim(partner.getPhone()));
		partner.setEmail(trim(partner.getEmail()));
		partner.setAddress(trim(partner.getAddress()));
		partner.setTaxCode(trim(partner.getTaxCode()));

		check(partner.getPartnerName() != null, "Tên đơn vị không được để trống.");
		check(partner.getPartnerType() != null, "Hãy chọn lĩnh vực.");
		check(partner.getPhone() == null
				|| partner.getPhone().matches("[0-9]{8,15}"),
				"Số điện thoại gồm 8 đến 15 chữ số.");
		check(partner.getEmail() == null
				|| partner.getEmail().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"),
				"Email không hợp lệ.");
		return super.save(partner);
	}

	@Override
	protected Class<DmPartner> getEntityClass() {
		return DmPartner.class;
	}

	@Override
	protected String getIdName() {
		return "partnerId";
	}

	private String trim(String text) {
		return text == null || text.trim().isEmpty() ? null : text.trim();
	}
}
