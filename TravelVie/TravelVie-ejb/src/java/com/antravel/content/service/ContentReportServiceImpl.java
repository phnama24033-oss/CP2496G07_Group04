package com.antravel.content.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Article;
import com.antravel.entity.ArticleComment;
import com.antravel.entity.FormTemplate;
import com.antravel.entity.TourReview;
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

    private static final List<String> GUIDE_AUTHOR_ROLES = List.of(
            IConstants.ROLE_OPERATOR, IConstants.ROLE_GUIDE,
            IConstants.ROLE_ADMIN);
    private static final List<String> COMMUNITY_AUTHOR_ROLES = List.of(
            IConstants.ROLE_CUSTOMER, IConstants.ROLE_GUIDE,
            IConstants.ROLE_OPERATOR);

    @Override
    public ContentReportView getReport() {
        ContentReportView report = new ContentReportView();
        report.setDraftCount(countArticleStatus("DRAFT",
                Article.TYPE_GUIDE, GUIDE_AUTHOR_ROLES));
        report.setPendingCount(countArticleStatus("PENDING",
                Article.TYPE_GUIDE, GUIDE_AUTHOR_ROLES));
        report.setApprovedCount(countArticleStatus("APPROVED",
                Article.TYPE_GUIDE, GUIDE_AUTHOR_ROLES));
        report.setRejectedCount(countArticleStatus("REJECTED",
                Article.TYPE_GUIDE, GUIDE_AUTHOR_ROLES));
        report.setPublishedCount(countArticleStatus("PUBLISHED",
                Article.TYPE_GUIDE, GUIDE_AUTHOR_ROLES));
        report.setCommunityDraftCount(countArticleStatus("DRAFT",
                Article.TYPE_COMMUNITY, COMMUNITY_AUTHOR_ROLES));
        report.setCommunityPendingCount(countArticleStatus("PENDING",
                Article.TYPE_COMMUNITY, COMMUNITY_AUTHOR_ROLES));
        report.setCommunityApprovedCount(countArticleStatus("APPROVED",
                Article.TYPE_COMMUNITY, COMMUNITY_AUTHOR_ROLES));
        report.setCommunityRejectedCount(countArticleStatus("REJECTED",
                Article.TYPE_COMMUNITY, COMMUNITY_AUTHOR_ROLES));
        report.setCommunityPublishedCount(countArticleStatus("PUBLISHED",
                Article.TYPE_COMMUNITY, COMMUNITY_AUTHOR_ROLES));
        report.setCommunityHiddenCount(countArticleStatus("HIDDEN",
                Article.TYPE_COMMUNITY, COMMUNITY_AUTHOR_ROLES));

        report.setVisibleComments(countCommentStatus("VISIBLE"));
        report.setHiddenComments(countCommentStatus("HIDDEN"));
        report.setFlaggedComments(countCommentStatus("FLAGGED"));
        report.setPendingImageReviewCount(countImageVisibility("PENDING_REVIEW"));
        report.setStaffOnlyImageCount(countImageVisibility("STAFF_ONLY"));
        report.setApprovedImageCount(countImageVisibility("APPROVED"));
        report.setRejectedImageCount(countImageVisibility("REJECTED"));

        report.setRootQuestions(count(
                "SELECT COUNT(c) FROM ArticleComment c, Article a, UserAccount u "
                + "WHERE c.articleId = a.articleId AND u.userId = a.authorId "
                + "AND " + contentArticlePredicate() + " "
                + "AND c.parentId IS NULL "
                + "AND (c.content IS NULL OR c.content <> :heart)",
                contentArticleParametersWithHeart()));
        report.setAutoReplies(count(
                "SELECT COUNT(c) FROM ArticleComment c, Article a, UserAccount u "
                + "WHERE c.articleId = a.articleId AND u.userId = a.authorId "
                + "AND " + contentArticlePredicate() + " "
                + "AND c.parentId IS NOT NULL AND c.userId IS NULL",
                contentArticleParameters()));
        report.setManualReplies(count(
                "SELECT COUNT(c) FROM ArticleComment c, Article a, UserAccount u "
                + "WHERE c.articleId = a.articleId AND u.userId = a.authorId "
                + "AND " + contentArticlePredicate() + " "
                + "AND c.parentId IS NOT NULL AND c.userId IS NOT NULL",
                contentArticleParameters()));

        report.setActiveFaqCount(count(
                "SELECT COUNT(f) FROM Faq f WHERE f.isActive = TRUE"));
        report.setBannedWordCount(count(
                "SELECT COUNT(w) FROM BannedWord w"));
        report.setTotalTemplates(count(
                "SELECT COUNT(t) FROM FormTemplate t"));
        report.setActiveTemplates(count(
                "SELECT COUNT(t) FROM FormTemplate t WHERE t.isActive = TRUE"));
        report.setGuideArticleViews(sumArticleViews(
                Article.TYPE_GUIDE, GUIDE_AUTHOR_ROLES));
        report.setCommunityArticleViews(sumArticleViews(
                Article.TYPE_COMMUNITY, COMMUNITY_AUTHOR_ROLES));
        report.setTotalArticleViews(report.getGuideArticleViews()
                + report.getCommunityArticleViews());
        report.setGuideTourClicks(sumTourClicks(
                Article.TYPE_GUIDE, GUIDE_AUTHOR_ROLES));
        report.setCommunityTourClicks(sumTourClicks(
                Article.TYPE_COMMUNITY, List.of(IConstants.ROLE_OPERATOR)));
        report.setTotalTourClicks(report.getGuideTourClicks()
                + report.getCommunityTourClicks());
        report.setGuideLikes(countLikes(
                Article.TYPE_GUIDE, GUIDE_AUTHOR_ROLES));
        report.setCommunityLikes(countLikes(
                Article.TYPE_COMMUNITY, COMMUNITY_AUTHOR_ROLES));
        report.setGuideComments(countContentComments(
                Article.TYPE_GUIDE, GUIDE_AUTHOR_ROLES));
        report.setCommunityComments(countContentComments(
                Article.TYPE_COMMUNITY, COMMUNITY_AUTHOR_ROLES));

        report.setCompletedBookingCount(count(
                "SELECT COUNT(b) FROM Booking b, Departure d "
                + "WHERE b.departureId = d.departureId "
                + "AND b.status = :bookingStatus "
                + "AND d.status = :departureStatus",
                Map.of("bookingStatus", IConstants.BOOKING_CONFIRMED,
                        "departureStatus", IConstants.DEPARTURE_FINISHED)));
        // [LIÊN KẾT CHỨC NĂNG - LOAN] Các chỉ số này chỉ thuộc đánh giá tour.
        report.setSubmittedReviewCount(count(
                "SELECT COUNT(r) FROM TourReview r, Booking b, Departure d "
                + "WHERE r.bookingId = b.bookingId "
                + "AND b.departureId = d.departureId "
                + "AND r.reviewType = 'TOUR' "
                + "AND b.status = :bookingStatus "
                + "AND d.status = :departureStatus",
                Map.of("bookingStatus", IConstants.BOOKING_CONFIRMED,
                        "departureStatus", IConstants.DEPARTURE_FINISHED)));
        report.setReviewSubmissionRate(
                report.getCompletedBookingCount() == 0 ? 0.0
                : (double) report.getSubmittedReviewCount() * 100.0
                        / report.getCompletedBookingCount());
        report.setReviewRatings(loadReviewRatings());

        report.setVisibleTourReviewCount(countReviewStatus(
                TourReview.TYPE_TOUR, IConstants.REVIEW_VISIBLE));
        report.setHiddenTourReviewCount(countReviewStatus(
                TourReview.TYPE_TOUR, IConstants.REVIEW_HIDDEN));
        report.setFlaggedTourReviewCount(countReviewStatus(
                TourReview.TYPE_TOUR, IConstants.REVIEW_FLAGGED));
        report.setCompletedEventCount(count(
                "SELECT COUNT(e) FROM EventPlan e "
                + "WHERE e.status = :status",
                Map.of("status", IConstants.EVENT_COMPLETED)));
        report.setSubmittedEventReviewCount(count(
                "SELECT COUNT(r) FROM TourReview r "
                + "WHERE r.reviewType = :type",
                Map.of("type", TourReview.TYPE_EVENT)));
        report.setEventReviewSubmissionRate(
                report.getCompletedEventCount() == 0 ? 0.0
                : (double) report.getSubmittedEventReviewCount() * 100.0
                        / report.getCompletedEventCount());
        report.setVisibleEventReviewCount(countReviewStatus(
                TourReview.TYPE_EVENT, IConstants.REVIEW_VISIBLE));
        report.setHiddenEventReviewCount(countReviewStatus(
                TourReview.TYPE_EVENT, IConstants.REVIEW_HIDDEN));
        report.setFlaggedEventReviewCount(countReviewStatus(
                TourReview.TYPE_EVENT, IConstants.REVIEW_FLAGGED));
        report.setEventReviewRatings(loadEventReviewRatings());
        report.setResourceSummaries(loadResourceSummaries());
        report.setResourcePriorities(loadResourcePriorities());
        report.setContractTemplateCounts(loadContractTemplateCounts());

        List<Article> articles = em.createQuery(
                "SELECT a FROM Article a, UserAccount u "
                + "WHERE u.userId = a.authorId AND "
                + contentArticlePredicate() + " "
                + "ORDER BY a.createdAt DESC, a.articleId DESC",
                Article.class).setParameter("guideType", Article.TYPE_GUIDE)
                .setParameter("communityType", Article.TYPE_COMMUNITY)
                .setParameter("guideRoles", GUIDE_AUTHOR_ROLES)
                .setParameter("communityRoles", COMMUNITY_AUTHOR_ROLES)
                .setMaxResults(10).getResultList();
        List<ContentReportView.ArticleRow> rows = new ArrayList<>();
        for (Article article : articles) {
            ContentReportView.ArticleRow row =
                    new ContentReportView.ArticleRow();
            row.setArticleId(article.getArticleId());
            row.setArticleType(article.getArticleType());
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

    private List<ContentReportView.ReviewRatingRow> loadEventReviewRatings() {
        List<ContentReportView.ReviewRatingRow> rows = new ArrayList<>();
        rows.add(loadEventReviewRating("report.eventReview.venue",
                "vehicleRating"));
        rows.add(loadEventReviewRating("report.eventReview.organization",
                "hotelRating"));
        rows.add(loadEventReviewRating("report.eventReview.service",
                "programRating"));
        rows.add(loadEventReviewRating("report.eventReview.staff",
                "guideRating"));
        rows.add(loadEventReviewRating("report.eventReview.cost",
                "priceRating"));
        return rows;
    }

    private ContentReportView.ReviewRatingRow loadEventReviewRating(
            String labelKey, String ratingField) {
        String jpql = "SELECT AVG(r." + ratingField + "), "
                + "COUNT(r." + ratingField + ") "
                + "FROM TourReview r "
                + "WHERE r.reviewType = :reviewType "
                + "AND r.status = :reviewStatus";
        Object[] values = (Object[]) query(jpql, Map.of(
                "reviewType", TourReview.TYPE_EVENT,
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

    private long countReviewStatus(String reviewType, String status) {
        return count(
                "SELECT COUNT(r) FROM TourReview r "
                + "WHERE r.reviewType = :reviewType AND r.status = :status",
                Map.of("reviewType", reviewType, "status", status));
    }

    private ContentReportView.ReviewRatingRow loadReviewRating(
            String labelKey, String ratingField) {
        String jpql = "SELECT AVG(r." + ratingField + "), "
                + "COUNT(r." + ratingField + ") "
                + "FROM TourReview r, Booking b, Departure d "
                + "WHERE r.bookingId = b.bookingId "
                + "AND b.departureId = d.departureId "
                + "AND r.reviewType = 'TOUR' "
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

    private long countArticleStatus(String status, String articleType,
            List<String> authorRoles) {
        Number n = (Number) em.createQuery(
                "SELECT COUNT(a) FROM Article a, UserAccount u "
                + "WHERE u.userId = a.authorId AND u.roleName IN :roles "
                + "AND a.articleType = :articleType "
                + "AND a.status = :status")
                .setParameter("roles", authorRoles)
                .setParameter("articleType", articleType)
                .setParameter("status", status).getSingleResult();
        return n == null ? 0 : n.longValue();
    }

    private long countCommentStatus(String status) {
        Number n = (Number) em.createQuery(
                "SELECT COUNT(c) FROM ArticleComment c, Article a, UserAccount u "
                + "WHERE c.articleId = a.articleId AND u.userId = a.authorId "
                + "AND " + contentArticlePredicate() + " "
                + "AND c.status = :status "
                + "AND (c.content IS NULL OR c.content <> :heart)")
                .setParameter("guideType", Article.TYPE_GUIDE)
                .setParameter("communityType", Article.TYPE_COMMUNITY)
                .setParameter("guideRoles", GUIDE_AUTHOR_ROLES)
                .setParameter("communityRoles", COMMUNITY_AUTHOR_ROLES)
                .setParameter("heart", ReactionService.HEART)
                .setParameter("status", status).getSingleResult();
        return n == null ? 0 : n.longValue();
    }

    private long countImageVisibility(String visibility) {
        Number n = (Number) em.createQuery(
                "SELECT COUNT(i) FROM ArticleCommentImage i, ArticleComment c, "
                + "Article a, UserAccount u "
                + "WHERE i.comment = c AND c.articleId = a.articleId "
                + "AND u.userId = a.authorId AND "
                + contentArticlePredicate() + " "
                + "AND i.visibility = :visibility")
                .setParameter("guideType", Article.TYPE_GUIDE)
                .setParameter("communityType", Article.TYPE_COMMUNITY)
                .setParameter("guideRoles", GUIDE_AUTHOR_ROLES)
                .setParameter("communityRoles", COMMUNITY_AUTHOR_ROLES)
                .setParameter("visibility", visibility).getSingleResult();
        return n == null ? 0 : n.longValue();
    }

    private long sumArticleViews(String articleType, List<String> authorRoles) {
        return sum(
                "SELECT SUM(COALESCE(a.viewCount, 0)) "
                + "FROM Article a, UserAccount u "
                + "WHERE u.userId = a.authorId AND u.roleName IN :roles "
                + "AND a.articleType = :articleType",
                Map.of("roles", authorRoles, "articleType", articleType));
    }

    private long sumTourClicks(String articleType, List<String> authorRoles) {
        return sum(
                "SELECT SUM(COALESCE(t.clickCount, 0)) "
                + "FROM ArticleTour t, Article a, UserAccount u "
                + "WHERE t.articleId = a.articleId "
                + "AND u.userId = a.authorId AND u.roleName IN :roles "
                + "AND a.articleType = :articleType",
                Map.of("roles", authorRoles, "articleType", articleType));
    }

    private long countLikes(String articleType, List<String> authorRoles) {
        return count(
                "SELECT COUNT(c) FROM ArticleComment c, Article a, "
                + "UserAccount u WHERE c.articleId = a.articleId "
                + "AND u.userId = a.authorId AND u.roleName IN :roles "
                + "AND a.articleType = :articleType AND c.content = :heart",
                Map.of("roles", authorRoles, "articleType", articleType,
                        "heart", ReactionService.HEART));
    }

    private long countContentComments(String articleType,
            List<String> authorRoles) {
        return count(
                "SELECT COUNT(c) FROM ArticleComment c, Article a, "
                + "UserAccount u WHERE c.articleId = a.articleId "
                + "AND u.userId = a.authorId AND u.roleName IN :roles "
                + "AND a.articleType = :articleType "
                + "AND (c.content IS NULL OR c.content <> :heart)",
                Map.of("roles", authorRoles, "articleType", articleType,
                        "heart", ReactionService.HEART));
    }

    private Map<String, Object> contentArticleParameters() {
        return Map.of("guideType", Article.TYPE_GUIDE,
                "communityType", Article.TYPE_COMMUNITY,
                "guideRoles", GUIDE_AUTHOR_ROLES,
                "communityRoles", COMMUNITY_AUTHOR_ROLES);
    }

    private Map<String, Object> contentArticleParametersWithHeart() {
        Map<String, Object> parameters = new LinkedHashMap<>(
                contentArticleParameters());
        parameters.put("heart", ReactionService.HEART);
        return parameters;
    }

    private String contentArticlePredicate() {
        return "((a.articleType = :guideType "
                + "AND u.roleName IN :guideRoles) "
                + "OR (a.articleType = :communityType "
                + "AND u.roleName IN :communityRoles))";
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

    private long sum(String jpql, Map<String, Object> parameters) {
        Number n = (Number) query(jpql, parameters);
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
