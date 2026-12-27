//--------------------------- MAIN ---------------------------//
//  Filename	:	IConstants.java
//  Purpose		:	Hang so dung chung: vai tro, trang thai, quy
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	24/12/2026
//  Content		:	Hằng số cho chat khách vãng lai
//  ChangedSign	:	@guestchat
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	25/12/2026
//  Content		:	Đăng ký bằng email/SĐT, xác thực email OTP
//  ChangedSign	:	@regotp
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	26/12/2026
//  Content		:	Thêm loại thông báo EVENT
//  ChangedSign	:	@webpush
package com.antravel.common;

/**
 * Hằng số dùng chung. Luôn dùng hằng số này thay cho chuỗi trong code,
 * ví dụ IConstants.BOOKING_HOLDING. Chỉ nhóm trưởng được sửa file này.
 * @author Project Team
 */
public interface IConstants {

	// Quy dinh nghiep vu ---------------------------------------

	// Giữ chỗ chưa thanh toán (giờ)
	public static final int HOLD_HOURS = 24;
	// Được gửi lại yêu cầu xác nhận sau (ngày)
	public static final int RESEND_DAYS = 2;
	// Chặn gửi SOS liên tục (phút)
	public static final int SOS_LIMIT_MINUTES = 2;
	// Trễ quá mức này thì đánh dấu Trễ (phút)
	public static final int LATE_MINUTES = 10;
	// Mức ưu tiên thấp nhất
	public static final int MIN_PRIORITY = 1;
	// Mức ưu tiên cao nhất, 5 là ưu tiên nhất
	public static final int MAX_PRIORITY = 5;
	// Đăng nhập sai quá số lần này thì khóa tạm (giả định, chỉnh theo nhóm)
	public static final int MAX_FAILED_COUNT = 5;
	// Thời gian khóa tạm (phút, giả định, chỉnh theo nhóm)
	public static final int LOCK_MINUTES = 15;

	// Gia tri cac cot trang thai (khop CHECK trong CSDL) ----------

	// UserAccount.roleName
	public static final String ROLE_ADMIN = "ADMIN";
	public static final String ROLE_OPERATOR = "OPERATOR";
	public static final String ROLE_GUIDE = "GUIDE";
	public static final String ROLE_ACCOUNTANT = "ACCOUNTANT";
	public static final String ROLE_CUSTOMER = "CUSTOMER";

	// UserAccount.status
	public static final String USER_PENDING = "PENDING";
	public static final String USER_ACTIVE = "ACTIVE";
	public static final String USER_LOCKED = "LOCKED";

	// AuthToken.purpose
	public static final String TOKEN_RESET_PASSWORD = "RESET_PASSWORD";
	public static final String TOKEN_VERIFY_PHONE = "VERIFY_PHONE";
	// @regotp
	public static final String TOKEN_VERIFY_EMAIL = "VERIFY_EMAIL";

	// AuditLog.actionName
	public static final String ACTION_INSERT = "INSERT";
	public static final String ACTION_UPDATE = "UPDATE";
	public static final String ACTION_DELETE = "DELETE";

	// DmPartner.partnerType
	public static final String PARTNER_VEHICLE = "VEHICLE";
	public static final String PARTNER_HOTEL = "HOTEL";
	public static final String PARTNER_ATTRACTION = "ATTRACTION";
	public static final String PARTNER_VENUE = "VENUE";
	public static final String PARTNER_RESTAURANT = "RESTAURANT";
	public static final String PARTNER_INSURANCE = "INSURANCE";
	public static final String PARTNER_EVENT = "EVENT";
	public static final String PARTNER_OTHER = "OTHER";

	// DmPlace.placeType
	public static final String PLACE_ATTRACTION = "ATTRACTION";
	public static final String PLACE_HOTEL = "HOTEL";
	public static final String PLACE_VENUE = "VENUE";
	public static final String PLACE_RESTAURANT = "RESTAURANT";
	public static final String PLACE_OTHER = "OTHER";

	// Tour.tourType
	public static final String TOUR_TYPE_GROUP = "GROUP";
	public static final String TOUR_TYPE_FAMILY = "FAMILY";

	// Tour.status
	public static final String TOUR_DRAFT = "DRAFT";
	public static final String TOUR_PENDING = "PENDING";
	public static final String TOUR_APPROVED = "APPROVED";
	public static final String TOUR_REJECTED = "REJECTED";
	public static final String TOUR_PAUSED = "PAUSED";
	public static final String TOUR_SUSPENDED = "SUSPENDED";
	public static final String TOUR_DELETED = "DELETED";

	// Tour.pendingAction
	public static final String TOUR_ACTION_PAUSE = "PAUSE";
	public static final String TOUR_ACTION_DELETE = "DELETE";

	// Departure.status
	public static final String DEPARTURE_SCHEDULED = "SCHEDULED";
	public static final String DEPARTURE_RUNNING = "RUNNING";
	public static final String DEPARTURE_FINISHED = "FINISHED";
	public static final String DEPARTURE_CANCELLED = "CANCELLED";

	// TripAssignment.duty
	public static final String DUTY_GUIDE = "GUIDE";
	public static final String DUTY_STAFF = "STAFF";

	// Booking.status
	public static final String BOOKING_REQUESTED = "REQUESTED";
	public static final String BOOKING_HOLDING = "HOLDING";
	public static final String BOOKING_PENDING = "PENDING";
	public static final String BOOKING_CONFIRMED = "CONFIRMED";
	public static final String BOOKING_REJECTED = "REJECTED";
	public static final String BOOKING_CANCELLED = "CANCELLED";
	public static final String BOOKING_EXPIRED = "EXPIRED";

	// Notification.noticeType
	public static final String NOTICE_DELAY = "DELAY";
	public static final String NOTICE_SCHEDULE_CHANGE = "SCHEDULE_CHANGE";
	public static final String NOTICE_WEATHER = "WEATHER";
	public static final String NOTICE_EMERGENCY = "EMERGENCY";
	public static final String NOTICE_CANCEL = "CANCEL";
	public static final String NOTICE_REVIEW_REMINDER = "REVIEW_REMINDER";
	public static final String NOTICE_SOS = "SOS";
	public static final String NOTICE_BOOKING_INFO = "BOOKING_INFO";
	public static final String NOTICE_CHAT = "CHAT";
	public static final String NOTICE_GENERAL = "GENERAL";
	// @webpush: cập nhật sự kiện
	public static final String NOTICE_EVENT = "EVENT";

	// SupportMessage.messageType
	public static final String MESSAGE_TEXT = "TEXT";
	public static final String MESSAGE_IMAGE = "IMAGE";
	public static final String MESSAGE_LOCATION = "LOCATION";
	// SupportRequest.requestType
	// @guestchat: tài khoản chung cho khách chưa đăng nhập
	public static final String GUEST_EMAIL = "guest@antravel.invalid";
	// Tài khoản gửi tin trả lời tự động
	public static final String BOT_EMAIL = "bot@antravel.invalid";
	public static final String BOT_PREFIX = "Trả lời tự động: ";
	public static final String GUEST_PREFIX = "Khách vãng lai: ";

	public static final String REQUEST_TYPE_CHAT = "CHAT";
	public static final String REQUEST_TYPE_SOS = "SOS";

	// SupportRequest.status
	public static final String REQUEST_OPEN = "OPEN";
	public static final String REQUEST_IN_PROGRESS = "IN_PROGRESS";
	public static final String REQUEST_CLOSED = "CLOSED";

	// SosAlert.status
	public static final String SOS_NEW = "NEW";
	public static final String SOS_ACCEPTED = "ACCEPTED";
	public static final String SOS_RESOLVED = "RESOLVED";

	// FormTemplate.templateType
	public static final String TEMPLATE_CONTRACT = "CONTRACT";
	public static final String TEMPLATE_CONFIRM_MAIL = "CONFIRM_MAIL";
	public static final String TEMPLATE_REMIND_MAIL = "REMIND_MAIL";
	public static final String TEMPLATE_CANCEL_MAIL = "CANCEL_MAIL";
	public static final String TEMPLATE_REFUND_MAIL = "REFUND_MAIL";

	// BookingDocument.documentType
	public static final String DOCUMENT_CONTRACT = "CONTRACT";
	public static final String DOCUMENT_INVOICE = "INVOICE";

	// BookingDocument.status
	public static final String DOCUMENT_STATUS_ISSUED = "ISSUED";
	public static final String DOCUMENT_STATUS_SIGNED = "SIGNED";
	public static final String DOCUMENT_STATUS_CANCELLED = "CANCELLED";

	// EventPlan.status
	public static final String EVENT_DRAFT = "DRAFT";
	public static final String EVENT_PENDING = "PENDING";
	public static final String EVENT_APPROVED = "APPROVED";
	public static final String EVENT_REJECTED = "REJECTED";
	public static final String EVENT_PREPARING = "PREPARING";
	public static final String EVENT_RUNNING = "RUNNING";
	public static final String EVENT_COMPLETED = "COMPLETED";
	public static final String EVENT_CANCELLED = "CANCELLED";

	// EventTask.status
	public static final String TASK_TODO = "TODO";
	public static final String TASK_DOING = "DOING";
	public static final String TASK_DONE = "DONE";

	// AiSuggestion.taskType
	public static final String AI_TASK_PLANNING = "PLANNING";
	public static final String AI_TASK_CHECKLIST = "CHECKLIST";
	public static final String AI_TASK_RISK = "RISK";
	public static final String AI_TASK_SIMPLE = "SIMPLE";

	// AiSuggestion.status
	public static final String AI_DRAFT = "DRAFT";
	public static final String AI_ACCEPTED = "ACCEPTED";
	public static final String AI_REJECTED = "REJECTED";

	// TaxDeclaration.status
	public static final String TAX_DRAFT = "DRAFT";
	public static final String TAX_FILED = "FILED";

	// CashEntry.direction
	public static final String CASH_IN = "IN";
	public static final String CASH_OUT = "OUT";

	// CashEntry.entryType
	public static final String ENTRY_BOOKING = "BOOKING";
	public static final String ENTRY_REFUND = "REFUND";
	public static final String ENTRY_PARTNER = "PARTNER";
	public static final String ENTRY_COMMISSION = "COMMISSION";
	public static final String ENTRY_TAX = "TAX";
	public static final String ENTRY_EVENT = "EVENT";
	public static final String ENTRY_OTHER = "OTHER";

	// CashEntry.status
	public static final String CASH_STATUS_PENDING = "PENDING";
	public static final String CASH_STATUS_PAID = "PAID";
	public static final String CASH_STATUS_FAILED = "FAILED";

	// Article.status
	public static final String ARTICLE_DRAFT = "DRAFT";
	public static final String ARTICLE_PENDING = "PENDING";
	public static final String ARTICLE_APPROVED = "APPROVED";
	public static final String ARTICLE_REJECTED = "REJECTED";

	// ArticleComment.status
	public static final String COMMENT_VISIBLE = "VISIBLE";
	public static final String COMMENT_FLAGGED = "FLAGGED";
	public static final String COMMENT_HIDDEN = "HIDDEN";

	// TourReview.status
	public static final String REVIEW_VISIBLE = "VISIBLE";
	public static final String REVIEW_FLAGGED = "FLAGGED";
	public static final String REVIEW_HIDDEN = "HIDDEN";
}
