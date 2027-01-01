package com.antravel.content.service;

import com.antravel.entity.Article;
import jakarta.ejb.Local;
import java.util.List;

// [LIÊN KẾT CHỨC NĂNG - LOAN]
// API lưu bài cộng đồng nhận thêm danh sách gói sự kiện.

@Local
public interface CommunityPostService {

	List<Article> findPublished();

	List<Article> findForManagement(Integer actorId);

	Article findPublishedById(Integer postId);

	Article readPublishedPost(Integer postId);

	Article savePost(Integer authorId, Integer postId, String content,
			List<Integer> tourIds);

	Article savePost(Integer authorId, Integer postId, String content,
			List<Integer> tourIds, List<Integer> packageIds);

	void setHidden(Integer postId, Integer actorId, boolean hidden);
}
