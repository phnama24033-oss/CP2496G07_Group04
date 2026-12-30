package com.antravel.content.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.Article;
import com.antravel.entity.ArticleComment;
import jakarta.ejb.Stateless;
import java.util.List;

/** Cai dat ReactionService. */
@Stateless
public class ReactionServiceImpl extends AbstractService
		implements ReactionService {

	@Override
	public long countLikes(Integer articleId) {
		return em.createQuery("SELECT COUNT(c) FROM ArticleComment c "
				+ "WHERE c.articleId = :id AND c.content = :heart", Long.class)
				.setParameter("id", articleId)
				.setParameter("heart", HEART).getSingleResult();
	}

	@Override
	public long countComments(Integer articleId) {
		return em.createQuery("SELECT COUNT(c) FROM ArticleComment c "
				+ "WHERE c.articleId = :id AND c.status = 'VISIBLE' "
				+ "AND (c.content IS NULL OR c.content <> :heart)", Long.class)
				.setParameter("id", articleId)
				.setParameter("heart", HEART).getSingleResult();
	}

	@Override
	public List<Integer> findLiked(Integer userId) {
		return em.createQuery("SELECT c.articleId FROM ArticleComment c "
				+ "WHERE c.userId = :user AND c.content = :heart", Integer.class)
				.setParameter("user", userId)
				.setParameter("heart", HEART).getResultList();
	}

	@Override
	public void toggleLike(Integer articleId, Integer userId) {
		check(userId != null, "Vui lòng đăng nhập để thả tim.");
		check(articleId != null, "Không tìm thấy bài viết.");
		Article article = require(Article.class, articleId,
				"Không tìm thấy bài viết.");
		check("APPROVED".equals(article.getStatus())
				|| "PUBLISHED".equals(article.getStatus()),
				"Bài viết chưa được xuất bản.");

		List<ArticleComment> hearts = em.createQuery(
				"SELECT c FROM ArticleComment c WHERE c.articleId = :id "
				+ "AND c.userId = :user AND c.content = :heart",
				ArticleComment.class)
				.setParameter("id", articleId)
				.setParameter("user", userId)
				.setParameter("heart", HEART).getResultList();

		if (hearts.isEmpty()) {
			ArticleComment heart = new ArticleComment();
			heart.setArticleId(articleId);
			heart.setUserId(userId);
			heart.setContent(HEART);
			em.persist(heart);
		} else {
			hearts.forEach(em::remove);
		}
		em.flush();
	}
}
