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

// [BỔ SUNG CỦA LOAN - DANH MỤC PHƯƠNG TIỆN]
// Chuẩn hóa biển số, kiểm tra trùng biển số, đối tác nhà xe,
// số ghế và mức ưu tiên 1-5.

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
		com.antravel.entity.DmPartner partner =
				em.find(com.antravel.entity.DmPartner.class, v.getPartnerId());
		check(partner != null && "VEHICLE".equals(partner.getPartnerType()),
				"Đối tác phải thuộc lĩnh vực nhà xe.");
		DmVehicle stored = v.getVehicleId() == null ? null
				: em.find(DmVehicle.class, v.getVehicleId());
		boolean keepingExistingPartner = stored != null
				&& v.getPartnerId().equals(stored.getPartnerId());
		check(!Boolean.TRUE.equals(partner.getIsHidden()) || keepingExistingPartner,
				"Nhà xe đang ẩn hoặc ngừng hợp tác, không thể gán cho phương tiện mới.");
		check(!blank(v.getVehicleName()), "Hãy nhập tên dòng xe.");
		v.setVehicleName(v.getVehicleName().trim());
		check(!blank(v.getPlateNumber()), "Hãy nhập biển số.");
		check(v.getSeatCount() != null && v.getSeatCount() > 0,
				"Số ghế phải lớn hơn 0.");
		check(v.getPriority() != null && v.getPriority() >= 1
				&& v.getPriority() <= 5,
				"Mức ưu tiên phải từ 1 đến 5.");
		v.setPlateNumber(normalize(v.getPlateNumber()));
		check(v.getPlateNumber().matches("[A-ZĐ0-9]{4,20}")
				, "Biển số xe không hợp lệ.");
		List<DmVehicle> existing = em.createQuery(
				"SELECT e FROM DmVehicle e", DmVehicle.class).getResultList();
		boolean duplicate = existing.stream()
				.anyMatch(e -> !e.getVehicleId().equals(v.getVehicleId())
						&& normalize(e.getPlateNumber()).equals(v.getPlateNumber()));
		check(!duplicate, "Biển số xe đã tồn tại.");
		if (v.getIsHidden() == null) v.setIsHidden(false);
		return super.save(v);
	}

	@Override
	public void delete(Integer vehicleId) {
		check(vehicleId != null
				&& em.find(DmVehicle.class, vehicleId) != null,
				"Không tìm thấy phương tiện.");
		Long usageCount = em.createQuery(
				"SELECT COUNT(d) FROM Departure d "
				+ "WHERE d.vehicleId = :vehicleId", Long.class)
				.setParameter("vehicleId", vehicleId)
				.getSingleResult();
		check(usageCount == null || usageCount == 0,
				"Phương tiện đã được sử dụng trong chuyến đi và không thể "
				+ "xóa. Hãy ẩn phương tiện để giữ dữ liệu lịch sử.");
		super.delete(vehicleId);
	}

	@Override
	public boolean existsPlate(String plateNumber) {
		String normalized = normalize(plateNumber);
		return em.createQuery("SELECT e FROM DmVehicle e", DmVehicle.class)
				.getResultList().stream()
				.anyMatch(e -> normalize(e.getPlateNumber()).equals(normalized));
	}

	@Override
	public List<DmVehicle> findUsable() {
		return em.createQuery("SELECT v FROM DmVehicle v WHERE v.isHidden = false "
				+ "AND v.partnerId IN (SELECT p.partnerId FROM DmPartner p "
				+ "WHERE p.isHidden = false) ORDER BY v.priority DESC",
				DmVehicle.class).getResultList();
	}

	private String normalize(String plate) {
		return plate == null ? "" : plate.replaceAll("[\\s.-]", "")
				.toUpperCase(java.util.Locale.ROOT);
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