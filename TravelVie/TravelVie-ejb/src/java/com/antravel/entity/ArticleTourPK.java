//--------------------------- MAIN ---------------------------//
//  Filename	:	ArticleTourPK.java
//  Purpose		:	Khoa chinh ghep cua ArticleTour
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

import java.io.Serializable;
import java.util.Objects;

/**
 * Khoa chinh ghep cua ArticleTour.
 * @author Project Team
 */
public class ArticleTourPK implements Serializable {

	private static final long serialVersionUID = 1L;

	private Integer articleId;
	private Integer tourId;

	public ArticleTourPK() {
	}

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

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof ArticleTourPK)) {
			return false;
		}
		ArticleTourPK that = (ArticleTourPK) other;

		return Objects.equals(articleId, that.articleId)
				&& Objects.equals(tourId, that.tourId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(articleId, tourId);
	}
}
