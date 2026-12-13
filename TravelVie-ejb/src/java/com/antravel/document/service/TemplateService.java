//--------------------------- MAIN ---------------------------//
//  Filename	:	TemplateService.java
//  Purpose		:	Biểu mẫu hợp đồng và email
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.document.service;

import com.antravel.entity.FormTemplate;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Biểu mẫu hợp đồng và email. Module: document. Được gọi bởi: DocumentService.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface TemplateService {

	/**
	 * Danh sách mẫu theo loại
	 * @author Project Team
	 * @param templateType Loại biểu mẫu
	 * @return Danh sách FormTemplate
	 */
	List<FormTemplate> findTemplates(String templateType);

	/**
	 * Tạo hoặc sửa mẫu
	 * @author Project Team
	 * @param template Nội dung biểu mẫu
	 * @return FormTemplate tương ứng
	 */
	FormTemplate saveTemplate(FormTemplate template);

	/**
	 * Bật hoặc tắt mẫu đang áp dụng
	 * @author Project Team
	 * @param templateId Mã biểu mẫu
	 * @param active true để bật
	 */
	void changeActive(Integer templateId, boolean active);

	/**
	 * Xem trước bằng dữ liệu mẫu
	 * @author Project Team
	 * @param templateId Mã biểu mẫu
	 * @return Chuỗi kết quả
	 */
	String previewTemplate(Integer templateId);

	/**
	 * Điền thông tin thật của đơn vào mẫu
	 * @author Project Team
	 * @param templateId Mã biểu mẫu
	 * @param bookingId Mã đơn đặt tour
	 * @return Chuỗi kết quả
	 */
	String fillTemplate(Integer templateId, Integer bookingId);
}
