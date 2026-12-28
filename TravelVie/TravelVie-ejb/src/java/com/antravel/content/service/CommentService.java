//--------------------------- MAIN ---------------------------//
//  Filename	:	CommentService.java
//  Purpose		:	Bình luận, chấm sao, hỏi đáp dưới bài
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

import com.antravel.entity.ArticleComment;
import com.antravel.entity.ArticleCommentImage;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Bình luận, chấm sao, hỏi đáp dưới bài. Module: content. Được gọi bởi:
 * Controller của Phấn.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface CommentService {

	/**
	 * Gửi bình luận: lọc từ cấm, tự trả lời theo FAQ
	 * @author Project Team
	 * @param articleId Mã bài viết
	 * @param userId Mã người dùng, null nếu khách chưa đăng nhập
	 * @param parentId Bình luận cha
	 * @param rating Điểm từ 1 đến 5; khách chưa đăng nhập không được chấm sao
	 * @param content Nội dung
	 * @return ArticleComment tương ứng
	 */
	ArticleComment addComment(Integer articleId, Integer userId,
			Integer parentId, Integer rating, String content);

	ArticleComment addComment(Integer articleId, Integer userId,
			Integer parentId, Integer rating, String content,
			List<String> imageNames);

	/**
	 * Bình luận của một bài
	 * @author Project Team
	 * @param articleId Mã bài viết
	 * @param includeHidden true để lấy cả mục đã ẩn
	 * @return Danh sách ArticleComment
	 */
	List<ArticleComment> findComments(Integer articleId, boolean includeHidden);

	/**
	 * Bình luận bị bộ lọc gắn cờ
	 * @author Project Team
	 * @return Danh sách ArticleComment
	 */
	List<ArticleComment> findFlagged();

	/**
	 * Câu hỏi mới chưa có trả lời
	 * @author Project Team
	 * @param authorId Mã tác giả
	 * @return Danh sách ArticleComment
	 */
	List<ArticleComment> findUnanswered(Integer authorId);

	/**
	 * Hiện, ẩn hoặc gắn cờ bình luận
	 * @author Project Team
	 * @param commentId Mã bình luận
	 * @param adminId Mã quản trị viên
	 * @param status Trạng thái
	 */
	void moderate(Integer commentId, Integer adminId, String status);

	/**
	 * Tác giả bài viết trả lời trực tiếp một câu hỏi/bình luận.
	 */
	ArticleComment replyAsAuthor(Integer commentId, Integer authorId,
			String content);

	/** [BỔ SUNG CỦA LOAN] Danh sách toàn bộ bình luận cho trang quản trị. */
	List<ArticleComment> findAllComments();

	/** [BỔ SUNG CỦA LOAN] Admin xóa bình luận. */
	void deleteComment(Integer commentId, Integer adminId);

	List<ArticleCommentImage> findPublicImages(Integer articleId);

	List<ArticleCommentImage> findImagesForReview(Integer viewerId);

	boolean canViewImage(String fileName, Integer viewerId);

	void reviewImage(Integer imageId, Integer reviewerId, String visibility);
}
