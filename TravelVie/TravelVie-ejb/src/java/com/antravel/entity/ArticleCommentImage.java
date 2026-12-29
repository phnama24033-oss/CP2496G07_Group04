package com.antravel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "ArticleCommentImage")
public class ArticleCommentImage implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "imageId")
	private Integer imageId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "commentId", nullable = false)
	private ArticleComment comment;

	@Column(name = "fileName", nullable = false, unique = true, length = 80)
	private String fileName;

	@Column(name = "visibility", nullable = false, length = 20)
	private String visibility;

	@Column(name = "createdAt", nullable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	@Column(name = "reviewedByUserId")
	private Integer reviewedByUserId;

	@Column(name = "reviewedAt")
	private LocalDateTime reviewedAt;

	public Integer getImageId() {
		return imageId;
	}

	public void setImageId(Integer imageId) {
		this.imageId = imageId;
	}

	public ArticleComment getComment() {
		return comment;
	}

	public void setComment(ArticleComment comment) {
		this.comment = comment;
	}

	public String getFileName() {
		return fileName;
	}

	public void setFileName(String fileName) {
		this.fileName = fileName;
	}

	public String getVisibility() {
		return visibility;
	}

	public void setVisibility(String visibility) {
		this.visibility = visibility;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public Integer getReviewedByUserId() {
		return reviewedByUserId;
	}

	public void setReviewedByUserId(Integer reviewedByUserId) {
		this.reviewedByUserId = reviewedByUserId;
	}

	public LocalDateTime getReviewedAt() {
		return reviewedAt;
	}

	public void setReviewedAt(LocalDateTime reviewedAt) {
		this.reviewedAt = reviewedAt;
	}
}
