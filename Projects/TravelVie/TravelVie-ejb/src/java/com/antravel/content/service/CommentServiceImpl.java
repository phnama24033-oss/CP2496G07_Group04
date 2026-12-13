//--------------------------- MAIN ---------------------------//
//  Filename	:	CommentServiceImpl.java
//  Purpose		:	Cai dat CommentService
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
import com.antravel.entity.ArticleComment;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt CommentService. Người phụ trách module content viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class CommentServiceImpl extends AbstractService
		implements CommentService {

	// Methods ---------------------------------------------------

	@Override
	public ArticleComment addComment(Integer articleId, Integer userId,
			Integer parentId, Integer rating, String content) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<ArticleComment> findComments(Integer articleId,
			boolean includeHidden) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<ArticleComment> findFlagged() {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<ArticleComment> findUnanswered(Integer authorId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void moderate(Integer commentId, Integer adminId, String status) {
		// Implementation go here
		throw notImplemented();
	}
}
