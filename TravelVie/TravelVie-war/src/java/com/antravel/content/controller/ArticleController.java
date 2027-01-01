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
import com.antravel.content.service.GuideTextDraft;
import com.antravel.content.service.GuideTextDraftService;
import com.antravel.content.servlet.ArticleImageServlet;
import com.antravel.content.servlet.ArticleVideoServlet;
import com.antravel.content.util.ArticleContentPresenter;
import com.antravel.entity.ArticleEvent;
import com.antravel.entity.Article;
import com.antravel.entity.ArticleComment;
import com.antravel.entity.ArticleTour;
import com.antravel.entity.EventPackage;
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

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Tách luồng tạo bài bằng chữ khỏi luồng ảnh/video.
	@EJB
	private GuideTextDraftService guideTextDraftService;

	private List<Article> articleList = new ArrayList<>();
	private List<Tour> availableTours = new ArrayList<>();
	private List<EventArticleOption> availableEvents = new ArrayList<>();
	private List<EventPackage> availableEventPackages = new ArrayList<>();
	private List<EventPackage> linkedEventPackages = new ArrayList<>();
	private List<Faq> faqs = new ArrayList<>();
	private List<ArticleTour> tags = new ArrayList<>();
	private List<ArticleEvent> eventTags = new ArrayList<>();
	private final Set<Integer> pendingTourIds = new LinkedHashSet<>();
	private final Set<Integer> pendingEventIds = new LinkedHashSet<>();
	private final Set<Integer> pendingPackageIds = new LinkedHashSet<>();
	private List<String> articleImages = new ArrayList<>();
	private List<String> promoImageCaptions = new ArrayList<>();
	private List<String> detailImages = new ArrayList<>();
	private List<String> detailImageCaptions = new ArrayList<>();
	private List<ArticleComment> articleComments = new ArrayList<>();
	private List<ArticleTour> reviewTags = new ArrayList<>();
	private List<EventPackage> reviewEventPackages = new ArrayList<>();
	private Article current = new Article();
	private Article selected;
	private String detailText = "";
	private boolean showEdit;
	private Integer selectedTourId;
	private Integer selectedEventId;
	private Integer selectedPackageId;
	private String reviewReason;
	private String promoHighlights = "";
	private String promoAudience = "Gia đình đi cùng trẻ nhỏ";
	private String promoTone = "Gần gũi, giàu trải nghiệm";
	private String promoVideoName;
	private String viewMode = "PUBLIC";
	private String uploadedImageUrl;
	private Integer selectedRating = 5;
	private String commentContent = "";
	private final Set<Integer> favoriteArticleIds = new LinkedHashSet<>();

	@PostConstruct
	public void init() {
		// [LIÊN KẾT CHỨC NĂNG - LOAN] Dùng danh mục tour/sự kiện hiện có làm nguồn tạo bản nháp quảng bá.
		if (isAdmin()) {
			viewMode = "ALL";
		} else if (isOperator()) {
			viewMode = "ALL";
		} else if (isCreator()) {
			viewMode = "MY";
		} else {
			viewMode = "PUBLIC";
		}

		loadAvailableTours();
		loadAvailableEvents();
		loadAvailableEventPackages();
		faqs = faqService.findFaqs(true);
		loadList();
	}

	private boolean blank(String value) {
		return value == null || value.trim().isEmpty();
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

	private void loadAvailableEventPackages() {
		availableEventPackages = new ArrayList<>();
		if (isOperator() || isAdmin()) {
			availableEventPackages =
					articleService.findPublishedEventPackages();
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
		promoImageCaptions = new ArrayList<>();
		promoHighlights = "";
		promoAudience = "Gia đình đi cùng trẻ nhỏ";
		promoTone = "Gần gũi, giàu trải nghiệm";
		promoVideoName = null;
		resetSelection();
		uploadedImageUrl = null;
		showEdit = true;
		PrimeFaces.current().ajax().addCallbackParam("editorOpened", true);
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
		pendingPackageIds.clear();
		current = new Article();
		current.setArticleId(article.getArticleId());
		current.setAuthorId(article.getAuthorId());
		current.setTitle(article.getTitle());
		current.setStatus(article.getStatus());
		current.setReviewNote(article.getReviewNote());
		articleImages = ArticleContentPresenter.imageUrls(article.getContent());
		promoImageCaptions = ArticleContentPresenter.imageCaptions(
				article.getContent());
		alignImageCaptions();
		current.setContent(ArticleContentPresenter.withoutEmbeddedMedia(
				article.getContent()));
		promoVideoName = ArticleContentPresenter.videoFileName(
				article.getContent());
		promoHighlights = "";
		promoAudience = "Gia đình đi cùng trẻ nhỏ";
		promoTone = "Gần gũi, giàu trải nghiệm";
		refreshEventPackages();
		uploadedImageUrl = articleImages.isEmpty() ? null : articleImages.get(articleImages.size() - 1);
		showEdit = true;
		PrimeFaces.current().ajax().addCallbackParam("editorOpened", true);
	}

	public void actionSave() {
		Article toSave = new Article();
		toSave.setArticleId(current.getArticleId());
		toSave.setAuthorId(current.getAuthorId());
		toSave.setTitle(current.getTitle());
		toSave.setStatus(current.getStatus());
		toSave.setReviewNote(current.getReviewNote());
		if (!blank(promoVideoName)
				&& !ArticleVideoServlet.isStoredVideo(promoVideoName)) {
			addError("Video quảng bá không hợp lệ. Vui lòng tạo lại video.");
			return;
		}
		toSave.setContent(composeContentWithMedia(current.getContent(),
				articleImages, promoImageCaptions, promoVideoName));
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
			for (Integer packageId : pendingPackageIds) {
				articleService.tagEventPackage(saved.getArticleId(),
						packageId, getCurrentUserId());
			}
			pendingTourIds.clear();
			pendingEventIds.clear();
			pendingPackageIds.clear();
			refreshTags();
			refreshEventTags();
			refreshEventPackages();
		}, "Đã lưu bài viết.")) {
			showEdit = false;
			loadList();
			PrimeFaces.current().ajax().addCallbackParam("editorSaved", true);
		}
	}

	public void actionCancel() {
		showEdit = false;
		articleImages = new ArrayList<>();
		promoImageCaptions = new ArrayList<>();
		promoVideoName = null;
		promoHighlights = "";
		promoAudience = "Gia đình đi cùng trẻ nhỏ";
		promoTone = "Gần gũi, giàu trải nghiệm";
		resetSelection();
	}

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Sinh bản nháp từ tour và gói sự kiện công khai đã gắn.
	public void generatePromoDraft() {
		if (!isOperator() && !isAdmin()) {
			addError("Chỉ Điều hành mới được tạo nội dung quảng bá tự động.");
			return;
		}
		List<Tour> linkedTourList = getLinkedTours();
		List<EventPackage> linkedPackageList = getLinkedEventPackages();
		if (linkedTourList.isEmpty() && linkedPackageList.isEmpty()) {
			addError("Hãy gắn ít nhất một tour hoặc gói sự kiện công khai trước.");
			return;
		}
		if (!isValidPromoAudience(promoAudience)
				|| !isValidPromoTone(promoTone)) {
			addError("Hãy chọn đúng nhóm độc giả và giọng văn.");
			return;
		}
		List<String> names = new ArrayList<>();
		StringBuilder body = new StringBuilder();
		String leadName = !linkedTourList.isEmpty()
				? linkedTourList.get(0).getTourName()
				: linkedPackageList.get(0).getPackageName();
		body.append(promoOpening(leadName)).append("\n\n")
				.append("Nội dung tham khảo dành cho ")
				.append(promoAudienceDescription()).append(".\n\n");
		for (Tour tour : linkedTourList) {
			names.add(tour.getTourName());
			body.append("Khám phá ")
					.append(tour.getTourName()).append(".\n");
			if (!blank(tour.getDescription())) {
				body.append(tour.getDescription().trim()).append("\n");
			}
			if (tour.getDurationDays() != null
					&& tour.getDurationDays() > 0) {
				body.append("Thời lượng: ")
						.append(tour.getDurationDays())
						.append(" ngày.\n");
			}
			if (tour.getBasePrice() != null
					&& tour.getBasePrice().signum() >= 0) {
				body.append("Giá tham khảo hiện tại: ")
						.append(tourPrice(tour.getTourId()))
						.append(".\n");
			}
			body.append("\n");
		}
		for (EventPackage eventPackage : linkedPackageList) {
			names.add(eventPackage.getPackageName());
			body.append("Gói sự kiện: ")
					.append(eventPackage.getPackageName());
			if (!blank(eventPackage.getEventType())) {
				body.append(" (").append(eventPackage.getEventType()).append(")");
			}
			body.append(".\n");
			if (!blank(eventPackage.getLocationName())) {
				body.append("Địa điểm: ")
						.append(eventPackage.getLocationName()).append(".\n");
			}
			if (eventPackage.getMinGuests() != null
					&& eventPackage.getMaxGuests() != null) {
				body.append("Quy mô phù hợp: ")
						.append(eventPackage.getMinGuests()).append("–")
						.append(eventPackage.getMaxGuests())
						.append(" khách.\n");
			}
			if (!blank(eventPackage.getDescription())) {
				body.append(eventPackage.getDescription().trim()).append("\n");
			}
			body.append("\n");
		}
		if (!blank(promoHighlights)) {
			body.append("Điểm nổi bật do Điều hành cung cấp:\n")
					.append(promoHighlights.trim()).append("\n\n");
		}
		body.append("Xem thông tin chi tiết và tình trạng còn chỗ trên ")
				.append("trang tour hoặc sự kiện trước khi đăng ký.");
		String title = names.size() == 1
				? "Khám phá " + names.get(0)
				: "Gợi ý trải nghiệm: " + String.join(" và ", names);
		current.setTitle(title.length() <= 200
				? title : title.substring(0, 197).trim() + "...");
		current.setContent(body.toString());
		addInfo("Đã tạo nội dung gợi ý từ dữ liệu tour/sự kiện. "
				+ "Vui lòng kiểm tra và chỉnh sửa trước khi gửi duyệt.");
	}

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Chỉ tạo tiêu đề và nội dung bài bằng AI.
	// Không gửi ảnh tới AI và không tạo video trong luồng này.
	public void generateTextDraft() {
		if (!isOperator() && !isAdmin()) {
			addError("Chỉ Điều hành hoặc Admin mới được tạo bài Cẩm nang bằng AI.");
			return;
		}
		if (!isValidPromoAudience(promoAudience)
				|| !isValidPromoTone(promoTone)) {
			addError("Hãy chọn đúng nhóm độc giả và giọng văn.");
			return;
		}
		try {
			GuideTextDraft draft = guideTextDraftService.generate(
					getCurrentUserId(), promoAudience, promoTone,
					promoHighlights, buildVerifiedPromoFacts());
			current.setTitle(draft.getTitle());
			current.setContent(draft.getContent());
			addInfo("Đã tạo bài Cẩm nang bằng AI. Hãy xem lại và chỉnh sửa "
					+ "nội dung trước khi lưu hoặc gửi duyệt.");
			PrimeFaces.current().ajax().addCallbackParam(
					"guideTextDraftCreated", true);
		} catch (com.antravel.common.BusinessException e) {
			addError(e.getMessage());
		}
	}

	private String buildVerifiedPromoFacts() {
		StringBuilder facts = new StringBuilder();
		for (Tour tour : getLinkedTours()) {
			facts.append("Tour: ").append(tour.getTourName()).append(". ");
			if (tour.getDurationDays() != null
					&& tour.getDurationDays() > 0) {
				facts.append("Thời lượng: ").append(tour.getDurationDays())
						.append(" ngày. ");
			}
			if (!blank(tour.getDescription())) {
				facts.append("Mô tả: ").append(tour.getDescription().trim())
						.append(". ");
			}
			facts.append("\n");
		}
		for (EventPackage eventPackage : getLinkedEventPackages()) {
			facts.append("Gói sự kiện: ").append(eventPackage.getPackageName())
					.append(". ");
			if (!blank(eventPackage.getEventType())) {
				facts.append("Loại sự kiện: ")
						.append(eventPackage.getEventType()).append(". ");
			}
			if (!blank(eventPackage.getLocationName())) {
				facts.append("Địa điểm: ")
						.append(eventPackage.getLocationName()).append(". ");
			}
			if (!blank(eventPackage.getDescription())) {
				facts.append("Mô tả: ")
						.append(eventPackage.getDescription().trim()).append(". ");
			}
			facts.append("\n");
		}
		return facts.toString();
	}

	private String promoOpening(String subject) {
		if ("Năng động, trẻ trung".equals(promoTone)) {
			return "Sẵn sàng đổi gió? " + subject
					+ " là gợi ý để bắt đầu một trải nghiệm mới.";
		}
		if ("Tinh tế, sang trọng".equals(promoTone)) {
			return "Tận hưởng " + subject
					+ " theo cách trọn vẹn và đáng nhớ.";
		}
		if ("Thực tế, giàu mẹo".equals(promoTone)) {
			return "Đang lên kế hoạch? Tham khảo thông tin về "
					+ subject + " để chuẩn bị cho chuyến đi.";
		}
		return "Cùng khám phá " + subject
				+ " và lên kế hoạch cho một trải nghiệm đáng nhớ.";
	}

	private String promoAudienceDescription() {
		switch (promoAudience) {
			case "Gia đình đi cùng trẻ nhỏ":
				return "các gia đình có trẻ nhỏ";
			case "Khách lớn tuổi":
				return "khách lớn tuổi";
			case "Cặp đôi":
				return "các cặp đôi";
			case "Nhóm bạn":
				return "nhóm bạn";
			case "Doanh nghiệp":
				return "các đoàn doanh nghiệp";
			default:
				return "độc giả nói chung";
		}
	}

	private boolean isValidPromoAudience(String value) {
		return value != null && Set.of("Gia đình đi cùng trẻ nhỏ", "Khách lớn tuổi",
				"Cặp đôi", "Nhóm bạn", "Doanh nghiệp",
				"Độc giả nói chung").contains(value);
	}

	private boolean isValidPromoTone(String value) {
		return value != null && Set.of("Gần gũi, giàu trải nghiệm",
				"Năng động, trẻ trung", "Tinh tế, sang trọng",
				"Thực tế, giàu mẹo").contains(value);
	}

	private com.antravel.common.BusinessException findBusinessException(
			Throwable error) {
		Throwable currentError = error;
		while (currentError != null) {
			if (currentError instanceof
					com.antravel.common.BusinessException) {
				return (com.antravel.common.BusinessException) currentError;
			}
			currentError = currentError.getCause();
		}
		return null;
	}

	public void moveArticleImage(int index, int direction) {
		int target = index + direction;
		if (index < 0 || target < 0 || target >= articleImages.size()) {
			return;
		}
		alignImageCaptions();
		String image = articleImages.remove(index);
		articleImages.add(target, image);
		String caption = promoImageCaptions.remove(index);
		promoImageCaptions.add(target, caption);
		uploadedImageUrl = articleImages.isEmpty() ? null
				: articleImages.get(articleImages.size() - 1);
	}

	public void removePromoVideo() {
		promoVideoName = null;
	}

	public void actionTagEventPackage() {
		if (!isOperator() && !isAdmin()) {
			addError("Chỉ Điều hành được gắn gói sự kiện vào Cẩm nang.");
			return;
		}
		if (selectedPackageId == null
				|| availableEventPackages.stream().noneMatch(
						item -> selectedPackageId.equals(
								item.getPackageId()))) {
			addError("Hãy chọn gói sự kiện đang công khai.");
			return;
		}
		Integer articleId = current.getArticleId();
		if (articleId == null) {
			pendingPackageIds.add(selectedPackageId);
			selectedPackageId = null;
			addInfo("Đã chọn gói sự kiện; gói sẽ được gắn khi lưu bài viết.");
			return;
		}
		Integer packageId = selectedPackageId;
		if (runAction(() -> articleService.tagEventPackage(articleId,
				packageId, getCurrentUserId()),
				"Đã gắn gói sự kiện vào Cẩm nang.")) {
			selectedPackageId = null;
			refreshEventPackages();
		}
	}

	public void actionUntagEventPackage(Integer packageId) {
		if (pendingPackageIds.remove(packageId)) {
			return;
		}
		Integer articleId = current.getArticleId();
		if (articleId == null || packageId == null) return;
		if (runAction(() -> articleService.untagEventPackage(articleId,
				packageId, getCurrentUserId()),
				"Đã gỡ gói sự kiện khỏi Cẩm nang.")) {
			refreshEventPackages();
		}
	}

	private void refreshEventPackages() {
		// [LIÊN KẾT CHỨC NĂNG - LOAN] Chi tiết/duyệt dùng selected;
		// editor dùng current. Ưu tiên bài đang mở để không truy vấn nhầm ID.
		Integer articleId = selected == null ? null : selected.getArticleId();
		if (articleId == null && current != null) {
			articleId = current.getArticleId();
		}
		linkedEventPackages = articleId == null
				? new ArrayList<>()
				: articleService.findEventPackageTags(articleId);
	}

	public List<EventPackage> getLinkedEventPackages() {
		List<EventPackage> result = new ArrayList<>(linkedEventPackages);
		for (Integer packageId : pendingPackageIds) {
			boolean alreadyLinked = result.stream().anyMatch(
					item -> packageId.equals(item.getPackageId()));
			if (!alreadyLinked) {
				for (EventPackage item : availableEventPackages) {
					if (packageId.equals(item.getPackageId())) {
						result.add(item);
						break;
					}
				}
			}
		}
		return result;
	}

	public void handleImageUpload(FileUploadEvent event) {
		handleImageUpload(event == null ? null : event.getFile());
	}

	public void handleImageUpload(UploadedFile file) {
		if (file == null) {
			addError("Vui lòng chọn hình ảnh.");
			return;
		}
		if (!isOperator() && !isAdmin()) {
			addError("Chỉ Điều hành hoặc Admin mới được tải ảnh Cẩm nang.");
			return;
		}
		if (articleImages.size() >= 12) {
			addError("Bài Cẩm nang chỉ được dùng tối đa 12 ảnh.");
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
			if (!articleImages.contains(imageUrl)) {
				articleImages.add(imageUrl);
				promoImageCaptions.add("");
			}
			addInfo("Đã tải ảnh lên.");
		} catch (Exception e) {
			addError("Không thể lưu hình ảnh.");
		}
	}

	public void removeArticleImage(String imageUrl) {
		int index = articleImages.indexOf(imageUrl);
		if (index >= 0) {
			alignImageCaptions();
			articleImages.remove(index);
			promoImageCaptions.remove(index);
		}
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
		refreshEventPackages();
	}

	public void openForReview(Article article) {
		if (article == null) return;
		if (runAction(() -> selected = articleService.findForReview(
				article.getArticleId(), getCurrentUserId()), null)) {
			prepareDetailPresentation(selected);
			refreshTags();
			refreshEventTags();
			refreshEventPackages();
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
			refreshEventPackages();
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
		reviewTags = articleId == null || !isAdmin()
				? new ArrayList<>()
				: articleService.findAllTagsForReview(articleId,
						getCurrentUserId());
		reviewEventPackages = articleId == null || !isAdmin()
				? new ArrayList<>()
				: articleService.findEventPackageTagsForReview(articleId,
						getCurrentUserId());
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
		linkedEventPackages = new ArrayList<>();
		pendingTourIds.clear();
		pendingEventIds.clear();
		pendingPackageIds.clear();
		reviewReason = null;
		selectedTourId = null;
		selectedEventId = null;
		selectedPackageId = null;
	}

	private void prepareDetailPresentation(Article article) {
		if (article == null) {
			detailText = "";
			detailImages = new ArrayList<>();
			detailImageCaptions = new ArrayList<>();
			return;
		}
		detailText = ArticleContentPresenter.withoutEmbeddedMedia(
				article.getContent());
		detailImages = ArticleContentPresenter.imageUrls(article.getContent());
		detailImageCaptions = ArticleContentPresenter.imageCaptions(
				article.getContent());
		while (detailImageCaptions.size() < detailImages.size()) {
			detailImageCaptions.add("");
		}
	}

	private String composeContentWithMedia(String plainContent,
			List<String> images, List<String> captions, String videoName) {
		StringBuilder result = new StringBuilder(
				plainContent == null ? "" : plainContent.trim());
		for (int i = 0; i < images.size(); i++) {
			String url = images.get(i);
			if (url == null || url.isBlank()) continue;
			String caption = captions != null && i < captions.size()
					? captions.get(i) : "";
			String escapedCaption = htmlAttribute(caption);
			if (result.length() > 0) result.append("\n");
			result.append("<p><img src=\"").append(htmlAttribute(url))
					.append("\" alt=\"").append(escapedCaption)
					.append("\" data-guide-caption=\"")
					.append(escapedCaption).append("\" /></p>");
		}
		if (videoName != null && !videoName.isBlank()) {
			if (result.length() > 0) result.append("\n");
			result.append("[TRAVELVIE_VIDEO:")
					.append(videoName).append("]");
		}
		return result.toString();
	}

	private String htmlAttribute(String value) {
		return value == null ? "" : value.replace("&", "&amp;")
				.replace("\"", "&quot;").replace("'", "&#39;")
				.replace("<", "&lt;").replace(">", "&gt;");
	}

	private void alignImageCaptions() {
		while (promoImageCaptions.size() < articleImages.size()) {
			promoImageCaptions.add("");
		}
		while (promoImageCaptions.size() > articleImages.size()) {
			promoImageCaptions.remove(promoImageCaptions.size() - 1);
		}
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

	public String articleVideoUrl(Article article) {
		String fileName = article == null ? null
				: ArticleContentPresenter.videoFileName(article.getContent());
		return fileName == null ? null
				: FacesContext.getCurrentInstance()
						.getExternalContext().getRequestContextPath()
						+ "/article-video?file=" + fileName;
	}

	public String getPromoVideoUrl() {
		return promoVideoName == null || !promoVideoName.matches(
				"[0-9a-fA-F-]{36}\\.webm") ? null
				: FacesContext.getCurrentInstance()
						.getExternalContext().getRequestContextPath()
						+ "/article-video?file=" + promoVideoName;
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
		return IConstants.ROLE_OPERATOR.equals(getCurrentRole())
				|| IConstants.ROLE_GUIDE.equals(getCurrentRole());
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

	public List<EventPackage> getAvailableEventPackages() {
		return availableEventPackages;
	}

	public Integer getSelectedPackageId() {
		return selectedPackageId;
	}

	public void setSelectedPackageId(Integer selectedPackageId) {
		this.selectedPackageId = selectedPackageId;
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
	public List<Tour> getReviewTours() {
		List<Tour> result = new ArrayList<>();
		for (ArticleTour tag : reviewTags) {
			Tour tour = tourInfo(tag.getTourId());
			if (tour != null) result.add(tour);
		}
		return result;
	}
	public List<EventPackage> getReviewEventPackages() {
		return reviewEventPackages;
	}
	public List<String> getArticleImages() { return articleImages; }
	public List<String> getPromoImageCaptions() { return promoImageCaptions; }
	public List<String> getDetailImages() { return detailImages; }
	public List<String> getDetailImageCaptions() { return detailImageCaptions; }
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
	public String getPromoHighlights() { return promoHighlights; }
	public void setPromoHighlights(String promoHighlights) {
		this.promoHighlights = promoHighlights;
	}
	public String getPromoVideoName() { return promoVideoName; }
	public void setPromoVideoName(String promoVideoName) {
		this.promoVideoName = promoVideoName;
	}
	public String getPromoAudience() { return promoAudience; }
	public void setPromoAudience(String promoAudience) {
		this.promoAudience = promoAudience;
	}
	public String getPromoTone() { return promoTone; }
	public void setPromoTone(String promoTone) {
		this.promoTone = promoTone;
	}
	// [LIÊN KẾT CHỨC NĂNG - LOAN] Chỉ dùng kiểm tra cấu hình AI tạo bài bằng chữ.
	public boolean isGuideTextAiConfigured() {
		return guideTextDraftService != null
				&& guideTextDraftService.isConfigured();
	}
}
