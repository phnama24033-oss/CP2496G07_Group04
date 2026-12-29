package com.antravel.event.controller;

import com.antravel.account.controller.AvatarStorage;
import com.antravel.common.BaseController;
import com.antravel.entity.EventTask;
import com.antravel.event.service.AssignedEventTaskView;
import com.antravel.event.service.EventTaskService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Two-week employee workload grid for event operations.
 * @author Project Team
 */
@Named
@ViewScoped
public class EventWorkloadController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final int DAY_COUNT = 14;
	private static final DateTimeFormatter DAY_FORMAT =
			DateTimeFormatter.ofPattern("EEE dd/MM", Locale.forLanguageTag("vi"));

	@EJB
	private EventTaskService eventTaskService;

	private List<LocalDate> dateList = new ArrayList<LocalDate>();
	private List<StaffRow> staffRowList = new ArrayList<StaffRow>();

	@PostConstruct
	public void load() {
		reload();
	}

	public void reload() {
		LocalDate firstDay = LocalDate.now();
		LocalDate endDate = firstDay.plusDays(DAY_COUNT);
		List<AssignedEventTaskView> assignments =
				new ArrayList<AssignedEventTaskView>();

		if (!runAction(() -> assignments.addAll(
				eventTaskService.findWorkload(getCurrentUserId(),
						firstDay, endDate)), null)) {
			staffRowList = new ArrayList<StaffRow>();
			return;
		}
		dateList = new ArrayList<LocalDate>();
		for (int day = 0; day < DAY_COUNT; day++) {
			dateList.add(firstDay.plusDays(day));
		}
		Map<Integer, StaffRow> rows = new LinkedHashMap<Integer, StaffRow>();
		String contextPath = FacesContext.getCurrentInstance()
				.getExternalContext().getRequestContextPath();
		for (AssignedEventTaskView assignment : assignments) {
			StaffRow row = rows.get(assignment.getAssigneeId());
			if (row == null) {
				row = new StaffRow(assignment.getAssigneeId(),
						assignment.getAssigneeName(),
						AvatarStorage.imageUrl(assignment.getAvatarUrl(),
								contextPath), dateList);
				rows.put(assignment.getAssigneeId(), row);
			}
			EventTask task = assignment.getTask();
			LocalDate taskStart = task.getStartAt().toLocalDate();
			LocalDate taskEnd = task.getEndAt().minusNanos(1).toLocalDate();
			for (CalendarCell cell : row.getCellList()) {
				if (!cell.getDate().isBefore(taskStart)
						&& !cell.getDate().isAfter(taskEnd)) {
					cell.getTaskList().add(assignment);
				}
			}
		}
		staffRowList = new ArrayList<StaffRow>(rows.values());
	}

	public String dayLabel(LocalDate date) {
		return date.format(DAY_FORMAT);
	}

	public List<LocalDate> getDateList() {
		return dateList;
	}

	public List<StaffRow> getStaffRowList() {
		return staffRowList;
	}

	public static class StaffRow implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Integer userId;
		private final String name;
		private final String avatarUrl;
		private final String initials;
		private final List<CalendarCell> cellList =
				new ArrayList<CalendarCell>();

		StaffRow(Integer userId, String name, String avatarUrl,
				List<LocalDate> dates) {
			this.userId = userId;
			this.name = name;
			this.avatarUrl = avatarUrl;
			this.initials = name == null || name.trim().isEmpty() ? "?"
					: name.trim().substring(0, 1).toUpperCase(Locale.ROOT);
			for (LocalDate date : dates) {
				cellList.add(new CalendarCell(date));
			}
		}

		public Integer getUserId() { return userId; }
		public String getName() { return name; }
		public String getAvatarUrl() { return avatarUrl; }
		public String getInitials() { return initials; }
		public List<CalendarCell> getCellList() { return cellList; }
	}

	public static class CalendarCell implements Serializable {

		private static final long serialVersionUID = 1L;
		private final LocalDate date;
		private final List<AssignedEventTaskView> taskList =
				new ArrayList<AssignedEventTaskView>();

		CalendarCell(LocalDate date) {
			this.date = date;
		}

		public LocalDate getDate() { return date; }
		public List<AssignedEventTaskView> getTaskList() { return taskList; }
		public boolean isBusy() { return !taskList.isEmpty(); }
	}
}
