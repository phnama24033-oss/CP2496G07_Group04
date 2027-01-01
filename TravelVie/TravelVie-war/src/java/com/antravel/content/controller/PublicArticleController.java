package com.antravel.content.controller;

import com.antravel.account.service.AccountService;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.content.service.ArticleService;
import com.antravel.content.service.CommentService;
import com.antravel.content.service.FaqService;
import com.antravel.content.servlet.ArticleVideoServlet;
import com.antravel.content.servlet.CommentImageServlet;
import com.antravel.content.util.CommentImageStorage;
import com.antravel.content.util.ArticleContentPresenter;
import com.antravel.entity.Article;
import com.antravel.entity.ArticleComment;
import com.antravel.entity.ArticleCommentImage;
import com.antravel.entity.ArticleTour;
import com.antravel.entity.EventPackage;
import com.antravel.entity.Faq;
import com.antravel.entity.Tour;
import com.antravel.entity.UserAccount;
import com.antravel.tour.service.TourService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.file.UploadedFile;

@Named
@ViewScoped
public class PublicArticleController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final String VIEWED_ARTICLES_SESSION_KEY =
			"ARTICLE_VIEWED_IDS";
	private static final int MAX_COMMENT_IMAGES = 3;
	private static final long MAX_COMMENT_IMAGE_BYTES = 5 * 1024 * 1024;
	private static final Logger LOG =
			Logger.getLogger(PublicArticleController.class.getName());

	@EJB
	private ArticleService articleService;

	@EJB
	private TourService tourService;

	@EJB
	private CommentService commentService;

	@EJB
	private FaqService faqService;

	@EJB
	private AccountService accountService;

	private List<Article> publishedArticles = new ArrayList<>();
	private List<ArticleComment> articleComments = new ArrayList<>();
	private List<ArticleTour> articleTours = new ArrayList<>();
	private List<EventPackage> articleEventPackages = new ArrayList<>();
	private List<String> pendingCommentImageNames = new ArrayList<>();
	private Map<Integer, List<ArticleCommentImage>> publicCommentImages =
			new HashMap<>();
	private List<Faq> faqs = new ArrayList<>();
	private List<String> detailImages = new ArrayList<>();
	private List<String> detailImageCaptions = new ArrayList<>();
	private List<String> detailSections = new ArrayList<>();
	private Article selected;
	private Integer selectedRating = 5;
	private String commentContent = "";

	@PostConstruct
	public void init() {
		publishedArticles = articleService.findPublished();
		faqs = faqService.findFaqs(true);
		String requestedId = FacesContext.getCurrentInstance()
				.getExternalContext().getRequestParameterMap().get("articleId");
		if (requestedId != null && !requestedId.isBlank()) {
			try {
				openArticle(Integer.valueOf(requestedId));
			} catch (NumberFormatException e) {
				addError("Không tìm thấy bài viết.");
			}
		}
	}

	public void openArticle(Integer articleId) {
		clearPendingCommentImages(true);
		selected = null;
		articleComments = new ArrayList<>();
		articleTours = new ArrayList<>();
		articleEventPackages = new ArrayList<>();
		publicCommentImages.clear();
		detailImages = new ArrayList<>();
		detailImageCaptions = new ArrayList<>();
		detailSections = new ArrayList<>();
		if (articleId == null) {
			addError("Không tìm thấy bài viết.");
			return;
		}

		publishedArticles = articleService.findPublished();
		Article published = null;
		for (Article article : publishedArticles) {
			if (articleId.equals(article.getArticleId())) {
				published = article;
				break;
			}
		}
		if (published == null) {
			addError("Không tìm thấy bài viết.");
			return;
		}

		if (markViewed(articleId)) {
			if (!runAction(() -> selected = articleService.readArticle(articleId),
					null)) {
				return;
			}
		} else {
			selected = published;
		}

		detailImages = ArticleContentPresenter.imageUrls(selected.getContent());
		detailImageCaptions = ArticleContentPresenter.imageCaptions(
				selected.getContent());
		while (detailImageCaptions.size() < detailImages.size()) {
			detailImageCaptions.add("");
		}
		String text = ArticleContentPresenter.withoutEmbeddedMedia(
				selected.getContent());
		for (String line : text.split("\\r?\\n")) {
			if (!line.trim().isEmpty()) {
				detailSections.add(line.trim());
			}
		}
		refreshComments();
		articleTours = articleService.findTags(articleId);
		articleEventPackages =
				articleService.findEventPackageTags(articleId);
		loadMyReview();
	}

	public String articleVideoUrl() {
		String fileName = selected == null ? null
				: ArticleContentPresenter.videoFileName(selected.getContent());
		if (!ArticleVideoServlet.isStoredVideo(fileName)) {
			return null;
		}
		return FacesContext.getCurrentInstance()
				.getExternalContext().getRequestContextPath()
				+ "/article-video?file=" + fileName;
	}

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Hiển thị gói sự kiện công khai qua ArticlePackage.
	public List<EventPackage> getArticleEventPackages() {
		return articleEventPackages;
	}

	public String bookTour(Integer tourId) {
		if (selected == null || tourId == null) {
			addError("Không xác định được bài viết hoặc tour.");
			return null;
		}
		try {
			articleService.countClick(selected.getArticleId(), tourId);
			return "/BK_DatTour?faces-redirect=true&tourId=" + tourId;
		} catch (BusinessException e) {
			addError(e.getMessage());
			return null;
		}
	}

	public Tour tourInfo(Integer tourId) {
		return tourId == null ? null : tourService.findTour(tourId);
	}

	public String tourPrice(Integer tourId) {
		Tour tour = tourInfo(tourId);
		if (tour == null || tour.getBasePrice() == null) {
			return "Liên hệ";
		}
		return java.text.NumberFormat.getCurrencyInstance(
				java.util.Locale.forLanguageTag("vi-VN"))
				.format(tour.getBasePrice());
	}

	private void refreshComments() {
		articleComments = commentService.findComments(
				selected.getArticleId(), false);
		publicCommentImages.clear();
		for (ArticleCommentImage image
				: commentService.findPublicImages(selected.getArticleId())) {
			Integer commentId = image.getComment().getCommentId();
			publicCommentImages.computeIfAbsent(commentId,
					key -> new ArrayList<>()).add(image);
		}
	}

	private boolean markViewed(Integer articleId) {
		FacesContext context = FacesContext.getCurrentInstance();
		Object viewedObject = context.getExternalContext().getSessionMap()
				.get(VIEWED_ARTICLES_SESSION_KEY);
		Set<Integer> viewedIds;
		if (viewedObject instanceof Set<?>) {
			@SuppressWarnings("unchecked")
			Set<Integer> existingIds = (Set<Integer>) viewedObject;
			viewedIds = existingIds;
		} else {
			viewedIds = new LinkedHashSet<>();
			context.getExternalContext().getSessionMap().put(
					VIEWED_ARTICLES_SESSION_KEY, viewedIds);
		}
		return viewedIds.add(articleId);
	}

	private void loadMyReview() {
		selectedRating = 5;
		commentContent = "";
		Integer userId = getCurrentUserId();
		if (userId == null) {
			return;
		}
		for (ArticleComment comment : articleComments) {
			if (userId.equals(comment.getUserId())
					&& comment.getParentId() == null
					&& comment.getRating() != null) {
				selectedRating = comment.getRating().intValue();
				commentContent = comment.getContent();
				return;
			}
		}
	}

	public synchronized void submitComment() {
		if (selected == null) {
			addError("Hãy mở bài viết trước khi bình luận.");
			return;
		}
		Integer userId = getCurrentUserId();
		Integer rating = userId == null ? null : selectedRating;
		List<String> submittedImages =
				new ArrayList<>(pendingCommentImageNames);
		if (runAction(() -> commentService.addComment(selected.getArticleId(),
				userId, null, rating, commentContent, submittedImages),
				"Bình luận của bạn đã được gửi.")) {
			clearPendingCommentImages(false);
			refreshComments();
			loadMyReview();
		}
	}

	public synchronized void handleCommentImageUpload(FileUploadEvent event) {
		if (getCurrentUserId() == null) {
			addError("Đăng nhập tài khoản để đính kèm ảnh vào bình luận.");
			return;
		}
		if (selected == null) {
			addError("Hãy mở bài viết trước khi tải ảnh.");
			return;
		}
		if (event == null || event.getFile() == null) {
			addError("Không nhận được ảnh tải lên.");
			return;
		}
		if (pendingCommentImageNames.size() >= MAX_COMMENT_IMAGES) {
			addError("Mỗi bình luận được gửi tối đa 3 ảnh.");
			return;
		}
		UploadedFile file = event.getFile();
		if (file.getSize() > MAX_COMMENT_IMAGE_BYTES) {
			addError("Mỗi ảnh không được vượt quá 5 MB.");
			return;
		}
		try {
			String fileName = CommentImageStorage.store(file.getContent());
			try {
				addPendingSessionName(fileName);
			} catch (BusinessException e) {
				CommentImageStorage.delete(fileName);
				throw e;
			}
			pendingCommentImageNames.add(fileName);
			addInfo("Đã thêm ảnh xem trước.");
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public synchronized void removePendingCommentImage(String fileName) {
		if (fileName == null || !pendingCommentImageNames.contains(fileName)) {
			addError("Không tìm thấy ảnh cần gỡ.");
			return;
		}
		try {
			CommentImageStorage.delete(fileName);
		} catch (BusinessException e) {
			addError(e.getMessage());
			return;
		}
		pendingCommentImageNames.remove(fileName);
		removePendingSessionName(fileName);
	}

	private void clearPendingCommentImages(boolean deleteFiles) {
		for (String fileName : new ArrayList<>(pendingCommentImageNames)) {
			removePendingSessionName(fileName);
			if (deleteFiles) {
				try {
					CommentImageStorage.delete(fileName);
				} catch (BusinessException e) {
					LOG.log(Level.WARNING,
							"Could not remove abandoned comment photo " + fileName,
							e);
				}
			}
		}
		pendingCommentImageNames.clear();
	}

	private void addPendingSessionName(String fileName) {
		HttpSession session = currentSession(true);
		if (session == null) {
			throw new BusinessException(
					"Không thể tạo phiên tải ảnh. Vui lòng tải lại trang.");
		}
		synchronized (session) {
			Set<String> names = readPendingSessionNames(session);
			names.add(fileName);
			session.setAttribute(
					CommentImageServlet.PENDING_SESSION_KEY, names);
		}
	}

	private void removePendingSessionName(String fileName) {
		HttpSession session = currentSession(false);
		if (session == null) {
			return;
		}
		synchronized (session) {
			Set<String> names = readPendingSessionNames(session);
			names.remove(fileName);
			if (names.isEmpty()) {
				session.removeAttribute(
						CommentImageServlet.PENDING_SESSION_KEY);
			} else {
				session.setAttribute(
						CommentImageServlet.PENDING_SESSION_KEY, names);
			}
		}
	}

	private HttpSession currentSession(boolean create) {
		FacesContext context = FacesContext.getCurrentInstance();
		if (context == null) {
			return null;
		}
		Object session = context.getExternalContext().getSession(create);
		return session instanceof HttpSession ? (HttpSession) session : null;
	}

	private Set<String> readPendingSessionNames(HttpSession session) {
		Object stored = session.getAttribute(
				CommentImageServlet.PENDING_SESSION_KEY);
		Set<String> names = new HashSet<>();
		if (stored instanceof Set<?>) {
			for (Object value : (Set<?>) stored) {
				if (value instanceof String) {
					names.add((String) value);
				}
			}
		}
		return names;
	}

	@PreDestroy
	private void cleanupPendingCommentImages() {
		clearPendingCommentImages(true);
	}

	public List<String> getPendingCommentImageNames() {
		return new ArrayList<>(pendingCommentImageNames);
	}

	public String pendingCommentImageUrl(String fileName) {
		return FacesContext.getCurrentInstance().getExternalContext()
				.getRequestContextPath() + "/comment-image?file=" + fileName
				+ "&preview=1";
	}

	public List<ArticleCommentImage> publicImagesFor(
			ArticleComment comment) {
		if (comment == null || comment.getCommentId() == null) {
			return List.of();
		}
		return publicCommentImages.getOrDefault(
				comment.getCommentId(), List.of());
	}

	public String publicCommentImageUrl(ArticleCommentImage image) {
		if (image == null || image.getFileName() == null) {
			return "";
		}
		return FacesContext.getCurrentInstance().getExternalContext()
				.getRequestContextPath() + "/comment-image?file="
				+ image.getFileName();
	}

	public List<Article> getLatestArticles() {
		int count = Math.min(3, publishedArticles.size());
		return new ArrayList<>(publishedArticles.subList(0, count));
	}

	public String getArticleCover(Article article) {
		return article == null ? null
				: ArticleContentPresenter.cover(article.getContent());
	}

	public String getArticleExcerpt(Article article) {
		return article == null ? ""
				: ArticleContentPresenter.excerpt(article.getContent());
	}

	public String articleTitle(Article article) {
		if (article == null || article.getTitle() == null) {
			return "";
		}
		String title = article.getTitle();
		return title.startsWith("[SAMPLE] ")
				? title.substring("[SAMPLE] ".length()) : title;
	}

	public String articleDate(Article article) {
		return article == null || article.getCreatedAt() == null ? ""
				: article.getCreatedAt().format(
						DateTimeFormatter.ofPattern("dd/MM/yyyy"));
	}

	public String commentUserName(ArticleComment comment) {
		if (comment == null) {
			return "Khách ẩn danh";
		}
		if (comment.getUserId() == null) {
			return comment.getParentId() == null
					? "Khách ẩn danh" : "Trả lời tự động";
		}
		UserAccount user = accountService.findUser(comment.getUserId());
		return user == null || user.getFullName() == null
				? "Người dùng" : user.getFullName();
	}

	public double getAverageRating() {
		double total = 0;
		int count = 0;
		for (ArticleComment comment : articleComments) {
			if (comment.getRating() != null) {
				total += comment.getRating();
				count++;
			}
		}
		return count == 0 ? 0.0 : Math.round(total * 10.0 / count) / 10.0;
	}

	public int getRatingCount() {
		int count = 0;
		for (ArticleComment comment : articleComments) {
			if (comment.getRating() != null) {
				count++;
			}
		}
		return count;
	}

	public List<Article> getPublishedArticles() {
		return publishedArticles;
	}

	public List<ArticleComment> getArticleComments() {
		return articleComments;
	}

	public List<ArticleTour> getArticleTours() {
		return articleTours;
	}

	public List<Faq> getFaqs() {
		return faqs;
	}

	public List<String> getDetailImages() {
		return detailImages;
	}

	public List<String> getDetailImageCaptions() {
		return detailImageCaptions;
	}

	public List<String> getDetailSections() {
		return detailSections;
	}

	public Article getSelected() {
		return selected;
	}

	public Integer getSelectedRating() {
		return selectedRating;
	}

	public void setSelectedRating(Integer selectedRating) {
		this.selectedRating = selectedRating;
	}

	public String getCommentContent() {
		return commentContent;
	}

	public void setCommentContent(String commentContent) {
		this.commentContent = commentContent;
	}
}
