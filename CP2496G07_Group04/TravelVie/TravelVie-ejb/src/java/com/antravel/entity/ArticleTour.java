//--------------------------- MAIN ---------------------------//
//  Filename	:	ArticleTour.java
//  Purpose		:	Entity anh xa bang ArticleTour
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;

/**
 * Entity bang ArticleTour. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "ArticleTour")
@IdClass(ArticleTourPK.class)
public class ArticleTour implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@Column(name = "articleId")
	private Integer articleId;

	@Id
	@Column(name = "tourId")
	private Integer tourId;

	@Column(name = "clickCount")
	private Integer clickCount = 0;


	// Constructors -------------------------------------------------

	public ArticleTour() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getArticleId() {
		return articleId;
	}

	public void setArticleId(Integer articleId) {
		this.articleId = articleId;
	}

	public Integer getTourId() {
		return tourId;
	}

	public void setTourId(Integer tourId) {
		this.tourId = tourId;
	}

	public Integer getClickCount() {
		return clickCount;
	}

	public void setClickCount(Integer clickCount) {
		this.clickCount = clickCount;
	}
}
