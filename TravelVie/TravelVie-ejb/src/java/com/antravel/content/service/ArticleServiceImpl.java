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
import com.antravel.entity.EventPackage;
import com.antravel.entity.Tour;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.EventArticleOption;
import com.antravel.event.service.EventService;
import com.antravel.event.service.EventPackageRequestService;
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
	private static final List<String> GUIDE_AUTHOR_ROLES = List.of(
			IConstants.ROLE_OPERATOR, IConstants.ROLE_GUIDE,
			IConstants.ROLE_ADMIN);

	@EJB
	private AccountService accountService;

	@EJB
	private EventService eventService;

	@EJB
	private EventPackageRequestService eventPackageRequestService;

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
						|| IConstants.ROLE_GUIDE.equals(author.getRoleName())
						|| IConstants.ROLE_ADMIN.equals(author.getRoleName())),
				"Chỉ người tạo tour, hướng dẫn viên, điều hành hoặc quản trị viên được soạn cẩm nang.");
		article.setTitle(article.getTitle().trim());
		article.setContent(article.getContent().trim());
		if (article.getArticleId() == null) {
			article.setArticleType(Article.TYPE_GUIDE);
			article.setStatus("DRAFT");
			article.setViewCount(0);
			article.setCreatedAt(LocalDateTime.now());
			em.persist(article);
			em.flush();
			return article;
		}
		Article stored = require(Article.class, article.getArticleId(),
				"Không tìm thấy bài viết.");
		check(isGuideArticle(stored),
				"Bài đăng cộng đồng không thể sửa trong trang cẩm nang.");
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
		check(isGuideArticle(article),
				"Bài đăng cộng đồng không thuộc quy trình duyệt cẩm nang.");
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
		check(isGuideArticle(article),
				"Bài đăng cộng đồng không thuộc quy trình duyệt cẩm nang.");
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
		Article article = require(Article.class, articleId,
				"Không tìm thấy bài viết.");
		check(isGuideArticle(article),
				"Bài đăng cộng đồng không thuộc danh sách cẩm nang.");
		return article;
	}

	@Override
	public Article saveArticle(Article article, Integer editorId) {
		check(article != null, "Không tìm thấy dữ liệu bài viết.");
		UserAccount editor = editorId == null ? null
				: accountService.findUser(editorId);
		check(editor != null
				&& (IConstants.ROLE_ADMIN.equals(editor.getRoleName())
						|| IConstants.ROLE_OPERATOR.equals(editor.getRoleName())
						|| IConstants.ROLE_GUIDE.equals(editor.getRoleName())),
				"Bạn không có quyền sửa bài viết.");

		if (article.getArticleId() == null) {
			check(editorId.equals(article.getAuthorId()),
					"Bạn chỉ được tạo bài viết dưới tài khoản của mình.");
			return saveArticle(article);
		}

		Article stored = require(Article.class, article.getArticleId(),
				"Không tìm thấy bài viết.");
		check(isGuideArticle(stored),
				"Bài đăng cộng đồng không thể sửa trong trang cẩm nang.");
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
				"SELECT a FROM Article a, UserAccount u "
				+ "WHERE u.userId = a.authorId AND u.roleName IN :roles "
				+ "AND a.articleType = :articleType "
				+ "ORDER BY a.createdAt DESC",
				Article.class)
				.setParameter("roles", GUIDE_AUTHOR_ROLES)
				.setParameter("articleType", Article.TYPE_GUIDE)
				.getResultList();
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
		check(isGuideArticle(article),
				"Bài đăng cộng đồng không thể xóa trong trang cẩm nang.");
		if (IConstants.ROLE_OPERATOR.equals(editor.getRoleName())) {
			check(article.getCreatedAt() != null
					&& article.getCreatedAt().isAfter(
							LocalDateTime.now().minusHours(24)),
					"Bài viết đã xuất bản quá 24 giờ.");
		}
		em.createQuery("DELETE FROM ArticleTour t WHERE t.articleId = :article")
				.setParameter("article", articleId)
				.executeUpdate();
		em.createQuery("DELETE FROM ArticleEvent e WHERE e.articleId = :article")
				.setParameter("article", articleId)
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
				"SELECT a FROM Article a, UserAccount u "
				+ "WHERE u.userId = a.authorId AND u.roleName IN :roles "
				+ "AND a.articleType = :articleType "
				+ "AND a.status IN (:approved, :published) "
				+ "ORDER BY a.createdAt DESC", Article.class)
				.setParameter("roles", GUIDE_AUTHOR_ROLES)
				.setParameter("articleType", Article.TYPE_GUIDE)
				.setParameter("approved", "APPROVED")
				.setParameter("published", "PUBLISHED")
				.getResultList();
	}

	@Override
	public List<Article> findPending() {
		return em.createQuery(
				"SELECT a FROM Article a, UserAccount u "
				+ "WHERE u.userId = a.authorId AND u.roleName IN :roles "
				+ "AND a.articleType = :articleType "
				+ "AND a.status = :status "
				+ "ORDER BY a.createdAt DESC", Article.class)
				.setParameter("roles", GUIDE_AUTHOR_ROLES)
				.setParameter("articleType", Article.TYPE_GUIDE)
				.setParameter("status", "PENDING")
				.getResultList();
	}

	@Override
	public List<Article> findArticlesOf(Integer authorId) {
		check(authorId != null, "Thiếu người dùng.");
		return em.createQuery(
				"SELECT a FROM Article a, UserAccount u "
				+ "WHERE u.userId = a.authorId AND u.roleName IN :roles "
				+ "AND a.articleType = :articleType "
				+ "AND a.authorId = :author "
				+ "ORDER BY a.createdAt DESC", Article.class)
				.setParameter("roles", GUIDE_AUTHOR_ROLES)
				.setParameter("articleType", Article.TYPE_GUIDE)
				.setParameter("author", authorId)
				.getResultList();
	}

	@Override
	public Article readArticle(Integer articleId) {
		Article article = require(Article.class, articleId,
				"Không tìm thấy bài viết.");
		check(isGuideArticle(article),
				"Bài đăng cộng đồng không thuộc trang cẩm nang.");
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
		check(isLinkableArticle(article),
				"Chỉ được gắn tour với cẩm nang hoặc bài cộng đồng của điều hành.");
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
		check(isLinkableArticle(em.find(Article.class, articleId)),
				"Chỉ được gỡ tour khỏi cẩm nang hoặc bài cộng đồng của điều hành.");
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

	@Override
	public List<ArticleTour> findAllTagsForReview(Integer articleId,
			Integer adminId) {
		UserAccount reviewer = adminId == null
				? null : accountService.findUser(adminId);
		check(reviewer != null
				&& IConstants.ROLE_ADMIN.equals(reviewer.getRoleName()),
				"Chỉ quản trị viên mới được xem toàn bộ tour gắn với bài viết.");
		if (articleId == null) return List.of();
		return em.createQuery(
				"SELECT t FROM ArticleTour t "
				+ "WHERE t.articleId = :article ORDER BY t.tourId",
				ArticleTour.class)
				.setParameter("article", articleId)
				.getResultList();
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
		Article article = require(Article.class, articleId,
				"Không tìm thấy bài viết.");
		check(isGuideArticle(article),
				"Chỉ được gắn sự kiện với bài viết cẩm nang.");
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
		check(isGuideArticle(em.find(Article.class, articleId)),
				"Chỉ được gỡ sự kiện khỏi bài viết cẩm nang.");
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

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Dùng gói sự kiện đã công khai để khách xem/đăng ký từ Cẩm nang.
	@Override
	public List<EventPackage> findPublishedEventPackages() {
		return eventPackageRequestService.findPublished();
	}

	@Override
	public List<EventPackage> findEventPackageTags(Integer articleId) {
		if (articleId == null) return List.of();
		return eventPackageRequestService.packagesOf(articleId);
	}

	@Override
	public List<EventPackage> findEventPackageTagsForReview(Integer articleId,
			Integer adminId) {
		return eventPackageRequestService.packagesOfForArticleReview(
				articleId, adminId);
	}

	@Override
	public void tagEventPackage(Integer articleId, Integer packageId,
			Integer actorId) {
		Article article = requireGuidePackageEditor(articleId, actorId);
		check(eventPackageRequestService.isPublished(packageId),
				"Chỉ được gắn gói sự kiện đã duyệt và đang công khai.");
		Number count = (Number) em.createNativeQuery(
				"SELECT COUNT(*) FROM ArticlePackage "
				+ "WHERE articleId = ?1 AND packageId = ?2")
				.setParameter(1, article.getArticleId())
				.setParameter(2, packageId)
				.getSingleResult();
		if (count.intValue() == 0) {
			em.createNativeQuery(
					"INSERT INTO ArticlePackage (articleId, packageId) "
					+ "VALUES (?1, ?2)")
					.setParameter(1, article.getArticleId())
					.setParameter(2, packageId)
					.executeUpdate();
			em.flush();
		}
	}

	@Override
	public void untagEventPackage(Integer articleId, Integer packageId,
			Integer actorId) {
		Article article = requireGuidePackageEditor(articleId, actorId);
		int deleted = em.createNativeQuery(
				"DELETE FROM ArticlePackage "
				+ "WHERE articleId = ?1 AND packageId = ?2")
				.setParameter(1, article.getArticleId())
				.setParameter(2, packageId)
				.executeUpdate();
		check(deleted == 1, "Gói sự kiện chưa được gắn với bài viết.");
		em.flush();
	}

	private Article requireGuidePackageEditor(Integer articleId,
			Integer actorId) {
		Article article = articleId == null ? null
				: em.find(Article.class, articleId);
		check(article != null && isGuideArticle(article),
				"Chỉ được gắn gói sự kiện vào bài Cẩm nang.");
		UserAccount actor = actorId == null ? null
				: accountService.findUser(actorId);
		check(actor != null
				&& (IConstants.ROLE_ADMIN.equals(actor.getRoleName())
						|| (IConstants.ROLE_OPERATOR.equals(
								actor.getRoleName())
								&& actorId.equals(article.getAuthorId()))),
				"Chỉ Điều hành sở hữu bài viết hoặc Admin được gắn gói sự kiện.");
		return article;
	}

	@Override
	public void countClick(Integer articleId, Integer tourId) {
		Article article = articleId == null
				? null : em.find(Article.class, articleId);
		check(isPublishedTourArticle(article),
				"Bài viết không công khai hoặc không được phép dẫn tới đặt tour.");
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

	private boolean isPublishedTourArticle(Article article) {
		if (article == null || !("APPROVED".equals(article.getStatus())
				|| "PUBLISHED".equals(article.getStatus()))) {
			return false;
		}
		if (isGuideArticle(article)) {
			return true;
		}
		if (!Article.TYPE_COMMUNITY.equals(article.getArticleType())
				|| article.getAuthorId() == null) {
			return false;
		}
		UserAccount author = em.find(UserAccount.class, article.getAuthorId());
		return author != null
				&& IConstants.ROLE_OPERATOR.equals(author.getRoleName());
	}

	private boolean isGuideArticle(Article article) {
		if (article == null
				|| !Article.TYPE_GUIDE.equals(article.getArticleType())
				|| article.getAuthorId() == null) {
			return false;
		}
		UserAccount author = em.find(UserAccount.class, article.getAuthorId());
		return author != null
				&& GUIDE_AUTHOR_ROLES.contains(author.getRoleName());
	}

	private boolean isLinkableArticle(Article article) {
		if (isGuideArticle(article)) {
			return true;
		}
		if (article == null
				|| !Article.TYPE_COMMUNITY.equals(article.getArticleType())
				|| article.getAuthorId() == null) {
			return false;
		}
		UserAccount author = em.find(UserAccount.class, article.getAuthorId());
		return author != null
				&& IConstants.ROLE_OPERATOR.equals(author.getRoleName());
	}
}
