package com.antravel.content.util;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ArticleContentPresenter {

	private static final Pattern IMG_TAG_PATTERN = Pattern.compile(
			"(?is)<p>\\s*<img[^>]*src=[\"']([^\"']+)[\"'][^>]*>\\s*</p>|<img[^>]*src=[\"']([^\"']+)[\"'][^>]*>");

	private ArticleContentPresenter() {
	}

	public static List<String> imageUrls(String rawContent) {
		Set<String> unique = new LinkedHashSet<>();
		if (rawContent == null || rawContent.isEmpty()) {
			return new ArrayList<>();
		}
		Matcher matcher = IMG_TAG_PATTERN.matcher(rawContent);
		while (matcher.find()) {
			String src = matcher.group(1) != null
					? matcher.group(1) : matcher.group(2);
			if (src != null && !src.isBlank()) {
				unique.add(src.trim());
			}
		}
		return new ArrayList<>(unique);
	}

	public static String withoutImages(String rawContent) {
		if (rawContent == null || rawContent.isEmpty()) {
			return "";
		}
		Matcher matcher = IMG_TAG_PATTERN.matcher(rawContent);
		StringBuffer result = new StringBuffer();
		while (matcher.find()) {
			matcher.appendReplacement(result, "");
		}
		matcher.appendTail(result);
		return result.toString().replaceAll("(?m)^[ \\t]*\\r?\\n", "").trim();
	}

	public static String cover(String rawContent) {
		List<String> images = imageUrls(rawContent);
		return images.isEmpty() ? null : images.get(0);
	}

	public static String excerpt(String rawContent) {
		String text = withoutImages(rawContent)
				.replaceAll("(?is)<[^>]+>", " ")
				.replaceAll("&nbsp;", " ")
				.replaceAll("\\s+", " ")
				.trim();
		return text.length() <= 150 ? text
				: text.substring(0, 147).trim() + "...";
	}
}
