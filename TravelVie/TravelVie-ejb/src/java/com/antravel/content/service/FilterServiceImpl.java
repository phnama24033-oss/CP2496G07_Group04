//--------------------------- MAIN ---------------------------//
//  Filename	:	FilterServiceImpl.java
//  Purpose		:	Cai dat FilterService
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
import com.antravel.entity.BannedWord;
import java.util.Locale;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt FilterService. Người phụ trách module content viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class FilterServiceImpl extends AbstractService
		implements FilterService {

	// Methods ---------------------------------------------------

	@Override
	public List<BannedWord> findWords() {
		return em.createQuery("SELECT w FROM BannedWord w ORDER BY w.word",
				BannedWord.class).getResultList();
	}

	@Override
	public BannedWord addWord(String word) {
		check(word != null && !word.trim().isEmpty(),
				"Hãy nhập từ khóa cấm.");
		String normalized = word.trim().toLowerCase(Locale.ROOT);
		check(em.find(BannedWord.class, normalized) == null,
				"Từ khóa cấm đã tồn tại.");
		BannedWord banned = new BannedWord();
		banned.setWord(normalized);
		em.persist(banned);
		em.flush();
		return banned;
	}

	@Override
	public void removeWord(String word) {
		check(word != null && !word.trim().isEmpty(),
				"Từ khóa cấm không hợp lệ.");
		BannedWord banned = em.find(BannedWord.class,
				word.trim().toLowerCase(Locale.ROOT));
		if (banned != null) {
			em.remove(banned);
			em.flush();
		}
	}

	@Override
	public boolean containsBanned(String text) {
		if (text == null || text.isBlank()) {
			return false;
		}
		String normalizedText = text.toLowerCase(Locale.ROOT);
		for (BannedWord word : findWords()) {
			if (word.getWord() != null
					&& normalizedText.contains(
							word.getWord().toLowerCase(Locale.ROOT))) {
				return true;
			}
		}
		return false;
	}
}
