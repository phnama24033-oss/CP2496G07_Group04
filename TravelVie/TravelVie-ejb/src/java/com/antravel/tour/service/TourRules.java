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
	static final int MAX_DURATION_DAYS = 30;
	static final int MIN_NAME_LENGTH = 5;
	static final int MAX_NAME_LENGTH = 150;
	static final int MAX_DESCRIPTION_LENGTH = 4000;
	static final int MAX_DAY_TITLE_LENGTH = 150;
	static final int MAX_DAY_CONTENT_LENGTH = 2000;
	static final int MAX_ACTIVITY_LENGTH = 255;
	static final int MAX_POLICY_DAYS = 365;
	static final int MAX_DEPARTURE_ADVANCE_DAYS = 730;
	static final int MIN_CANCEL_REASON_LENGTH = 5;
	static final int GUIDE_LOCK_HOURS = 24;
	static final int START_EARLY_HOURS = 2;
	static final int GPS_LOST_MINUTES = 5;
	/** Quá mức này thì báo thêm cho người tạo tour. */
	static final int REMIND_CREATOR_MINUTES = 30;
	static final int UPCOMING_DAYS = 7;
	static final int STAT_TOP_LIMIT = 10;
	static final int MAX_STAT_DAYS = 731;
	static final int MAX_REVIEW_NOTE_LENGTH = 255;
	static final int REORDER_OFFSET = 100000;
	static final BigDecimal MAX_REFUND_RATE = new BigDecimal("100");
	static final BigDecimal MAX_PRICE = new BigDecimal("1000000000");
	static final String PHONE_PATTERN = "^0\\d{9}$";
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
			"Không thể sửa tour đang chờ duyệt hoặc đã xóa.";
	static final String ERROR_EDIT_RUNNING =
			"Tour đang có chuyến chạy nên chưa thể sửa.";
	static final String ERROR_EDIT_HAS_BOOKING =
			"Tour đang có khách đăng ký nên chưa thể sửa. Hãy đợi các chuyến "
			+ "này kết thúc hoặc hủy chuyến trước.";
	static final String ERROR_EDIT_OPEN_DEPARTURE =
			"Tour còn chuyến đang mở nên không đổi được số ngày và loại tour. "
			+ "Hãy hủy các chuyến đó trước.";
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
			"Tour chưa đủ lịch trình để gửi duyệt. Mỗi ngày của tour phải "
			+ "có ít nhất một điểm dừng.";
	static final String ERROR_SUBMIT_PRICE =
			"Giá tour phải lớn hơn 0 trước khi gửi duyệt.";
	static final String ERROR_SUBMIT_DESCRIPTION =
			"Vui lòng nhập mô tả tour trước khi gửi duyệt.";
	static final String ERROR_NAME_LENGTH =
			"Tên tour phải từ 5 đến 150 ký tự.";
	static final String ERROR_NAME_DUPLICATE =
			"Bạn đã có một tour khác trùng tên này.";
	static final String ERROR_TYPE_INVALID = "Loại tour không hợp lệ.";
	static final String ERROR_DESCRIPTION_TOO_LONG =
			"Mô tả tour không được vượt quá 4.000 ký tự.";
	static final String ERROR_PRICE_TOO_HIGH =
			"Giá tour không được vượt quá 1.000.000.000 ₫.";
	static final String ERROR_POLICY_NOT_INCREASING =
			"Chính sách hủy chưa hợp lý: khách hủy càng sớm thì tỷ lệ hoàn "
			+ "không được thấp hơn mốc hủy muộn.";
	static final String ERROR_TOUR_NOT_PAUSABLE =
			"Chỉ được tạm dừng tour đã được duyệt.";
	static final String ERROR_TOUR_ALREADY_DELETED = "Tour đã được xóa.";
	static final String ERROR_DELETE_RUNNING =
			"Tour còn chuyến đang chạy nên chưa thể xóa. Hãy chờ chuyến "
			+ "kết thúc.";
	static final String ERROR_DELETE_HAS_BOOKING =
			"Tour còn chuyến có đơn đặt hiệu lực. Người tạo tour phải hủy "
			+ "các chuyến này trước để khách được hoàn tiền và nhận thông "
			+ "báo, sau đó mới duyệt xóa được.";
	static final String REASON_TOUR_DELETED =
			"Tour đã bị xóa, chuyến chưa có đơn đặt.";
	static final String ERROR_ACTION_INVALID =
			"Yêu cầu chỉ được phép tạm dừng hoặc xóa tour.";
	static final String ERROR_STATE_CHANGED =
			"Trạng thái tour đã thay đổi. Vui lòng tải lại trang.";
	static final String ERROR_NAME_REQUIRED = "Vui lòng nhập tên tour.";
	static final String ERROR_CATEGORY_INVALID =
			"Danh mục tour không tồn tại.";
	static final String ERROR_DURATION_INVALID =
			"Số ngày của tour phải từ 1 đến 30.";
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
			"Số ngày tối thiểu của chính sách hủy phải từ 0 đến 365.";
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
