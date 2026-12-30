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
package com.antravel.content.service;

import java.text.Normalizer;
import com.antravel.common.AbstractService;
import com.antravel.entity.Faq;
import jakarta.ejb.Stateless;
import java.util.Locale;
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
		String jpql = activeOnly
				? "SELECT f FROM Faq f WHERE f.isActive = TRUE ORDER BY f.faqId"
				: "SELECT f FROM Faq f ORDER BY f.faqId";
		return em.createQuery(jpql, Faq.class).getResultList();
	}

	@Override
	public Faq saveFaq(Faq faq) {
		check(faq != null, "Không có dữ liệu FAQ.");
		check(faq.getQuestion() != null
				&& !faq.getQuestion().trim().isEmpty(),
				"Hãy nhập câu hỏi.");
		check(faq.getAnswer() != null
				&& !faq.getAnswer().trim().isEmpty(),
				"Hãy nhập câu trả lời.");
		faq.setQuestion(faq.getQuestion().trim());
		faq.setKeywords(faq.getKeywords() == null ? null
				: faq.getKeywords().trim());
		faq.setAnswer(faq.getAnswer().trim());
		if (faq.getIsActive() == null) {
			faq.setIsActive(true);
		}
		Faq saved = em.merge(faq);
		em.flush();
		return saved;
	}

	@Override
	public void changeActive(Integer faqId, boolean active) {
		Faq faq = require(Faq.class, faqId, "Không tìm thấy FAQ.");
		faq.setIsActive(active);
		em.flush();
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
			String keywords = faq.getKeywords();
			if (keywords == null || keywords.trim().isEmpty()) {
				continue;
			}
			int score = 0;
			for (String word : keywords.split("[,;]")) {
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

	@Override
	public void deleteFaq(Integer faqId) {
		Faq faq = require(Faq.class, faqId, "Không tìm thấy FAQ.");
		em.remove(faq);
		em.flush();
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
