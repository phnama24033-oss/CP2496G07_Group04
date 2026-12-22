//--------------------------- MAIN ---------------------------//
//  Filename	:	AiGateway.java
//  Purpose		:	Gọi Gemini generateContent, tự chuyển model dự phòng khi lỗi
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
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Cổng gọi Gemini (REST generateContent). Thử lần lượt các model trong
 * danh sách: hết quota, quá tải, hết hạn chờ hoặc trả lời rỗng thì chuyển
 * sang model kế tiếp. Khóa API sai thì dừng ngay. Không ghi khóa hay nội
 * dung yêu cầu vào log.
 * @author Project Team
 */
public class AiGateway {

	private static final Logger LOG =
			Logger.getLogger(AiGateway.class.getName());
	private static final int CONNECT_SECONDS = 10;
	private static final int REQUEST_SECONDS = 75;
	private static final long TOTAL_LIMIT_SECONDS = 150;
	private static final int MAX_OUTPUT_TOKENS = 8192;
	private static final double TEMPERATURE = 0.4;
	private static final String THINKING_LEVEL = "low";
	private static final HttpClient CLIENT = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(CONNECT_SECONDS)).build();

	/**
	 * Câu trả lời của một model.
	 * @author Project Team
	 */
	public static final class Reply {

		private final String modelId;
		private final String text;

		public Reply(String modelId, String text) {
			this.modelId = modelId;
			this.text = text;
		}

		public String getModelId() {
			return modelId;
		}

		public String getText() {
			return text;
		}
	}


	// Methods ---------------------------------------------------

	/**
	 * Gửi yêu cầu cho các model theo thứ tự cho đến khi có câu trả lời.
	 * @author Project Team
	 * @param modelList Danh sách model theo thứ tự ưu tiên
	 * @param system Chỉ dẫn hệ thống
	 * @param prompt Nội dung yêu cầu
	 * @param jsonMode true nếu bắt model trả JSON
	 * @return Reply gồm model đã trả lời và nội dung
	 * @throws BusinessException khi chưa cấu hình khóa hoặc mọi model lỗi
	 */
	public Reply generate(List<String> modelList, String system,
			String prompt, boolean jsonMode) {
		String apiKey = AiConfig.getApiKey();
		long startNano = System.nanoTime();
		List<String> failList = new ArrayList<String>();
		String text = null;

		if (apiKey == null) {
			throw new BusinessException("Chưa cấu hình khóa Gemini API. Hãy "
					+ "đặt biến môi trường GEMINI_API_KEY hoặc JVM option "
					+ "-Dantravel.gemini.apiKey rồi khởi động lại máy chủ.");
		}
		for (String model : modelList) {
			if ((System.nanoTime() - startNano) / 1_000_000_000L
					> TOTAL_LIMIT_SECONDS) {
				failList.add("quá thời gian chờ chung");
				break;
			}
			try {
				text = callWithRetry(apiKey, model, system, prompt, jsonMode);
				if (text != null && !text.trim().isEmpty()) {
					return new Reply(model, text.trim());
				}
				failList.add(model + ": trả lời rỗng");
			} catch (AiHttpException e) {
				if (e.getStatus() == 401 || e.getStatus() == 403) {
					throw new BusinessException("Khóa Gemini API không hợp "
							+ "lệ hoặc chưa được cấp quyền dùng model.");
				}
				LOG.log(Level.WARNING, "Gemini {0} lỗi HTTP {1}",
						new Object[] {model, e.getStatus()});
				failList.add(model + ": HTTP " + e.getStatus());
			} catch (IOException e) {
				LOG.log(Level.WARNING, "Gemini {0} lỗi kết nối: {1}",
						new Object[] {model, e.getClass().getSimpleName()});
				failList.add(model + ": không kết nối được");
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new BusinessException("Yêu cầu AI bị gián đoạn.");
			}
		}
		// Chi tiết từng model chỉ ghi log, không hiện cho người dùng
		LOG.log(Level.WARNING, "Gemini không phản hồi được: {0}",
				String.join("; ", failList));
		throw new BusinessException("AI chưa phản hồi được, hãy thử lại sau "
				+ "ít phút.");
	}


	// Private methods -------------------------------------------

	/** Thử có cấu hình thinking, model không nhận thì thử lại không có */
	private String callWithRetry(String apiKey, String model, String system,
			String prompt, boolean jsonMode)
			throws IOException, InterruptedException {
		try {
			return call(apiKey, model, system, prompt, jsonMode, true);
		} catch (AiHttpException e) {
			if (e.getStatus() == 400 && e.getBody().toLowerCase()
					.contains("thinking")) {
				return call(apiKey, model, system, prompt, jsonMode, false);
			}
			throw e;
		}
	}

	private String call(String apiKey, String model, String system,
			String prompt, boolean jsonMode, boolean withThinking)
			throws IOException, InterruptedException {
		HttpRequest request = null;
		HttpResponse<String> response = null;
		String url = AiConfig.getBaseUrl() + "/models/" + model
				+ ":generateContent";

		if (!model.matches("[A-Za-z0-9._-]+")) {
			throw new BusinessException("Tên model không hợp lệ: " + model);
		}
		request = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(REQUEST_SECONDS))
				.header("Content-Type", "application/json; charset=utf-8")
				.header("x-goog-api-key", apiKey)
				.POST(HttpRequest.BodyPublishers.ofString(
						buildBody(system, prompt, jsonMode, withThinking),
						StandardCharsets.UTF_8))
				.build();
		response = CLIENT.send(request,
				HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (response.statusCode() != 200) {
			throw new AiHttpException(response.statusCode(), response.body());
		}
		return extractText(response.body());
	}

	private String buildBody(String system, String prompt, boolean jsonMode,
			boolean withThinking) {
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		Map<String, Object> config = new LinkedHashMap<String, Object>();
		Map<String, Object> thinking = new LinkedHashMap<String, Object>();

		body.put("systemInstruction", singleContent(null, system));
		body.put("contents", List.of(singleContent("user", prompt)));
		config.put("temperature", TEMPERATURE);
		config.put("maxOutputTokens", MAX_OUTPUT_TOKENS);
		if (jsonMode) {
			config.put("responseMimeType", "application/json");
		}
		if (withThinking) {
			thinking.put("thinkingLevel", THINKING_LEVEL);
			config.put("thinkingConfig", thinking);
		}
		body.put("generationConfig", config);
		return AiJson.write(body);
	}

	private Map<String, Object> singleContent(String role, String text) {
		Map<String, Object> content = new LinkedHashMap<String, Object>();
		Map<String, Object> part = new LinkedHashMap<String, Object>();

		part.put("text", text);
		if (role != null) {
			content.put("role", role);
		}
		content.put("parts", List.of(part));
		return content;
	}

	/** Ghép các phần chữ của ứng viên đầu tiên, bỏ phần suy nghĩ */
	private String extractText(String body) {
		StringBuilder text = new StringBuilder();
		Map<String, Object> root = null;
		List<Object> candidateList = null;
		Map<String, Object> content = null;

		try {
			root = AiJson.asMap(AiJson.parse(body));
		} catch (IllegalArgumentException e) {
			return null;
		}
		candidateList = AiJson.asList(root.get("candidates"));
		if (candidateList.isEmpty()) {
			return null;
		}
		content = AiJson.asMap(AiJson.asMap(candidateList.get(0))
				.get("content"));
		for (Object partObject : AiJson.asList(content.get("parts"))) {
			Map<String, Object> part = AiJson.asMap(partObject);

			if (!Boolean.TRUE.equals(part.get("thought"))
					&& part.get("text") != null) {
				text.append(part.get("text"));
			}
		}
		return text.toString();
	}

	/** Lỗi HTTP từ Gemini, nội bộ gateway */
	private static class AiHttpException extends IOException {

		private static final long serialVersionUID = 1L;

		private final int status;
		private final String body;

		AiHttpException(int status, String body) {
			super("HTTP " + status);
			this.status = status;
			this.body = body == null ? "" : body;
		}

		int getStatus() {
			return status;
		}

		String getBody() {
			return body;
		}
	}
}
