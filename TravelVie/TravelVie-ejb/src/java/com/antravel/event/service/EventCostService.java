//--------------------------- MAIN ---------------------------//
//  Filename	:	EventCostService.java
//  Purpose		:	Báo giá đối tác và dự toán chi phí
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	14/12/2026
//  Content		:	Thêm deleteQuote, rejectByPartner, committedCost
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.entity.EventCost;
import jakarta.ejb.Local;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Báo giá đối tác và dự toán chi phí. Module: event. Được gọi bởi: AiService.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface EventCostService {

	/** Các kênh liên hệ được ghi nhận khi đối tác xác nhận hoặc từ chối */
	List<String> CHANNEL_LIST = List.of("Email", "Điện thoại",
			"Hợp đồng / văn bản", "Gặp trực tiếp", "Khác");

	// Dấu đầu ghi chú của dòng báo giá bị đối tác từ chối
	public static final String PARTNER_REJECTED = "[Đối tác từ chối] ";


	/**
	 * Ghi báo giá của đối tác (mã dòng rỗng là thêm mới, có mã là sửa).
	 * Sau khi đã duyệt chỉ thêm được khoản phát sinh khi đang chuẩn bị
	 * hoặc đang tổ chức.
	 * @author Project Team
	 * @param cost Dòng chi phí
	 * @return EventCost tương ứng
	 * @param actorId Mã người thực hiện (chỉ điều hành phụ trách)
	 */
	EventCost addQuote(EventCost cost, Integer actorId);

	/**
	 * Xóa một dòng báo giá khi còn soạn kế hoạch
	 * @author Project Team
	 * @param costId Mã dòng chi phí
	 * @param actorId Mã người thực hiện (chỉ điều hành phụ trách)
	 */
	void deleteQuote(Integer costId, Integer actorId);

	/**
	 * Các dòng báo giá để so sánh
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Danh sách EventCost
	 */
	List<EventCost> findCosts(Integer eventId);

	/**
	 * Chọn hoặc bỏ chọn vào dự toán. Mỗi hạng mục chỉ giữ một báo giá
	 * được chọn.
	 * @author Project Team
	 * @param costId Mã dòng chi phí
	 * @param selected true nếu chọn
	 * @param actorId Mã người thực hiện (chỉ điều hành phụ trách)
	 */
	void chooseQuote(Integer costId, boolean selected, Integer actorId);

	/**
	 * Dự toán = tổng các dòng được chọn
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Số tiền
	 */
	BigDecimal estimateBudget(Integer eventId);

	/**
	 * Chi phí cam kết = tổng các dòng được chọn đã được xác nhận với đối
	 * tác.
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Số tiền
	 */
	BigDecimal committedCost(Integer eventId);

	/**
	 * Ghi nhận phản hồi xác nhận của đối tác do điều hành liên hệ bên ngoài
	 * hệ thống.
	 * @author Project Team
	 * @param costId Mã dòng chi phí
	 * @param actorId Mã người ghi nhận (chỉ điều hành phụ trách)
	 * @param channel Kênh đã liên hệ, một trong CHANNEL_LIST
	 * @param reference Mã tham chiếu của xác nhận (số hợp đồng, email...)
	 */
	void confirmWithPartner(Integer costId, Integer actorId, String channel,
			String reference);

	/**
	 * Ghi nhận đối tác từ chối hoặc không xác nhận được dịch vụ. Dòng bị
	 * bỏ chọn và kế hoạch quay lại bước soạn để chọn đối tác khác.
	 * @author Project Team
	 * @param costId Mã dòng chi phí
	 * @param reason Lý do
	 * @param actorId Mã người ghi nhận (chỉ điều hành phụ trách)
	 * @param channel Kênh đối tác đã báo, một trong CHANNEL_LIST
	 */
	void rejectByPartner(Integer costId, Integer actorId, String channel,
			String reason);

	/**
	 * Bằng chứng xác nhận gần nhất của các dòng đang được đối tác xác nhận,
	 * đọc từ nhật ký sự kiện: kênh, mã tham chiếu, người ghi nhận, thời điểm.
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Chữ mô tả bằng chứng theo mã dòng chi phí
	 */
	Map<Integer, String> findConfirmations(Integer eventId);
}
