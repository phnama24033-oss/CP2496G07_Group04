package com.antravel.content.service;

// [BỔ SUNG CỦA LOAN - BÀI VIẾT CỘNG ĐỒNG]
// savePost đồng bộ liên kết ArticleTour và ArticlePackage.
// Chỉ điều hành mới được gắn tour/gói; gói phải đã được duyệt và công khai.

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Article;
import com.antravel.entity.ArticleTour;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Stateless
public class CommunityPostServiceImpl extends AbstractService
		implements CommunityPostService {

	private static final List<String> COMMUNITY_ROLES = List.of(
			IConstants.ROLE_CUSTOMER, IConstants.ROLE_GUIDE,
			IConstants.ROLE_OPERATOR);
	private static final List<String> PUBLIC_STATUSES = List.of(
			"APPROVED", "PUBLISHED");
	private static final String HIDDEN = "HIDDEN";

	@EJB
	private FilterService filterService;

	@EJB
	private ArticleService articleService;

	@Override
	public List<Article> findPublished() {
		return em.createQuery(
				"SELECT a FROM Article a, UserAccount u "
				+ "WHERE u.userId = a.authorId AND u.roleName IN :roles "
				+ "AND u.status = :active AND a.articleType = :articleType "
				+ "AND a.status IN :statuses "
				+ "ORDER BY a.createdAt DESC, a.articleId DESC",
				Article.class)
				.setParameter("roles", COMMUNITY_ROLES)
				.setParameter("active", IConstants.USER_ACTIVE)
				.setParameter("articleType", Article.TYPE_COMMUNITY)
				.setParameter("statuses", PUBLIC_STATUSES)
				.getResultList();
	}

	@Override
	public List<Article> findForManagement(Integer actorId) {
		UserAccount actor = requireActiveCommunityAccount(actorId);
		if (IConstants.ROLE_ADMIN.equals(actor.getRoleName())) {
			return em.createQuery(
					"SELECT a FROM Article a, UserAccount author "
					+ "WHERE author.userId = a.authorId "
					+ "AND author.roleName IN :roles "
					+ "AND a.articleType = :articleType "
					+ "ORDER BY a.createdAt DESC, a.articleId DESC",
					Article.class)
					.setParameter("roles", COMMUNITY_ROLES)
					.setParameter("articleType", Article.TYPE_COMMUNITY)
					.getResultList();
		}
		return em.createQuery(
				"SELECT a FROM Article a, UserAccount author "
				+ "WHERE author.userId = a.authorId "
				+ "AND author.roleName IN :roles "
				+ "AND author.status = :active "
				+ "AND a.articleType = :articleType "
				+ "AND (a.status IN :statuses OR a.authorId = :actor) "
				+ "ORDER BY a.createdAt DESC, a.articleId DESC",
				Article.class)
				.setParameter("roles", COMMUNITY_ROLES)
				.setParameter("active", IConstants.USER_ACTIVE)
				.setParameter("articleType", Article.TYPE_COMMUNITY)
				.setParameter("statuses", PUBLIC_STATUSES)
				.setParameter("actor", actorId)
				.getResultList();
	}

	@Override
	public Article findPublishedById(Integer postId) {
		Article post = require(Article.class, postId,
				"Không tìm thấy bài đăng.");
		UserAccount author = post.getAuthorId() == null ? null
				: em.find(UserAccount.class, post.getAuthorId());
		check(isCommunityArticle(post) && isCommunityAuthor(author)
				&& IConstants.USER_ACTIVE.equals(author.getStatus()),
				"Không tìm thấy bài đăng cộng đồng.");
		check(PUBLIC_STATUSES.contains(post.getStatus()),
				"Bài đăng chưa được công khai.");
		return post;
	}

	@Override
	public Article readPublishedPost(Integer postId) {
		Article post = findPublishedById(postId);
		post.setViewCount(post.getViewCount() == null
				? 1 : post.getViewCount() + 1);
		em.flush();
		return post;
	}

	@Override
	public Article savePost(Integer authorId, Integer postId, String content,
			List<Integer> tourIds) {
		return savePost(authorId, postId, content, tourIds,
				java.util.Collections.emptyList());
	}

	@Override
	public Article savePost(Integer authorId, Integer postId, String content,
			List<Integer> tourIds, List<Integer> packageIds) {
		UserAccount author = requireActiveCommunityAccount(authorId);
		check(isCommunityAuthor(author),
				"Chỉ khách hàng, hướng dẫn viên và điều hành được đăng bài cộng đồng.");
		check(content != null && !content.trim().isEmpty()
				&& content.trim().length() <= 20000,
				"Nội dung bài đăng không được để trống và tối đa 20.000 ký tự.");
		String trimmedContent = content.trim();
		check(!filterService.containsBanned(trimmedContent),
				"Bài đăng có từ ngữ không phù hợp. Vui lòng chỉnh sửa.");

		Article post;
		if (postId == null) {
			post = new Article();
			post.setAuthorId(authorId);
			post.setArticleType(Article.TYPE_COMMUNITY);
			post.setViewCount(0);
			post.setCreatedAt(LocalDateTime.now());
			em.persist(post);
		} else {
			post = require(Article.class, postId, "Không tìm thấy bài đăng.");
			check(authorId.equals(post.getAuthorId())
					&& isCommunityArticle(post),
					"Bạn chỉ được sửa bài cộng đồng do mình đăng.");
			check(PUBLIC_STATUSES.contains(post.getStatus())
					|| HIDDEN.equals(post.getStatus()),
					"Bài đăng hiện không thể chỉnh sửa.");
		}
		post.setTitle(createTitle(trimmedContent));
		post.setContent(trimmedContent);
		post.setStatus("APPROVED");
		post.setReviewerId(null);
		post.setReviewNote(null);
		em.flush();
		synchronizeTourLinks(post, author, tourIds);
		synchronizePackageLinks(post, author, packageIds);
		return post;
	}

	private void synchronizePackageLinks(Article post, UserAccount author,
			List<Integer> packageIds) {
		Set<Integer> wantedPackages = distinctIds(packageIds);
		if (!IConstants.ROLE_OPERATOR.equals(author.getRoleName())) {
			check(wantedPackages.isEmpty(),
					"Chỉ điều hành được gắn gói sự kiện vào bài cộng đồng.");
			return;
		}
		Set<Integer> existingPackages = new LinkedHashSet<>();
		List<?> linkedIds = em.createNativeQuery(
				"SELECT packageId FROM ArticlePackage "
				+ "WHERE articleId = ?1")
				.setParameter(1, post.getArticleId())
				.getResultList();
		for (Object id : linkedIds) {
			existingPackages.add(((Number) id).intValue());
		}
		for (Integer packageId : existingPackages) {
			if (!wantedPackages.contains(packageId)) {
				em.createNativeQuery(
						"DELETE FROM ArticlePackage "
						+ "WHERE articleId = ?1 AND packageId = ?2")
						.setParameter(1, post.getArticleId())
						.setParameter(2, packageId)
						.executeUpdate();
			}
		}
		for (Integer packageId : wantedPackages) {
			Number count = (Number) em.createNativeQuery(
					"SELECT COUNT(*) FROM EventPackage "
					+ "WHERE packageId = ?1 AND status = 'APPROVED' "
					+ "AND publishedAt IS NOT NULL")
					.setParameter(1, packageId)
					.getSingleResult();
			check(count.intValue() == 1,
					"Chỉ được gắn gói sự kiện đã được duyệt và công khai.");
			if (!existingPackages.contains(packageId)) {
				em.createNativeQuery(
						"INSERT INTO ArticlePackage "
						+ "(articleId, packageId) VALUES (?1, ?2)")
						.setParameter(1, post.getArticleId())
						.setParameter(2, packageId)
						.executeUpdate();
			}
		}
		em.flush();
	}

	private void synchronizeTourLinks(Article post, UserAccount author,
			List<Integer> tourIds) {
		Set<Integer> wantedTours = distinctIds(tourIds);
		if (!IConstants.ROLE_OPERATOR.equals(author.getRoleName())) {
			check(wantedTours.isEmpty(),
					"Chỉ điều hành được gắn tour vào bài cộng đồng.");
			return;
		}

		Set<Integer> existingTours = new LinkedHashSet<>();
		for (ArticleTour tag : articleService.findTags(post.getArticleId())) {
			existingTours.add(tag.getTourId());
			if (!wantedTours.contains(tag.getTourId())) {
				articleService.untagTour(post.getArticleId(), tag.getTourId());
			}
		}
		for (Integer tourId : wantedTours) {
			if (!existingTours.contains(tourId)) {
				articleService.tagTour(post.getArticleId(), tourId);
			}
		}
	}

	private Set<Integer> distinctIds(List<Integer> ids) {
		Set<Integer> unique = new LinkedHashSet<>();
		if (ids != null) {
			for (Integer id : ids) {
				if (id != null) unique.add(id);
			}
		}
		return unique;
	}

	@Override
	public void setHidden(Integer postId, Integer actorId, boolean hidden) {
		UserAccount actor = requireActiveCommunityAccount(actorId);
		Article post = require(Article.class, postId, "Không tìm thấy bài đăng.");
		check(isCommunityArticle(post),
				"Bản ghi này không phải bài đăng cộng đồng.");
		boolean admin = IConstants.ROLE_ADMIN.equals(actor.getRoleName());
		check(admin || actorId.equals(post.getAuthorId()),
				"Bạn chỉ được ẩn bài đăng của mình.");
		check(PUBLIC_STATUSES.contains(post.getStatus())
				|| HIDDEN.equals(post.getStatus()),
				"Bài đăng hiện không thể thay đổi trạng thái.");
		if (hidden) {
			post.setStatus(HIDDEN);
		} else {
			check(!filterService.containsBanned(post.getContent()),
					"Bài đăng có từ ngữ không phù hợp, không thể khôi phục.");
			post.setStatus("APPROVED");
		}
		em.flush();
	}

	private UserAccount requireActiveCommunityAccount(Integer userId) {
		UserAccount user = userId == null ? null
				: em.find(UserAccount.class, userId);
		check(user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus()),
				"Vui lòng đăng nhập bằng tài khoản đang hoạt động.");
		check(IConstants.ROLE_ADMIN.equals(user.getRoleName())
				|| isCommunityAuthor(user),
				"Tài khoản này không được quản lý bài đăng cộng đồng.");
		return user;
	}

	private boolean isCommunityArticle(Article article) {
		if (article == null || article.getAuthorId() == null) {
			return false;
		}
		return Article.TYPE_COMMUNITY.equals(article.getArticleType())
				&& isCommunityAuthor(em.find(
				UserAccount.class, article.getAuthorId()));
	}

	private boolean isCommunityAuthor(UserAccount user) {
		return user != null && COMMUNITY_ROLES.contains(user.getRoleName());
	}

	private String createTitle(String content) {
		String text = content
				.replaceAll("(?is)<p>\\s*<img[^>]*>\\s*</p>", " ")
				.replaceAll("(?is)<[^>]*>", " ")
				.replace("&nbsp;", " ")
				.replaceAll("\\s+", " ")
				.trim();
		if (text.isEmpty()) {
			return "Bài đăng cộng đồng";
		}
		return text.length() <= 200 ? text : text.substring(0, 200);
	}
}
