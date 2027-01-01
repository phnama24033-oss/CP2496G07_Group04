//  Filename	:	EventPackageRequestServiceImpl.java
//  Purpose	:	Nghiep vu yeu cau dat goi
//  Create date	:	30/12/2026
//  Author	:	Project Team
//  Version	:	1.0
//  Copyright	:	An Travel and Events
//  ChangedSign	:	
package com.antravel.event.service;

// [LIÊN KẾT CHỨC NĂNG - LOAN]
// Đăng gói tạo/cập nhật bài COMMUNITY và liên kết qua ArticlePackage.
// Cộng đồng tìm lại gói công khai theo packagesOf(articleId).

import com.antravel.common.AbstractService;
import com.antravel.entity.Article;
import com.antravel.entity.EventPackage;
import com.antravel.entity.EventPackageRequest;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Cột publishedAt được đọc, ghi bằng truy vấn gốc. */
@Stateless
public class EventPackageRequestServiceImpl extends AbstractService
		implements EventPackageRequestService {

	@Override
	public List<EventPackage> findPublished() {
		List<?> ids = em.createNativeQuery("SELECT packageId "
				+ "FROM EventPackage WHERE status = 'APPROVED' "
				+ "AND publishedAt IS NOT NULL ORDER BY publishedAt DESC")
				.getResultList();
		List<EventPackage> result = new ArrayList<EventPackage>();

		for (Object id : ids) {
			result.add(em.find(EventPackage.class, ((Number) id).intValue()));
		}
		return result;
	}

	@Override
	public EventPackage findOpen(Integer packageId) {
		return isPublished(packageId)
				? em.find(EventPackage.class, packageId) : null;
	}

	@Override
	public boolean isPublished(Integer packageId) {
		if (packageId == null) {
			return false;
		}
		Number count = (Number) em.createNativeQuery("SELECT COUNT(*) "
				+ "FROM EventPackage WHERE packageId = ?1 "
				+ "AND status = 'APPROVED' AND publishedAt IS NOT NULL")
				.setParameter(1, packageId).getSingleResult();
		return count.intValue() > 0;
	}

	@Override
	public void publish(Integer packageId, boolean publish,
			Integer actorId) {
		requireRole(actorId, "OPERATOR", "ADMIN");
		EventPackage item = require(EventPackage.class, packageId,
				"Không tìm thấy gói sự kiện.");
		check("APPROVED".equals(item.getStatus()),
				"Chỉ đăng bài cho gói đã duyệt.");
		em.createNativeQuery("UPDATE EventPackage SET publishedAt = "
				+ (publish ? "SYSDATETIME()" : "NULL")
				+ " WHERE packageId = ?1")
				.setParameter(1, packageId).executeUpdate();
		if (publish) {
			saveArticle(item, actorId);
		} else {
			em.createNativeQuery("UPDATE Article SET status = 'DRAFT' "
					+ "WHERE articleId IN (SELECT articleId "
					+ "FROM ArticlePackage WHERE packageId = ?1)")
					.setParameter(1, packageId).executeUpdate();
		}
	}

	/** Đăng gói thì tạo bài viết, đăng lại thì cập nhật bài cũ. */
	private void saveArticle(EventPackage item, Integer actorId) {
		List<?> ids = em.createNativeQuery("SELECT articleId "
				+ "FROM ArticlePackage WHERE packageId = ?1")
				.setParameter(1, item.getPackageId()).getResultList();
		Article article = ids.isEmpty() ? null : em.find(Article.class,
				((Number) ids.get(0)).intValue());
		boolean created = article == null;

		if (created) {
			article = new Article();
			article.setAuthorId(actorId);
			article.setArticleType(Article.TYPE_COMMUNITY);
			article.setViewCount(0);
			article.setCreatedAt(LocalDateTime.now());
		}
		article.setTitle(item.getPackageName());
		article.setContent(articleContent(item));
		article.setArticleType(Article.TYPE_COMMUNITY);
		article.setStatus("APPROVED");
		article.setReviewerId(actorId);
		if (created) {
			em.persist(article);
			em.flush();
			em.createNativeQuery("INSERT INTO ArticlePackage "
					+ "(articleId, packageId) VALUES (?1, ?2)")
					.setParameter(1, article.getArticleId())
					.setParameter(2, item.getPackageId()).executeUpdate();
		}
	}

	private String articleContent(EventPackage item) {
		StringBuilder text = new StringBuilder();
		java.text.NumberFormat money = java.text.NumberFormat
				.getIntegerInstance(java.util.Locale.forLanguageTag("vi-VN"));

		if (item.getImageUrl() != null && !item.getImageUrl().isBlank()) {
			text.append("<p><img src=\"package-image?id=")
					.append(item.getPackageId()).append("\"></p>\n");
		}
		if (item.getDescription() != null) {
			text.append(item.getDescription().trim()).append('\n');
		}
		text.append("Loại sự kiện: ").append(item.getEventType())
				.append("\nSố khách: ").append(item.getMinGuests())
				.append(" - ").append(item.getMaxGuests())
				.append("\nGiá từ: ").append(money.format(item.getBasePrice()))
				.append(" VND");
		if (item.getLocationName() != null) {
			text.append("\nĐịa điểm: ").append(item.getLocationName());
		}
		return text.toString();
	}

	@Override
	public Integer findArticleId(Integer packageId) {
		return findLink("SELECT a.articleId FROM ArticlePackage ap "
				+ "JOIN Article a ON a.articleId = ap.articleId "
				+ "WHERE ap.packageId = ?1 AND a.status = 'APPROVED'",
				packageId);
	}

	@Override
	public Integer findPackageId(Integer articleId) {
		Integer id = findLink("SELECT packageId FROM ArticlePackage "
				+ "WHERE articleId = ?1", articleId);
		return isPublished(id) ? id : null;
	}

	@Override
	public List<EventPackage> packagesOf(Integer articleId) {
		if (articleId == null) {
			return java.util.Collections.emptyList();
		}
		List<?> ids = em.createNativeQuery(
				"SELECT ap.packageId FROM ArticlePackage ap "
				+ "JOIN EventPackage ep ON ep.packageId = ap.packageId "
				+ "WHERE ap.articleId = ?1 AND ep.status = 'APPROVED' "
				+ "AND ep.publishedAt IS NOT NULL "
				+ "ORDER BY ep.packageId DESC")
				.setParameter(1, articleId)
				.getResultList();
		List<EventPackage> packages = new ArrayList<EventPackage>();
		for (Object id : ids) {
			EventPackage item = em.find(EventPackage.class,
					((Number) id).intValue());
			if (item != null) packages.add(item);
		}
		return packages;
	}

	@Override
	public List<EventPackage> packagesOfForArticleReview(Integer articleId,
			Integer adminId) {
		requireRole(adminId, "ADMIN");
		if (articleId == null) {
			return java.util.Collections.emptyList();
		}
		List<?> ids = em.createNativeQuery(
				"SELECT ap.packageId FROM ArticlePackage ap "
				+ "WHERE ap.articleId = ?1 ORDER BY ap.packageId DESC")
				.setParameter(1, articleId)
				.getResultList();
		List<EventPackage> packages = new ArrayList<EventPackage>();
		for (Object id : ids) {
			EventPackage item = em.find(EventPackage.class,
					((Number) id).intValue());
			if (item != null) packages.add(item);
		}
		return packages;
	}

	private Integer findLink(String sql, Integer key) {
		if (key == null) {
			return null;
		}
		List<?> ids = em.createNativeQuery(sql).setParameter(1, key)
				.getResultList();
		return ids.isEmpty() ? null : ((Number) ids.get(0)).intValue();
	}

	@Override
	public void send(EventPackageRequest request, Integer customerId) {
		requireRole(customerId, "CUSTOMER");
		EventPackage item = findOpen(request.getPackageId());

		check(item != null, "Gói này hiện không nhận yêu cầu.");
		check(request.getStartAt() != null
				&& request.getStartAt().isAfter(LocalDateTime.now()),
				"Ngày tổ chức phải ở tương lai.");
		check(request.getGuestCount() != null
				&& request.getGuestCount() >= item.getMinGuests()
				&& request.getGuestCount() <= item.getMaxGuests(),
				"Số khách nằm ngoài khoảng của gói.");
		check(request.getNote() == null || request.getNote().length() <= 500,
				"Ghi chú tối đa 500 ký tự.");
		request.setCustomerId(customerId);
		request.setStatus("NEW");
		request.setCreatedAt(LocalDateTime.now());
		em.persist(request);
	}

	@Override
	public List<EventPackageRequest> findMine(Integer customerId) {
		return em.createQuery("SELECT r FROM EventPackageRequest r "
				+ "WHERE r.customerId = :id ORDER BY r.requestId DESC",
				EventPackageRequest.class)
				.setParameter("id", customerId).getResultList();
	}

	@Override
	public List<EventPackageRequest> findAll(Integer actorId) {
		requireRole(actorId, "OPERATOR", "ADMIN");
		return em.createQuery("SELECT r FROM EventPackageRequest r "
				+ "ORDER BY r.requestId DESC", EventPackageRequest.class)
				.getResultList();
	}

	@Override
	public void changeStatus(Integer requestId, String status,
			Integer actorId) {
		requireRole(actorId, "OPERATOR");
		EventPackageRequest item = require(EventPackageRequest.class,
				requestId, "Không tìm thấy yêu cầu.");
		String old = item.getStatus();
		boolean open = "NEW".equals(old) || "CONSULTING".equals(old);

		check(open && ("CANCELLED".equals(status)
				|| "NEW".equals(old) && "CONSULTING".equals(status)
				|| "CONSULTING".equals(old) && "CONFIRMED".equals(status)),
				"Không thể chuyển sang trạng thái này.");
		item.setStatus(status);
		item.setHandlerId(actorId);
	}

	@Override
	public String packageName(Integer packageId) {
		EventPackage item = em.find(EventPackage.class, packageId);
		return item == null ? "" : item.getPackageName();
	}

	private void requireRole(Integer actorId, String... roles) {
		UserAccount user = require(UserAccount.class, actorId,
				"Không tìm thấy tài khoản.");

		check(java.util.Arrays.asList(roles).contains(user.getRoleName()),
				"Bạn không có quyền thực hiện thao tác này.");
	}
}
