//--------------------------- MAIN ---------------------------//
//  Filename	:	AiService.java
//  Purpose		:	AI hỗ trợ lập kế hoạch sự kiện (Gemini)
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.event.service;

import com.antravel.entity.AiSuggestion;
import jakarta.ejb.Local;
import java.util.List;

/**
 * AI hỗ trợ lập kế hoạch sự kiện (Gemini). Module: event. Được gọi bởi:
 * Controller của Phấn.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface AiService {

	/**
	 * Gọi model theo tác vụ, lưu bản nháp
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param eventId Mã sự kiện
	 * @param taskType Nhóm tác vụ AI
	 * @param prompt Yêu cầu gửi AI
	 * @return AiSuggestion tương ứng
	 */
	AiSuggestion suggest(Integer userId, Integer eventId, String taskType,
			String prompt);

	/**
	 * Nhân viên chấp nhận, lưu vào bảng chính
	 * @author Project Team
	 * @param suggestionId Mã đề xuất
	 * @param userId Mã người dùng
	 */
	void acceptSuggestion(Integer suggestionId, Integer userId);

	/**
	 * Từ chối đề xuất
	 * @author Project Team
	 * @param suggestionId Mã đề xuất
	 * @param userId Mã người dùng
	 */
	void rejectSuggestion(Integer suggestionId, Integer userId);

	/**
	 * Lịch sử đề xuất của sự kiện
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Danh sách AiSuggestion
	 */
	List<AiSuggestion> findHistory(Integer eventId);
}
