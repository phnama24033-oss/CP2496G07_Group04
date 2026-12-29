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

// [BỔ SUNG CỦA LOAN - DANH MỤC ĐỐI TÁC]
// Chuẩn hóa và kiểm tra trùng email, điện thoại, mã số thuế;
// xác thực ưu tiên và quyền quản trị khi lưu/ẩn/xóa đối tác.

import com.antravel.common.IConstants;
import com.antravel.entity.AuditLog;
import com.antravel.entity.DmPartner;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;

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
		return saveValidated(partner);
	}

	@Override
	public DmPartner save(Integer adminId, DmPartner partner) {
		requireAdmin(adminId);
		DmPartner old = partner == null || partner.getPartnerId() == null
				? null : em.find(DmPartner.class, partner.getPartnerId());
		DmPartner saved = saveValidated(partner);
		audit(adminId, saved.getPartnerId(), old == null
				? IConstants.ACTION_INSERT : IConstants.ACTION_UPDATE,
				old == null ? "{}" : partnerAudit(old),
				partnerAudit(saved));
		return saved;
	}

	private DmPartner saveValidated(DmPartner partner) {
		check(partner != null, "Không có dữ liệu đối tác.");
		partner.setPartnerName(trim(partner.getPartnerName()));
		partner.setPhone(trim(partner.getPhone()));
		partner.setEmail(trim(partner.getEmail()));
		partner.setAddress(trim(partner.getAddress()));
		partner.setTaxCode(trim(partner.getTaxCode()));

		check(partner.getPartnerName() != null
				&& !partner.getPartnerName().isEmpty(),
				"Tên đơn vị không được để trống.");
		check(partner.getPartnerType() != null
				&& isPartnerType(partner.getPartnerType()),
				"Hãy chọn lĩnh vực hợp lệ.");
		if (partner.getPhone() != null) {
			partner.setPhone(partner.getPhone().replaceAll("[^0-9]", ""));
		}
		check(partner.getPhone() == null
				|| partner.getPhone().matches("[0-9]{8,15}"),
				"Số điện thoại gồm 8 đến 15 chữ số.");
		if (partner.getEmail() != null) {
			partner.setEmail(partner.getEmail().toLowerCase(
					java.util.Locale.ROOT));
		}
		check(partner.getEmail() == null
				|| partner.getEmail().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"),
				"Email không hợp lệ.");
		if (partner.getTaxCode() != null) {
			partner.setTaxCode(partner.getTaxCode().replaceAll("[\\s.]", ""));
		}
		check(partner.getTaxCode() == null
				|| partner.getTaxCode().matches("[0-9]{10}(?:-[0-9]{3})?")
				|| partner.getTaxCode().matches("[0-9]{13}"),
				"Mã số thuế gồm 10 chữ số, 10 chữ số và 3 số phụ hoặc 13 chữ số.");
		if (partner.getTaxCode() != null) {
			String jpql = partner.getPartnerId() == null
					? "SELECT COUNT(p) FROM DmPartner p WHERE p.taxCode = :taxCode"
					: "SELECT COUNT(p) FROM DmPartner p WHERE p.taxCode = :taxCode "
						+ "AND p.partnerId <> :partnerId";
			jakarta.persistence.TypedQuery<Long> query = em.createQuery(jpql, Long.class)
					.setParameter("taxCode", partner.getTaxCode());
			if (partner.getPartnerId() != null) {
				query.setParameter("partnerId", partner.getPartnerId());
			}
			check(query.getSingleResult() == 0,
					"Mã số thuế đã được sử dụng bởi đối tác khác.");
		}
		if (partner.getEmail() != null) {
			String jpql = partner.getPartnerId() == null
					? "SELECT COUNT(p) FROM DmPartner p WHERE LOWER(p.email) = :email"
					: "SELECT COUNT(p) FROM DmPartner p WHERE LOWER(p.email) = :email "
						+ "AND p.partnerId <> :partnerId";
			jakarta.persistence.TypedQuery<Long> query =
					em.createQuery(jpql, Long.class)
					.setParameter("email", partner.getEmail());
			if (partner.getPartnerId() != null) {
				query.setParameter("partnerId", partner.getPartnerId());
			}
			check(query.getSingleResult() == 0,
					"Email đã được sử dụng bởi đối tác khác.");
		}
		if (partner.getPhone() != null) {
			boolean phoneDuplicate = em.createQuery(
					"SELECT p FROM DmPartner p", DmPartner.class)
					.getResultList().stream()
					.anyMatch(p -> p.getPartnerId() != null
							&& !p.getPartnerId().equals(partner.getPartnerId())
							&& p.getPhone() != null
							&& p.getPhone().replaceAll("[^0-9]", "")
								.equals(partner.getPhone()));
			check(!phoneDuplicate,
					"Số điện thoại đã được sử dụng bởi đối tác khác.");
		}
		check(partner.getPriority() != null
				&& partner.getPriority() >= 1
				&& partner.getPriority() <= 5,
				"Mức ưu tiên phải từ 1 đến 5.");
		if (partner.getIsHidden() == null) partner.setIsHidden(false);
		return super.save(partner);
	}

	@Override
	public void changeHidden(Integer partnerId, boolean hidden) {
		super.changeHidden(partnerId, hidden);
	}

	@Override
	public void changeHidden(Integer adminId, Integer partnerId, boolean hidden) {
		requireAdmin(adminId);
		DmPartner partner = partnerId == null ? null
				: em.find(DmPartner.class, partnerId);
		check(partner != null, "Không tìm thấy đối tác.");
		changeHidden(partnerId, hidden);
		audit(adminId, partnerId, IConstants.ACTION_UPDATE,
				"{\"isHidden\":" + Boolean.TRUE.equals(partner.getIsHidden()) + "}",
				"{\"isHidden\":" + hidden + "}");
	}

	@Override
	public void delete(Integer partnerId) {
		super.delete(partnerId);
	}

	@Override
	public void delete(Integer adminId, Integer partnerId) {
		requireAdmin(adminId);
		DmPartner partner = partnerId == null ? null
				: em.find(DmPartner.class, partnerId);
		check(partner != null, "Không tìm thấy đối tác.");
		String oldData = partnerAudit(partner);
		delete(partnerId);
		audit(adminId, partnerId, IConstants.ACTION_DELETE, oldData, "{}");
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

	private boolean isPartnerType(String type) {
		return "VEHICLE".equals(type) || "HOTEL".equals(type)
				|| "ATTRACTION".equals(type) || "VENUE".equals(type)
				|| "RESTAURANT".equals(type) || "INSURANCE".equals(type)
				|| "EVENT".equals(type) || "OTHER".equals(type);
	}

	private void requireAdmin(Integer adminId) {
		UserAccount user = adminId == null ? null
				: em.find(UserAccount.class, adminId);
		check(user != null && IConstants.USER_ACTIVE.equals(user.getStatus())
				&& IConstants.ROLE_ADMIN.equals(user.getRoleName()),
				"Bạn không có quyền thực hiện thao tác này.");
	}

	private void audit(Integer adminId, Integer recordId, String action,
			String oldData, String newData) {
		AuditLog audit = new AuditLog();
		audit.setUserId(adminId);
		audit.setModuleName("CATALOG");
		audit.setActionName(action);
		audit.setRecordId(String.valueOf(recordId));
		audit.setOldData(oldData);
		audit.setNewData(newData);
		audit.setCreatedAt(LocalDateTime.now(
				java.time.ZoneId.of("Asia/Ho_Chi_Minh")));
		em.persist(audit);
	}

	private String partnerAudit(DmPartner partner) {
		return "{\"partnerType\":\"" + jsonEscape(partner.getPartnerType())
				+ "\",\"partnerName\":\"" + jsonEscape(partner.getPartnerName())
				+ "\",\"phone\":\"" + jsonEscape(partner.getPhone())
				+ "\",\"email\":\"" + jsonEscape(partner.getEmail())
				+ "\",\"address\":\"" + jsonEscape(partner.getAddress())
				+ "\",\"taxCode\":\"" + jsonEscape(partner.getTaxCode())
				+ "\",\"priority\":" + (partner.getPriority() == null ? 3 : partner.getPriority())
				+ ",\"isHidden\":" + Boolean.TRUE.equals(partner.getIsHidden()) + "}";
	}

	private String jsonEscape(String value) {
		if (value == null) return "";
		return value.replace("\\", "\\\\").replace("\"", "\\\"")
				.replace("\r", "\\r").replace("\n", "\\n");
	}
}
