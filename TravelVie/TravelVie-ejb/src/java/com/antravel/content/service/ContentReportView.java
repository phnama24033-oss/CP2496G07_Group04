package com.antravel.content.service;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// [BỔ SUNG CỦA LOAN - BÁO CÁO CẨM NANG]
// DTO read-only cho dashboard thống kê bài viết và kiểm duyệt.
public final class ContentReportView implements Serializable {
    private static final long serialVersionUID = 1L;

    private long draftCount;
    private long pendingCount;
    private long approvedCount;
    private long rejectedCount;
    private long publishedCount;
    private long visibleComments;
    private long hiddenComments;
    private long flaggedComments;
    private long rootQuestions;
    private long autoReplies;
    private long manualReplies;
    private long activeFaqCount;
    private long bannedWordCount;
    private long totalTemplates;
    private long activeTemplates;
    private long pendingImageReviewCount;
    private long staffOnlyImageCount;
    private long approvedImageCount;
    private long rejectedImageCount;
    private long totalArticleViews;
    private long totalTourClicks;
    private long completedBookingCount;
    private long submittedReviewCount;
    private double reviewResponseRate;
    private List<ArticleRow> articles = new ArrayList<>();
    private List<ReviewRatingRow> reviewRatings = new ArrayList<>();
    private List<ResourceSummaryRow> resourceSummaries = new ArrayList<>();
    private List<ResourcePriorityRow> resourcePriorities = new ArrayList<>();
    private List<ContractTemplateRow> contractTemplateCounts =
            new ArrayList<>();

    public long getDraftCount() { return draftCount; }
    public void setDraftCount(long draftCount) { this.draftCount = draftCount; }
    public long getPendingCount() { return pendingCount; }
    public void setPendingCount(long pendingCount) { this.pendingCount = pendingCount; }
    public long getApprovedCount() { return approvedCount; }
    public void setApprovedCount(long approvedCount) { this.approvedCount = approvedCount; }
    public long getRejectedCount() { return rejectedCount; }
    public void setRejectedCount(long rejectedCount) { this.rejectedCount = rejectedCount; }
    public long getPublishedCount() { return publishedCount; }
    public void setPublishedCount(long publishedCount) { this.publishedCount = publishedCount; }
    public long getVisibleComments() { return visibleComments; }
    public void setVisibleComments(long visibleComments) { this.visibleComments = visibleComments; }
    public long getHiddenComments() { return hiddenComments; }
    public void setHiddenComments(long hiddenComments) { this.hiddenComments = hiddenComments; }
    public long getFlaggedComments() { return flaggedComments; }
    public void setFlaggedComments(long flaggedComments) { this.flaggedComments = flaggedComments; }
    public long getRootQuestions() { return rootQuestions; }
    public void setRootQuestions(long rootQuestions) { this.rootQuestions = rootQuestions; }
    public long getAutoReplies() { return autoReplies; }
    public void setAutoReplies(long autoReplies) { this.autoReplies = autoReplies; }
    public long getManualReplies() { return manualReplies; }
    public void setManualReplies(long manualReplies) { this.manualReplies = manualReplies; }
    public long getActiveFaqCount() { return activeFaqCount; }
    public void setActiveFaqCount(long activeFaqCount) { this.activeFaqCount = activeFaqCount; }
    public long getBannedWordCount() { return bannedWordCount; }
    public void setBannedWordCount(long bannedWordCount) { this.bannedWordCount = bannedWordCount; }
    public long getTotalTemplates() { return totalTemplates; }
    public void setTotalTemplates(long totalTemplates) { this.totalTemplates = totalTemplates; }
    public long getActiveTemplates() { return activeTemplates; }
    public void setActiveTemplates(long activeTemplates) { this.activeTemplates = activeTemplates; }
    public long getPendingImageReviewCount() { return pendingImageReviewCount; }
    public void setPendingImageReviewCount(long pendingImageReviewCount) { this.pendingImageReviewCount = pendingImageReviewCount; }
    public long getStaffOnlyImageCount() { return staffOnlyImageCount; }
    public void setStaffOnlyImageCount(long staffOnlyImageCount) { this.staffOnlyImageCount = staffOnlyImageCount; }
    public long getApprovedImageCount() { return approvedImageCount; }
    public void setApprovedImageCount(long approvedImageCount) { this.approvedImageCount = approvedImageCount; }
    public long getRejectedImageCount() { return rejectedImageCount; }
    public void setRejectedImageCount(long rejectedImageCount) { this.rejectedImageCount = rejectedImageCount; }
    public long getTotalArticleViews() { return totalArticleViews; }
    public void setTotalArticleViews(long totalArticleViews) { this.totalArticleViews = totalArticleViews; }
    public long getTotalTourClicks() { return totalTourClicks; }
    public void setTotalTourClicks(long totalTourClicks) { this.totalTourClicks = totalTourClicks; }
    public long getCompletedBookingCount() { return completedBookingCount; }
    public void setCompletedBookingCount(long completedBookingCount) { this.completedBookingCount = completedBookingCount; }
    public long getSubmittedReviewCount() { return submittedReviewCount; }
    public void setSubmittedReviewCount(long submittedReviewCount) { this.submittedReviewCount = submittedReviewCount; }
    public double getReviewResponseRate() { return reviewResponseRate; }
    public void setReviewResponseRate(double reviewResponseRate) { this.reviewResponseRate = reviewResponseRate; }
    public List<ArticleRow> getArticles() { return articles; }
    public void setArticles(List<ArticleRow> articles) { this.articles = articles; }
    public List<ReviewRatingRow> getReviewRatings() { return reviewRatings; }
    public void setReviewRatings(List<ReviewRatingRow> reviewRatings) {
        this.reviewRatings = reviewRatings;
    }
    public List<ResourceSummaryRow> getResourceSummaries() {
        return resourceSummaries;
    }
    public void setResourceSummaries(
            List<ResourceSummaryRow> resourceSummaries) {
        this.resourceSummaries = resourceSummaries;
    }
    public List<ResourcePriorityRow> getResourcePriorities() {
        return resourcePriorities;
    }
    public void setResourcePriorities(
            List<ResourcePriorityRow> resourcePriorities) {
        this.resourcePriorities = resourcePriorities;
    }
    public List<ContractTemplateRow> getContractTemplateCounts() {
        return contractTemplateCounts;
    }
    public void setContractTemplateCounts(
            List<ContractTemplateRow> contractTemplateCounts) {
        this.contractTemplateCounts = contractTemplateCounts;
    }

    public long getTotalArticles() {
        return draftCount + pendingCount + approvedCount + rejectedCount + publishedCount;
    }

    public long getTotalComments() {
        return visibleComments + hiddenComments + flaggedComments;
    }

    public long getImagesAwaitingReview() {
        return pendingImageReviewCount + staffOnlyImageCount;
    }

    public double getAutoReplyRate() {
        long replies = autoReplies + manualReplies;
        return replies == 0 ? 0.0 : ((double) autoReplies * 100.0 / replies);
    }

    public static final class ArticleRow implements Serializable {
        private static final long serialVersionUID = 1L;
        private Integer articleId;
        private String title;
        private String status;
        private LocalDateTime createdAt;

        public Integer getArticleId() { return articleId; }
        public void setArticleId(Integer articleId) { this.articleId = articleId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static final class ReviewRatingRow implements Serializable {
        private static final long serialVersionUID = 1L;
        private String labelKey;
        private double average;
        private long sampleCount;

        public String getLabelKey() { return labelKey; }
        public void setLabelKey(String labelKey) { this.labelKey = labelKey; }
        public double getAverage() { return average; }
        public void setAverage(double average) { this.average = average; }
        public long getSampleCount() { return sampleCount; }
        public void setSampleCount(long sampleCount) {
            this.sampleCount = sampleCount;
        }
    }

    public static final class ResourceSummaryRow implements Serializable {
        private static final long serialVersionUID = 1L;
        private String labelKey;
        private long total;
        private long active;
        private long hidden;

        public String getLabelKey() { return labelKey; }
        public void setLabelKey(String labelKey) { this.labelKey = labelKey; }
        public long getTotal() { return total; }
        public void setTotal(long total) { this.total = total; }
        public long getActive() { return active; }
        public void setActive(long active) { this.active = active; }
        public long getHidden() { return hidden; }
        public void setHidden(long hidden) { this.hidden = hidden; }
    }

    public static final class ResourcePriorityRow implements Serializable {
        private static final long serialVersionUID = 1L;
        private String labelKey;
        private Short priority;
        private long count;

        public String getLabelKey() { return labelKey; }
        public void setLabelKey(String labelKey) { this.labelKey = labelKey; }
        public Short getPriority() { return priority; }
        public void setPriority(Short priority) { this.priority = priority; }
        public long getCount() { return count; }
        public void setCount(long count) { this.count = count; }
    }

    public static final class ContractTemplateRow implements Serializable {
        private static final long serialVersionUID = 1L;
        private Integer templateId;
        private String templateName;
        private long issuedCount;

        public Integer getTemplateId() { return templateId; }
        public void setTemplateId(Integer templateId) {
            this.templateId = templateId;
        }
        public String getTemplateName() { return templateName; }
        public void setTemplateName(String templateName) {
            this.templateName = templateName;
        }
        public long getIssuedCount() { return issuedCount; }
        public void setIssuedCount(long issuedCount) {
            this.issuedCount = issuedCount;
        }
    }
}
