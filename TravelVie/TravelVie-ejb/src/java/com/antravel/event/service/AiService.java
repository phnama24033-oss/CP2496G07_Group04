//--------------------------- MAIN ---------------------------//
//  Filename	:	AiService.java
//  Purpose		:	AI hỗ trợ lập kế hoạch sự kiện (Gemini)
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	16/12/2026
//  Content		:	Thêm generate, readResult, isConfigured; acceptSuggestion trả số việc đã tạo
//  ChangedSign	:	@event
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
	 * Gọi model theo nhóm tác vụ với yêu cầu tự do, lưu bản nháp
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param eventId Mã sự kiện (có thể null)
	 * @param taskType Nhóm tác vụ AI
	 * @param prompt Yêu cầu gửi AI
	 * @return AiSuggestion tương ứng
	 */
	AiSuggestion suggest(Integer userId, Integer eventId, String taskType,
			String prompt);

	/**
	 * Nhờ AI làm một tác vụ của sự kiện (dự toán, timeline, phân tích báo
	 * giá, checklist, phân loại việc, thông báo, rủi ro, phương án, tổng
	 * kết). Dữ liệu sự kiện được tự đưa vào yêu cầu; kết quả lưu ở trạng
	 * thái nháp để nhân viên duyệt.
	 * @author Project Team
	 * @param userId Mã người dùng (điều hành phụ trách hoặc quản trị viên)
	 * @param eventId Mã sự kiện
	 * @param feature Tác vụ AI
	 * @param note Ghi chú thêm cho AI (có thể rỗng)
	 * @return AiSuggestion tương ứng
	 */
	AiSuggestion generate(Integer userId, Integer eventId,
			AiFeature feature, String note);

	/**
	 * Nhân viên chấp nhận, lưu vào bảng chính: timeline và checklist thành
	 * công việc, phân loại thành tiền tố nhóm ở tên việc; các tác vụ còn
	 * lại chỉ đánh dấu đã chấp nhận (làm tham khảo).
	 * @author Project Team
	 * @param suggestionId Mã đề xuất
	 * @param userId Mã người dùng
	 * @return Số công việc đã tạo hoặc cập nhật
	 */
	int acceptSuggestion(Integer suggestionId, Integer userId);

	/**
	 * Như acceptSuggestion nhưng lưu và áp dụng bản người dùng đã sửa trực
	 * tiếp trên kết quả của AI (đổi tên, giờ, người phụ trách, số tiền, bỏ
	 * hoặc thêm dòng). Bản sửa được kiểm tra lại, sai thì báo lỗi và không
	 * lưu gì.
	 * @author Project Team
	 * @param suggestionId Mã đề xuất
	 * @param userId Mã người dùng
	 * @param edited Bản đã sửa (null nếu giữ nguyên bản của AI)
	 * @return Số công việc đã tạo hoặc cập nhật
	 */
	int acceptSuggestion(Integer suggestionId, Integer userId,
			AiResult edited);

	/**
	 * Từ chối đề xuất
	 * @author Project Team
	 * @param suggestionId Mã đề xuất
	 * @param userId Mã người dùng
	 */
	void rejectSuggestion(Integer suggestionId, Integer userId);

	/**
	 * Lịch sử đề xuất của sự kiện, mới nhất trước (tối đa 50)
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Danh sách AiSuggestion
	 */
	List<AiSuggestion> findHistory(Integer eventId);

	/**
	 * Đọc nội dung đã chuẩn hóa của một đề xuất
	 * @author Project Team
	 * @param suggestion Đề xuất cần đọc
	 * @return AiResult tương ứng
	 */
	AiResult readResult(AiSuggestion suggestion);

	/**
	 * Máy chủ đã có khóa Gemini API chưa
	 * @author Project Team
	 * @return true nếu đã cấu hình
	 */
	boolean isConfigured();
}
