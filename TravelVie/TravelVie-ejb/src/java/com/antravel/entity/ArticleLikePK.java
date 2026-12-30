package com.antravel.entity;

import java.io.Serializable;
import java.util.Objects;

/** Khoa cua bang ArticleLike. */
public class ArticleLikePK implements Serializable {

	private static final long serialVersionUID = 1L;

	private Integer articleId;
	private Integer userId;

	public ArticleLikePK() {
	}

	public ArticleLikePK(Integer articleId, Integer userId) {
		this.articleId = articleId;
		this.userId = userId;
	}

	@Override
	public boolean equals(Object other) {
		if (!(other instanceof ArticleLikePK)) {
			return false;
		}
		ArticleLikePK key = (ArticleLikePK) other;
		return Objects.equals(articleId, key.articleId)
				&& Objects.equals(userId, key.userId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(articleId, userId);
	}
}
