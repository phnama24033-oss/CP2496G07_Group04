package com.antravel.content.service;

public final class FilterServiceImplTest {

	private FilterServiceImplTest() {
	}

	public static void main(String[] args) {
		assertMatch("Nội dung có TỪ-CẤM.", "từ cấm", true);
		assertMatch("ĐỒ NẶNG", "do nang", true);
		assertMatch("badminton", "bad", false);
		assertMatch("normal text", "...", false);
		System.out.println("FilterServiceImplTest PASS");
	}

	private static void assertMatch(String text, String bannedWord,
			boolean expected) {
		boolean actual = BannedWordMatcher.matchesNormalizedText(
				BannedWordMatcher.normalize(text), bannedWord);
		if (expected != actual) {
			throw new AssertionError("Expected match=" + expected
					+ " for text [" + text + "] and word [" + bannedWord
					+ "], got " + actual);
		}
	}
}
