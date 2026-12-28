package com.antravel.content.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.Article;
import com.antravel.entity.ArticleTour;
import com.antravel.entity.ArticleComment;
import jakarta.ejb.Stateless;
import java.util.ArrayList;
import java.util.List;

// [BỔ SUNG CỦA LOAN - BÁO CÁO CẨM NANG]
// Tổng hợp dữ liệu có sẵn, không yêu cầu schema mới.
@Stateless
public class ContentReportServiceImpl extends AbstractService
        implements ContentReportService {

    @Override
    public ContentReportView getReport() {
        ContentReportView report = new ContentReportView();
        report.setDraftCount(countArticleStatus("DRAFT"));
        report.setPendingCount(countArticleStatus("PENDING"));
        report.setApprovedCount(countArticleStatus("APPROVED"));
        report.setRejectedCount(countArticleStatus("REJECTED"));
        report.setPublishedCount(countArticleStatus("PUBLISHED"));

        Object viewsObject = em.createQuery(
                "SELECT SUM(a.viewCount) FROM Article a").getSingleResult();
        Number views = viewsObject instanceof Number
                ? (Number) viewsObject : null;
        report.setTotalViews(views == null ? 0 : views.longValue());

        Object clicksObject = em.createQuery(
                "SELECT SUM(t.clickCount) FROM ArticleTour t").getSingleResult();
        Number clicks = clicksObject instanceof Number
                ? (Number) clicksObject : null;
        report.setTotalClicks(clicks == null ? 0 : clicks.longValue());

        report.setVisibleComments(countCommentStatus("VISIBLE"));
        report.setHiddenComments(countCommentStatus("HIDDEN"));
        report.setFlaggedComments(countCommentStatus("FLAGGED"));

        report.setRootQuestions(count(
                "SELECT COUNT(c) FROM ArticleComment c "
                + "WHERE c.parentId IS NULL"));
        report.setAutoReplies(count(
                "SELECT COUNT(c) FROM ArticleComment c "
                + "WHERE c.parentId IS NOT NULL AND c.userId IS NULL"));
        report.setManualReplies(count(
                "SELECT COUNT(c) FROM ArticleComment c "
                + "WHERE c.parentId IS NOT NULL AND c.userId IS NOT NULL"));

        report.setActiveFaqCount(count(
                "SELECT COUNT(f) FROM Faq f WHERE f.isActive = TRUE"));
        report.setBannedWordCount(count(
                "SELECT COUNT(w) FROM BannedWord w"));

        List<Article> articles = em.createQuery(
                "SELECT a FROM Article a ORDER BY "
                + "COALESCE(a.viewCount,0) DESC, a.createdAt DESC",
                Article.class).setMaxResults(10).getResultList();
        List<ContentReportView.ArticleRow> rows = new ArrayList<>();
        for (Article article : articles) {
            ContentReportView.ArticleRow row =
                    new ContentReportView.ArticleRow();
            row.setArticleId(article.getArticleId());
            row.setTitle(article.getTitle());
            row.setStatus(article.getStatus());
            row.setViews(article.getViewCount() == null
                    ? 0 : article.getViewCount());
            Object articleClicksObject = em.createQuery(
                    "SELECT SUM(t.clickCount) FROM ArticleTour t "
                    + "WHERE t.articleId = :article")
                    .setParameter("article", article.getArticleId())
                    .getSingleResult();
            Number articleClicks = articleClicksObject instanceof Number
                    ? (Number) articleClicksObject : null;
            row.setClicks(articleClicks == null ? 0 : articleClicks.longValue());
            rows.add(row);
        }
        report.setArticles(rows);
        return report;
    }

    private long countArticleStatus(String status) {
        Number n = (Number) em.createQuery(
                "SELECT COUNT(a) FROM Article a WHERE a.status = :status")
                .setParameter("status", status).getSingleResult();
        return n == null ? 0 : n.longValue();
    }

    private long countCommentStatus(String status) {
        Number n = (Number) em.createQuery(
                "SELECT COUNT(c) FROM ArticleComment c WHERE c.status = :status")
                .setParameter("status", status).getSingleResult();
        return n == null ? 0 : n.longValue();
    }

    private long count(String jpql) {
        Number n = (Number) em.createQuery(jpql).getSingleResult();
        return n == null ? 0 : n.longValue();
    }

}
