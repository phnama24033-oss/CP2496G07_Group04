//--------------------------- MAIN ---------------------------//
//  Filename	:	FaqServiceImpl.java
//  Purpose		:	Cai dat FaqService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	24/12/2026
//  Content		:	Cài đặt matchQuestion cho chat tự động
//  ChangedSign	:	@guestchat
package com.antravel.content.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.Faq;
import jakarta.ejb.Stateless;
import java.text.Normalizer;
import java.util.List;

/**
 * Cài đặt FaqService. Người phụ trách module content viết code trong file này.
 * @author Project Team
 */
@Stateless
public class FaqServiceImpl extends AbstractService
		implements FaqService {

	// Methods ---------------------------------------------------

	@Override
	public List<Faq> findFaqs(boolean activeOnly) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public Faq saveFaq(Faq faq) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void changeActive(Integer faqId, boolean active) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public Faq matchQuestion(String text) {
		// @guestchat: chọn FAQ có tổng độ dài từ khóa khớp lớn nhất
		String question = normalize(text);
		Faq best = null;
		int bestScore = 0;
		for (Faq faq : em.createQuery("SELECT f FROM Faq f"
				+ " WHERE f.isActive = TRUE ORDER BY f.faqId", Faq.class)
				.getResultList()) {
			int score = 0;
			for (String word : faq.getKeywords().split("[,;]")) {
				String key = normalize(word);
				if (!key.isBlank() && question.contains(key)) {
					score += key.length();
				}
			}
			if (score > bestScore) {
				best = faq;
				bestScore = score;
			}
		}
		return best;
	}

	/** Bỏ dấu, chữ thường, thêm khoảng trắng hai đầu để khớp nguyên từ */
	private String normalize(String value) {
		String plain = Normalizer.normalize(
				value == null ? "" : value.toLowerCase(), Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "").replace('đ', 'd')
				.replaceAll("[^a-z0-9]+", " ").trim();
		return " " + plain + " ";
	}
}
