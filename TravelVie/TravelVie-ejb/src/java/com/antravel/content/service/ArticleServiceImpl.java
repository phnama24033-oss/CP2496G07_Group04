//--------------------------- MAIN ---------------------------//
//  Filename	:	ArticleServiceImpl.java
//  Purpose		:	Cai dat ArticleService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.content.service;

// [BỔ SUNG CỦA LOAN - BÀI VIẾT CẨM NANG]
// Chỉ cho gắn/đếm lượt bấm tour đã duyệt và còn chuyến mở bán.

// [BỔ SUNG CỦA LOAN - BÀI VIẾT CẨM NANG]
// Chỉ trả tour đoàn đã duyệt, còn chuyến mở bán/còn chỗ;
// kiểm tra lại điều kiện đặt chỗ khi gắn tour và bấm Đặt ngay.

import com.antravel.common.AbstractService;
import com.antravel.account.service.AccountService;
import com.antravel.common.IConstants;
import com.antravel.entity.Article;
import com.antravel.entity.ArticleEvent;
import com.antravel.entity.ArticleEventPK;
import com.antravel.entity.ArticleTour;
import com.antravel.entity.ArticleTourPK;
import com.antravel.entity.Tour;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.EventArticleOption;
import com.antravel.event.service.EventService;
import com.antravel.common.BusinessRules;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Cài đặt ArticleService. Người phụ trách module content viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class ArticleServiceImpl extends AbstractService
		implements ArticleService {

	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	@EJB
	private AccountService accountService;

	@EJB
	private EventService eventService;

	@EJB
	private FilterService filterService;

	// Methods ---------------------------------------------------

	@Override
	public Article saveArticle(Article article) {
		check(article != null, "Không tìm thấy dữ liệu bài viết.");
		check(article.getAuthorId() != null, "Thiếu người tạo bài viết.");
		check(article.getTitle() != null && !article.getTitle().trim().isEmpty()
				&& article.getTitle().trim().length() <= 200,
				"Tiêu đề bài viết từ 1 đến 200 ký tự.");
		check(article.getContent() != null && !article.getContent().trim().isEmpty(),
				"Nội dung bài viết không được để trống.");
		UserAccount author = accountService.findUser(article.getAuthorId());
		check(author != null
				&& (IConstants.ROLE_OPERATOR.equals(author.getRoleName())
						|| IConstants.ROLE_OPERATOR.equals(author.getRoleName())
						|| IConstants.ROLE_ADMIN.equals(author.getRoleName())),
				"Chỉ người tạo tour, điều hành hoặc quản trị viên được soạn bài.");
		article.setTitle(article.getTitle().trim());
		article.setContent(article.getContent().trim());
		if (article.getArticleId() == null) {
			article.setStatus("DRAFT");
			article.setViewCount(0);
			article.setCreatedAt(LocalDateTime.now());
			em.persist(article);
			em.flush();
			return article;
		}
		Article stored = require(Article.class, article.getArticleId(),
				"Không tìm thấy bài viết.");
		check(stored.getAuthorId().equals(article.getAuthorId()),
				"Bạn không có quyền sửa bài viết này.");
		check("DRAFT".equals(stored.getStatus())
				|| "REJECTED".equals(stored.getStatus()),
				"Chỉ bài đang soạn hoặc bị từ chối mới được sửa.");
		stored.setTitle(article.getTitle());
		stored.setContent(article.getContent());
		stored.setStatus("DRAFT");
		stored.setReviewNote(null);
		stored.setReviewerId(null);
		em.flush();
		return stored;
	}

	@Override
	public void submitArticle(Integer articleId, Integer authorId) {
		Article article = require(Article.class, articleId,
				"Không tìm thấy bài viết.");
		check(article.getAuthorId().equals(authorId),
				"Bạn không có quyền gửi bài viết này.");
		check("DRAFT".equals(article.getStatus())
				|| "REJECTED".equals(article.getStatus()),
				"Chỉ bài đang soạn hoặc bị từ chối mới được gửi duyệt.");
		article.setStatus("PENDING");
		article.setReviewNote(null);
		em.flush();
	}

	@Override
	public Article reviewArticle(Integer articleId, Integer adminId,
			boolean approved, String reason) {
		UserAccount reviewer = accountService.findUser(adminId);
		check(reviewer != null
				&& IConstants.ROLE_ADMIN.equals(reviewer.getRoleName()),
				"Chỉ quản trị viên mới được duyệt bài viết.");
		Article article = require(Article.class, articleId,
				"Không tìm thấy bài viết.");
		check("PENDING".equals(article.getStatus()),
				"Bài viết không ở trạng thái chờ duyệt.");
		article.setReviewerId(adminId);
		if (approved && (filterService.containsBanned(article.getTitle())
				|| filterService.containsBanned(article.getContent()))) {
			article.setStatus("REJECTED");
			article.setReviewNote(
					"Bài viết chứa từ khóa cấm nên bị từ chối duyệt.");
		} else if (approved) {
			article.setStatus("APPROVED");
			article.setCreatedAt(LocalDateTime.now());
			article.setReviewNote(null);
		} else {
			check(reason != null && !reason.trim().isEmpty(),
					"Vui lòng nhập lý do từ chối.");
			article.setStatus("REJECTED");
			article.setReviewNote(reason.trim());
		}
		em.flush();
		return article;
	}

	@Override
	public Article findForReview(Integer articleId, Integer adminId) {
		UserAccount reviewer = accountService.findUser(adminId);
		check(reviewer != null
				&& IConstants.ROLE_ADMIN.equals(reviewer.getRoleName()),
				"Chỉ quản trị viên mới được xem bài chờ duyệt.");
		return require(Article.class, articleId,
				"Không tìm thấy bài viết.");
	}

	@Override
	public Article saveArticle(Article article, Integer editorId) {
		check(article != null, "Không tìm thấy dữ liệu bài viết.");
		UserAccount editor = editorId == null ? null
				: accountService.findUser(editorId);
		check(editor != null
				&& (IConstants.ROLE_ADMIN.equals(editor.getRoleName())
						|| IConstants.ROLE_OPERATOR.equals(editor.getRoleName())),
				"Bạn không có quyền sửa bài viết.");

		if (article.getArticleId() == null) {
			check(editorId.equals(article.getAuthorId()),
					"Bạn chỉ được tạo bài viết dưới tài khoản của mình.");
			return saveArticle(article);
		}

		Article stored = require(Article.class, article.getArticleId(),
				"Không tìm thấy bài viết.");
		if (IConstants.ROLE_ADMIN.equals(editor.getRoleName())) {
			stored.setTitle(article.getTitle().trim());
			stored.setContent(article.getContent().trim());
			em.flush();
			return stored;
		}

		check(editorId.equals(stored.getAuthorId()),
				"Bạn chỉ được sửa bài viết do mình tạo.");
		check("DRAFT".equals(stored.getStatus())
				|| "REJECTED".equals(stored.getStatus()),
				"Chỉ bài đang soạn hoặc bị từ chối mới được sửa.");
		article.setAuthorId(stored.getAuthorId());
		return saveArticle(article);
	}

	@Override
	public List<Article> findAllForAdmin() {
		return em.createQuery(
				"SELECT a FROM Article a ORDER BY a.createdAt DESC",
				Article.class).getResultList();
	}

	@Override
	public void deleteArticle(Integer articleId, Integer adminId) {
		UserAccount editor = accountService.findUser(adminId);
		check(editor != null
				&& (IConstants.ROLE_ADMIN.equals(editor.getRoleName())
						|| IConstants.ROLE_OPERATOR.equals(editor.getRoleName())),
				"Chỉ quản trị viên hoặc điều hành mới được xóa bài viết.");
		Article article = require(Article.class, articleId,
				"Không tìm thấy bài viết.");
		if (IConstants.ROLE_OPERATOR.equals(editor.getRoleName())) {
			check(article.getCreatedAt() != null
					&& article.getCreatedAt().isAfter(
							LocalDateTime.now().minusHours(24)),
					"Bài viết đã xuất bản quá 24 giờ.");
		}
		em.createQuery("DELETE FROM ArticleTour t WHERE t.articleId = :article")
				.setParameter("article", articleId)
				.executeUpdate();
		em.createNativeQuery("DELETE FROM ArticlePackage WHERE articleId = ?1")
				.setParameter(1, articleId)
				.executeUpdate();
		em.createQuery("DELETE FROM ArticleComment c WHERE c.articleId = :article")
				.setParameter("article", articleId)
				.executeUpdate();
		em.remove(article);
		em.flush();
	}

	@Override
	public List<Article> findPublished() {
		return em.createQuery(
				"SELECT a FROM Article a "
				+ "WHERE a.status IN (:approved, :published) "
				+ "ORDER BY a.createdAt DESC", Article.class)
				.setParameter("approved", "APPROVED")
				.setParameter("published", "PUBLISHED")
				.getResultList();
	}

	@Override
	public List<Article> findPending() {
		return em.createQuery(
				"SELECT a FROM Article a WHERE a.status = :status "
				+ "ORDER BY a.createdAt DESC", Article.class)
				.setParameter("status", "PENDING")
				.getResultList();
	}

	@Override
	public List<Article> findArticlesOf(Integer authorId) {
		check(authorId != null, "Thiếu người dùng.");
		return em.createQuery(
				"SELECT a FROM Article a WHERE a.authorId = :author "
				+ "ORDER BY a.createdAt DESC", Article.class)
				.setParameter("author", authorId)
				.getResultList();
	}

	@Override
	public Article readArticle(Integer articleId) {
		Article article = require(Article.class, articleId,
				"Không tìm thấy bài viết.");
		check("APPROVED".equals(article.getStatus())
				|| "PUBLISHED".equals(article.getStatus()),
				"Bài viết chưa được xuất bản.");
		article.setViewCount(article.getViewCount() == null
				? 1 : article.getViewCount() + 1);
		em.flush();
		return article;
	}

	@Override
	public void tagTour(Integer articleId, Integer tourId) {
		Article article = require(Article.class, articleId,
				"Không tìm thấy bài viết.");
		Tour tour = require(Tour.class, tourId,
				"Không tìm thấy tour.");
		check(IConstants.TOUR_APPROVED.equals(tour.getStatus()),
				"Chỉ được gắn tour đã được duyệt.");
		check(tour.getPendingAction() == null,
				"Tour đang chờ tạm dừng hoặc xóa, không thể gắn vào bài viết.");
		check(IConstants.TOUR_TYPE_GROUP.equals(tour.getTourType()),
				"Chỉ được gắn tour đoàn có thể đặt trực tuyến.");
		check(hasBookableDeparture(tourId),
				"Tour phải có ít nhất một chuyến khởi hành còn chỗ và đang mở bán.");
		ArticleTourPK key = new ArticleTourPK();
		key.setArticleId(articleId);
		key.setTourId(tourId);
		if (em.find(ArticleTour.class, key) != null) {
			return;
		}
		ArticleTour tag = new ArticleTour();
		tag.setArticleId(articleId);
		tag.setTourId(tourId);
		tag.setClickCount(0);
		em.persist(tag);
		em.flush();
	}

	@Override
	public void untagTour(Integer articleId, Integer tourId) {
		ArticleTourPK key = new ArticleTourPK();
		key.setArticleId(articleId);
		key.setTourId(tourId);
		ArticleTour tag = em.find(ArticleTour.class, key);
		check(tag != null, "Tour chưa được gắn với bài viết.");
		em.remove(tag);
		em.flush();
	}

	@Override
	public List<ArticleTour> findTags(Integer articleId) {
		List<ArticleTour> candidates = em.createQuery(
				"SELECT t FROM ArticleTour t "
				+ "WHERE t.articleId = :article "
				+ "AND EXISTS (SELECT tour FROM Tour tour "
				+ "WHERE tour.tourId = t.tourId "
				+ "AND tour.status = :tourStatus "
				+ "AND tour.pendingAction IS NULL "
				+ "AND tour.tourType = :tourType "
				+ "AND EXISTS (SELECT d FROM Departure d "
				+ "WHERE d.tourId = t.tourId "
				+ "AND d.status = :scheduled AND d.startAt > :now)) "
				+ "ORDER BY t.tourId", ArticleTour.class)
				.setParameter("article", articleId)
				.setParameter("tourStatus", IConstants.TOUR_APPROVED)
				.setParameter("tourType", IConstants.TOUR_TYPE_GROUP)
				.setParameter("scheduled", IConstants.DEPARTURE_SCHEDULED)
				.setParameter("now", LocalDateTime.now(BUSINESS_ZONE))
				.getResultList();
		java.util.ArrayList<ArticleTour> available = new java.util.ArrayList<>();
		for (ArticleTour tag : candidates) {
			if (hasBookableDeparture(tag.getTourId())) {
				available.add(tag);
			}
		}
		return available;
	}

	private boolean hasBookableDeparture(Integer tourId) {
		if (tourId == null) return false;
		Number count = (Number) em.createNativeQuery(
				"SELECT COUNT(1) FROM Departure d "
				+ "JOIN vwDepartureSeat s "
				+ "ON s.departureId = d.departureId "
				+ "WHERE d.tourId = ? AND d.status = ? "
				+ "AND d.startAt > ? AND s.freeCount > 0")
				.setParameter(1, tourId)
				.setParameter(2, IConstants.DEPARTURE_SCHEDULED)
				.setParameter(3, LocalDateTime.now(BUSINESS_ZONE)
						.plusHours(BusinessRules.BOOKING_CLOSE_HOURS))
				.getSingleResult();
		return count != null && count.longValue() > 0;
	}

	@Override
	public List<Tour> findBookableToursForArticles() {
		List<?> rows = em.createNativeQuery(
				"SELECT DISTINCT t.tourId FROM Tour t "
				+ "JOIN Departure d ON d.tourId = t.tourId "
				+ "JOIN vwDepartureSeat s "
				+ "ON s.departureId = d.departureId "
				+ "WHERE t.status = ? AND t.pendingAction IS NULL "
				+ "AND t.tourType = ? "
				+ "AND d.status = ? AND d.startAt > ? "
				+ "AND s.freeCount > 0")
				.setParameter(1, IConstants.TOUR_APPROVED)
				.setParameter(2, IConstants.TOUR_TYPE_GROUP)
				.setParameter(3, IConstants.DEPARTURE_SCHEDULED)
				.setParameter(4, LocalDateTime.now(BUSINESS_ZONE)
						.plusHours(BusinessRules.BOOKING_CLOSE_HOURS))
				.getResultList();
		if (rows.isEmpty()) {
			return java.util.Collections.emptyList();
		}
		List<Integer> tourIds = new java.util.ArrayList<>();
		for (Object row : rows) {
			tourIds.add(((Number) row).intValue());
		}
		return em.createQuery(
				"SELECT t FROM Tour t WHERE t.tourId IN :tourIds "
				+ "ORDER BY t.createdAt DESC, t.tourId DESC",
				Tour.class)
				.setParameter("tourIds", tourIds)
				.getResultList();
	}

	@Override
	public void tagEvent(Integer articleId, Integer eventId, Integer actorId) {
		require(Article.class, articleId, "Không tìm thấy bài viết.");
		EventArticleOption event = eventService.findEventForArticle(
				eventId, actorId);
		check(event.isLinkable(), "Không thể gắn sự kiện đã hủy.");
		ArticleEventPK key = new ArticleEventPK();
		key.setArticleId(articleId);
		key.setEventId(eventId);
		if (em.find(ArticleEvent.class, key) != null) {
			return;
		}
		ArticleEvent tag = new ArticleEvent();
		tag.setArticleId(articleId);
		tag.setEventId(eventId);
		em.persist(tag);
		em.flush();
	}

	@Override
	public void untagEvent(Integer articleId, Integer eventId) {
		ArticleEventPK key = new ArticleEventPK();
		key.setArticleId(articleId);
		key.setEventId(eventId);
		ArticleEvent tag = em.find(ArticleEvent.class, key);
		check(tag != null, "Sự kiện chưa được gắn với bài viết.");
		em.remove(tag);
		em.flush();
	}

	@Override
	public List<ArticleEvent> findEventTags(Integer articleId) {
		return em.createQuery(
				"SELECT e FROM ArticleEvent e "
				+ "WHERE e.articleId = :article ORDER BY e.eventId",
				ArticleEvent.class)
				.setParameter("article", articleId)
				.getResultList();
	}

	@Override
	public void countClick(Integer articleId, Integer tourId) {
		ArticleTourPK key = new ArticleTourPK();
		key.setArticleId(articleId);
		key.setTourId(tourId);
		ArticleTour tag = em.find(ArticleTour.class, key);
		check(tag != null, "Bài viết không gắn tour này.");
		Tour tour = em.find(Tour.class, tourId);
		check(tour != null && IConstants.TOUR_APPROVED.equals(tour.getStatus()),
				"Tour không còn khả dụng.");
		check(tour.getPendingAction() == null,
				"Tour đang chờ tạm dừng hoặc xóa, không thể đặt từ bài viết.");
		check(IConstants.TOUR_TYPE_GROUP.equals(tour.getTourType()),
				"Tour này không hỗ trợ đặt trực tuyến.");
		check(hasBookableDeparture(tourId),
				"Tour đã hết chỗ hoặc không còn chuyến mở bán.");
		tag.setClickCount(tag.getClickCount() == null
				? 1 : tag.getClickCount() + 1);
		em.flush();
	}
}
