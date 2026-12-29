//--------------------------- MAIN ---------------------------//
//  Filename	:	WorkScheduleController.java
//  Purpose		:	Backing bean của thời khóa biểu nhân viên
//  Create date	:	27/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.controller;

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.tour.service.WorkItem;
import com.antravel.tour.service.WorkScheduleService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Backing bean: thời khóa biểu theo tuần, dùng cho trang TR_ThoiKhoaBieu và
 * trang chủ của nhân viên.
 * @author Project Team
 */
@Named
@ViewScoped
public class WorkScheduleController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");
	private static final DateTimeFormatter DATE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

	// Private variables ---------------------------------------------

	@EJB
	private WorkScheduleService workScheduleService;

	private LocalDate monday;
	private LocalDate pickedDate;
	private WorkWeek week;
	private WorkItem nextItem;

	// Listeners -------------------------------------------------

	/**
	 * Mở tuần hiện tại.
	 */
	@PostConstruct
	public void initialize() {
		showWeek(today());
	}

	/**
	 * Chuyển sang tuần khác.
	 * @param step Số tuần, âm nếu lùi lại
	 */
	public void actionShiftWeek(int step) {
		showWeek(monday.plusWeeks(step));
	}

	public void actionThisWeek() {
		showWeek(today());
	}

	/**
	 * Mở tuần có việc gần nhất.
	 */
	public void actionNextWork() {
		showWeek(nextItem == null ? today()
				: nextItem.getStartAt().toLocalDate());
	}

	/**
	 * Mở tuần chứa ngày vừa chọn.
	 */
	public void onDatePick() {
		showWeek(pickedDate == null ? today() : pickedDate);
	}

	// Methods ---------------------------------------------------

	private static LocalDate today() {
		return LocalDate.now(BUSINESS_ZONE);
	}

	private void showWeek(LocalDate date) {
		monday = WorkWeek.mondayOf(date);
		pickedDate = null;
		nextItem = null;
		week = new WorkWeek(monday, List.of(), today());
		runAction(() -> {
			week = new WorkWeek(monday, workScheduleService.findWork(
					getCurrentUserId(), monday.atStartOfDay(),
					monday.plusWeeks(1).atStartOfDay()), today());
			if (week.isBlank()) {
				nextItem = workScheduleService.findNextWork(
						getCurrentUserId(),
						LocalDate.now(BUSINESS_ZONE).atStartOfDay());
			}
		}, null);
	}

	/**
	 * Trang xử lý của một việc.
	 * @param item Việc trên lịch
	 * @return Trang cần mở, rỗng nếu vai trò này không có trang xử lý
	 */
	public String linkOf(WorkItem item) {
		if (!item.isTour()) {
			return "/EV_CongViecCuaToi";
		}
		if (!IConstants.ROLE_GUIDE.equals(getCurrentRole())) {
			return "";
		}
		return isDone(item) ? "/TR_LichSuDanTour" : "/TR_ThucHienTour";
	}

	/**
	 * @param item Việc trên lịch
	 * @return Khóa chữ của trạng thái
	 */
	public String stateKey(WorkItem item) {
		return "work.state." + item.getState();
	}

	/**
	 * Mô tả đầy đủ khi rê chuột vì tên trên khối có thể bị rút gọn.
	 * @param item Việc trên lịch
	 * @return Tên, thời gian, trạng thái và ghi chú
	 */
	public String fullLabel(WorkItem item) {
		return item.getTitle() + "\n" + timeRange(item) + "\n"
				+ TourText.get(stateKey(item))
				+ (item.getDetail() == null || item.getDetail().isBlank()
						? "" : "\n" + item.getDetail());
	}

	/**
	 * @param item Việc trên lịch
	 * @return Giờ và ngày bắt đầu, kết thúc
	 */
	public String timeRange(WorkItem item) {
		return item.getStartAt().format(DATE_TIME_FORMAT) + " – "
				+ item.getEndAt().format(DATE_TIME_FORMAT);
	}

	public boolean isDone(WorkItem item) {
		return item.getState() == WorkItem.State.DONE;
	}

	// Getters and Setters ----------------------------------------

	public WorkWeek getWeek() {
		return week;
	}

	/**
	 * @return true nếu đang xem tuần hiện tại
	 */
	public boolean isThisWeek() {
		return monday.equals(WorkWeek.mondayOf(today()));
	}

	/**
	 * @return Việc gần nhất, chỉ có khi tuần đang xem không có việc
	 */
	public WorkItem getNextItem() {
		return nextItem;
	}

	public LocalDate getPickedDate() {
		return pickedDate;
	}

	public void setPickedDate(LocalDate pickedDate) {
		this.pickedDate = pickedDate;
	}
}
