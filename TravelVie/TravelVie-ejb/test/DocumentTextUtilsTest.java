package com.antravel.document.service;

import java.math.BigDecimal;

public final class DocumentTextUtilsTest {

	private DocumentTextUtilsTest() {
	}

	public static void main(String[] args) {
		assertText(0, "Không đồng");
		assertText(1, "Một đồng");
		assertText(15, "Mười lăm đồng");
		assertText(21, "Hai mươi mốt đồng");
		assertText(105, "Một trăm lẻ năm đồng");
		assertText(1_000_000, "Một triệu đồng");
		assertText(1_234_567_890L,
				"Một tỷ hai trăm ba mươi tư triệu năm trăm sáu mươi bảy nghìn tám trăm chín mươi đồng");

		assertEqual("&lt;script&gt;&amp;&quot;x&quot;",
				DocumentTextUtils.escapeHtml("<script>&\"x\""));
		System.out.println("DocumentTextUtilsTest PASS");
	}

	private static void assertText(long value, String expected) {
		String actual = DocumentTextUtils.numberToVietnameseText(
				BigDecimal.valueOf(value));
		assertEqual(expected, actual);
	}

	private static void assertEqual(String expected, String actual) {
		if (!expected.equals(actual)) {
			throw new AssertionError(
					"Kỳ vọng: [" + expected + "], thực tế: [" + actual + "]");
		}
	}
}
