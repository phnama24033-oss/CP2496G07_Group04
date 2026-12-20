//--------------------------- MAIN ---------------------------//
//  Filename	:	AiRecordService.java
//  Purpose		:	Ghi nhận đề xuất AI và đếm lượt gọi gần đây
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	16/12/2026
//  Content		:	Tạo mới
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.entity.AiSuggestion;
import jakarta.ejb.Local;
import java.time.LocalDateTime;

/**
 * Ghi và đếm AiSuggestion trong giao dịch ngắn riêng, để lúc chờ Gemini
 * trả lời không phải giữ giao dịch hay kết nối cơ sở dữ liệu. Chỉ AiService
 * gọi interface này.
 * @author Project Team
 */
@Local
public interface AiRecordService {

	/**
	 * Lưu một đề xuất mới
	 * @author Project Team
	 * @param suggestion Đề xuất cần lưu
	 * @return AiSuggestion đã lưu (có mã)
	 */
	AiSuggestion save(AiSuggestion suggestion);

	/**
	 * Đếm số đề xuất của một người từ một thời điểm
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param since Từ thời điểm
	 * @return Số đề xuất
	 */
	long countRecent(Integer userId, LocalDateTime since);
}
