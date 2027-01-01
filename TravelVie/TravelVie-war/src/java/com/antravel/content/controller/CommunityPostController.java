package com.antravel.content.controller;

// [BỔ SUNG CỦA LOAN - BÀI VIẾT CỘNG ĐỒNG]
// Điều phối gắn tour và gắn gói sự kiện; phần gói dùng
// EventPackageRequestService + bảng ArticlePackage.

import com.antravel.account.service.AccountService;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.content.service.ArticleService;
import com.antravel.content.service.CommunityPostService;
import com.antravel.content.service.CommentService;
import com.antravel.content.service.ReactionService;
import com.antravel.content.servlet.ArticleImageServlet;
import com.antravel.content.util.ArticleContentPresenter;
import com.antravel.entity.Article;
import com.antravel.entity.ArticleTour;
import com.antravel.entity.ArticleComment;
import com.antravel.entity.EventPackage;
import com.antravel.entity.Tour;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.EventPackageRequestService;
import com.antravel.tour.service.TourService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.IOException;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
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
public class CommunityPostController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final long MAX_IMAGE_BYTES = 5 * 1024 * 1024;
	private static final int MAX_POST_IMAGES = 5;
	private static final String VIEWED_POSTS_SESSION_KEY =
			"COMMUNITY_POST_VIEWED_IDS";
	private static final Logger LOGGER =
			Logger.getLogger(CommunityPostController.class.getName());

	@EJB
	private CommunityPostService postService;

	@EJB
	private CommentService commentService;

	@EJB
	private ReactionService reactionService;

	@EJB
	private AccountService accountService;

	@EJB
	private ArticleService articleService;

	@EJB
	private TourService tourService;

	@EJB
	private EventPackageRequestService eventPackageService;

	private List<Article> posts = new ArrayList<>();
	private List<ArticleComment> comments = new ArrayList<>();
	private List<String> postImages = new ArrayList<>();
	private List<String> detailImages = new ArrayList<>();
	private List<Tour> availableTours = new ArrayList<>();
	private List<Integer> selectedTourIds = new ArrayList<>();
	private List<EventPackage> availablePackages = new ArrayList<>();
	private List<Integer> selectedPackageIds = new ArrayList<>();
	// [LIÊN KẾT CHỨC NĂNG - LOAN] Chỉ tham chiếu ảnh của Cẩm nang đã duyệt.
	private List<Article> availableGuideArticles = new ArrayList<>();
	private List<String> guideSourceImages = new ArrayList<>();
	private List<Boolean> selectedGuideImageFlags = new ArrayList<>();
	private Integer selectedGuideArticleId;
	private final Map<Integer, List<Tour>> postTours = new LinkedHashMap<>();
	private final Map<Integer, List<EventPackage>> postPackages = new LinkedHashMap<>();
	private Article selected;
	private Integer editingPostId;
	private String postText = "";
	private String commentText = "";
	private String detailText = "";
	private boolean showEditor;

	@PostConstruct
	public void init() {
		if (isManagementPage()) {
			loadTagOptions();
			loadManagementPosts();
			return;
		}
		posts = postService.findPublished();
		loadPostLinks(posts);
		String requestedId = FacesContext.getCurrentInstance()
				.getExternalContext().getRequestParameterMap().get("postId");
		if (requestedId != null && !requestedId.isBlank()) {
			try {
				openPost(Integer.valueOf(requestedId));
			} catch (NumberFormatException e) {
				addError("Không tìm thấy bài đăng.");
			}
		}
	}

	private boolean isManagementPage() {
		FacesContext context = FacesContext.getCurrentInstance();
		return context != null && context.getViewRoot() != null
				&& context.getViewRoot().getViewId()
						.endsWith("/NT_QLBaiCongDong.xhtml");
	}

	public void loadManagementPosts() {
		if (!isCommunityAuthor() && !isAdmin()) {
			posts = new ArrayList<>();
			postTours.clear();
			addError("Tài khoản này không được quản lý bài đăng cộng đồng.");
			return;
		}
		if (runAction(() -> {
			posts = postService.findForManagement(getCurrentUserId());
			loadPostLinks(posts);
		}, null)) {
			return;
		}
		posts = new ArrayList<>();
		postTours.clear();
	}

	private void loadTagOptions() {
		availableTours = new ArrayList<>();
		availablePackages = new ArrayList<>();
		availableGuideArticles = new ArrayList<>();
		if (!isOperator()) {
			return;
		}
		availableTours = articleService.findBookableToursForArticles();
		availablePackages = eventPackageService.findPublished();
		availableGuideArticles = articleService.findPublished();
	}

	private void loadPostLinks(List<Article> articles) {
		postTours.clear();
		postPackages.clear();
		if (articles == null) {
			return;
		}
		for (Article post : articles) {
			if (post == null || post.getArticleId() == null) {
				continue;
			}
			List<Tour> tours = new ArrayList<>();
			for (ArticleTour tag
					: articleService.findTags(post.getArticleId())) {
				Tour tour = tourService.findTour(tag.getTourId());
				if (tour != null) tours.add(tour);
			}
			postTours.put(post.getArticleId(), tours);
			postPackages.put(post.getArticleId(),
					eventPackageService.packagesOf(post.getArticleId()));
		}
	}

	public void prepareNewPost() {
		if (!isCommunityAuthor()) {
			addError("Chỉ khách hàng, hướng dẫn viên và điều hành được đăng bài.");
			return;
		}
		editingPostId = null;
		postText = "";
		postImages = new ArrayList<>();
		selectedTourIds = new ArrayList<>();
		selectedPackageIds = new ArrayList<>();
		resetGuideImagePicker();
		showEditor = true;
	}

	public void prepareEdit(Article post) {
		if (!canEdit(post)) {
			addError("Bạn chỉ được sửa bài đăng của mình.");
			return;
		}
		editingPostId = post.getArticleId();
		postText = ArticleContentPresenter.withoutImages(post.getContent());
		postImages = ArticleContentPresenter.imageUrls(post.getContent());
		selectedTourIds = new ArrayList<>();
		resetGuideImagePicker();
		if (isOperator()) {
			for (ArticleTour tag : articleService.findTags(post.getArticleId())) {
				selectedTourIds.add(tag.getTourId());
			}
			selectedPackageIds = new ArrayList<>();
			for (EventPackage pack
					: eventPackageService.packagesOf(post.getArticleId())) {
				selectedPackageIds.add(pack.getPackageId());
			}
		}
		showEditor = true;
	}

	public void cancelEditing() {
		editingPostId = null;
		postText = "";
		postImages = new ArrayList<>();
		selectedTourIds = new ArrayList<>();
		selectedPackageIds = new ArrayList<>();
		resetGuideImagePicker();
		showEditor = false;
	}

	public void savePost() {
		if (!isCommunityAuthor()) {
			addError("Chỉ khách hàng, hướng dẫn viên và điều hành được đăng bài.");
			return;
		}
		String safeText = postText == null ? ""
				: postText.replaceAll("(?is)<img\\b[^>]*>", "").trim();
		String content = composeContent(safeText, postImages);
		if (runAction(() -> postService.savePost(
				getCurrentUserId(), editingPostId, content,
				isOperator() ? selectedTourIds : Collections.emptyList(),
				isOperator() ? selectedPackageIds : Collections.emptyList()),
				editingPostId == null
						? "Bài đăng đã được chia sẻ."
						: "Bài đăng đã được cập nhật.")) {
			editingPostId = null;
			postText = "";
			postImages = new ArrayList<>();
			selectedTourIds = new ArrayList<>();
			selectedPackageIds = new ArrayList<>();
			resetGuideImagePicker();
			showEditor = false;
			loadManagementPosts();
		}
	}

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Tái sử dụng URL ảnh hiện có, không sao chép
	// file hoặc thay đổi dữ liệu Cẩm nang.
	public void loadGuideImages() {
		if (!isOperator()) {
			addError("Chỉ điều hành được lấy ảnh từ Cẩm nang.");
			return;
		}
		Article guide = findPublishedGuide(selectedGuideArticleId);
		if (guide == null) {
			addError("Không tìm thấy Cẩm nang đã duyệt được chọn.");
			resetGuideImagePicker();
			return;
		}

		guideSourceImages = new ArrayList<>();
		String contextPath = FacesContext.getCurrentInstance()
				.getExternalContext().getRequestContextPath();
		String imagePrefix = contextPath + "/article-image?file=";
		for (String imageUrl
				: ArticleContentPresenter.imageUrls(guide.getContent())) {
			if (imageUrl != null && imageUrl.startsWith(imagePrefix)
					&& imageUrl.length() > imagePrefix.length()
					&& imageUrl.indexOf('&', imagePrefix.length()) < 0) {
				guideSourceImages.add(imageUrl);
			}
		}
		selectedGuideImageFlags = new ArrayList<>();
		for (int index = 0; index < guideSourceImages.size(); index++) {
			selectedGuideImageFlags.add(false);
		}
		if (guideSourceImages.isEmpty()) {
			addInfo("Cẩm nang này chưa có ảnh đã tải lên hệ thống để tái sử dụng.");
		}
	}

	public void addSelectedGuideImages() {
		if (!isOperator()) {
			addError("Chỉ điều hành được lấy ảnh từ Cẩm nang.");
			return;
		}
		if (findPublishedGuide(selectedGuideArticleId) == null) {
			addError("Cẩm nang đã chọn không còn được công khai.");
			resetGuideImagePicker();
			return;
		}
		Set<String> imagesToAdd = new LinkedHashSet<>();
		for (int index = 0; index < guideSourceImages.size(); index++) {
			if (index < selectedGuideImageFlags.size()
					&& Boolean.TRUE.equals(selectedGuideImageFlags.get(index))) {
				String image = guideSourceImages.get(index);
				if (!postImages.contains(image)) {
					imagesToAdd.add(image);
				}
			}
		}
		if (imagesToAdd.isEmpty()) {
			addInfo("Chọn ít nhất một ảnh mới từ Cẩm nang.");
			return;
		}
		if (postImages.size() + imagesToAdd.size() > MAX_POST_IMAGES) {
			addError("Mỗi bài cộng đồng được dùng tối đa 5 ảnh. "
					+ "Hãy gỡ bớt ảnh hoặc chọn ít ảnh Cẩm nang hơn.");
			return;
		}
		postImages.addAll(imagesToAdd);
		for (int index = 0; index < selectedGuideImageFlags.size(); index++) {
			selectedGuideImageFlags.set(index, false);
		}
		addInfo("Đã thêm " + imagesToAdd.size()
				+ " ảnh từ Cẩm nang vào bài cộng đồng.");
	}

	private Article findPublishedGuide(Integer articleId) {
		if (articleId == null) {
			return null;
		}
		for (Article article : articleService.findPublished()) {
			if (article != null && articleId.equals(article.getArticleId())) {
				return article;
			}
		}
		return null;
	}

	private void resetGuideImagePicker() {
		selectedGuideArticleId = null;
		guideSourceImages = new ArrayList<>();
		selectedGuideImageFlags = new ArrayList<>();
	}

	public void setPostHidden(Article post) {
		if (post == null) {
			addError("Không tìm thấy bài đăng.");
			return;
		}
		boolean hide = !"HIDDEN".equals(post.getStatus());
		if (runAction(() -> postService.setHidden(
				post.getArticleId(), getCurrentUserId(), hide),
				hide ? "Bài đăng đã được ẩn."
						: "Bài đăng đã được khôi phục.")) {
			loadManagementPosts();
		}
	}

	public void handleImageUpload(FileUploadEvent event) {
		if (!isCommunityAuthor()) {
			addError("Chỉ khách hàng, hướng dẫn viên và điều hành được đăng ảnh.");
			return;
		}
		if (event == null || event.getFile() == null) {
			addError("Không nhận được hình ảnh.");
			return;
		}
		if (postImages.size() >= MAX_POST_IMAGES) {
			addError("Mỗi bài đăng được tải tối đa 5 hình ảnh.");
			return;
		}
		UploadedFile file = event.getFile();
		if (file.getSize() > MAX_IMAGE_BYTES) {
			addError("Hình ảnh không được vượt quá 5 MB.");
			return;
		}
		try {
			FacesContext context = FacesContext.getCurrentInstance();
			String contextPath = context.getExternalContext()
					.getRequestContextPath();
			String directory = context.getExternalContext()
					.getRealPath("/resources/article-images");
			if (directory == null || directory.isBlank()) {
				addError("Không xác định được thư mục lưu hình ảnh.");
				return;
			}
			Files.createDirectories(Path.of(directory));
			String fileName = ArticleImageServlet.store(
					file.getContent(), directory);
			postImages.add("%s/article-image?file=%s"
					.formatted(contextPath, fileName));
		} catch (BusinessException e) {
			addError(e.getMessage());
		} catch (IOException e) {
			LOGGER.log(Level.SEVERE,
					"Could not create the community post image directory.", e);
			addError("Không thể tạo thư mục lưu hình ảnh.");
		}
	}

	public void removeImage(String imageUrl) {
		postImages.remove(imageUrl);
	}

	public void openPost(Integer postId) {
		if (postId == null) {
			addError("Không tìm thấy bài đăng.");
			return;
		}
		try {
			boolean countView = markViewed(postId);
			selected = countView
					? postService.readPublishedPost(postId)
					: postService.findPublishedById(postId);
			detailText = ArticleContentPresenter.withoutImages(
					selected.getContent());
			detailImages = ArticleContentPresenter.imageUrls(
					selected.getContent());
			refreshComments();
			commentText = "";
		} catch (BusinessException e) {
			selected = null;
			addError(e.getMessage());
		}
	}

	public void submitComment() {
		if (selected == null || getCurrentUserId() == null) {
			addError("Đăng nhập và mở bài đăng để bình luận.");
			return;
		}
		if (runAction(() -> commentService.addComment(
				selected.getArticleId(), getCurrentUserId(), null, null,
				commentText), "Bình luận đã được gửi.")) {
			commentText = "";
			refreshComments();
		}
	}

	public void toggleLike(Article post) {
		if (post == null || getCurrentUserId() == null) {
			addError("Đăng nhập để thả tim bài đăng.");
			return;
		}
		runAction(() -> reactionService.toggleLike(
				post.getArticleId(), getCurrentUserId()), null);
	}

	public String bookTour(Article post, Tour tour) {
		if (!IConstants.ROLE_CUSTOMER.equals(getCurrentRole())) {
			addError("Chỉ khách hàng mới có thể đặt tour.");
			return null;
		}
		if (post == null || post.getArticleId() == null
				|| tour == null || tour.getTourId() == null) {
			addError("Không xác định được bài viết hoặc tour.");
			return null;
		}
		try {
			postService.findPublishedById(post.getArticleId());
			articleService.countClick(post.getArticleId(), tour.getTourId());
			return "/BK_DatTour?faces-redirect=true&tourId="
					+ tour.getTourId();
		} catch (BusinessException e) {
			addError(e.getMessage());
			return null;
		}
	}

	private void refreshComments() {
		comments = selected == null ? new ArrayList<>()
				: commentService.findComments(selected.getArticleId(), false);
	}

	private boolean markViewed(Integer postId) {
		Object sessionObject = FacesContext.getCurrentInstance()
				.getExternalContext().getSessionMap()
				.get(VIEWED_POSTS_SESSION_KEY);
		Set<Integer> viewedIds;
		if (sessionObject instanceof Set<?>) {
			@SuppressWarnings("unchecked")
			Set<Integer> existing = (Set<Integer>) sessionObject;
			viewedIds = existing;
		} else {
			viewedIds = new LinkedHashSet<>();
			FacesContext.getCurrentInstance().getExternalContext()
					.getSessionMap().put(VIEWED_POSTS_SESSION_KEY, viewedIds);
		}
		return viewedIds.add(postId);
	}

	private String composeContent(String text, List<String> images) {
		StringBuilder content = new StringBuilder(text == null ? "" : text);
		for (String image : images) {
			if (image == null || image.isBlank()) {
				continue;
			}
			if (content.length() > 0) {
				content.append("\n");
			}
			content.append("<p><img src=\"").append(image)
					.append("\" alt=\"Ảnh bài đăng cộng đồng\" /></p>");
		}
		return content.toString();
	}

	private boolean isCommunityAuthor() {
		return IConstants.ROLE_CUSTOMER.equals(getCurrentRole())
				|| IConstants.ROLE_GUIDE.equals(getCurrentRole())
				|| isOperator();
	}

	private boolean isOperator() {
		return IConstants.ROLE_OPERATOR.equals(getCurrentRole());
	}

	private boolean isAdmin() {
		return IConstants.ROLE_ADMIN.equals(getCurrentRole());
	}

	public boolean canEdit(Article post) {
		return isCommunityAuthor() && post != null
				&& getCurrentUserId() != null
				&& getCurrentUserId().equals(post.getAuthorId());
	}

	public boolean isOwnPost(Article post) {
		return post != null && getCurrentUserId() != null
				&& getCurrentUserId().equals(post.getAuthorId());
	}

	public boolean isLiked(Article post) {
		Integer userId = getCurrentUserId();
		return post != null && userId != null
				&& reactionService.findLiked(userId)
						.contains(post.getArticleId());
	}

	public long likes(Article post) {
		return post == null ? 0
				: reactionService.countLikes(post.getArticleId());
	}

	public long commentCount(Article post) {
		return post == null ? 0
				: reactionService.countComments(post.getArticleId());
	}

	public String authorName(Article post) {
		UserAccount author = post == null || post.getAuthorId() == null
				? null : accountService.findUser(post.getAuthorId());
		return author == null || author.getFullName() == null
				? "Thành viên TravelVie" : author.getFullName();
	}

	public String commentAuthorName(ArticleComment comment) {
		UserAccount author = comment == null || comment.getUserId() == null
				? null : accountService.findUser(comment.getUserId());
		return author == null || author.getFullName() == null
				? "Thành viên TravelVie" : author.getFullName();
	}

	public String postDate(Article post) {
		return post == null || post.getCreatedAt() == null ? ""
				: post.getCreatedAt().format(
						DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
	}

	public String commentDate(ArticleComment comment) {
		return comment == null || comment.getCreatedAt() == null ? ""
				: comment.getCreatedAt().format(
						DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
	}

	public String postCover(Article post) {
		return post == null ? null
				: ArticleContentPresenter.cover(post.getContent());
	}

	public String postExcerpt(Article post) {
		return post == null ? ""
				: ArticleContentPresenter.excerpt(post.getContent());
	}

	public List<Tour> linkedTours(Article post) {
		return post == null || post.getArticleId() == null
				? Collections.emptyList()
				: postTours.getOrDefault(post.getArticleId(),
						Collections.emptyList());
	}

	public List<EventPackage> linkedPackages(Article post) {
		return post == null || post.getArticleId() == null
				? Collections.emptyList()
				: postPackages.getOrDefault(post.getArticleId(),
						Collections.emptyList());
	}

	public List<Article> getPosts() { return posts; }
	public List<ArticleComment> getComments() { return comments; }
	public List<String> getPostImages() { return postImages; }
	public List<String> getDetailImages() { return detailImages; }
	public Article getSelected() { return selected; }
	public Integer getEditingPostId() { return editingPostId; }
	public String getPostText() { return postText; }
	public void setPostText(String postText) { this.postText = postText; }
	public String getCommentText() { return commentText; }
	public void setCommentText(String commentText) { this.commentText = commentText; }
	public String getDetailText() { return detailText; }
	public boolean isShowEditor() { return showEditor; }
	public boolean isCommunityAuthorRole() { return isCommunityAuthor(); }
	public boolean isAdminRole() { return isAdmin(); }
	public boolean isOperatorRole() { return isOperator(); }
	public List<Tour> getAvailableTours() { return availableTours; }
	public List<EventPackage> getAvailablePackages() {
		return availablePackages;
	}
	public List<Article> getAvailableGuideArticles() {
		return availableGuideArticles;
	}
	public Integer getSelectedGuideArticleId() {
		return selectedGuideArticleId;
	}
	public void setSelectedGuideArticleId(Integer selectedGuideArticleId) {
		this.selectedGuideArticleId = selectedGuideArticleId;
	}
	public List<String> getGuideSourceImages() { return guideSourceImages; }
	public List<Boolean> getSelectedGuideImageFlags() {
		return selectedGuideImageFlags;
	}
	public List<Integer> getSelectedTourIds() { return selectedTourIds; }
	public void setSelectedTourIds(List<Integer> selectedTourIds) {
		this.selectedTourIds = selectedTourIds;
	}
	public List<Integer> getSelectedPackageIds() {
		return selectedPackageIds;
	}
	public void setSelectedPackageIds(List<Integer> selectedPackageIds) {
		this.selectedPackageIds = selectedPackageIds;
	}
}
