//--------------------------- MAIN ---------------------------//
//  Filename	:	CommentServiceImpl.java
//  Purpose		:	Cai dat CommentService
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
// Cho phép khách cập nhật đánh giá của mình, validate nội dung,
// không FAQ-match bình luận flagged và tạo notification cho tác giả/admin.

import com.antravel.common.AbstractService;
import com.antravel.entity.Article;
import com.antravel.entity.ArticleComment;
import com.antravel.entity.ArticleCommentImage;
import com.antravel.entity.Faq;
import com.antravel.entity.Notification;
import com.antravel.entity.UserAccount;
import com.antravel.common.IConstants;
import com.antravel.account.service.AccountService;
import com.antravel.content.util.CommentImageStorage;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Cài đặt CommentService. Người phụ trách module content viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class CommentServiceImpl extends AbstractService
		implements CommentService {

	private static final int MAX_IMAGES_PER_COMMENT = 3;
	private static final String STAFF_ONLY = "STAFF_ONLY";
	private static final String PENDING_REVIEW = "PENDING_REVIEW";
	private static final String APPROVED = "APPROVED";
	private static final String REJECTED = "REJECTED";

	@EJB
	private FaqService faqService;

	@EJB
	private FilterService filterService;

	// [BỔ SUNG CỦA LOAN] Dùng AccountService để xác thực quyền Admin.
	@EJB
	private AccountService accountService;

	// Methods ---------------------------------------------------

	@Override
	public ArticleComment addComment(Integer articleId, Integer userId,
			Integer parentId, Integer rating, String content) {
		return addComment(articleId, userId, parentId, rating, content,
				List.of());
	}

	@Override
	public ArticleComment addComment(Integer articleId, Integer userId,
			Integer parentId, Integer rating, String content,
			List<String> imageNames) {
		check(articleId != null, "Thiếu bài viết.");
		List<String> safeImageNames = imageNames == null
				? List.of() : new ArrayList<>(imageNames);
		check(userId != null || safeImageNames.isEmpty(),
				"Vui lòng đăng nhập để đính kèm ảnh vào bình luận.");
		check(safeImageNames.size() <= MAX_IMAGES_PER_COMMENT,
				"Mỗi bình luận được gửi tối đa 3 ảnh.");
		check(parentId == null || safeImageNames.isEmpty(),
				"Không thể đính kèm ảnh khi trả lời bình luận.");
		Article article = require(Article.class, articleId,
				"Không tìm thấy bài viết.");
		check("APPROVED".equals(article.getStatus())
				|| "PUBLISHED".equals(article.getStatus()),
				"Bài viết chưa được xuất bản.");
		boolean communityPost =
				Article.TYPE_COMMUNITY.equals(article.getArticleType());
		if (communityPost) {
			check(userId != null,
					"Đăng nhập để bình luận bài viết cộng đồng.");
			check(rating == null,
					"Bài đăng cộng đồng không hỗ trợ đánh giá sao.");
		}
		Set<String> uniqueNames = new HashSet<>();
		for (String fileName : safeImageNames) {
			check(CommentImageStorage.isValidFileName(fileName)
					&& CommentImageStorage.resolveExisting(fileName) != null,
					"Ảnh đính kèm không hợp lệ hoặc không còn tồn tại.");
			check(uniqueNames.add(fileName),
					"Ảnh đính kèm bị trùng.");
		}
		if (userId == null) {
			check(parentId == null && rating == null,
					"Khách chưa đăng nhập chỉ có thể gửi bình luận, không thể trả lời hoặc chấm sao.");
		}
		check(content != null && content.trim().length() >= 3
				&& content.trim().length() <= 1000,
				"Nội dung bình luận phải từ 3 đến 1000 ký tự.");
		check(rating == null || (rating >= 1 && rating <= 5),
				"Điểm đánh giá phải từ 1 đến 5.");

		ArticleComment comment;
		if (parentId == null && rating != null) {
			List<ArticleComment> existing = em.createQuery(
					"SELECT c FROM ArticleComment c WHERE c.articleId = :article AND c.userId = :user AND c.parentId IS NULL AND c.rating IS NOT NULL",
					ArticleComment.class)
					.setParameter("article", articleId)
					.setParameter("user", userId)
					.setMaxResults(1)
					.getResultList();
			comment = existing.isEmpty() ? new ArticleComment() : existing.get(0);
		} else {
			comment = new ArticleComment();
		}
		boolean newComment = comment.getCommentId() == null;
		comment.setArticleId(articleId);
		comment.setParentId(parentId);
		comment.setUserId(userId);
		comment.setRating(rating == null ? null : rating.shortValue());
		comment.setContent(content.trim());

		if (newComment) em.persist(comment);
		em.flush();
		saveImages(comment, userId, safeImageNames);

		if (filterService.containsBanned(content)) {
			comment.setStatus("FLAGGED");
			em.flush();
			notifyComment(articleId, userId, comment);
			return comment;
		}

		comment.setStatus("VISIBLE");
		em.flush();

		Faq faq = parentId == null && !communityPost
				? faqService.matchQuestion(content) : null;
		if (faq != null && newComment) {
			ArticleComment reply = new ArticleComment();
			reply.setArticleId(articleId);
			reply.setParentId(comment.getCommentId());
			reply.setUserId(null);
			reply.setContent(faq.getAnswer());
			reply.setStatus("VISIBLE");
			em.persist(reply);
			em.flush();
		}
		notifyComment(articleId, userId, comment);
		return comment;
	}

	private void saveImages(ArticleComment comment, Integer userId,
			List<String> imageNames) {
		for (String fileName : imageNames) {
			ArticleCommentImage image = new ArticleCommentImage();
			image.setComment(comment);
			image.setFileName(fileName);
			image.setVisibility(PENDING_REVIEW);
			image.setCreatedAt(LocalDateTime.now());
			em.persist(image);
		}
		em.flush();
	}

	private void notifyComment(Integer articleId, Integer senderId,
			ArticleComment comment) {
		Article article = em.find(Article.class, articleId);
		if (article == null) return;
		java.util.Set<Integer> recipients = new java.util.LinkedHashSet<>();
		if (article.getAuthorId() != null
				&& !article.getAuthorId().equals(senderId)) {
			recipients.add(article.getAuthorId());
		}
		List<UserAccount> admins = em.createQuery(
				"SELECT u FROM UserAccount u WHERE u.roleName = :role",
				UserAccount.class)
				.setParameter("role", IConstants.ROLE_ADMIN)
				.getResultList();
		for (UserAccount admin : admins) {
			if (admin.getUserId() != null
					&& !admin.getUserId().equals(senderId)) {
				recipients.add(admin.getUserId());
			}
		}
		boolean flagged = "FLAGGED".equals(comment.getStatus());
		for (Integer recipientId : recipients) {
			Notification notification = new Notification();
			notification.setUserId(recipientId);
			notification.setSenderId(senderId);
			notification.setNoticeType(IConstants.NOTICE_GENERAL);
			notification.setTitle(flagged
					? "Bình luận cần kiểm duyệt"
					: "Có bình luận mới trong bài viết");
			notification.setContent(flagged
					? "Một bình luận dưới bài #%d vừa bị bộ lọc gắn cờ."
							.formatted(articleId)
					: "Có bình luận đánh giá mới dưới bài #%d."
							.formatted(articleId));
			notification.setCreatedAt(LocalDateTime.now());
			em.persist(notification);
		}
	}

	@Override
	public List<ArticleComment> findComments(Integer articleId,
			boolean includeHidden) {
		String jpql = includeHidden
				? "SELECT c FROM ArticleComment c WHERE c.articleId = :article AND (c.content IS NULL OR c.content <> '#') ORDER BY c.createdAt ASC"
				: "SELECT c FROM ArticleComment c WHERE c.articleId = :article AND (c.content IS NULL OR c.content <> '#') AND c.status = 'VISIBLE' ORDER BY c.createdAt ASC";
		return em.createQuery(jpql, ArticleComment.class)
				.setParameter("article", articleId)
				.getResultList();
	}

	@Override
	public List<ArticleComment> findFlagged() {
		return em.createQuery("SELECT c FROM ArticleComment c WHERE c.status = 'FLAGGED' ORDER BY c.createdAt DESC",
				ArticleComment.class).getResultList();
	}

	@Override
	public List<ArticleComment> findUnanswered(Integer authorId) {
		if (authorId == null) {
			return List.of();
		}
		return em.createQuery("SELECT c FROM ArticleComment c WHERE c.articleId IN (SELECT a.articleId FROM Article a WHERE a.authorId = :author) AND c.parentId IS NULL AND (c.content IS NULL OR c.content <> '#') AND c.status = 'VISIBLE' AND NOT EXISTS (SELECT r FROM ArticleComment r WHERE r.parentId = c.commentId)",
				ArticleComment.class)
				.setParameter("author", authorId)
				.getResultList();
	}

	@Override
	public void moderate(Integer commentId, Integer adminId, String status) {
		ArticleComment comment = require(ArticleComment.class, commentId,
				"Không tìm thấy bình luận.");
		check(status != null
				&& (status.equals("VISIBLE")
						|| status.equals("HIDDEN")
						|| status.equals("FLAGGED")),
				"Trạng thái kiểm duyệt không hợp lệ.");
		comment.setStatus(status);
		em.flush();
	}

	@Override
	public ArticleComment replyAsAuthor(Integer commentId, Integer authorId,
			String content) {
		ArticleComment comment = require(ArticleComment.class, commentId,
				"Không tìm thấy bình luận.");
		Article article = require(Article.class, comment.getArticleId(),
				"Không tìm thấy bài viết.");
		check(article.getAuthorId().equals(authorId),
				"Chỉ tác giả bài viết mới được trả lời.");
		check(content != null && !content.trim().isEmpty(),
				"Nội dung trả lời không được để trống.");
		check(!filterService.containsBanned(content),
				"Nội dung trả lời chứa từ khóa cấm.");
		ArticleComment reply = new ArticleComment();
		reply.setArticleId(comment.getArticleId());
		reply.setParentId(commentId);
		reply.setUserId(authorId);
		reply.setContent(content.trim());
		reply.setStatus("VISIBLE");
		em.persist(reply);
		em.flush();
		return reply;
	}

	@Override
	public List<ArticleComment> findAllComments() {
		// [BỔ SUNG CỦA LOAN] Trang quản trị cần cả bình luận visible/hidden/flagged.
		return em.createQuery("SELECT c FROM ArticleComment c WHERE c.content IS NULL OR c.content <> '#' ORDER BY c.articleId ASC, c.createdAt DESC, c.commentId DESC",
				ArticleComment.class).getResultList();
	}

	@Override
	public void deleteComment(Integer commentId, Integer adminId) {
		UserAccount admin = accountService.findUser(adminId);
		check(admin != null
				&& IConstants.ROLE_ADMIN.equals(admin.getRoleName()),
				"Chỉ quản trị viên được xóa bình luận.");
		ArticleComment comment = require(ArticleComment.class, commentId,
				"Không tìm thấy bình luận.");
		List<ArticleCommentImage> images = em.createQuery(
				"SELECT i FROM ArticleCommentImage i WHERE i.comment.commentId = :comment OR i.comment.parentId = :comment",
				ArticleCommentImage.class)
				.setParameter("comment", commentId)
				.getResultList();
		for (ArticleCommentImage image : images) {
			CommentImageStorage.delete(image.getFileName());
			em.remove(image);
		}
		em.createQuery("DELETE FROM ArticleComment r WHERE r.parentId = :comment")
				.setParameter("comment", commentId)
				.executeUpdate();
		em.remove(comment);
		em.flush();
	}

	@Override
	public List<ArticleCommentImage> findPublicImages(Integer articleId) {
		if (articleId == null) {
			return List.of();
		}
		return em.createQuery("SELECT i FROM ArticleCommentImage i JOIN FETCH i.comment c WHERE c.articleId = :articleId AND i.visibility = :visibility AND c.status = 'VISIBLE' ORDER BY i.createdAt ASC",
				ArticleCommentImage.class)
				.setParameter("articleId", articleId)
				.setParameter("visibility", APPROVED)
				.getResultList();
	}

	@Override
	public List<ArticleCommentImage> findImagesForReview(Integer viewerId) {
		requireImageReviewer(viewerId);
		return em.createQuery("SELECT i FROM ArticleCommentImage i JOIN FETCH i.comment c WHERE i.visibility IN :visibilities ORDER BY i.createdAt DESC",
				ArticleCommentImage.class)
				.setParameter("visibilities", List.of(STAFF_ONLY, PENDING_REVIEW))
				.getResultList();
	}

	@Override
	public boolean canViewImage(String fileName, Integer viewerId) {
		List<ArticleCommentImage> matches = em.createQuery(
				"SELECT i FROM ArticleCommentImage i JOIN FETCH i.comment c WHERE i.fileName = :fileName",
				ArticleCommentImage.class)
				.setParameter("fileName", fileName)
				.setMaxResults(1)
				.getResultList();
		if (matches.isEmpty()) {
			return false;
		}
		ArticleCommentImage image = matches.get(0);
		if (isImageReviewer(viewerId)) {
			return true;
		}
		if (!APPROVED.equals(image.getVisibility())
				|| !"VISIBLE".equals(image.getComment().getStatus())) {
			return false;
		}
		Article article = em.find(Article.class,
				image.getComment().getArticleId());
		return article != null
				&& ("APPROVED".equals(article.getStatus())
						|| "PUBLISHED".equals(article.getStatus()));
	}

	@Override
	public void reviewImage(Integer imageId, Integer reviewerId,
			String visibility) {
		requireImageReviewer(reviewerId);
		check(APPROVED.equals(visibility) || REJECTED.equals(visibility),
				"Trạng thái kiểm duyệt ảnh không hợp lệ.");
		ArticleCommentImage image = require(ArticleCommentImage.class,
				imageId, "Không tìm thấy ảnh bình luận.");
		check(PENDING_REVIEW.equals(image.getVisibility()),
				"Chỉ ảnh thành viên đang chờ duyệt mới được duyệt hoặc từ chối.");
		image.setVisibility(visibility);
		image.setReviewedByUserId(reviewerId);
		image.setReviewedAt(LocalDateTime.now());
		em.flush();
	}

	private void requireImageReviewer(Integer userId) {
		check(isImageReviewer(userId),
				"Chỉ Admin hoặc nhân viên điều hành được xem ảnh bình luận.");
	}

	private boolean isImageReviewer(Integer userId) {
		if (userId == null) {
			return false;
		}
		UserAccount user = accountService.findUser(userId);
		return user != null && (IConstants.ROLE_ADMIN.equals(user.getRoleName())
				|| IConstants.ROLE_OPERATOR.equals(user.getRoleName()));
	}
}
