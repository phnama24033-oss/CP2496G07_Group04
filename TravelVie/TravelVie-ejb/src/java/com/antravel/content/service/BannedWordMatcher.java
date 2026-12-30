package com.antravel.content.service;

import java.text.Normalizer;
import java.util.Locale;

final class BannedWordMatcher {

	private BannedWordMatcher() {
	}

	/**
	 * Từ cấm không dấu khớp cả văn bản có dấu. Từ cấm có dấu chỉ khớp đúng
	 * dấu, để "đĩ" không chặn nhầm "đi".
	 */
	static boolean matchesNormalizedText(String normalizedText,
			String bannedWord) {
		if (normalizedText == null || bannedWord == null) {
			return false;
		}
		String word = normalize(bannedWord);
		String text = normalizedText;
		if (word.equals(stripMarks(word))) {
			text = stripMarks(text);
		}
		return !word.isEmpty()
				&& (" " + text + " ").contains(" " + word + " ");
	}

	/** Chữ thường, giữ dấu tiếng Việt, ký tự khác thành khoảng trắng. */
	static String normalize(String text) {
		if (text == null) {
			return "";
		}
		return Normalizer.normalize(text.toLowerCase(Locale.ROOT),
				Normalizer.Form.NFC)
				.replaceAll("[^\\p{L}\\p{M}\\p{N}]+", " ")
				.trim();
	}

	private static String stripMarks(String text) {
		return Normalizer.normalize(text, Normalizer.Form.NFD)
				.replaceAll("\\p{M}+", "")
				.replace('đ', 'd');
	}
}
