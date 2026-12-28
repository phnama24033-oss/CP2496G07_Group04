//--------------------------- MAIN ---------------------------//
//  Filename	:	CommentController.java
//  Purpose		:	Backing bean cua bình luận, chấm sao, hỏi đáp
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.content.controller;

// [BỔ SUNG CỦA LOAN - BÌNH LUẬN]
// Tìm kiếm/lọc, badge FAQ/từ cấm, xem chi tiết và xử lý hàng loạt.

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.account.service.AccountService;
import com.antravel.content.service.FaqService;
import com.antravel.content.service.FilterService;
import com.antravel.content.service.CommentService;
import com.antravel.entity.ArticleComment;
import com.antravel.entity.Faq;
import com.antravel.entity.UserAccount;
import com.antravel.i18n.UiMessageLocalizer;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Backing bean: Bình luận, chấm sao, hỏi đáp dưới bài.
 * @author Project Team
 */
@Named
@ViewScoped
public class CommentController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private CommentService commentService;
	// [BỔ SUNG CỦA LOAN] Hiển thị tên người bình luận tại trang quản trị.
	@EJB
	private AccountService accountService;
	// [BỔ SUNG CỦA LOAN - BÌNH LUẬN]
	// Chỉ dùng để gắn badge FAQ/từ khóa cấm trong trang quản trị.
	@EJB
	private FaqService faqService;
	@EJB
	private FilterService filterService;
	private List<ArticleComment> flagged = new ArrayList<>();
	private List<ArticleComment> unanswered = new ArrayList<>();
	private List<ArticleComment> allComments = new ArrayList<>();
	private String replyContent;
	private String searchText = "";
	private String statusFilter = "";
	private Integer articleFilter;
	private ArticleComment selectedComment;
	private String moderationReason = "";
	private final Set<Integer> selectedCommentIds = new LinkedHashSet<>();

	@PostConstruct
	public void init() {
		load();
	}

	public void load() {
		flagged = commentService.findFlagged();
		allComments = commentService.findAllComments();
		if (getCurrentUserId() != null) {
			unanswered = commentService.findUnanswered(getCurrentUserId());
		}
	}

	// [BỔ SUNG CỦA LOAN - BÌNH LUẬN]
	public List<ArticleComment> getFilteredComments() {
		String text = searchText == null ? "" : searchText.trim().toLowerCase(Locale.ROOT);
		return allComments == null ? List.of() : allComments.stream()
				.filter(c -> text.isEmpty()
						|| contains(c.getContent(), text)
						|| contains(commentUserName(c), text))
				.filter(c -> statusFilter == null || statusFilter.isEmpty()
						|| statusFilter.equals(c.getStatus()))
				.filter(c -> articleFilter == null
						|| articleFilter.equals(c.getArticleId()))
				.collect(Collectors.toList());
	}

	private boolean contains(String value, String text) {
		return value != null && value.toLowerCase(Locale.ROOT).contains(text);
	}

	public void clearCommentFilters() {
		searchText = "";
		statusFilter = "";
		articleFilter = null;
	}

	public void openDetail(ArticleComment comment) {
		selectedComment = comment;
		moderationReason = "";
	}

	public boolean isSelectedComment(Integer id) {
		return id != null && selectedCommentIds.contains(id);
	}

	public void toggleSelectedComment(Integer id) {
		if (id == null) return;
		if (!selectedCommentIds.add(id)) selectedCommentIds.remove(id);
	}

	public void clearSelectedComments() {
		selectedCommentIds.clear();
	}

	public void bulkModerateVisible() {
		bulkModerate("VISIBLE");
	}

	public void bulkModerateHidden() {
		bulkModerate("HIDDEN");
	}

	private void bulkModerate(String status) {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Chỉ quản trị viên được kiểm duyệt.");
			return;
		}
		if (selectedCommentIds.isEmpty()) {
			addError("Hãy chọn ít nhất một bình luận.");
			return;
		}
		List<Integer> ids = new ArrayList<>();
		for (Integer id : selectedCommentIds) {
			boolean exists = allComments.stream()
					.anyMatch(comment -> id.equals(comment.getCommentId()));
			if (exists) {
				ids.add(id);
			}
		}
		if (ids.isEmpty()) {
			addError("Hãy chọn ít nhất một bình luận.");
			return;
		}
		if (runAction(() -> ids.forEach(id -> commentService.moderate(
				id, getCurrentUserId(), status)),
				"Đã cập nhật trạng thái.")) {
			clearSelectedComments();
			load();
		}
	}

	public long getVisibleCount() {
		return allComments == null ? 0 : allComments.stream()
				.filter(c -> "VISIBLE".equals(c.getStatus())).count();
	}

	public long getHiddenCount() {
		return allComments == null ? 0 : allComments.stream()
				.filter(c -> "HIDDEN".equals(c.getStatus())).count();
	}

	public long getFlaggedCount() {
		return flagged == null ? 0 : flagged.size();
	}

	public String commentUserName(ArticleComment comment) {
		if (comment == null) {
			return UiMessageLocalizer.localize("Khách ẩn danh");
		}
		if (comment.getUserId() == null) {
			return comment.getParentId() == null
					? UiMessageLocalizer.localize("Khách ẩn danh")
					: UiMessageLocalizer.localize("Trả lời tự động");
		}

		UserAccount user = accountService.findUser(comment.getUserId());
		return user == null || user.getFullName() == null
				? UiMessageLocalizer.localize("Người dùng") + " #"
						+ comment.getUserId()
				: user.getFullName();
	}

	public String statusLabel(String status) {
		if (status == null) return "";
		switch (status) {
			case "VISIBLE":
				return UiMessageLocalizer.localize("Đang hiện");
			case "HIDDEN":
				return UiMessageLocalizer.localize("Đang ẩn");
			case "FLAGGED":
				return UiMessageLocalizer.localize("Bị gắn cờ");
			default:
				return status;
		}
	}

	public void deleteComment(ArticleComment comment) {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Chỉ quản trị viên được xóa bình luận.");
			return;
		}
		if (comment == null) {
			addError("Không tìm thấy bình luận.");
			return;
		}
		runAction(() -> commentService.deleteComment(
				comment.getCommentId(), getCurrentUserId()),
				"Đã xóa bình luận.");
		load();
	}

	public void moderate(ArticleComment comment, String status) {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Chỉ quản trị viên được kiểm duyệt.");
			return;
		}
		runAction(() -> commentService.moderate(comment.getCommentId(),
				getCurrentUserId(), status), "Đã cập nhật trạng thái.");
		load();
	}

	public String matchedFaqName(ArticleComment comment) {
		if (comment == null || comment.getContent() == null
				|| "FLAGGED".equals(comment.getStatus())) return "";
		Faq faq = faqService.matchQuestion(comment.getContent());
		return faq == null ? "" : faq.getQuestion();
	}

	public String matchedBannedWord(ArticleComment comment) {
		if (comment == null || comment.getContent() == null) return "";
		String normalized = comment.getContent().toLowerCase(Locale.ROOT);
		for (com.antravel.entity.BannedWord banned : filterService.findWords()) {
			String word = banned.getWord() == null ? ""
					: banned.getWord().toLowerCase(Locale.ROOT).trim();
			if (!word.isEmpty() && normalized.contains(word)) {
				return banned.getWord();
			}
		}
		return "";
	}

	public void reply(ArticleComment comment) {
		if (runAction(() -> commentService.replyAsAuthor(
				comment.getCommentId(), getCurrentUserId(), replyContent),
				"Đã gửi phản hồi.")) {
			replyContent = null;
			load();
		}
	}

	public List<ArticleComment> getFlagged() { return flagged; }
	public List<ArticleComment> getUnanswered() { return unanswered; }
	public List<ArticleComment> getAllComments() { return allComments; }
	public String getReplyContent() { return replyContent; }
	public void setReplyContent(String replyContent) { this.replyContent = replyContent; }
	public String getSearchText() { return searchText; }
	public void setSearchText(String searchText) { this.searchText = searchText; }
	public String getStatusFilter() { return statusFilter; }
	public void setStatusFilter(String statusFilter) { this.statusFilter = statusFilter; }
	public Integer getArticleFilter() { return articleFilter; }
	public void setArticleFilter(Integer articleFilter) { this.articleFilter = articleFilter; }
	public ArticleComment getSelectedComment() { return selectedComment; }
	public String getModerationReason() { return moderationReason; }
	public void setModerationReason(String moderationReason) { this.moderationReason = moderationReason; }
	public Set<Integer> getSelectedCommentIds() { return selectedCommentIds; }
}
