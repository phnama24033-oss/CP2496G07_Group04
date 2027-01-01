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
//  Content		:	Bổ sung lấy mẫu đang bật theo loại & tự động điền biến {{...}}
//  ChangedSign	:
package com.antravel.document.service;

import com.antravel.entity.FormTemplate;
import jakarta.ejb.Local;
import java.util.List;
import java.util.Map;

/**
- Biểu mẫu hợp đồng và email. Module: document. Được gọi bởi: DocumentService.
- Module khác chỉ gọi qua interface này, không truy cập bảng của module này
- trực tiếp.
 *
- @author Project Team
 */
@Local
public interface TemplateService {

    String EVENT_CUSTOMER_CONTRACT = "EVENT_CONTRACT";
    String EVENT_REQUEST_RECEIVED_MAIL = "EVENT_RECEIVED_MAIL";
    String EVENT_REQUEST_STATUS_MAIL = "EVENT_STATUS_MAIL";

    /**
- Danh sách mẫu theo loại
     *
- @author Project Team
- @param templateType Loại biểu mẫu
- @return Danh sách FormTemplate
     */
    List<FormTemplate> findTemplates(String templateType);

    /**
- Tạo hoặc sửa mẫu
     *
- @author Project Team
- @param template Nội dung biểu mẫu
- @return FormTemplate tương ứng
     */
    FormTemplate saveTemplate(FormTemplate template);

    /**
- Bật hoặc tắt mẫu đang áp dụng
     *
- @author Project Team
- @param templateId Mã biểu mẫu
- @param active true để bật
     */
    void changeActive(Integer templateId, boolean active);

    /**
- Xóa biểu mẫu (chỉ cho phép khi chưa bật sử dụng và chưa phát sinh tài liệu)
     *
- @author Project Team
- @param templateId Mã biểu mẫu
     */
    void deleteTemplate(Integer templateId);

    /**
- Xem trước bằng dữ liệu mẫu
     *
- @author Project Team
- @param templateId Mã biểu mẫu
- @return Chuỗi kết quả
     */
    String previewTemplate(Integer templateId);

    /**
- Điền thông tin thật của đơn vào mẫu
     *
- @author Project Team
- @param templateId Mã biểu mẫu
- @param bookingId Mã đơn đặt tour
- @return Chuỗi kết quả
     */
    String fillTemplate(Integer templateId, Integer bookingId);

    /**
- Điền thông tin thật vào mẫu bằng Map dữ liệu truyền vào
- (dùng khi tích hợp với module Booking hoặc các module khác)
     *
- @author Project Team
- @param templateId Mã biểu mẫu
- @param values Map chứa cặp key-value các trường động (ví dụ: customerName, tourName...)
- @return Chuỗi kết quả đã điền dữ liệu
     */
    String fillTemplate(Integer templateId, Map<String, String> values);

    /**
- Lấy mẫu đang bật (isActive = true) theo loại biểu mẫu
- Ví dụ templateType: EMAIL_CONFIRM_BOOKING, EMAIL_CANCEL_BOOKING,
- CONTRACT_CUSTOMER, CONTRACT_PARTNER
     *
- @author Project Team
- @param templateType Loại biểu mẫu
- @return FormTemplate đang bật mới nhất hoặc null nếu chưa có mẫu nào đang bật
     */
    FormTemplate getActiveTemplateByType(String templateType);

    /**
- Lấy mẫu đang bật theo loại và tự động điền các biến {{key}} bằng Map dữ liệu thật
- (dùng cho Nhân viên điều hành / Kế toán khi xác nhận tour, hủy tour, xuất hợp đồng)
     *
- @author Project Team
- @param templateType Loại biểu mẫu
- @param values Map chứa cặp key-value các trường động
- @return Chuỗi nội dung đã điền dữ liệu hoặc null nếu chưa có mẫu nào đang bật
     */
    String fillActiveTemplate(String templateType, Map<String, String> values);
}