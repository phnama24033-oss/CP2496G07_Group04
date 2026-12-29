//--------------------------- MAIN ---------------------------//
//  Filename	:	FaqService.java
//  Purpose		:	Câu hỏi thường gặp
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.content.service;

import com.antravel.entity.Faq;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Câu hỏi thường gặp. Module: content. Được gọi bởi: CommentService.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface FaqService {

	/**
	 * Danh sách FAQ
	 * @author Project Team
	 * @param activeOnly activeOnly
	 * @return Danh sách Faq
	 */
	List<Faq> findFaqs(boolean activeOnly);

	/**
	 * Thêm hoặc sửa FAQ
	 * @author Project Team
	 * @param faq Câu hỏi thường gặp
	 * @return Faq tương ứng
	 */
	Faq saveFaq(Faq faq);

	/**
	 * Bật hoặc tắt FAQ
	 * @author Project Team
	 * @param faqId Mã câu hỏi
	 * @param active true để bật
	 */
	void changeActive(Integer faqId, boolean active);

	/**
	 * Tìm FAQ khớp với câu hỏi của khách, null nếu không có
	 * @author Project Team
	 * @param text Văn bản cần xét
	 * @return Faq tương ứng
	 */
	Faq matchQuestion(String text);

	/** [BỔ SUNG CỦA LOAN] Xóa FAQ khỏi kho dữ liệu. */
	void deleteFaq(Integer faqId);
}
