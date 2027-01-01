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
	private static final Pattern IMG_ATTRIBUTES_PATTERN = Pattern.compile(
			"(?is)<img\\b([^>]*)>");
	private static final Pattern GUIDE_CAPTION_PATTERN = Pattern.compile(
			"(?is)data-guide-caption=[\"']([^\"']*)[\"']");
	private static final Pattern IMAGE_SRC_ATTRIBUTE_PATTERN = Pattern.compile(
			"(?is)(?<![\\w-])src=[\"']([^\"']+)[\"']");
	private static final Pattern VIDEO_MARKER_PATTERN = Pattern.compile(
			"\\[TRAVELVIE_VIDEO:([0-9a-fA-F-]{36}\\.webm)\\]");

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

	public static List<String> imageCaptions(String rawContent) {
		List<String> captions = new ArrayList<>();
		Set<String> seen = new LinkedHashSet<>();
		if (rawContent == null || rawContent.isEmpty()) {
			return captions;
		}
		Matcher images = IMG_ATTRIBUTES_PATTERN.matcher(rawContent);
		while (images.find()) {
			Matcher src = IMAGE_SRC_ATTRIBUTE_PATTERN.matcher(images.group(1));
			if (!src.find() || !seen.add(src.group(1).trim())) {
				continue;
			}
			Matcher caption = GUIDE_CAPTION_PATTERN.matcher(images.group(1));
			captions.add(caption.find() ? decodeAttribute(caption.group(1)) : "");
		}
		return captions;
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

	public static String withoutEmbeddedMedia(String rawContent) {
		if (rawContent == null || rawContent.isEmpty()) {
			return "";
		}
		return VIDEO_MARKER_PATTERN.matcher(withoutImages(rawContent))
				.replaceAll("").replaceAll("(?m)^[ \\t]*\\r?\\n", "").trim();
	}

	public static String videoFileName(String rawContent) {
		if (rawContent == null || rawContent.isEmpty()) {
			return null;
		}
		Matcher matcher = VIDEO_MARKER_PATTERN.matcher(rawContent);
		return matcher.find() ? matcher.group(1) : null;
	}

	public static String cover(String rawContent) {
		List<String> images = imageUrls(rawContent);
		return images.isEmpty() ? null : images.get(0);
	}

	public static String excerpt(String rawContent) {
		String text = withoutEmbeddedMedia(rawContent)
				.replaceAll("(?is)<[^>]+>", " ")
				.replaceAll("&nbsp;", " ")
				.replaceAll("\\s+", " ")
				.trim();
		return text.length() <= 150 ? text
				: text.substring(0, 147).trim() + "...";
	}

	private static String decodeAttribute(String value) {
		return value.replace("&quot;", "\"")
				.replace("&#39;", "'")
				.replace("&lt;", "<")
				.replace("&gt;", ">")
				.replace("&amp;", "&");
	}
}
