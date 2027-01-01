// [LIÊN KẾT CHỨC NĂNG - LOAN] Tạo bài Cẩm nang bằng Gemini, không phân tích
// ảnh và không tạo video. Tái sử dụng AiGateway/AiConfig/AiJson hiện có.
package com.antravel.content.service;

import com.antravel.account.service.AccountService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.AiGateway;
import com.antravel.event.service.AiJson;
import com.antravel.event.service.AiConfig;
import com.antravel.event.service.AiFeature;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import java.util.Map;

@Stateless
public class GuideTextDraftServiceImpl implements GuideTextDraftService {

	private final AiGateway gateway = new AiGateway();

	@EJB
	private AccountService accountService;

	@Override
	@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
	public GuideTextDraft generate(Integer userId, String audience,
			String tone, String verifiedNotes,
			String verifiedTourEventFacts) {
		validateOperator(userId);
		if (!AiConfig.isConfigured()) {
			throw new BusinessException("Chưa cấu hình Gemini API. Hãy đặt "
					+ "GEMINI_API_KEY hoặc -Dantravel.gemini.apiKey trên máy chủ.");
		}
		String system = "Bạn là biên tập viên Cẩm nang du lịch. Chỉ viết "
				+ "dựa trên dữ kiện đã xác minh được cung cấp. Không bịa địa "
				+ "điểm, lịch sử, giá, lịch trình, chất lượng dịch vụ hoặc "
				+ "thông tin tour/sự kiện chưa được xác minh.";
		String prompt = "Tạo bài Cẩm nang du lịch tiếng Việt.\n"
				+ "Độc giả mục tiêu: " + safeValue(audience, 100) + "\n"
				+ "Giọng văn: " + safeValue(tone, 100) + "\n"
				+ "Thông tin đã xác minh do Điều hành cung cấp: "
				+ safeValue(verifiedNotes, 1000) + "\n"
				+ "Dữ liệu tour/gói sự kiện được gắn: "
				+ safeValue(verifiedTourEventFacts, 6000) + "\n"
				+ "Trả về JSON thuần gồm title và content. title tối đa 200 "
				+ "ký tự. content gồm 3-5 đoạn ngắn, rõ ràng, hữu ích.";
		// [LIÊN KẾT CHỨC NĂNG - LOAN] Dùng cùng model văn bản với AI Event NOTICE.
		AiGateway.Reply reply = gateway.generate(
				AiConfig.getModelList(AiFeature.NOTICE),
				system, prompt, true);
		try {
			Map<String, Object> draft =
					AiJson.asMap(AiJson.parse(cleanJsonText(reply.getText())));
			String title = AiJson.text(draft, "title");
			String content = AiJson.text(draft, "content");
			if (title.isEmpty() || title.length() > 200
					|| content.isEmpty() || content.length() > 8000) {
				throw new BusinessException(
						"Nội dung AI chưa đúng định dạng. Vui lòng thử lại.");
			}
			return new GuideTextDraft(title, content);
		} catch (IllegalArgumentException e) {
			throw new BusinessException(
					"Không đọc được phản hồi JSON từ Gemini. Vui lòng thử lại.");
		}
	}

	@Override
	public boolean isConfigured() {
		return AiConfig.isConfigured();
	}

	private void validateOperator(Integer userId) {
		if (userId == null) {
			throw new BusinessException(
					"Phiên làm việc đã hết hạn. Vui lòng đăng nhập lại.");
		}
		UserAccount user = accountService.findUser(userId);
		if (user == null
				|| (!IConstants.ROLE_OPERATOR.equals(user.getRoleName())
				&& !IConstants.ROLE_ADMIN.equals(user.getRoleName()))) {
			throw new BusinessException(
					"Chỉ Điều hành hoặc Admin mới được tạo bài Cẩm nang bằng AI.");
		}
	}

	private String cleanJsonText(String text) {
		if (text == null) {
			return "";
		}
		String cleaned = text.trim();
		if (cleaned.startsWith("```")) {
			int firstLine = cleaned.indexOf('\n');
			if (firstLine >= 0) {
				cleaned = cleaned.substring(firstLine + 1).trim();
			}
			if (cleaned.endsWith("```")) {
				cleaned = cleaned.substring(0,
						cleaned.length() - 3).trim();
			}
		}
		return cleaned;
	}

	private String safeValue(String value, int maxLength) {
		if (value == null || value.trim().isEmpty()) {
			return "(không cung cấp)";
		}
		String trimmed = value.trim();
		return trimmed.length() <= maxLength
				? trimmed : trimmed.substring(0, maxLength);
	}
}
