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
	private static final long MIN_DURATION = 15;
	private static final long STEP_MIN = 15;
	private static final long EDIT_RANGE_DAYS = 30;
	private static final long MAX_DURATION = 480;
	private static final long DEFAULT_DURATION = 60;
	private static final int MAX_NAME = 100;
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
		return normalize(text, feature, startAt, endAt,
				new java.util.HashMap<String, Integer>());
	}

	/**
	 * Chuẩn hóa câu trả lời của model, đổi tên người phụ trách AI chọn thành
	 * mã người dùng (tên không có trong danh sách thì bỏ trống).
	 * @author Project Team
	 * @param text Nội dung model trả về
	 * @param feature Tác vụ AI
	 * @param startAt Giờ bắt đầu sự kiện (làm gốc cho số phút lệch)
	 * @param endAt Giờ kết thúc sự kiện
	 * @param assigneeMap Mã người dùng theo tên viết thường
	 * @return AiResult đã chuẩn hóa
	 * @throws BusinessException khi không đọc được hoặc kết quả rỗng
	 */
	public static AiResult normalize(String text, AiFeature feature,
			LocalDateTime startAt, LocalDateTime endAt,
			Map<String, Integer> assigneeMap) {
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
					endAt, assigneeMap);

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
	 * Kiểm tra và chuẩn hóa bản người dùng đã sửa trước khi chấp nhận: bỏ
	 * dòng không có tên, cắt độ dài, kiểm tra số tiền và giờ. Báo lỗi rõ
	 * dòng nào sai để người dùng sửa tiếp.
	 * @author Project Team
	 * @param edited Bản người dùng đã sửa
	 * @param feature Tác vụ AI của đề xuất (null nếu yêu cầu tự do)
	 * @param startAt Giờ bắt đầu sự kiện (null nếu không gắn sự kiện)
	 * @param endAt Giờ kết thúc sự kiện (null nếu không gắn sự kiện)
	 * @return AiResult đã chuẩn hóa
	 * @throws BusinessException khi có dòng không hợp lệ hoặc không còn dòng
	 */
	public static AiResult sanitize(AiResult edited, AiFeature feature,
			LocalDateTime startAt, LocalDateTime endAt) {
		AiResult result = new AiResult();
		boolean taskProducer = feature != null && feature.isTaskProducer();
		int line = 0;

		check(edited != null, "Thiếu nội dung cần chấp nhận.");
		result.setFeatureCode(feature == null ? edited.getFeatureCode()
				: feature.getCode());
		result.setSummary(limit(edited.getSummary() == null ? ""
				: edited.getSummary().trim(), MAX_SUMMARY));
		for (AiItem raw : edited.getItemList()) {
			AiItem item = new AiItem();
			String title = raw.getTitle() == null ? "" : raw.getTitle().trim();

			line++;
			if (title.isEmpty()) {
				continue;
			}
			check(result.getItemList().size() < MAX_ITEMS,
					"Tối đa " + MAX_ITEMS + " dòng.");
			item.setTitle(limit(title, MAX_TITLE));
			item.setDetail(limit(raw.getDetail() == null ? ""
					: raw.getDetail().trim(), 1500));
			// Ngoặc vuông dành cho tiền tố nhóm trong tên việc
			item.setGroupName(limit(raw.getGroupName() == null ? ""
					: raw.getGroupName().replace("[", "").replace("]", "")
					.trim(), 60));
			item.setPartnerName(limit(raw.getPartnerName() == null ? ""
					: raw.getPartnerName().trim(), 200));
			item.setPriority(Math.max(1, Math.min(5, raw.getPriority())));
			check(raw.getAmount() == null || (raw.getAmount().signum() >= 0
					&& raw.getAmount().compareTo(MAX_AMOUNT) <= 0),
					"Dòng " + line + ": số tiền phải từ 0 trở lên.");
			item.setAmount(raw.getAmount() == null ? null
					: raw.getAmount().setScale(0,
							java.math.RoundingMode.HALF_UP));
			if (taskProducer) {
				checkTime(raw, line, startAt, endAt);
				item.setStartAt(raw.getStartAt().withSecond(0).withNano(0));
				item.setEndAt(raw.getEndAt().withSecond(0).withNano(0));
				item.setAssigneeId(raw.getAssigneeId());
			}
			result.getItemList().add(item);
		}
		if (taskProducer) {
			result.getItemList().sort(Comparator.comparing(
					AiItem::getStartAt));
		}
		for (String note : edited.getNoteList()) {
			if (note != null && !note.trim().isEmpty()
					&& result.getNoteList().size() < MAX_NOTES) {
				result.getNoteList().add(limit(note.trim(), 500));
			}
		}
		if (feature == AiFeature.SUMMARY) {
			check(!result.getSummary().isEmpty(),
					"Nội dung không được để trống.");
		} else if (feature != null) {
			check(!result.getItemList().isEmpty(),
					"Không còn dòng nào để chấp nhận.");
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
			map.put("assigneeId", item.getAssigneeId());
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
			item.setAssigneeId(map.get("assigneeId") == null ? null
					: Integer.valueOf((int) AiJson.number(map, "assigneeId",
							0)));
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
			AiFeature feature, LocalDateTime startAt, LocalDateTime endAt,
			Map<String, Integer> assigneeMap) {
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
			// Làm tròn 15 phút để mốc giờ trông như người lập
			offset = snap(offset);
			duration = Math.max(MIN_DURATION, snap(duration));
			item.setStartAt(startAt.plusMinutes(offset));
			item.setEndAt(item.getStartAt().plusMinutes(duration));
			item.setAssigneeId(assigneeMap.get(limit(AiJson.text(map,
					"assignee"), MAX_NAME).trim().toLowerCase()));
		}
		return item;
	}

	/** Làm tròn số phút về bội số của 15 */
	private static long snap(long minutes) {
		return Math.round(minutes / (double) STEP_MIN) * STEP_MIN;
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

	/** Giờ của một việc phải đủ, kết thúc sau bắt đầu, không quá xa sự kiện */
	private static void checkTime(AiItem raw, int line,
			LocalDateTime eventStart, LocalDateTime eventEnd) {
		check(raw.getStartAt() != null && raw.getEndAt() != null,
				"Dòng " + line + ": hãy nhập giờ bắt đầu và kết thúc.");
		check(raw.getEndAt().isAfter(raw.getStartAt()),
				"Dòng " + line + ": giờ kết thúc phải sau giờ bắt đầu.");
		if (eventStart != null && eventEnd != null) {
			check(!raw.getStartAt().isBefore(
					eventStart.minusDays(EDIT_RANGE_DAYS))
					&& !raw.getEndAt().isAfter(
							eventEnd.plusDays(EDIT_RANGE_DAYS)),
					"Dòng " + line + ": giờ lệch sự kiện quá "
					+ EDIT_RANGE_DAYS + " ngày.");
		}
	}

	private static void check(boolean valid, String message) {
		if (!valid) {
			throw new BusinessException(message);
		}
	}
}
