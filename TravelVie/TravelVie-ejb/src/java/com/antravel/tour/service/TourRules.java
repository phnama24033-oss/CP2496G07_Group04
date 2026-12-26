//--------------------------- MAIN ---------------------------//
//  Filename	:	TourRules.java
//  Purpose		:	Quy tac va thong bao nghiep vu cua module tour
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.common.IConstants;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Hằng số riêng và thông báo nghiệp vụ của module tour.
 * @author Project Team
 */
final class TourRules {

	static final String MODULE_NAME = "TOUR";
	static final int MIN_DURATION_DAYS = 1;
	static final int MAX_REVIEW_NOTE_LENGTH = 255;
	static final int REORDER_OFFSET = 100000;
	static final BigDecimal MAX_REFUND_RATE = new BigDecimal("100");
	static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
	static final List<String> PLACE_TYPES = Collections.unmodifiableList(
			Arrays.asList(IConstants.PLACE_ATTRACTION, IConstants.PLACE_HOTEL,
					IConstants.PLACE_VENUE, IConstants.PLACE_RESTAURANT,
					IConstants.PLACE_OTHER));

	static final String ERROR_ACTOR_REQUIRED =
			"Không xác định được người thực hiện thao tác.";
	static final String ERROR_TOUR_REQUIRED = "Vui lòng nhập thông tin tour.";
	static final String ERROR_TOUR_ID_INVALID = "Mã tour không hợp lệ.";
	static final String ERROR_LIST_REQUIRED =
			"Thiếu danh sách lịch trình hoặc chính sách hủy.";
	static final String ERROR_FORBIDDEN =
			"Bạn không có quyền thực hiện thao tác này.";
	static final String ERROR_TOUR_NOT_FOUND = "Không tìm thấy tour.";
	static final String ERROR_NOT_OWNER =
			"Bạn chỉ được thao tác trên tour do mình tạo.";
	static final String ERROR_NOT_EDITABLE =
			"Không tìm thấy tour có thể sửa của bạn.";
	static final String ERROR_TOUR_NOT_EDITABLE =
			"Không thể sửa tour đang chờ duyệt, đang mở bán hoặc đã xóa. "
			+ "Hãy tạm dừng tour trước khi sửa.";
	static final String ERROR_TOUR_HAS_OPEN_DEPARTURE =
			"Tour còn chuyến đang lên lịch hoặc đang chạy nên chưa thể sửa.";
	static final String ERROR_STOP_HAS_HISTORY =
			"Không thể xóa điểm dừng đã có lịch sử check-in hoặc điểm danh.";
	static final String ERROR_NO_PENDING_ACTION =
			"Tour không có yêu cầu tạm dừng hoặc xóa đang chờ duyệt.";
	static final String ERROR_TOUR_NOT_RESUMABLE =
			"Chỉ được mở bán lại tour đang tạm dừng.";
	static final String ERROR_TOUR_NOT_SUBMITTABLE =
			"Chỉ được gửi duyệt tour ở trạng thái Nháp hoặc Bị từ chối.";
	static final String ERROR_PENDING_ACTION =
			"Đã có yêu cầu chờ duyệt.";
	static final String ERROR_INCOMPLETE_ITINERARY =
			"Tour chưa đủ lịch trình để gửi duyệt. Vui lòng thêm ít nhất "
			+ "một ngày và một điểm dừng.";
	static final String ERROR_TOUR_NOT_PAUSABLE =
			"Chỉ được tạm dừng tour đã được duyệt.";
	static final String ERROR_TOUR_ALREADY_DELETED = "Tour đã được xóa.";
	static final String ERROR_ACTION_INVALID =
			"Yêu cầu chỉ được phép tạm dừng hoặc xóa tour.";
	static final String ERROR_STATE_CHANGED =
			"Trạng thái tour đã thay đổi. Vui lòng tải lại trang.";
	static final String ERROR_NAME_REQUIRED = "Vui lòng nhập tên tour.";
	static final String ERROR_CATEGORY_INVALID =
			"Danh mục tour không tồn tại.";
	static final String ERROR_DURATION_INVALID =
			"Số ngày của tour phải lớn hơn hoặc bằng 1.";
	static final String ERROR_PRICE_INVALID =
			"Giá tour phải lớn hơn hoặc bằng 0.";
	static final String ERROR_DAY_INVALID =
			"Ngày trong lịch trình phải nằm trong khoảng số ngày của tour.";
	static final String ERROR_DAY_DUPLICATE =
			"Ngày trong lịch trình không được trùng.";
	static final String ERROR_STOP_DAY_INVALID =
			"Điểm dừng phải thuộc một ngày đã khai báo.";
	static final String ERROR_STOP_ORDER_INVALID =
			"Thứ tự điểm dừng phải bắt đầu từ 1.";
	static final String ERROR_STOP_ORDER_DUPLICATE =
			"Thứ tự điểm dừng trong cùng ngày không được trùng.";
	static final String ERROR_STOP_ORDER_GAP =
			"Thứ tự điểm dừng trong mỗi ngày phải liên tục.";
	static final String ERROR_PLACE_INVALID =
			"Địa điểm không tồn tại hoặc đã bị ẩn.";
	static final String ERROR_POLICY_DAYS_INVALID =
			"Số ngày tối thiểu của chính sách hủy phải từ 0 trở lên.";
	static final String ERROR_POLICY_DAYS_DUPLICATE =
			"Số ngày tối thiểu của chính sách hủy không được trùng.";
	static final String ERROR_REFUND_RATE_INVALID =
			"Tỷ lệ hoàn tiền phải nằm trong khoảng từ 0 đến 100.";
	static final String ERROR_REVIEW_NOT_PENDING =
			"Chỉ tour đang chờ duyệt mới được duyệt hoặc từ chối.";
	static final String ERROR_REVIEW_REASON_REQUIRED =
			"Vui lòng nhập lý do từ chối tour.";
	static final String ERROR_SUSPEND_REASON_REQUIRED =
			"Vui lòng nhập lý do đình chỉ tour.";
	static final String ERROR_REVIEW_REASON_TOO_LONG =
			"Lý do xử lý tour không được vượt quá 255 ký tự.";
	static final String ERROR_TOUR_NOT_SUSPENDABLE =
			"Chỉ có thể đình chỉ tour đã duyệt hoặc đang tạm dừng.";

	/**
	 * Ngăn tạo đối tượng quy tắc.
	 */
	private TourRules() {
	}
}
