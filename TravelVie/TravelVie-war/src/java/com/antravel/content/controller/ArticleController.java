package com.antravel.content.controller;

// [BỔ SUNG CỦA LOAN - BÀI VIẾT CẨM NANG]
// Chống đếm lượt xem trùng trong session.

// [BỔ SUNG CỦA LOAN - BÀI VIẾT CẨM NANG]
// Tải đánh giá hiện tại của khách để cho phép cập nhật, hiển thị CTA
// tour công khai và breadcrumb/back.

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.account.service.AccountService;
import com.antravel.content.service.ArticleService;
import com.antravel.content.service.CommentService;
import com.antravel.content.service.FaqService;
import com.antravel.content.servlet.ArticleImageServlet;
import com.antravel.content.util.ArticleContentPresenter;
import com.antravel.entity.ArticleEvent;
import com.antravel.entity.Article;
import com.antravel.entity.ArticleComment;
import com.antravel.entity.ArticleTour;
import com.antravel.entity.Faq;
import com.antravel.entity.Tour;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.EventArticleOption;
import com.antravel.event.service.EventService;
import com.antravel.i18n.UiMessageLocalizer;
import com.antravel.tour.service.TourService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.primefaces.PrimeFaces;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.file.UploadedFile;

@Named
@ViewScoped
public class ArticleController extends BaseController implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final long MAX_IMAGE_BYTES = 5 * 1024 * 1024;
	@EJB
	private ArticleService articleService;

	@EJB
	private TourService tourService;

	@EJB
	private EventService eventService;

	// [BỔ SUNG CỦA LOAN - BÀI VIẾT CẨM NANG]
	// Tham chiếu sang CommentService/FaqService/AccountService của các module
	// liên quan; không thay đổi logic của các service/module đó.
	@EJB
	private CommentService commentService;

	@EJB
	private FaqService faqService;

	@EJB
	private AccountService accountService;

	private List<Article> articleList = new ArrayList<>();
	private List<Tour> availableTours = new ArrayList<>();
	private List<EventArticleOption> availableEvents = new ArrayList<>();
	private List<Faq> faqs = new ArrayList<>();
	private List<ArticleTour> tags = new ArrayList<>();
	private List<ArticleEvent> eventTags = new ArrayList<>();
	private final Set<Integer> pendingTourIds = new LinkedHashSet<>();
	private final Set<Integer> pendingEventIds = new LinkedHashSet<>();
	private List<String> articleImages = new ArrayList<>();
	private List<String> detailImages = new ArrayList<>();
	private List<ArticleComment> articleComments = new ArrayList<>();
	private Article current = new Article();
	private Article selected;
	private String detailText = "";
	private boolean showEdit;
	private Integer selectedTourId;
	private Integer selectedEventId;
	private String reviewReason;
	private String viewMode = "PUBLIC";
	private String uploadedImageUrl;
	private Integer selectedRating = 5;
	private String commentContent = "";
	private final Set<Integer> favoriteArticleIds = new LinkedHashSet<>();

	@PostConstruct
	public void init() {
		if (isAdmin()) {
			viewMode = "ALL";
		} else if (isCreator()) {
			viewMode = "ALL";
		} else {
			viewMode = "PUBLIC";
		}
		loadAvailableTours();
		loadAvailableEvents();
		faqs = faqService.findFaqs(true);
		loadList();
	}

	private void loadAvailableTours() {
		availableTours = new ArrayList<>();
		if (isCreator() || isAdmin()) {
			availableTours = articleService.findBookableToursForArticles();
		}
	}

	private void loadAvailableEvents() {
		availableEvents = new ArrayList<>();
		if (isCreator() || isAdmin()) {
			availableEvents = eventService.findEventsForArticle(
					getCurrentUserId());
		}
	}

	public void loadList() {
		if ("PENDING".equals(viewMode)) {
			articleList = articleService.findPending();
		} else if ("MY".equals(viewMode)) {
			articleList = articleService.findArticlesOf(getCurrentUserId());
		} else if ("ALL".equals(viewMode) && (isAdmin() || isOperator())) {
			articleList = articleService.findAllForAdmin();
		} else {
			articleList = articleService.findPublished();
		}
	}

	public List<SelectItem> getArticleTabItems() {
		List<SelectItem> items = new ArrayList<>();
		if (isAdmin() || isOperator()) {
			items.add(new SelectItem("ALL", getMessage("common.all")));
		}
		if (isCreator()) {
			items.add(new SelectItem("MY", getMessage("guide.tab.mine")));
		}
		if (isAdmin()) {
			items.add(new SelectItem("PENDING",
					getMessage("guide.tab.pending")));
		}
		items.add(new SelectItem("PUBLIC",
				getMessage("guide.tab.published")));
		return items;
	}

	private String getMessage(String key) {
		FacesContext context = FacesContext.getCurrentInstance();
		return context.getApplication()
				.getResourceBundle(context, "msg").getString(key);
	}

	public void preAdd() {
		if (!isCreator() && !isAdmin()) return;
		current = new Article();
		current.setAuthorId(getCurrentUserId());
		current.setStatus("DRAFT");
		articleImages = new ArrayList<>();
		resetSelection();
		uploadedImageUrl = null;
		showEdit = true;
	}

	public void preEdit(Article article) {
		if (article == null) return;
		if (!canEditArticle(article)) {
			addError("Bạn chỉ có thể sửa bài viết của mình khi bài đang soạn "
					+ "hoặc bị từ chối.");
			return;
		}
		selected = article;
		refreshTags();
		refreshEventTags();
		pendingTourIds.clear();
		pendingEventIds.clear();
		current = new Article();
		current.setArticleId(article.getArticleId());
		current.setAuthorId(article.getAuthorId());
		current.setTitle(article.getTitle());
		current.setStatus(article.getStatus());
		current.setReviewNote(article.getReviewNote());
		articleImages = ArticleContentPresenter.imageUrls(article.getContent());
		current.setContent(ArticleContentPresenter.withoutImages(
				article.getContent()));
		uploadedImageUrl = articleImages.isEmpty() ? null : articleImages.get(articleImages.size() - 1);
		showEdit = true;
	}

	public void actionSave() {
		Article toSave = new Article();
		toSave.setArticleId(current.getArticleId());
		toSave.setAuthorId(current.getAuthorId());
		toSave.setTitle(current.getTitle());
		toSave.setStatus(current.getStatus());
		toSave.setReviewNote(current.getReviewNote());
		toSave.setContent(composeContentWithImages(current.getContent(), articleImages));
		if (runAction(() -> {
			Article saved = articleService.saveArticle(toSave,
					getCurrentUserId());
			current = saved;
			selected = saved;
			for (Integer tourId : pendingTourIds) {
				articleService.tagTour(saved.getArticleId(), tourId);
			}
			for (Integer eventId : pendingEventIds) {
				articleService.tagEvent(saved.getArticleId(), eventId,
						getCurrentUserId());
			}
			pendingTourIds.clear();
			pendingEventIds.clear();
			refreshTags();
			refreshEventTags();
		}, "Đã lưu bài viết.")) {
			showEdit = false;
			loadList();
		}
	}

	public void actionCancel() {
		showEdit = false;
		articleImages = new ArrayList<>();
		resetSelection();
	}

	public void handleImageUpload(FileUploadEvent event) {
		handleImageUpload(event == null ? null : event.getFile());
	}

	public void handleImageUpload(UploadedFile file) {
		if (file == null) {
			addError("Vui lòng chọn hình ảnh.");
			return;
		}
		if (file.getSize() > MAX_IMAGE_BYTES) {
			addError("Hình ảnh không được vượt quá 5 MB.");
			return;
		}
		try {
			FacesContext fc = FacesContext.getCurrentInstance();
			String contextPath = fc.getExternalContext().getRequestContextPath();
			String dir = fc.getExternalContext().getRealPath("/resources/article-images");
			if (dir == null || dir.isBlank()) {
				addError("Không xác định được thư mục lưu hình ảnh.");
				return;
			}
			Files.createDirectories(Path.of(dir));
			String fileName = ArticleImageServlet.store(file.getContent(), dir);
			// [BỔ SUNG CỦA LOAN - BÀI VIẾT CẨM NANG]
			// Dùng servlet đọc ảnh thay vì trỏ trực tiếp vào thư mục deployed,
			// vì thư mục runtime/build có thể bị Clean & Build thay/không bền.
			String imageUrl = contextPath + "/article-image?file=" + fileName;
			uploadedImageUrl = imageUrl;
			if (!articleImages.contains(imageUrl)) articleImages.add(imageUrl);
			addInfo("Đã tải ảnh lên.");
		} catch (Exception e) {
			addError("Không thể lưu hình ảnh.");
		}
	}

	public void removeArticleImage(String imageUrl) {
		articleImages.remove(imageUrl);
		uploadedImageUrl = articleImages.isEmpty()
				? null : articleImages.get(articleImages.size() - 1);
	}

	public void actionSubmit(Article article) {
		if (article == null) return;
		if (runAction(() -> articleService.submitArticle(
				article.getArticleId(), getCurrentUserId()),
				"Đã gửi bài viết chờ duyệt.")) loadList();
	}

	public void selectArticle(Article article) {
		selected = article;
		reviewReason = null;
		prepareDetailPresentation(article);
		refreshTags();
		refreshEventTags();
	}

	public void openForReview(Article article) {
		if (article == null) return;
		if (runAction(() -> selected = articleService.findForReview(
				article.getArticleId(), getCurrentUserId()), null)) {
			prepareDetailPresentation(selected);
			refreshTags();
			refreshEventTags();
		}
	}

	public void actionApprove(Article article) {
		if (article == null) {
			addError("Không tìm thấy bài viết.");
			return;
		}
		Article[] reviewed = new Article[1];
		if (runAction(() -> reviewed[0] = articleService.reviewArticle(
				article.getArticleId(), getCurrentUserId(), true, null),
				null)) {
			boolean rejectedForBannedWord =
					"REJECTED".equals(reviewed[0].getStatus());
			addInfo(rejectedForBannedWord
					? "Bài viết chứa từ khóa cấm nên đã bị từ chối."
					: "Đã duyệt và xuất bản bài viết.");
			resetSelection();
			viewMode = rejectedForBannedWord ? "ALL" : "PUBLIC";
			loadList();
		}
	}

	public void actionReject(Article article) {
		boolean rejected = false;
		if (reviewReason == null || reviewReason.isBlank()) {
			addError("Vui lòng nhập lý do từ chối.");
		} else if (article != null) {
			rejected = runAction(() -> articleService.reviewArticle(
					article.getArticleId(), getCurrentUserId(), false,
					reviewReason.trim()), "Đã từ chối bài viết.");
		}
		if (rejected) {
			resetSelection();
			loadList();
		}
		PrimeFaces.current().ajax().addCallbackParam("rejected", rejected);
	}

	public void actionDelete(Article article) {
		if (article == null) return;
		if (!isAdmin() && !(isOperator() && canOperatorManageArticle(article))) {
			addError("Bạn không có quyền xóa bài viết.");
			return;
		}
		if (runAction(() -> articleService.deleteArticle(
				article.getArticleId(), getCurrentUserId()),
				"Đã xóa bài viết.")) {
			resetSelection();
			loadList();
		}
	}

	public void openArticle(Article article) {
		if (article == null) return;
		boolean shouldCountView = false;
		Object sessionObject = FacesContext.getCurrentInstance()
				.getExternalContext().getSession(true);
		if (sessionObject instanceof jakarta.servlet.http.HttpSession) {
			jakarta.servlet.http.HttpSession session =
					(jakarta.servlet.http.HttpSession) sessionObject;
			Object viewedObject = session.getAttribute("ARTICLE_VIEWED_IDS");
			Set<Integer> viewedIds;
			if (viewedObject instanceof Set) {
				viewedIds = (Set<Integer>) viewedObject;
			} else {
				viewedIds = new LinkedHashSet<>();
				session.setAttribute("ARTICLE_VIEWED_IDS", viewedIds);
			}
			shouldCountView = viewedIds.add(article.getArticleId());
		}
		final boolean countView = shouldCountView;
		if (runAction(() -> selected = countView
				? articleService.readArticle(article.getArticleId())
				: article, null)) {
			selectedTourId = null;
			prepareDetailPresentation(selected);
			refreshTags();
			articleComments = commentService.findComments(
					selected.getArticleId(), false);
			loadMyReview();
		}
	}

	private void loadMyReview() {
		selectedRating = 5;
		commentContent = "";
		if (getCurrentUserId() == null || selected == null) return;
		for (ArticleComment comment : articleComments) {
			if (comment.getUserId() != null
					&& comment.getUserId().equals(getCurrentUserId())
					&& comment.getParentId() == null
					&& comment.getRating() != null) {
				selectedRating = comment.getRating().intValue();
				commentContent = comment.getContent();
				return;
			}
		}
	}

	public boolean hasMyReview() {
		if (getCurrentUserId() == null) return false;
		if (articleComments == null) return false;
		for (ArticleComment comment : articleComments) {
			if (comment.getUserId() != null
					&& comment.getUserId().equals(getCurrentUserId())
					&& comment.getParentId() == null
					&& comment.getRating() != null) {
				return true;
			}
		}
		return false;
	}

	public void closeArticle() {
		resetSelection();
	}

	public void actionTagTour() {
		if (selectedTourId == null) {
			addError("Hãy chọn tour cần gắn.");
			return;
		}
		Integer articleId = current.getArticleId();
		if (articleId == null) {
			boolean isAvailable = availableTours.stream().anyMatch(
					tour -> selectedTourId.equals(tour.getTourId()));
			if (!isAvailable) {
				addError("Tour không còn đủ điều kiện để gắn vào bài viết.");
				return;
			}
			pendingTourIds.add(selectedTourId);
			selectedTourId = null;
			addInfo("Đã chọn tour; tour sẽ được gắn khi lưu bài viết.");
			return;
		}
		Integer tourId = selectedTourId;
		if (runAction(() -> articleService.tagTour(articleId, tourId),
				"Đã gắn tour vào bài viết.")) {
			selectedTourId = null;
			refreshTags();
		}
	}

	public void actionUntagTour(Integer tourId) {
		if (pendingTourIds.remove(tourId)) {
			return;
		}
		Integer articleId = current.getArticleId();
		if (articleId == null || tourId == null) return;
		if (runAction(() -> articleService.untagTour(articleId, tourId),
				"Đã gỡ tour khỏi bài viết.")) refreshTags();
	}

	public void actionTagEvent() {
		if (selectedEventId == null) {
			addError("Hãy chọn sự kiện cần gắn.");
			return;
		}
		EventArticleOption option = findAvailableEvent(selectedEventId);
		if (option == null || !option.isLinkable()) {
			addError("Sự kiện đã hủy hoặc không còn khả dụng.");
			return;
		}
		Integer articleId = current.getArticleId();
		if (articleId == null) {
			pendingEventIds.add(selectedEventId);
			selectedEventId = null;
			addInfo("Đã chọn sự kiện; sự kiện sẽ được gắn khi lưu bài viết.");
			return;
		}
		Integer eventId = selectedEventId;
		if (runAction(() -> articleService.tagEvent(articleId, eventId,
				getCurrentUserId()), "Đã gắn sự kiện vào bài viết.")) {
			selectedEventId = null;
			refreshEventTags();
		}
	}

	public void actionUntagEvent(Integer eventId) {
		if (pendingEventIds.remove(eventId)) {
			return;
		}
		Integer articleId = current.getArticleId();
		if (articleId == null || eventId == null) return;
		if (runAction(() -> articleService.untagEvent(articleId, eventId),
				"Đã gỡ sự kiện khỏi bài viết.")) refreshEventTags();
	}

	public String actionCountClick(Integer tourId) {
		if (selected == null || tourId == null) {
			addError("Không xác định được bài viết hoặc tour.");
			return null;
		}
		boolean counted = runAction(() -> articleService.countClick(
				selected.getArticleId(), tourId), null);
		if (!counted) {
			return null;
		}
		return "/BK_DatTour?faces-redirect=true&tourId=" + tourId;
	}

	public void toggleFavorite(Article article) {
		if (article == null || article.getArticleId() == null) return;
		if (!favoriteArticleIds.add(article.getArticleId())) {
			favoriteArticleIds.remove(article.getArticleId());
			addInfo("Đã bỏ yêu thích bài viết.");
		} else {
			addInfo("Đã lưu bài viết vào yêu thích.");
		}
	}

	public boolean isFavorite(Article article) {
		return article != null && favoriteArticleIds.contains(article.getArticleId());
	}

	private void refreshTags() {
		Integer articleId = selected != null ? selected.getArticleId()
				: current.getArticleId();
		tags = articleId == null
				? new ArrayList<>()
				: articleService.findTags(articleId);
	}

	private void refreshEventTags() {
		Integer articleId = selected != null ? selected.getArticleId()
				: current.getArticleId();
		eventTags = articleId == null
				? new ArrayList<>()
				: articleService.findEventTags(articleId);
	}

	private EventArticleOption findAvailableEvent(Integer eventId) {
		for (EventArticleOption option : availableEvents) {
			if (eventId.equals(option.getEventId())) {
				return option;
			}
		}
		return null;
	}

	private void resetSelection() {
		selected = null;
		detailText = "";
		detailImages = new ArrayList<>();
		tags = new ArrayList<>();
		eventTags = new ArrayList<>();
		pendingTourIds.clear();
		pendingEventIds.clear();
		reviewReason = null;
		selectedTourId = null;
		selectedEventId = null;
	}

	private void prepareDetailPresentation(Article article) {
		if (article == null) {
			detailText = "";
			detailImages = new ArrayList<>();
			return;
		}
		detailText = ArticleContentPresenter.withoutImages(article.getContent());
		detailImages = ArticleContentPresenter.imageUrls(article.getContent());
	}

	private String composeContentWithImages(String plainContent, List<String> images) {
		StringBuilder result = new StringBuilder(
				plainContent == null ? "" : plainContent.trim());
		for (String url : images) {
			if (url == null || url.isBlank()) continue;
			if (result.length() > 0) result.append("\n");
			result.append("<p><img src=\"").append(url)
					.append("\" alt=\"Ảnh bài viết cẩm nang\" /></p>");
		}
		return result.toString();
	}

	public boolean isPublished(Article article) {
		return article != null
				&& ("PUBLISHED".equals(article.getStatus())
						|| "APPROVED".equals(article.getStatus()));
	}

	public String statusLabel(String status) {
		if (status == null) return "";
		switch (status) {
			case "DRAFT": return UiMessageLocalizer.localize("Đang soạn");
			case "PENDING": return UiMessageLocalizer.localize("Chờ duyệt");
			case "APPROVED":
			case "PUBLISHED": return UiMessageLocalizer.localize("Đã xuất bản");
			case "REJECTED": return UiMessageLocalizer.localize("Bị từ chối");
			default: return status;
		}
	}

	public String eventStatusLabel(String status) {
		if (status == null) return "";
		switch (status) {
			case "DRAFT": return UiMessageLocalizer.localize("Bản nháp");
			case "PENDING": return UiMessageLocalizer.localize("Chờ duyệt");
			case "APPROVED": return UiMessageLocalizer.localize("Đã duyệt");
			case "REJECTED": return UiMessageLocalizer.localize("Bị từ chối");
			case "PREPARING": return UiMessageLocalizer.localize("Đang chuẩn bị");
			case "RUNNING": return UiMessageLocalizer.localize("Đang diễn ra");
			case "COMPLETED": return UiMessageLocalizer.localize("Đã hoàn thành");
			case "CANCELLED": return UiMessageLocalizer.localize("Đã hủy");
			default: return UiMessageLocalizer.localize("Đang cập nhật");
		}
	}

	public String getArticleCover(Article article) {
		return article == null ? null
				: ArticleContentPresenter.cover(article.getContent());
	}

	public String getArticleExcerpt(Article article) {
		return article == null ? ""
				: ArticleContentPresenter.excerpt(article.getContent());
	}

	public String getArticleDate(Article article) {
		if (article == null || article.getCreatedAt() == null) return "";
		return article.getCreatedAt().format(
				DateTimeFormatter.ofPattern("dd/MM/yyyy"));
	}

	public List<Article> getRelatedArticles() {
		List<Article> related = new ArrayList<>();
		if (selected == null) return related;
		for (Article article : articleList) {
			if (article != null
					&& !article.getArticleId().equals(selected.getArticleId())) {
				related.add(article);
			}
			if (related.size() == 4) break;
		}
		return related;
	}

	public List<String> getDetailSections() {
		List<String> sections = new ArrayList<>();
		if (detailText == null || detailText.isBlank()) return sections;
		for (String line : detailText.split("\\r?\\n")) {
			if (!line.trim().isEmpty()) sections.add(line.trim());
		}
		return sections;
	}

	public boolean canOperatorManageArticle(Article article) {
		if (!isOperator() || article == null
				|| article.getCreatedAt() == null) return false;
		return isPublished(article)
				&& article.getCreatedAt().isAfter(
						LocalDateTime.now().minusHours(24));
	}

	public boolean canEditArticle(Article article) {
		if (isAdmin()) return true;
		return isCreator() && isOwnEditableArticle(article);
	}

	private boolean isOwnEditableArticle(Article article) {
		return article != null
				&& article.getAuthorId() != null
				&& article.getAuthorId().equals(getCurrentUserId())
				&& ("DRAFT".equals(article.getStatus())
						|| "REJECTED".equals(article.getStatus()));
	}

	public boolean canDeleteArticle(Article article) {
		return isAdmin()
				|| (isOperator() && canOperatorManageArticle(article));
	}

	public boolean isCreator() {
		return IConstants.ROLE_OPERATOR.equals(getCurrentRole());
	}

	public boolean getCreator() {
		return isCreator();
	}

	public boolean isOperator() {
		return IConstants.ROLE_OPERATOR.equals(getCurrentRole());
	}

	public boolean getOperator() {
		return isOperator();
	}

	public boolean isAdmin() {
		return IConstants.ROLE_ADMIN.equals(getCurrentRole());
	}

	public boolean getAdmin() {
		return isAdmin();
	}

	public Tour tourInfo(Integer tourId) {
		return tourId == null ? null : tourService.findTour(tourId);
	}

	public List<Tour> getLinkedTours() {
		List<Tour> linked = new ArrayList<>();
		for (ArticleTour tag : tags) {
			Tour tour = tourInfo(tag.getTourId());
			if (tour != null) linked.add(tour);
		}
		for (Integer tourId : pendingTourIds) {
			boolean alreadyLinked = linked.stream().anyMatch(
					tour -> tourId.equals(tour.getTourId()));
			if (!alreadyLinked) {
				for (Tour tour : availableTours) {
					if (tourId.equals(tour.getTourId())) {
						linked.add(tour);
						break;
					}
				}
			}
		}
		return linked;
	}

	public List<EventArticleOption> getLinkedEvents() {
		List<EventArticleOption> linked = new ArrayList<>();
		for (ArticleEvent tag : eventTags) {
			EventArticleOption option = findAvailableEvent(tag.getEventId());
			if (option != null) linked.add(option);
		}
		for (Integer eventId : pendingEventIds) {
			boolean alreadyLinked = linked.stream().anyMatch(
					option -> eventId.equals(option.getEventId()));
			EventArticleOption option = findAvailableEvent(eventId);
			if (!alreadyLinked && option != null) linked.add(option);
		}
		return linked;
	}

	public List<EventArticleOption> getAvailableEvents() { return availableEvents; }
	public Integer getSelectedEventId() { return selectedEventId; }
	public void setSelectedEventId(Integer selectedEventId) {
		this.selectedEventId = selectedEventId;
	}

	public String tourPrice(Integer tourId) {
		Tour tour = tourInfo(tourId);
		if (tour == null || tour.getBasePrice() == null) {
			return UiMessageLocalizer.localize("Liên hệ");
		}
		return java.text.NumberFormat.getCurrencyInstance(
				java.util.Locale.forLanguageTag("vi-VN"))
				.format(tour.getBasePrice());
	}

	public void actionAddComment() {
		if (selected == null) {
			addError("Hãy mở bài viết trước.");
			return;
		}
		if (runAction(() -> commentService.addComment(
				selected.getArticleId(), getCurrentUserId(), null,
				selectedRating, commentContent), "Đã gửi đánh giá/bình luận.")) {
			articleComments = commentService.findComments(
					selected.getArticleId(), false);
			loadMyReview();
		}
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

	public double getAverageRating() {
		if (articleComments == null || articleComments.isEmpty()) {
			return 0.0;
		}
		double total = 0;
		int count = 0;
		for (ArticleComment comment : articleComments) {
			if (comment.getRating() != null) {
				total += comment.getRating();
				count++;
			}
		}
		return count == 0 ? 0.0
				: Math.round(total * 10.0 / count) / 10.0;
	}

	public List<Faq> getFaqs() {
		return faqs;
	}

	public List<Article> getArticleList() { return articleList; }
	public List<Tour> getAvailableTours() { return availableTours; }
	public List<ArticleTour> getTags() { return tags; }
	public List<String> getArticleImages() { return articleImages; }
	public List<String> getDetailImages() { return detailImages; }
	public List<ArticleComment> getArticleComments() { return articleComments; }
	public String getDetailText() { return detailText; }
	public Article getCurrent() { return current; }
	public Article getSelected() { return selected; }
	public boolean getShowEdit() { return showEdit; }
	public Integer getSelectedTourId() { return selectedTourId; }
	public void setSelectedTourId(Integer selectedTourId) { this.selectedTourId = selectedTourId; }
	public String getReviewReason() { return reviewReason; }
	public void setReviewReason(String reviewReason) { this.reviewReason = reviewReason; }
	public String getViewMode() { return viewMode; }
	public void setViewMode(String viewMode) { this.viewMode = viewMode; }
	public String getUploadedImageUrl() { return uploadedImageUrl; }
	public Integer getSelectedRating() { return selectedRating; }
	public void setSelectedRating(Integer selectedRating) { this.selectedRating = selectedRating; }
	public String getCommentContent() { return commentContent; }
	public void setCommentContent(String commentContent) { this.commentContent = commentContent; }
}
