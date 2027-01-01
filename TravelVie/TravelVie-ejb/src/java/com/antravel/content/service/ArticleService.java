//--------------------------- MAIN ---------------------------//
//  Filename	:	ArticleService.java
//  Purpose		:	Bài viết cẩm nang
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.content.service;

import com.antravel.entity.Article;
import com.antravel.entity.ArticleEvent;
import com.antravel.entity.ArticleTour;
import com.antravel.entity.EventPackage;
import com.antravel.entity.Tour;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Bài viết cẩm nang. Module: content. Được gọi bởi: Controller của Phấn.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface ArticleService {

	/**
	 * Người tạo tour soạn hoặc sửa bài
	 * @author Project Team
	 * @param article Bài viết
	 * @return Article tương ứng
	 */
	Article saveArticle(Article article);

	/**
	 * Gửi duyệt
	 * @author Project Team
	 * @param articleId Mã bài viết
	 * @param authorId Mã tác giả
	 */
	void submitArticle(Integer articleId, Integer authorId);

	/**
	 * Duyệt hoặc từ chối kèm lý do
	 * @author Project Team
	 * @param articleId Mã bài viết
	 * @param adminId Mã quản trị viên
	 * @param approved true nếu đồng ý
	 * @param reason Lý do
	 */
	Article reviewArticle(Integer articleId, Integer adminId, boolean approved,
			String reason);

	Article findForReview(Integer articleId, Integer adminId);

	void deleteArticle(Integer articleId, Integer adminId);

	Article saveArticle(Article article, Integer editorId);

	List<Article> findAllForAdmin();

	/**
	 * Bài đã đăng cho khách đọc
	 * @author Project Team
	 * @return Danh sách Article
	 */
	List<Article> findPublished();

	/**
	 * Bài chờ duyệt
	 * @author Project Team
	 * @return Danh sách Article
	 */
	List<Article> findPending();

	/**
	 * Bài của một tác giả
	 * @author Project Team
	 * @param authorId Mã tác giả
	 * @return Danh sách Article
	 */
	List<Article> findArticlesOf(Integer authorId);

	/**
	 * Mở bài và tăng lượt xem
	 * @author Project Team
	 * @param articleId Mã bài viết
	 * @return Article tương ứng
	 */
	Article readArticle(Integer articleId);

	/**
	 * Gắn tour vào bài
	 * @author Project Team
	 * @param articleId Mã bài viết
	 * @param tourId Mã tour
	 */
	void tagTour(Integer articleId, Integer tourId);

	/**
	 * Gỡ tour khỏi bài
	 * @author Project Team
	 * @param articleId Mã bài viết
	 * @param tourId Mã tour
	 */
	void untagTour(Integer articleId, Integer tourId);

	/**
	 * Tour được gắn trong bài
	 * @author Project Team
	 * @param articleId Mã bài viết
	 * @return Danh sách ArticleTour
	 */
	List<ArticleTour> findTags(Integer articleId);

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Admin dùng danh sách đầy đủ để duyệt liên kết, kể cả tour hiện không còn mở bán.
	List<ArticleTour> findAllTagsForReview(Integer articleId,
			Integer adminId);

	List<Tour> findBookableToursForArticles();

	void tagEvent(Integer articleId, Integer eventId, Integer actorId);

	void untagEvent(Integer articleId, Integer eventId);

	List<ArticleEvent> findEventTags(Integer articleId);

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Gói đã công khai được tái sử dụng từ ArticlePackage.
	List<EventPackage> findPublishedEventPackages();

	List<EventPackage> findEventPackageTags(Integer articleId);

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Chỉ Admin dùng khi rà soát các gói gắn với bài.
	List<EventPackage> findEventPackageTagsForReview(Integer articleId,
			Integer adminId);

	void tagEventPackage(Integer articleId, Integer packageId,
			Integer actorId);

	void untagEventPackage(Integer articleId, Integer packageId,
			Integer actorId);

	/**
	 * Ghi một lượt bấm Đặt ngay từ bài
	 * @author Project Team
	 * @param articleId Mã bài viết
	 * @param tourId Mã tour
	 */
	void countClick(Integer articleId, Integer tourId);
}
