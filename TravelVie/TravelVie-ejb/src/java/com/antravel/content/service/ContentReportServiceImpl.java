package com.antravel.content.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Article;
import com.antravel.entity.ArticleComment;
import com.antravel.entity.FormTemplate;
import jakarta.ejb.Stateless;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
                + "WHERE c.parentId IS NULL "
                + "AND (c.content IS NULL OR c.content <> '#')"));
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
        report.setTotalArticleViews(sum(
                "SELECT SUM(COALESCE(a.viewCount, 0)) FROM Article a"));
        report.setTotalTourClicks(sum(
                "SELECT SUM(COALESCE(t.clickCount, 0)) FROM ArticleTour t"));

        report.setCompletedBookingCount(count(
                "SELECT COUNT(b) FROM Booking b, Departure d "
                + "WHERE b.departureId = d.departureId "
                + "AND b.status = :bookingStatus "
                + "AND d.status = :departureStatus",
                Map.of("bookingStatus", IConstants.BOOKING_CONFIRMED,
                        "departureStatus", IConstants.DEPARTURE_FINISHED)));
        report.setSubmittedReviewCount(count(
                "SELECT COUNT(r) FROM TourReview r, Booking b, Departure d "
                + "WHERE r.bookingId = b.bookingId "
                + "AND b.departureId = d.departureId "
                + "AND b.status = :bookingStatus "
                + "AND d.status = :departureStatus",
                Map.of("bookingStatus", IConstants.BOOKING_CONFIRMED,
                        "departureStatus", IConstants.DEPARTURE_FINISHED)));
        report.setReviewResponseRate(
                report.getCompletedBookingCount() == 0 ? 0.0
                : (double) report.getSubmittedReviewCount() * 100.0
                        / report.getCompletedBookingCount());
        report.setReviewRatings(loadReviewRatings());
        report.setResourceSummaries(loadResourceSummaries());
        report.setResourcePriorities(loadResourcePriorities());
        report.setContractTemplateCounts(loadContractTemplateCounts());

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

    private List<ContentReportView.ReviewRatingRow> loadReviewRatings() {
        List<ContentReportView.ReviewRatingRow> rows = new ArrayList<>();
        rows.add(loadReviewRating("report.review.vehicle", "vehicleRating"));
        rows.add(loadReviewRating("report.review.hotel", "hotelRating"));
        rows.add(loadReviewRating("report.review.program", "programRating"));
        rows.add(loadReviewRating("report.review.guide", "guideRating"));
        rows.add(loadReviewRating("report.review.price", "priceRating"));
        return rows;
    }

    private ContentReportView.ReviewRatingRow loadReviewRating(
            String labelKey, String ratingField) {
        String jpql = "SELECT AVG(r." + ratingField + "), "
                + "COUNT(r." + ratingField + ") "
                + "FROM TourReview r, Booking b, Departure d "
                + "WHERE r.bookingId = b.bookingId "
                + "AND b.departureId = d.departureId "
                + "AND b.status = :bookingStatus "
                + "AND d.status = :departureStatus "
                + "AND r.status = :reviewStatus";
        Object[] values = (Object[]) query(jpql, Map.of(
                "bookingStatus", IConstants.BOOKING_CONFIRMED,
                "departureStatus", IConstants.DEPARTURE_FINISHED,
                "reviewStatus", IConstants.REVIEW_VISIBLE));
        Number average = (Number) values[0];
        Number sampleCount = (Number) values[1];
        ContentReportView.ReviewRatingRow row =
                new ContentReportView.ReviewRatingRow();
        row.setLabelKey(labelKey);
        row.setAverage(average == null ? 0.0 : average.doubleValue());
        row.setSampleCount(sampleCount == null ? 0 : sampleCount.longValue());
        return row;
    }

    private List<ContentReportView.ResourceSummaryRow>
            loadResourceSummaries() {
        List<ContentReportView.ResourceSummaryRow> rows = new ArrayList<>();
        addResourceSummary(rows, "report.resource.partners",
                "SELECT COUNT(p) FROM DmPartner p",
                "SELECT COUNT(p) FROM DmPartner p WHERE p.isHidden = TRUE",
                Map.of());
        addResourceSummary(rows, "report.resource.vehicles",
                "SELECT COUNT(v) FROM DmVehicle v",
                "SELECT COUNT(v) FROM DmVehicle v WHERE v.isHidden = TRUE",
                Map.of());
        addPlaceSummary(rows, "report.resource.hotels",
                "p.placeType = :type", Map.of("type", IConstants.PLACE_HOTEL));
        addPlaceSummary(rows, "report.resource.attractions",
                "p.placeType = :type",
                Map.of("type", IConstants.PLACE_ATTRACTION));
        addPlaceSummary(rows, "report.resource.venues",
                "p.placeType = :type", Map.of("type", IConstants.PLACE_VENUE));
        addPlaceSummary(rows, "report.resource.restaurants",
                "p.placeType = :type",
                Map.of("type", IConstants.PLACE_RESTAURANT));

        String otherPlacePredicate = "(p.placeType IS NULL OR "
                + "p.placeType NOT IN (:hotel, :attraction, :venue, "
                + ":restaurant))";
        Map<String, Object> placeTypes = placeTypeParameters();
        addPlaceSummary(rows, "report.resource.otherPlaces",
                otherPlacePredicate, placeTypes);
        return rows;
    }

    private void addPlaceSummary(
            List<ContentReportView.ResourceSummaryRow> rows,
            String labelKey, String predicate, Map<String, Object> parameters) {
        String fromWhere = " FROM DmPlace p WHERE " + predicate;
        addResourceSummary(rows, labelKey,
                "SELECT COUNT(p)" + fromWhere,
                "SELECT COUNT(p)" + fromWhere + " AND p.isHidden = TRUE",
                parameters);
    }

    private void addResourceSummary(
            List<ContentReportView.ResourceSummaryRow> rows,
            String labelKey, String totalQuery, String hiddenQuery,
            Map<String, Object> parameters) {
        long total = count(totalQuery, parameters);
        long hidden = count(hiddenQuery, parameters);
        ContentReportView.ResourceSummaryRow row =
                new ContentReportView.ResourceSummaryRow();
        row.setLabelKey(labelKey);
        row.setTotal(total);
        row.setHidden(hidden);
        row.setActive(total - hidden);
        rows.add(row);
    }

    private List<ContentReportView.ResourcePriorityRow>
            loadResourcePriorities() {
        List<ContentReportView.ResourcePriorityRow> rows = new ArrayList<>();
        addPriorityRows(rows, "report.resource.partners",
                "SELECT p.priority, COUNT(p) FROM DmPartner p "
                + "GROUP BY p.priority ORDER BY p.priority", Map.of());
        addPriorityRows(rows, "report.resource.vehicles",
                "SELECT v.priority, COUNT(v) FROM DmVehicle v "
                + "GROUP BY v.priority ORDER BY v.priority", Map.of());
        addPriorityRows(rows, "report.resource.hotels",
                "SELECT p.priority, COUNT(p) FROM DmPlace p "
                + "WHERE p.placeType = :type "
                + "GROUP BY p.priority ORDER BY p.priority",
                Map.of("type", IConstants.PLACE_HOTEL));
        addPriorityRows(rows, "report.resource.attractions",
                "SELECT p.priority, COUNT(p) FROM DmPlace p "
                + "WHERE p.placeType = :type "
                + "GROUP BY p.priority ORDER BY p.priority",
                Map.of("type", IConstants.PLACE_ATTRACTION));
        addPriorityRows(rows, "report.resource.venues",
                "SELECT p.priority, COUNT(p) FROM DmPlace p "
                + "WHERE p.placeType = :type "
                + "GROUP BY p.priority ORDER BY p.priority",
                Map.of("type", IConstants.PLACE_VENUE));
        addPriorityRows(rows, "report.resource.restaurants",
                "SELECT p.priority, COUNT(p) FROM DmPlace p "
                + "WHERE p.placeType = :type "
                + "GROUP BY p.priority ORDER BY p.priority",
                Map.of("type", IConstants.PLACE_RESTAURANT));
        String otherPlacePredicate = "(p.placeType IS NULL OR "
                + "p.placeType NOT IN (:hotel, :attraction, :venue, "
                + ":restaurant))";
        addPriorityRows(rows, "report.resource.otherPlaces",
                "SELECT p.priority, COUNT(p) FROM DmPlace p WHERE "
                + otherPlacePredicate
                + " GROUP BY p.priority ORDER BY p.priority",
                placeTypeParameters());
        return rows;
    }

    private void addPriorityRows(
            List<ContentReportView.ResourcePriorityRow> rows,
            String labelKey, String jpql, Map<String, Object> parameters) {
        jakarta.persistence.TypedQuery<Object[]> query =
                em.createQuery(jpql, Object[].class);
        for (Map.Entry<String, Object> parameter : parameters.entrySet()) {
            query.setParameter(parameter.getKey(), parameter.getValue());
        }
        for (Object[] values : query.getResultList()) {
            ContentReportView.ResourcePriorityRow row =
                    new ContentReportView.ResourcePriorityRow();
            row.setLabelKey(labelKey);
            row.setPriority(values[0] == null ? null
                    : ((Number) values[0]).shortValue());
            row.setCount(((Number) values[1]).longValue());
            rows.add(row);
        }
    }

    private Map<String, Object> placeTypeParameters() {
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("hotel", IConstants.PLACE_HOTEL);
        parameters.put("attraction", IConstants.PLACE_ATTRACTION);
        parameters.put("venue", IConstants.PLACE_VENUE);
        parameters.put("restaurant", IConstants.PLACE_RESTAURANT);
        return parameters;
    }

    private List<ContentReportView.ContractTemplateRow>
            loadContractTemplateCounts() {
        List<FormTemplate> templates = em.createQuery(
                "SELECT t FROM FormTemplate t "
                + "WHERE t.templateType = :type "
                + "ORDER BY t.templateName, t.templateId",
                FormTemplate.class)
                .setParameter("type", IConstants.TEMPLATE_CONTRACT)
                .getResultList();
        List<ContentReportView.ContractTemplateRow> rows = new ArrayList<>();
        for (FormTemplate template : templates) {
            ContentReportView.ContractTemplateRow row =
                    new ContentReportView.ContractTemplateRow();
            row.setTemplateId(template.getTemplateId());
            row.setTemplateName(template.getTemplateName());
            row.setIssuedCount(count(
                    "SELECT COUNT(d) FROM BookingDocument d "
                    + "WHERE d.templateId = :templateId "
                    + "AND d.documentType = :documentType "
                    + "AND d.status = :status",
                    Map.of("templateId", template.getTemplateId(),
                            "documentType", IConstants.DOCUMENT_CONTRACT,
                            "status", IConstants.DOCUMENT_STATUS_ISSUED)));
            rows.add(row);
        }
        return rows;
    }

    private long countArticleStatus(String status) {
        Number n = (Number) em.createQuery(
                "SELECT COUNT(a) FROM Article a WHERE a.status = :status")
                .setParameter("status", status).getSingleResult();
        return n == null ? 0 : n.longValue();
    }

    private long countCommentStatus(String status) {
        Number n = (Number) em.createQuery(
                "SELECT COUNT(c) FROM ArticleComment c WHERE c.status = :status "
                + "AND (c.content IS NULL OR c.content <> '#')")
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
        return count(jpql, Map.of());
    }

    private long count(String jpql, Map<String, Object> parameters) {
        Number n = (Number) query(jpql, parameters);
        return n == null ? 0 : n.longValue();
    }

    private long sum(String jpql) {
        Number n = (Number) query(jpql, Map.of());
        return n == null ? 0 : n.longValue();
    }

    private Object query(String jpql, Map<String, Object> parameters) {
        jakarta.persistence.Query query = em.createQuery(jpql);
        for (Map.Entry<String, Object> parameter : parameters.entrySet()) {
            query.setParameter(parameter.getKey(), parameter.getValue());
        }
        return query.getSingleResult();
    }

}
