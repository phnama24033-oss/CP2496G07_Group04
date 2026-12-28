package com.antravel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;

@Entity
@Table(name = "ArticleEvent")
@IdClass(ArticleEventPK.class)
public class ArticleEvent implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "articleId")
	private Integer articleId;

	@Id
	@Column(name = "eventId")
	private Integer eventId;

	public ArticleEvent() {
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
}
