//--------------------------- MAIN ---------------------------//
//  Filename	:	AiParser.java
//  Purpose		:	Chuẩn hóa trả lời của AI thành AiResult và lưu/đọc dạng JSON
//  Create date	:	16/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	16/12/2026
//  Content		:	Tích hợp AI Gemini hỗ trợ tổ chức sự kiện
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.common.BusinessException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Đọc câu trả lời JSON của AI, kiểm tra và chuẩn hóa (giới hạn độ dài, số
 * tiền, mức ưu tiên, đổi số phút lệch thành thời điểm cụ thể). Kết quả
 * chuẩn hóa được lưu trong AiSuggestion.response.
 * @author Project Team
 */
public final class AiParser {

	private static final int MAX_ITEMS = 30;
	private static final int MAX_TITLE = 190;
	private static final int MAX_DETAIL = 3000;
	private static final int MAX_SUMMARY = 6000;
	private static final int MAX_NOTES = 10;
	private static final long MAX_BEFORE_MIN = 10080;
	private static final long AFTER_END_MIN = 180;
	private static final long MIN_DURATION = 10;
	private static final long MAX_DURATION = 480;
	private static final long DEFAULT_DURATION = 60;
	private static final BigDecimal MAX_AMOUNT =
			new BigDecimal("1000000000000");

	private AiParser() {
		// Lớp tiện ích
	}


	// Methods ---------------------------------------------------

	/**
	 * Chuẩn hóa câu trả lời của model.
	 * @author Project Team
	 * @param text Nội dung model trả về
	 * @param feature Tác vụ AI
	 * @param startAt Giờ bắt đầu sự kiện (làm gốc cho số phút lệch)
	 * @param endAt Giờ kết thúc sự kiện
	 * @return AiResult đã chuẩn hóa
	 * @throws BusinessException khi không đọc được hoặc kết quả rỗng
	 */
	public static AiResult normalize(String text, AiFeature feature,
			LocalDateTime startAt, LocalDateTime endAt) {
		AiResult result = new AiResult();
		Map<String, Object> root = null;
		List<Object> rawList = null;
		List<Object> noteRawList = null;

		try {
			root = AiJson.asMap(AiJson.parse(extractJson(text)));
		} catch (IllegalArgumentException e) {
			throw new BusinessException("AI trả lời sai định dạng, hãy thử "
					+ "lại.");
		}
		result.setFeatureCode(feature.getCode());
		result.setSummary(limit(AiJson.text(root, "summary"), MAX_SUMMARY));
		rawList = AiJson.asList(root.get("items"));
		for (Object raw : rawList) {
			AiItem item = readItem(AiJson.asMap(raw), feature, startAt,
					endAt);

			if (item != null && result.getItemList().size() < MAX_ITEMS) {
				result.getItemList().add(item);
			}
		}
		if (feature.isTaskProducer()) {
			result.getItemList().sort(Comparator.comparing(
					AiItem::getStartAt));
		}
		noteRawList = AiJson.asList(root.get("notes"));
		for (Object note : noteRawList) {
			String noteText = limit(String.valueOf(note).trim(), 500);

			if (!noteText.isEmpty() && !"null".equals(noteText)
					&& result.getNoteList().size() < MAX_NOTES) {
				result.getNoteList().add(noteText);
			}
		}
		if (feature == AiFeature.SUMMARY) {
			check(!result.getSummary().isEmpty(), "AI chưa soạn được nội "
					+ "dung, hãy thử lại.");
		} else {
			check(!result.getItemList().isEmpty(), "AI không trả về dòng "
					+ "nào, hãy thử lại hoặc bổ sung ghi chú cho rõ hơn.");
		}
		return result;
	}

	/**
	 * Ghi AiResult ra JSON để lưu.
	 * @author Project Team
	 * @param result Kết quả đã chuẩn hóa
	 * @return Chuỗi JSON
	 */
	public static String toJson(AiResult result) {
		Map<String, Object> root = new LinkedHashMap<String, Object>();
		List<Object> itemList = new ArrayList<Object>();

		root.put("feature", result.getFeatureCode());
		root.put("summary", result.getSummary());
		for (AiItem item : result.getItemList()) {
			Map<String, Object> map = new LinkedHashMap<String, Object>();

			map.put("title", item.getTitle());
			map.put("detail", item.getDetail());
			map.put("group", item.getGroupName());
			map.put("partner", item.getPartnerName());
			map.put("priority", item.getPriority());
			map.put("amount", item.getAmount() == null ? null
					: item.getAmount().toPlainString());
			map.put("startAt", item.getStartAt() == null ? null
					: item.getStartAt().toString());
			map.put("endAt", item.getEndAt() == null ? null
					: item.getEndAt().toString());
			itemList.add(map);
		}
		root.put("items", itemList);
		root.put("notes", result.getNoteList());
		return AiJson.write(root);
	}

	/**
	 * Đọc lại AiResult đã lưu.
	 * @author Project Team
	 * @param json Chuỗi JSON lưu trong AiSuggestion.response
	 * @return AiResult, rỗng nếu dữ liệu hỏng
	 */
	public static AiResult fromJson(String json) {
		AiResult result = new AiResult();
		Map<String, Object> root = null;

		try {
			root = AiJson.asMap(AiJson.parse(json));
		} catch (IllegalArgumentException e) {
			result.setSummary(json == null ? "" : limit(json, MAX_SUMMARY));
			return result;
		}
		result.setFeatureCode(AiJson.text(root, "feature"));
		result.setSummary(AiJson.text(root, "summary"));
		for (Object raw : AiJson.asList(root.get("items"))) {
			Map<String, Object> map = AiJson.asMap(raw);
			AiItem item = new AiItem();

			item.setTitle(AiJson.text(map, "title"));
			item.setDetail(AiJson.text(map, "detail"));
			item.setGroupName(AiJson.text(map, "group"));
			item.setPartnerName(AiJson.text(map, "partner"));
			item.setPriority((int) AiJson.number(map, "priority", 3));
			item.setAmount(readAmount(map.get("amount")));
			item.setStartAt(readTime(AiJson.text(map, "startAt")));
			item.setEndAt(readTime(AiJson.text(map, "endAt")));
			result.getItemList().add(item);
		}
		for (Object note : AiJson.asList(root.get("notes"))) {
			result.getNoteList().add(String.valueOf(note));
		}
		return result;
	}


	// Private methods -------------------------------------------

	/** Bỏ rào ``` và chữ thừa quanh JSON nếu model lỡ thêm vào */
	private static String extractJson(String text) {
		String value = text == null ? "" : text.trim();
		int begin = value.indexOf('{');
		int end = value.lastIndexOf('}');

		if (begin >= 0 && end > begin) {
			return value.substring(begin, end + 1);
		}
		return value;
	}

	private static AiItem readItem(Map<String, Object> map,
			AiFeature feature, LocalDateTime startAt, LocalDateTime endAt) {
		AiItem item = new AiItem();
		long eventMin = java.time.Duration.between(startAt, endAt)
				.toMinutes();
		long offset = 0;
		long duration = 0;
		int detailMax = feature == AiFeature.NOTICE ? MAX_DETAIL : 1500;

		item.setTitle(limit(AiJson.text(map, "title"), MAX_TITLE));
		if (item.getTitle().isEmpty()) {
			return null;
		}
		item.setDetail(limit(AiJson.text(map, "detail"), detailMax));
		item.setGroupName(limit(AiJson.text(map, "group"), 60));
		item.setPartnerName(limit(AiJson.text(map, "partner"), 200));
		item.setPriority((int) Math.max(1,
				Math.min(5, AiJson.number(map, "priority", 3))));
		item.setAmount(readAmount(map.get("amount")));
		if (feature.isTaskProducer()) {
			offset = Math.max(-MAX_BEFORE_MIN, Math.min(eventMin
					+ AFTER_END_MIN, AiJson.number(map, "startOffsetMin",
							feature == AiFeature.CHECKLIST ? -1440 : 0)));
			duration = Math.max(MIN_DURATION, Math.min(MAX_DURATION,
					AiJson.number(map, "durationMin", DEFAULT_DURATION)));
			item.setStartAt(startAt.plusMinutes(offset));
			item.setEndAt(item.getStartAt().plusMinutes(duration));
		}
		return item;
	}

	private static BigDecimal readAmount(Object value) {
		BigDecimal amount = null;

		if (value instanceof BigDecimal) {
			amount = (BigDecimal) value;
		} else if (value instanceof String && !((String) value).isBlank()) {
			try {
				amount = new BigDecimal(((String) value).trim());
			} catch (NumberFormatException e) {
				return null;
			}
		}
		if (amount == null || amount.signum() < 0
				|| amount.compareTo(MAX_AMOUNT) > 0) {
			return null;
		}
		return amount.setScale(0, java.math.RoundingMode.HALF_UP);
	}

	private static LocalDateTime readTime(String text) {
		if (text.isEmpty()) {
			return null;
		}
		try {
			return LocalDateTime.parse(text);
		} catch (java.time.format.DateTimeParseException e) {
			return null;
		}
	}

	private static String limit(String value, int max) {
		return value.length() > max ? value.substring(0, max) : value;
	}

	private static void check(boolean valid, String message) {
		if (!valid) {
			throw new BusinessException(message);
		}
	}
}
