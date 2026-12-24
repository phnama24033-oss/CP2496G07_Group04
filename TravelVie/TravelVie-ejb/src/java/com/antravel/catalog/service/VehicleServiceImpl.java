//--------------------------- MAIN ---------------------------//
//  Filename	:	VehicleServiceImpl.java
//  Purpose		:	Cai dat VehicleService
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

import com.antravel.entity.DmVehicle;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt VehicleService. Người phụ trách module catalog viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class VehicleServiceImpl extends AbstractCatalogImpl<DmVehicle>
		implements VehicleService {

	@Override
	public DmVehicle save(DmVehicle v) {
		check(v.getPartnerId() != null, "Hãy chọn nhà xe.");
		check(!blank(v.getVehicleName()), "Hãy nhập tên dòng xe.");
		check(!blank(v.getPlateNumber()), "Hãy nhập biển số.");
		check(v.getSeatCount() != null && v.getSeatCount() > 0,
				"Số ghế phải lớn hơn 0.");
		v.setPlateNumber(normalize(v.getPlateNumber()));
		Long same = em.createQuery("SELECT COUNT(e) FROM DmVehicle e "
				+ "WHERE e.plateNumber = :plate AND e.vehicleId <> :id", Long.class)
				.setParameter("plate", v.getPlateNumber())
				.setParameter("id", v.getVehicleId() == null ? 0 : v.getVehicleId())
				.getSingleResult();
		check(same == 0, "Biển số xe đã tồn tại.");
		return super.save(v);
	}

	@Override
	public boolean existsPlate(String plateNumber) {
		return em.createQuery("SELECT COUNT(e) FROM DmVehicle e "
				+ "WHERE e.plateNumber = :plate", Long.class)
				.setParameter("plate", normalize(plateNumber))
				.getSingleResult() > 0;
	}

	@Override
	public List<DmVehicle> findUsable() {
		return em.createQuery("SELECT v FROM DmVehicle v WHERE v.isHidden = false "
				+ "AND v.partnerId IN (SELECT p.partnerId FROM DmPartner p "
				+ "WHERE p.isHidden = false) ORDER BY v.priority DESC",
				DmVehicle.class).getResultList();
	}

	private String normalize(String plate) {
		return plate.replaceAll("\\s", "").toUpperCase();
	}

	private boolean blank(String text) {
		return text == null || text.trim().isEmpty();
	}

	@Override
	protected Class<DmVehicle> getEntityClass() {
		return DmVehicle.class;
	}

	@Override
	protected String getIdName() {
		return "vehicleId";
	}
}