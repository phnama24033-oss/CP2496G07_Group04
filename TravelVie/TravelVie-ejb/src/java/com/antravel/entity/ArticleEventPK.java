package com.antravel.entity;

import java.io.Serializable;
import java.util.Objects;

public class ArticleEventPK implements Serializable {

	private static final long serialVersionUID = 1L;

	private Integer articleId;
	private Integer eventId;

	public ArticleEventPK() {
	}

	public Integer getArticleId() {
		return articleId;
	}

	public void setArticleId(Integer articleId) {
		this.articleId = articleId;
	}

	public Integer getEventId() {
		return eventId;
	}

	public void setEventId(Integer eventId) {
		this.eventId = eventId;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) return true;
		if (!(other instanceof ArticleEventPK)) return false;
		ArticleEventPK that = (ArticleEventPK) other;
		return Objects.equals(articleId, that.articleId)
				&& Objects.equals(eventId, that.eventId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(articleId, eventId);
	}
}
