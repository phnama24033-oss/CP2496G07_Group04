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
import com.antravel.entity.Faq;
import com.antravel.entity.Notification;
import com.antravel.entity.UserAccount;
import com.antravel.common.IConstants;
import com.antravel.account.service.AccountService;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cài đặt CommentService. Người phụ trách module content viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class CommentServiceImpl extends AbstractService
		implements CommentService {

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
		check(articleId != null, "Thiếu bài viết.");
		check(userId != null, "Hãy đăng nhập để bình luận.");
		check(content != null && content.trim().length() >= 3
				&& content.trim().length() <= 1000,
				"Nội dung bình luận phải từ 3 đến 1000 ký tự.");
		check(rating == null || (rating >= 1 && rating <= 5),
				"Điểm đánh giá phải từ 1 đến 5.");

		ArticleComment comment;
		if (parentId == null && rating != null) {
			List<ArticleComment> existing = em.createQuery(
					"SELECT c FROM ArticleComment c "
					+ "WHERE c.articleId = :article "
					+ "AND c.userId = :user "
					+ "AND c.parentId IS NULL "
					+ "AND c.rating IS NOT NULL",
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

		if (filterService.containsBanned(content)) {
			comment.setStatus("FLAGGED");
			if (newComment) em.persist(comment);
			em.flush();
			return comment;
		}

		comment.setStatus("VISIBLE");
		if (newComment) em.persist(comment);
		em.flush();

		Faq faq = parentId == null ? faqService.matchQuestion(content) : null;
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
				"SELECT u FROM UserAccount u "
				+ "WHERE u.roleName = :role",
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
					? "Một bình luận dưới bài #" + articleId
							+ " vừa bị bộ lọc gắn cờ."
					: "Có bình luận đánh giá mới dưới bài #" + articleId + ".");
			notification.setCreatedAt(LocalDateTime.now());
			em.persist(notification);
		}
	}

	@Override
	public List<ArticleComment> findComments(Integer articleId,
			boolean includeHidden) {
		String jpql = includeHidden
				? "SELECT c FROM ArticleComment c WHERE c.articleId = :article "
				+ "ORDER BY c.createdAt ASC"
				: "SELECT c FROM ArticleComment c WHERE c.articleId = :article "
				+ "AND c.status = 'VISIBLE' ORDER BY c.createdAt ASC";
		return em.createQuery(jpql, ArticleComment.class)
				.setParameter("article", articleId)
				.getResultList();
	}

	@Override
	public List<ArticleComment> findFlagged() {
		return em.createQuery("SELECT c FROM ArticleComment c "
				+ "WHERE c.status = 'FLAGGED' ORDER BY c.createdAt DESC",
				ArticleComment.class).getResultList();
	}

	@Override
	public List<ArticleComment> findUnanswered(Integer authorId) {
		if (authorId == null) {
			return List.of();
		}
		return em.createQuery("SELECT c FROM ArticleComment c "
				+ "WHERE c.articleId IN "
				+ "(SELECT a.articleId FROM Article a WHERE a.authorId = :author) "
				+ "AND c.parentId IS NULL "
				+ "AND c.status = 'VISIBLE' "
				+ "AND NOT EXISTS (SELECT r FROM ArticleComment r "
				+ "WHERE r.parentId = c.commentId)",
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
		return em.createQuery("SELECT c FROM ArticleComment c "
				+ "ORDER BY c.createdAt DESC",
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
		em.createQuery("DELETE FROM ArticleComment r "
				+ "WHERE r.parentId = :comment")
				.setParameter("comment", commentId)
				.executeUpdate();
		em.remove(comment);
		em.flush();
	}
}
