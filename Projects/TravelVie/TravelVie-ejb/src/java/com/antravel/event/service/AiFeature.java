//--------------------------- MAIN ---------------------------//
//  Filename	:	AiFeature.java
//  Purpose		:	Các tác vụ AI của module sự kiện và model phụ trách từng tác vụ
//  Create date	:	16/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	16/12/2026
//  Content		:	Tích hợp AI Gemini hỗ trợ tổ chức sự kiện
//  ChangedSign	:	@event

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Thêm isListed: giao diện chỉ hiện 4 nhóm AI; phân loại
//				việc, phương án, thông báo, tổng kết được gộp vào nhóm khác
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.common.IConstants;
import java.util.List;

/**
 * Tác vụ AI hỗ trợ tổ chức sự kiện. Mỗi tác vụ gắn với một nhóm
 * AiSuggestion.taskType và danh sách model theo thứ tự ưu tiên: model đầu
 * tiên trả lời, lỗi (hết quota, quá tải...) thì chuyển sang model kế tiếp.
**/
public enum AiFeature {

	BUDGET("Lập dự toán", "pi pi-wallet", IConstants.AI_TASK_PLANNING,
			"Chia ngân sách theo hạng mục từ loại sự kiện, số khách, "
			+ "địa điểm.",
			"gemini-3.5-flash-lite", "gemini-3.6-flash"),
	TIMELINE("Lập timeline", "pi pi-clock", IConstants.AI_TASK_PLANNING,
			"Đề xuất các mốc chương trình từ chuẩn bị đến kết thúc.",
			"gemini-3.5-flash-lite", "gemini-3.6-flash"),
	QUOTE("Phân tích báo giá", "pi pi-chart-bar",
			IConstants.AI_TASK_PLANNING,
			"So sánh báo giá các đối tác và gợi ý lựa chọn hợp lý.",
			"gemini-3.8-flash", "gemini-3.6-flash"),
	CHECKLIST("Checklist chuẩn bị", "pi pi-check-square",
			IConstants.AI_TASK_CHECKLIST,
			"Danh sách việc cần làm, có nhóm và mức ưu tiên.",
			"gemini-3.5-flash-lite", "gemini-3.1-flash-lite"),
	CLASSIFY("Phân loại công việc", "pi pi-tags",
			IConstants.AI_TASK_CHECKLIST,
			"Gắn nhóm và mức ưu tiên cho các việc trong timeline.",
			"gemini-3.5-flash-lite", "gemini-3.1-flash-lite"),
	NOTICE("Nội dung thông báo", "pi pi-send",
			IConstants.AI_TASK_SIMPLE,
			"Soạn thông báo gửi nhân viên, đối tác, khách mời.",
			"gemini-3.5-flash-lite", "gemini-3.1-flash-lite"),
	RISK("Phân tích rủi ro", "pi pi-shield", IConstants.AI_TASK_RISK,
			"Thử nghiệm: nhận diện rủi ro và cách phòng ngừa.",
			"gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.6-flash"),
	OPTIONS("Phương án tổ chức", "pi pi-sitemap", IConstants.AI_TASK_RISK,
			"Thử nghiệm: các phương án tổ chức kèm ưu nhược điểm.",
			"gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.6-flash"),
	SUMMARY("Soạn tổng kết", "pi pi-file-edit", IConstants.AI_TASK_SIMPLE,
			"Nháp báo cáo tổng kết từ chi phí, sự cố, tiến độ.",
			"gemini-3.1-flash-lite", "gemini-3.5-flash-lite");

	private final String label;
	private final String icon;
	private final String taskType;
	private final String description;
	private final List<String> modelList;

	private AiFeature(String label, String icon, String taskType,
			String description, String... models) {
		this.label = label;
		this.icon = icon;
		this.taskType = taskType;
		this.description = description;
		this.modelList = List.of(models);
	}


	// Methods ---------------------------------------------------

	/**
	 * Tìm tác vụ theo mã.
	 * @author Project Team
	 * @param code Tên tác vụ, ví dụ BUDGET
	 * @return AiFeature tương ứng, null nếu không có
	 */
	public static AiFeature fromCode(String code) {
		if (code == null) {
			return null;
		}
		for (AiFeature feature : values()) {
			if (feature.name().equalsIgnoreCase(code.trim())) {
				return feature;
			}
		}
		return null;
	}

	/** @return true nếu kết quả có thể chuyển thành công việc trong timeline */
	public boolean isTaskProducer() {
		return this == TIMELINE || this == CHECKLIST;
	}

	/**
	 * Tác vụ còn hiện thành thẻ riêng ở trang Trợ lý AI. Phân loại việc đã
	 * nằm trong timeline (mỗi việc tự gắn nhóm), phương án tổ chức nằm
	 * trong phân tích rủi ro, tổng kết nằm ở hộp hoàn thành sự kiện. Các
	 * tác vụ cũ vẫn giữ để đọc lại lịch sử.
	 * @author Project Team
	 * @return true nếu hiện trên giao diện
	 */
	public boolean isListed() {
		return this == BUDGET || this == QUOTE || this == TIMELINE
				|| this == CHECKLIST || this == RISK;
	}


	// Getters and Setters ----------------------------------------

	public String getCode() {
		return name();
	}

	public String getLabel() {
		return label;
	}

	public String getIcon() {
		return icon;
	}

	public String getTaskType() {
		return taskType;
	}

	public String getDescription() {
		return description;
	}

	/** @return Model mặc định theo thứ tự ưu tiên */
	public List<String> getModelList() {
		return modelList;
	}
}
