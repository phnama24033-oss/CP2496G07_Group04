//  Filename	:	EventPackageServiceImpl.java
//  Purpose	:	Nghiep vu goi su kien mau
//  Create date	:	29/12/2026
//  Author	:	Project Team
//  Version	:	1.0
//  Copyright	:	An Travel and Events
//  ChangedSign	:	
package com.antravel.event.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.EventPackage;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.util.List;

/** Nhân viên soạn gói, quản trị viên duyệt. */
@Stateless
public class EventPackageServiceImpl extends AbstractService
		implements EventPackageService {

	@Override
	public List<EventPackage> findAll(Integer actorId) {
		// Admin chỉ thấy gói điều hành đã gửi duyệt
		String filter = "ADMIN".equals(requireStaff(actorId))
				? "WHERE p.status <> 'DRAFT' " : "";
		return em.createQuery("SELECT p FROM EventPackage p " + filter
				+ "ORDER BY p.packageId DESC", EventPackage.class)
				.getResultList();
	}

	@Override
	public EventPackage save(EventPackage input, Integer actorId) {
		check("OPERATOR".equals(requireStaff(actorId)),
				"Chỉ điều hành được tạo, sửa gói.");
		check(input != null, "Không có dữ liệu gói sự kiện.");
		check(filled(input.getPackageName()), "Hãy nhập tên gói.");
		check(filled(input.getEventType()), "Hãy nhập loại sự kiện.");
		check(input.getPackageName().length() <= 200,
				"Tên gói không quá 200 ký tự.");
		check(input.getEventType().length() <= 100,
				"Loại sự kiện không quá 100 ký tự.");
		check(input.getMinGuests() != null && input.getMinGuests() > 0
				&& input.getMaxGuests() != null
				&& input.getMaxGuests() >= input.getMinGuests(),
				"Số khách không hợp lệ.");
		check(input.getBasePrice() != null
				&& input.getBasePrice().signum() >= 0, "Giá không hợp lệ.");
		check(filled(input.getLocationName())
				&& input.getLatitude() != null
				&& input.getLongitude() != null,
				"Hãy nhập tên địa điểm và chọn vị trí trên bản đồ.");
		check(input.getLocationName().length() <= 255,
				"Tên địa điểm không quá 255 ký tự.");
		if (input.getPackageId() == null) {
			input.setCreatorId(actorId);
			input.setCreatedAt(LocalDateTime.now());
		} else {
			EventPackage existing = require(EventPackage.class,
					input.getPackageId(),
					"Không tìm thấy gói sự kiện.");
			check("DRAFT".equals(existing.getStatus())
					|| "REJECTED".equals(existing.getStatus()),
					"Chỉ sửa gói nháp hoặc gói bị từ chối.");
			input.setCreatorId(existing.getCreatorId());
			input.setCreatedAt(existing.getCreatedAt());
			input.setReviewerId(existing.getReviewerId());
			input.setReviewNote(existing.getReviewNote());
		}
		// Sửa nội dung thì phải gửi duyệt lại
		input.setStatus("DRAFT");
		input.setReviewerId(null);
		input.setReviewNote(null);
		return em.merge(input);
	}

	@Override
	public void changeStatus(Integer packageId, String status, String note,
			Integer actorId) {
		String role = requireStaff(actorId);
		EventPackage item = require(EventPackage.class, packageId,
				"Không tìm thấy gói sự kiện.");

		if ("PENDING".equals(status)) {
			check("OPERATOR".equals(role), "Chỉ điều hành được gửi duyệt.");
			check("DRAFT".equals(item.getStatus())
					|| "REJECTED".equals(item.getStatus()),
					"Chỉ gửi duyệt gói nháp hoặc bị từ chối.");
		} else {
			check("ADMIN".equals(role), "Chỉ quản trị viên được duyệt, ẩn.");
			if ("HIDDEN".equals(status)) {
				check("APPROVED".equals(item.getStatus()),
						"Chỉ ẩn gói đã duyệt.");
			} else if (!("APPROVED".equals(status)
					&& "HIDDEN".equals(item.getStatus()))) {
				// Riêng hiện lại gói đang ẩn thì không cần duyệt lại
				check("APPROVED".equals(status) || "REJECTED".equals(status),
						"Trạng thái không hợp lệ.");
				check("PENDING".equals(item.getStatus()),
						"Gói không ở trạng thái chờ duyệt.");
				check("APPROVED".equals(status) || filled(note),
						"Hãy nhập lý do từ chối.");
				item.setReviewerId(actorId);
				item.setReviewNote(note);
			}
		}
		item.setStatus(status);
		if ("HIDDEN".equals(status) || "APPROVED".equals(status)) {
			// Bài viết của gói ẩn hiện theo gói
			em.flush();
			em.createNativeQuery("UPDATE Article SET status = CASE "
					+ "WHEN EXISTS (SELECT 1 FROM EventPackage "
					+ "WHERE packageId = ?1 AND status = 'APPROVED' "
					+ "AND publishedAt IS NOT NULL) "
					+ "THEN 'APPROVED' ELSE 'DRAFT' END "
					+ "WHERE articleId IN (SELECT articleId "
					+ "FROM ArticlePackage WHERE packageId = ?1)")
					.setParameter(1, packageId).executeUpdate();
		}
	}

	private String requireStaff(Integer actorId) {
		UserAccount user = require(UserAccount.class, actorId,
				"Không tìm thấy tài khoản.");

		check("ADMIN".equals(user.getRoleName())
				|| "OPERATOR".equals(user.getRoleName()),
				"Bạn không có quyền quản lý gói sự kiện.");
		return user.getRoleName();
	}

	private static boolean filled(String value) {
		return value != null && !value.isBlank();
	}
}
