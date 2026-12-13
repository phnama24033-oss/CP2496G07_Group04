//--------------------------- MAIN ---------------------------//
//  Filename	:	ArticleServiceImpl.java
//  Purpose		:	Cai dat ArticleService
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

import com.antravel.common.AbstractService;
import com.antravel.entity.Article;
import com.antravel.entity.ArticleTour;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt ArticleService. Người phụ trách module content viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class ArticleServiceImpl extends AbstractService
		implements ArticleService {

	// Methods ---------------------------------------------------

	@Override
	public Article saveArticle(Article article) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void submitArticle(Integer articleId, Integer authorId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void reviewArticle(Integer articleId, Integer adminId,
			boolean approved, String reason) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Article> findPublished() {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Article> findPending() {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Article> findArticlesOf(Integer authorId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public Article readArticle(Integer articleId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void tagTour(Integer articleId, Integer tourId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void untagTour(Integer articleId, Integer tourId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<ArticleTour> findTags(Integer articleId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void countClick(Integer articleId, Integer tourId) {
		// Implementation go here
		throw notImplemented();
	}
}
