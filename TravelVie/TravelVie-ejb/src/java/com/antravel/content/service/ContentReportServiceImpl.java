package com.antravel.content.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.Article;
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

        report.setVisibleComments(countCommentStatus("VISIBLE"));
        report.setHiddenComments(countCommentStatus("HIDDEN"));
        report.setFlaggedComments(countCommentStatus("FLAGGED"));
        report.setPendingImageReviewCount(countImageVisibility("PENDING_REVIEW"));
        report.setStaffOnlyImageCount(countImageVisibility("STAFF_ONLY"));
        report.setApprovedImageCount(countImageVisibility("APPROVED"));
        report.setRejectedImageCount(countImageVisibility("REJECTED"));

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
        report.setTotalTemplates(count(
                "SELECT COUNT(t) FROM FormTemplate t"));
        report.setActiveTemplates(count(
                "SELECT COUNT(t) FROM FormTemplate t WHERE t.isActive = TRUE"));

        List<Article> articles = em.createQuery(
                "SELECT a FROM Article a ORDER BY a.createdAt DESC, a.articleId DESC",
                Article.class).setMaxResults(10).getResultList();
        List<ContentReportView.ArticleRow> rows = new ArrayList<>();
        for (Article article : articles) {
            ContentReportView.ArticleRow row =
                    new ContentReportView.ArticleRow();
            row.setArticleId(article.getArticleId());
            row.setTitle(article.getTitle());
            row.setStatus(article.getStatus());
            row.setCreatedAt(article.getCreatedAt());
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

    private long countImageVisibility(String visibility) {
        Number n = (Number) em.createQuery(
                "SELECT COUNT(i) FROM ArticleCommentImage i "
                + "WHERE i.visibility = :visibility")
                .setParameter("visibility", visibility).getSingleResult();
        return n == null ? 0 : n.longValue();
    }

    private long count(String jpql) {
        Number n = (Number) em.createQuery(jpql).getSingleResult();
        return n == null ? 0 : n.longValue();
    }

}
