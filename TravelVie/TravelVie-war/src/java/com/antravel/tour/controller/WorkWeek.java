//--------------------------- MAIN ---------------------------//
//  Filename	:	WorkWeek.java
//  Purpose		:	Sắp xếp việc trong tuần thành thời khóa biểu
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

import com.antravel.tour.service.WorkItem;
import java.io.Serializable;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * Thời khóa biểu một tuần: bảy cột ngày, trục dọc là giờ. Việc kéo qua nhiều
 * ngày được cắt thành từng khối theo ngày, việc trùng giờ được chia cột.
 * @author Project Team
 */
public final class WorkWeek implements Serializable {

	private static final long serialVersionUID = 1L;

	private static final DateTimeFormatter DAY_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM");
	private static final DateTimeFormatter DATE_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final DateTimeFormatter TIME_FORMAT =
			DateTimeFormatter.ofPattern("HH:mm");
	private static final int DAYS = 7;
	private static final int HOUR = 60;
	private static final int DAY_END = 24 * HOUR;
	private static final int DEFAULT_START_HOUR = 6;
	private static final int DEFAULT_END_HOUR = 20;
	private static final int HOUR_HEIGHT = 44;
	/** Việc ngắn hơn vẫn được chừa chỗ từng này phút để đọc được chữ. */
	private static final int MIN_BLOCK_MINUTES = 60;

	private final LocalDate monday;
	private final List<WorkItem> items;
	private final List<Day> days = new ArrayList<Day>();
	private int startHour = DEFAULT_START_HOUR;
	private int endHour = DEFAULT_END_HOUR;

	/**
	 * @param monday Thứ hai của tuần
	 * @param items Các việc có phần nằm trong tuần, theo giờ bắt đầu
	 * @param today Ngày hiện tại
	 */
	WorkWeek(LocalDate monday, List<WorkItem> items, LocalDate today) {
		this.monday = monday;
		this.items = items;
		for (int i = 0; i < DAYS; i++) {
			Day day = new Day(monday.plusDays(i), today);
			for (WorkItem item : items) {
				if (item.overlaps(day.date.atStartOfDay(),
						day.date.plusDays(1).atStartOfDay())) {
					day.blocks.add(new Block(item, day.date,
							isConflicted(item)));
				}
			}
			days.add(day);
		}
		fitHours();
		days.forEach(day -> arrange(day.blocks));
	}

	/**
	 * @param date Ngày bất kỳ
	 * @return Thứ hai của tuần chứa ngày đó
	 */
	static LocalDate mondayOf(LocalDate date) {
		return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
	}

	/**
	 * Chỉ báo trùng giữa các việc chưa xong, việc đã xong không cần xử lý nữa.
	 */
	private boolean isConflicted(WorkItem item) {
		return item.getState() != WorkItem.State.DONE
				&& items.stream().anyMatch(other -> other != item
						&& other.getState() != WorkItem.State.DONE
						&& other.overlaps(item.getStartAt(),
								item.getEndAt()));
	}

	/**
	 * Chia cột cho các khối trùng giờ trong một ngày. Mỗi cụm trùng nhau có
	 * số cột riêng nên khối đứng một mình vẫn rộng hết ngày.
	 */
	private void arrange(List<Block> blocks) {
		blocks.forEach(block -> block.clip(startHour * HOUR,
				endHour * HOUR));
		blocks.sort(Comparator.comparingInt((Block block) -> block.top)
				.thenComparingInt(block -> -block.bottom));
		List<Block> cluster = new ArrayList<Block>();
		int clusterEnd = 0;
		for (Block block : blocks) {
			if (block.top >= clusterEnd) {
				cluster.clear();
			}
			while (cluster.stream().anyMatch(other ->
					other.lane == block.lane
					&& other.layoutEnd() > block.top)) {
				block.lane++;
			}
			cluster.add(block);
			clusterEnd = Math.max(clusterEnd, block.layoutEnd());
			int lanes = cluster.stream().mapToInt(other -> other.lane)
					.max().getAsInt() + 1;
			cluster.forEach(other -> other.laneCount = lanes);
		}
	}

	/**
	 * Mở rộng khung giờ khi có việc bắt đầu sớm hoặc kết thúc muộn. Đoạn qua
	 * đêm không kéo dài khung giờ: việc xong lúc rạng sáng nằm ở hàng đầu.
	 */
	private void fitHours() {
		for (Day day : days) {
			for (Block block : day.blocks) {
				if (!block.continuesBefore) {
					startHour = Math.min(startHour, block.from / HOUR);
					endHour = Math.max(endHour, block.from / HOUR + 1);
				}
				if (!block.continuesAfter) {
					endHour = Math.max(endHour, (block.to - 1) / HOUR + 1);
				}
			}
		}
	}

	/**
	 * Vị trí của khối trong cột ngày, phần ngoài khung giờ bị cắt.
	 * @param block Khối
	 * @return Thuộc tính style
	 */
	public String blockStyle(Block block) {
		double total = (endHour - startHour) * HOUR;
		return String.format(Locale.ROOT,
				"top: %.3f%%; height: %.3f%%; left: %.3f%%; width: %.3f%%;",
				(block.top - startHour * HOUR) / total * 100,
				(block.bottom - block.top) / total * 100,
				block.lane * 100.0 / block.laneCount, 100.0 / block.laneCount);
	}

	public String getBodyStyle() {
		return "height: " + (endHour - startHour) * HOUR_HEIGHT + "px;"
				+ " --hours: " + (endHour - startHour) + ";";
	}

	/**
	 * @return Nhãn giờ của từng hàng
	 */
	public List<String> getHours() {
		return IntStream.range(startHour, endHour)
				.mapToObj(hour -> String.format("%02d:00", hour)).toList();
	}

	/**
	 * @return Khoảng ngày của tuần, ví dụ 28/12/2026 – 03/01/2027
	 */
	public String getLabel() {
		return monday.format(DATE_FORMAT) + " – "
				+ monday.plusDays(DAYS - 1).format(DATE_FORMAT);
	}

	public List<Day> getDays() {
		return days;
	}

	public boolean isBlank() {
		return items.isEmpty();
	}

	public long getTourCount() {
		return items.stream().filter(WorkItem::isTour).count();
	}

	public long getEventCount() {
		return items.size() - getTourCount();
	}

	/**
	 * @return true nếu trong tuần có việc trùng giờ
	 */
	public boolean isConflicted() {
		return items.stream().anyMatch(this::isConflicted);
	}

	/**
	 * Một cột ngày.
	 */
	public static final class Day implements Serializable {

		private static final long serialVersionUID = 1L;
		private final LocalDate date;
		private final boolean today;
		private final List<Block> blocks = new ArrayList<Block>();

		Day(LocalDate date, LocalDate today) {
			this.date = date;
			this.today = date.equals(today);
		}

		/**
		 * @return Khóa tên thứ, ví dụ mon
		 */
		public String getNameKey() {
			return "event.overview.weekday." + date.getDayOfWeek().name()
					.substring(0, 3).toLowerCase(Locale.ROOT);
		}

		public String getDateLabel() {
			return date.format(DAY_FORMAT);
		}

		public boolean isToday() {
			return today;
		}

		public List<Block> getBlocks() {
			return blocks;
		}
	}

	/**
	 * Phần của một việc nằm trong một ngày, tính bằng phút từ 0 giờ.
	 */
	public static final class Block implements Serializable {

		private static final long serialVersionUID = 1L;
		private final WorkItem item;
		private final boolean conflicted;
		private final boolean continuesBefore;
		private final boolean continuesAfter;
		private final int from;
		private final int to;
		private int top;
		private int bottom;
		private int lane;
		private int laneCount = 1;

		Block(WorkItem item, LocalDate date, boolean conflicted) {
			LocalDateTime start = date.atStartOfDay();
			LocalDateTime end = start.plusDays(1);
			this.item = item;
			this.conflicted = conflicted;
			this.continuesBefore = item.getStartAt().isBefore(start);
			this.continuesAfter = item.getEndAt().isAfter(end);
			this.from = continuesBefore ? 0 : minutes(start,
					item.getStartAt());
			this.to = continuesAfter ? DAY_END : minutes(start,
					item.getEndAt());
		}

		private static int minutes(LocalDateTime start, LocalDateTime time) {
			return (int) Duration.between(start, time).toMinutes();
		}

		/**
		 * Phần nhìn thấy trong khung giờ, tính bằng phút từ 0 giờ.
		 */
		private void clip(int start, int end) {
			top = Math.max(from, start);
			bottom = Math.max(top, Math.min(to, end));
		}

		private int layoutEnd() {
			return Math.max(bottom, top + MIN_BLOCK_MINUTES);
		}

		/**
		 * @return Giờ của việc trong ngày này, mũi tên khi còn kéo sang ngày
		 * khác, rỗng nếu việc chiếm cả ngày
		 */
		public String getTimeLabel() {
			String start = item.getStartAt().format(TIME_FORMAT);
			String end = item.getEndAt().format(TIME_FORMAT);
			if (continuesBefore && continuesAfter) {
				return "";
			}
			if (continuesBefore) {
				return "→ " + end;
			}
			return continuesAfter ? start + " →" : start + " – " + end;
		}

		/**
		 * @return Lớp CSS theo loại việc, trạng thái và phần kéo ngày khác
		 */
		public String getStyleClass() {
			return "work-block is-" + item.getKind() + " is-" + item.getState()
					+ (continuesBefore ? " is-from-before" : "")
					+ (continuesAfter ? " is-to-after" : "")
					+ (laneCount > 1 ? " is-narrow" : "")
					+ (conflicted ? " is-conflict" : "");
		}

		public WorkItem getItem() {
			return item;
		}

		public boolean isConflicted() {
			return conflicted;
		}
	}
}
