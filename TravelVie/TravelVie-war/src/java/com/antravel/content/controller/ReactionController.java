package com.antravel.content.controller;

import com.antravel.common.BaseController;
import com.antravel.content.service.ReactionService;
import com.antravel.entity.EventPackage;
import com.antravel.event.service.EventPackageRequestService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.util.List;

/** Tha tim bai viet va danh sach goi noi bat. */
@Named
@ViewScoped
public class ReactionController extends BaseController {

	private static final long serialVersionUID = 1L;
	private static final int FEATURED = 3;

	@EJB
	private ReactionService reactionService;

	@EJB
	private EventPackageRequestService packageService;

	public long likes(Integer articleId) {
		return reactionService.countLikes(articleId);
	}

	public long comments(Integer articleId) {
		return reactionService.countComments(articleId);
	}

	public boolean liked(Integer articleId) {
		Integer userId = getCurrentUserId();
		return userId != null
				&& reactionService.findLiked(userId).contains(articleId);
	}

	public void toggle(Integer articleId) {
		runAction(() -> reactionService.toggleLike(articleId,
				getCurrentUserId()), null);
	}

	public Integer articleOfPackage(Integer packageId) {
		return packageService.findArticleId(packageId);
	}

	public Integer packageOfArticle(Integer articleId) {
		return packageService.findPackageId(articleId);
	}

	/** Vai goi moi dang nhat cho trang chu. */
	public List<EventPackage> getFeaturedPackages() {
		List<EventPackage> all = packageService.findPublished();
		return all.subList(0, Math.min(FEATURED, all.size()));
	}
}
