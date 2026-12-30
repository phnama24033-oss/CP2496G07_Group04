package com.antravel.content.controller;

import com.antravel.common.BaseController;
import com.antravel.content.service.CommentService;
import com.antravel.entity.ArticleCommentImage;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Named
@ViewScoped
public class CommentImageReviewController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final String APPROVED = "APPROVED";
	private static final String REJECTED = "REJECTED";

	@EJB
	private CommentService commentService;

	private List<ArticleCommentImage> images = new ArrayList<>();

	@PostConstruct
	public void init() {
		load();
	}

	public void load() {
		images = commentService.findImagesForReview(getCurrentUserId());
	}

	public void approve(ArticleCommentImage image) {
		if (image == null || image.getImageId() == null) {
			addError("Không tìm thấy ảnh cần duyệt.");
			return;
		}
		if (runAction(() -> commentService.reviewImage(image.getImageId(),
				getCurrentUserId(), APPROVED), "Đã duyệt ảnh thành viên.")) {
			load();
		}
	}

	public void reject(ArticleCommentImage image) {
		if (image == null || image.getImageId() == null) {
			addError("Không tìm thấy ảnh cần từ chối.");
			return;
		}
		if (runAction(() -> commentService.reviewImage(image.getImageId(),
				getCurrentUserId(), REJECTED),
				"Đã từ chối và ẩn ảnh thành viên.")) {
			load();
		}
	}

	public String imageUrl(ArticleCommentImage image) {
		if (image == null || image.getFileName() == null) {
			return "";
		}
		return FacesContext.getCurrentInstance().getExternalContext()
				.getRequestContextPath() + "/comment-image?file="
				+ image.getFileName();
	}

	public String visibilityLabel(ArticleCommentImage image) {
		if (image == null) {
			return "";
		}
		return "STAFF_ONLY".equals(image.getVisibility())
				? "Ảnh ẩn danh cũ - chỉ nhân viên xem"
				: "Chờ duyệt - chưa công khai";
	}

	public List<ArticleCommentImage> getImages() {
		return images;
	}
}
