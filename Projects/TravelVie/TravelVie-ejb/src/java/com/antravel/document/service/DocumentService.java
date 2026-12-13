//--------------------------- MAIN ---------------------------//
//  Filename	:	DocumentService.java
//  Purpose		:	Hợp đồng, hóa đơn điện tử, gửi email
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

import com.antravel.entity.BookingDocument;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Hợp đồng, hóa đơn điện tử, gửi email. Module: document. Được gọi bởi: Module
 * booking (createContract, sendMail).
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface DocumentService {

	/**
	 * Tự tạo hợp đồng từ mẫu đang bật khi đơn được xác nhận
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @return BookingDocument tương ứng
	 */
	BookingDocument createContract(Integer bookingId);

	/**
	 * Xuất hóa đơn điện tử
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @return BookingDocument tương ứng
	 */
	BookingDocument createInvoice(Integer bookingId);

	/**
	 * Chứng từ của một đơn
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @return Danh sách BookingDocument
	 */
	List<BookingDocument> findDocuments(Integer bookingId);

	/**
	 * Đánh dấu hợp đồng đã ký
	 * @author Project Team
	 * @param documentId Mã chứng từ
	 * @param accountantId Mã kế toán
	 */
	void markSigned(Integer documentId, Integer accountantId);

	/**
	 * Hủy chứng từ
	 * @author Project Team
	 * @param documentId Mã chứng từ
	 * @param accountantId Mã kế toán
	 */
	void cancelDocument(Integer documentId, Integer accountantId);

	/**
	 * Gửi email theo mẫu cho khách
	 * @author Project Team
	 * @param templateType Loại biểu mẫu
	 * @param bookingId Mã đơn đặt tour
	 */
	void sendMail(String templateType, Integer bookingId);
}
