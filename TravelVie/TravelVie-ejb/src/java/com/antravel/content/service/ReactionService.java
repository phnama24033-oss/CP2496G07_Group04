package com.antravel.content.service;

import jakarta.ejb.Local;
import java.util.List;

/**
 * Tha tim bai viet. Khong co bang rieng: moi luot tim la mot dong trong
 * ArticleComment co noi dung HEART va khong cham sao. Nguoi dung khong go
 * duoc dong nay vi binh luan that phai tu 3 ky tu.
 */
@Local
public interface ReactionService {

	String HEART = "#";

	long countLikes(Integer articleId);

	long countComments(Integer articleId);

	/** @return ma cac bai nguoi dung da tha tim */
	List<Integer> findLiked(Integer userId);

	/** Da tim thi bo tim, chua thi them. */
	void toggleLike(Integer articleId, Integer userId);
}
