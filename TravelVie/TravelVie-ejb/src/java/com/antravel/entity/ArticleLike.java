package com.antravel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;

/** Mot luot tha tim: moi nguoi mot lan. */
@Entity
@Table(name = "ArticleLike")
@IdClass(ArticleLikePK.class)
public class ArticleLike implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "articleId")
	private Integer articleId;

	@Id
	@Column(name = "userId")
	private Integer userId;

	@Column(name = "createdAt")
	private LocalDateTime createdAt = LocalDateTime.now();

	public ArticleLike() {
	}

	public ArticleLike(Integer articleId, Integer userId) {
		this.articleId = articleId;
		this.userId = userId;
	}

	public Integer getArticleId() {
		return articleId;
	}

	public Integer getUserId() {
		return userId;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
