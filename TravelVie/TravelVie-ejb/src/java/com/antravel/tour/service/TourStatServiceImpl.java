//--------------------------- MAIN ---------------------------//
//  Filename	:	TourStatServiceImpl.java
//  Purpose		:	Cài đặt TourStatService
//  Create date	:	26/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.DmPlace;
import com.antravel.entity.Notification;
import com.antravel.entity.StopCheckin;
import com.antravel.entity.TourStop;
import com.antravel.entity.TripLocation;
import com.antravel.entity.UserAccount;
import com.antravel.support.service.NoticeService;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.Query;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Cài đặt TourStatService. Phạm vi dữ liệu theo người xem được ghép vào mọi
 * câu truy vấn qua lớp Conditions, nên không câu nào trả dữ liệu ngoài quyền.
 * @author Project Team
 */
@Stateless
public class TourStatServiceImpl extends AbstractService
		implements TourStatService {

	private static final String FROM_TRIP =
			" FROM Departure d, Tour t WHERE d.tourId = t.tourId";
	private static final String ORDER_BY_START =
			" ORDER BY d.startAt, d.departureId";

	@EJB
	private NoticeService noticeService;

	// Methods ---------------------------------------------------

	@Override
	public List<TripStat> findAssignedTrips(Integer userId) {
		Conditions where = new Conditions();
		where.add("d.departureId IN (SELECT a.departureId "
				+ "FROM TripAssignment a WHERE a.userId = ?)",
				requireStaff(userId).getUserId());
		List<TripStat> result = queryTrips(where,
				new HashMap<Integer, int[]>(), 0);
		Collections.reverse(result);
		return result;
	}

	@Override
	public List<TripStat> findTrips(Integer actorId, TourStatFilter filter) {
		return queryTrips(tripConditions(requireManager(actorId), filter),
				new HashMap<Integer, int[]>(), 0);
	}

	@Override
	public List<TripStat> findTripSeats(Integer actorId,
			TourStatFilter filter) {
		Conditions where = tripConditions(requireManager(actorId), filter);
		return queryTrips(where, querySeats(where), 0);
	}

	@Override
	public List<RunningTripStat> findRunningTrips(Integer actorId) {
		Conditions where = tripConditions(requireManager(actorId),
				TourStatFilter.ofStatus(IConstants.DEPARTURE_RUNNING));
		LocalDateTime now = LocalDateTime.now(TourRules.BUSINESS_ZONE);
		Map<Integer, DmPlace> places = new HashMap<Integer, DmPlace>();
		Map<Integer, List<TourStop>> stops =
				new HashMap<Integer, List<TourStop>>();
		for (Object[] row : rows(where.apply(em.createQuery(
				"SELECT s, p FROM TourStop s LEFT JOIN DmPlace p "
				+ "ON p.placeId = s.placeId WHERE s.tourId IN "
				+ "(SELECT d.tourId" + FROM_TRIP + where + ") "
				+ "ORDER BY s.dayNumber, s.stopOrder")))) {
			TourStop stop = (TourStop) row[0];
			places.put(stop.getPlaceId(), (DmPlace) row[1]);
			stops.computeIfAbsent(stop.getTourId(),
					key -> new ArrayList<TourStop>()).add(stop);
		}
		Map<Integer, List<StopCheckin>> checkins =
				new HashMap<Integer, List<StopCheckin>>();
		for (StopCheckin checkin : where.apply(em.createQuery(
				"SELECT c FROM StopCheckin c WHERE c.departureId IN "
				+ "(SELECT d.departureId" + FROM_TRIP + where + ")",
				StopCheckin.class)).getResultList()) {
			checkins.computeIfAbsent(checkin.getDepartureId(),
					key -> new ArrayList<StopCheckin>()).add(checkin);
		}
		Map<Integer, List<TripLocation>> tracks =
				new HashMap<Integer, List<TripLocation>>();
		for (TripLocation location : where.apply(em.createQuery(
				"SELECT l FROM TripLocation l WHERE l.departureId IN "
				+ "(SELECT d.departureId" + FROM_TRIP + where + ") "
				+ "ORDER BY l.recordedAt, l.locationId",
				TripLocation.class)).getResultList()) {
			tracks.computeIfAbsent(location.getDepartureId(),
					key -> new ArrayList<TripLocation>()).add(location);
		}

		List<TripStat> trips = queryTrips(where,
				new HashMap<Integer, int[]>(), 0);
		// Khóa "chuyến-hướng dẫn viên": số tin nhắn quản lý chưa đọc
		Map<String, Integer> unread = new HashMap<String, Integer>();
		for (Notification message : noticeService.findUnreadTripMessages(
				trips.stream().map(trip ->
						trip.getDeparture().getDepartureId()).toList())) {
			unread.merge(message.getDepartureId() + "-"
					+ message.getSenderId(), 1, Integer::sum);
		}
		Map<Integer, List<TripContact>> guides =
				new HashMap<Integer, List<TripContact>>();
		where.add("a.duty = ?", IConstants.DUTY_GUIDE);
		for (Object[] row : rows(where.apply(em.createQuery(
				"SELECT a.departureId, u.fullName, u.phone, u.email, u.userId "
				+ "FROM TripAssignment a, UserAccount u, Departure d, Tour t "
				+ "WHERE a.userId = u.userId "
				+ "AND a.departureId = d.departureId "
				+ "AND d.tourId = t.tourId" + where
				+ " ORDER BY u.fullName, u.userId")))) {
			guides.computeIfAbsent((Integer) row[0],
					key -> new ArrayList<TripContact>()).add(new TripContact(
							(Integer) row[4], (String) row[1],
							(String) row[2], (String) row[3],
							unread.getOrDefault(row[0] + "-" + row[4], 0)));
		}

		List<RunningTripStat> result = new ArrayList<RunningTripStat>();
		for (TripStat trip : trips) {
			Departure departure = trip.getDeparture();
			Integer id = departure.getDepartureId();
			result.add(new RunningTripStat(departure, trip.getTourName(),
					new TripItinerary(departure, stops.getOrDefault(
							departure.getTourId(), List.of()), places,
							checkins.getOrDefault(id, List.of())),
					tracks.getOrDefault(id, new ArrayList<TripLocation>()),
					guides.getOrDefault(id, List.of()), now));
		}
		result.sort(Comparator.comparingInt(RunningTripStat::getUrgency)
				.thenComparing(Comparator.comparingLong(
						RunningTripStat::getOverdueMinutes).reversed())
				.thenComparing(Comparator.comparingInt(
						RunningTripStat::getMaxDelayMinutes).reversed()));
		return result;
	}

	@Override
	public TourOverview findOverview(Integer actorId, Integer tourId,
			LocalDate fromDate, LocalDate toDate) {
		UserAccount actor = requireManager(actorId);
		TourStatFilter period = TourStatFilter.between(tourId, fromDate,
				toDate);
		Conditions next = tripConditions(actor,
				TourStatFilter.notStarted(tourId));
		Conditions checked = tripConditions(actor, period.withCheckin());
		long[] seats = sumSeats(tripConditions(actor,
				period.withoutCancelled()));
		return new TourOverview(countToursByStatus(actor, tourId),
				findTopPlaces(actor, tourId),
				queryTrips(next, querySeats(next), TourRules.STAT_TOP_LIMIT),
				countTripsByMonth(tripConditions(actor, period)),
				findWeekDelays(tripConditions(actor, period)),
				countTrips(tripConditions(actor,
						TourStatFilter.upcoming(tourId))),
				seats[0], seats[1], countTrips(checked));
	}

	@Override
	public List<GuideWorkload> findGuideWorkload(Integer actorId,
			YearMonth month) {
		check(month != null, "Vui lòng chọn tháng cần xem.");
		Conditions where = tripConditions(requireManager(actorId),
				TourStatFilter.all().withoutCancelled());
		where.add("a.duty = ?", IConstants.DUTY_GUIDE);
		// Chuyến kéo qua hai tháng được tính cho cả hai tháng
		where.add("d.startAt < ?", month.plusMonths(1).atDay(1)
				.atStartOfDay());
		where.add("d.endAt >= ?", month.atDay(1).atStartOfDay());

		Map<Integer, GuideWorkload> result =
				new LinkedHashMap<Integer, GuideWorkload>();
		for (UserAccount guide : em.createQuery(
				"SELECT u FROM UserAccount u WHERE u.roleName = :role "
				+ "AND u.status = :active ORDER BY u.fullName, u.userId",
				UserAccount.class)
				.setParameter("role", IConstants.ROLE_GUIDE)
				.setParameter("active", IConstants.USER_ACTIVE)
				.getResultList()) {
			result.put(guide.getUserId(), new GuideWorkload(
					guide.getUserId(), guide.getFullName()));
		}
		for (Object[] row : rows(where.apply(em.createQuery(
				"SELECT u.userId, u.fullName, d, t.tourName "
				+ "FROM TripAssignment a, UserAccount u, Departure d, Tour t "
				+ "WHERE a.userId = u.userId "
				+ "AND a.departureId = d.departureId "
				+ "AND d.tourId = t.tourId" + where + ORDER_BY_START)))) {
			// Người đã bị khóa vẫn hiện nếu còn chuyến trong tháng
			result.computeIfAbsent((Integer) row[0], id ->
					new GuideWorkload(id, (String) row[1]))
					.addTrip((Departure) row[2], (String) row[3]);
		}
		return new ArrayList<GuideWorkload>(result.values());
	}

	/**
	 * Lấy chuyến kèm tên tour.
	 * @param where Điều kiện
	 * @param seats Số chỗ đã bán và còn theo mã chuyến
	 * @param limit Số chuyến tối đa, 0 nếu lấy hết
	 * @return Danh sách chuyến
	 */
	private List<TripStat> queryTrips(Conditions where,
			Map<Integer, int[]> seats, int limit) {
		Query query = where.apply(em.createQuery("SELECT d, t.tourName"
				+ FROM_TRIP + where + ORDER_BY_START));
		if (limit > 0) {
			query.setMaxResults(limit);
		}
		List<TripStat> result = new ArrayList<TripStat>();
		for (Object[] row : rows(query)) {
			Departure departure = (Departure) row[0];
			int[] seat = seats.getOrDefault(departure.getDepartureId(),
					new int[] {0, 0});
			result.add(new TripStat(departure, (String) row[1], seat[0],
					seat[1]));
		}
		return result;
	}

	/**
	 * Số chỗ lấy từ vwDepartureSeat, cùng nguồn với countFreeSeats.
	 * @param where Điều kiện
	 * @return Số chỗ đã bán và còn theo mã chuyến
	 */
	private Map<Integer, int[]> querySeats(Conditions where) {
		Map<Integer, int[]> result = new HashMap<Integer, int[]>();
		for (Object[] row : rows(where.apply(em.createNativeQuery(
				"SELECT v.departureId, v.soldCount, v.freeCount "
				+ "FROM vwDepartureSeat v "
				+ "JOIN Departure d ON d.departureId = v.departureId "
				+ "JOIN Tour t ON t.tourId = d.tourId WHERE 1 = 1"
				+ where)))) {
			result.put(((Number) row[0]).intValue(), new int[] {
				((Number) row[1]).intValue(), ((Number) row[2]).intValue()});
		}
		return result;
	}

	private long[] sumSeats(Conditions where) {
		Object[] row = rows(where.apply(em.createNativeQuery(
				"SELECT SUM(v.soldCount), SUM(v.soldCount + v.freeCount) "
				+ "FROM vwDepartureSeat v "
				+ "JOIN Departure d ON d.departureId = v.departureId "
				+ "JOIN Tour t ON t.tourId = d.tourId WHERE 1 = 1"
				+ where))).get(0);
		return new long[] {toLong(row[0]), toLong(row[1])};
	}

	private long countTrips(Conditions where) {
		return toLong(where.apply(em.createQuery("SELECT COUNT(d.departureId)"
				+ FROM_TRIP + where)).getSingleResult());
	}

	private List<TourOverview.NameCount> countToursByStatus(
			UserAccount actor, Integer tourId) {
		Conditions where = tourConditions(actor, tourId);
		where.add("t.status <> ?", IConstants.TOUR_DELETED);
		return nameCounts(where.apply(em.createQuery(
				"SELECT t.status, COUNT(t.tourId) FROM Tour t WHERE 1 = 1"
				+ where + " GROUP BY t.status")));
	}

	private List<TourOverview.NameCount> findTopPlaces(UserAccount actor,
			Integer tourId) {
		Conditions where = tourConditions(actor, tourId);
		where.add("t.status <> ?", IConstants.TOUR_DELETED);
		return nameCounts(where.apply(em.createQuery(
				"SELECT p.placeName, COUNT(s.stopId) "
				+ "FROM TourStop s, DmPlace p, Tour t "
				+ "WHERE s.placeId = p.placeId AND s.tourId = t.tourId"
				+ where + " GROUP BY p.placeId, p.placeName "
				+ "ORDER BY COUNT(s.stopId) DESC, p.placeName"))
				.setMaxResults(TourRules.STAT_TOP_LIMIT));
	}

	private List<TourOverview.NameCount> nameCounts(Query query) {
		List<TourOverview.NameCount> result =
				new ArrayList<TourOverview.NameCount>();
		for (Object[] row : rows(query)) {
			result.add(new TourOverview.NameCount((String) row[0],
					toLong(row[1])));
		}
		return result;
	}

	private List<TourOverview.MonthCount> countTripsByMonth(
			Conditions where) {
		List<TourOverview.MonthCount> result =
				new ArrayList<TourOverview.MonthCount>();
		for (Object[] row : rows(where.apply(em.createQuery(
				"SELECT EXTRACT(YEAR FROM d.startAt), "
				+ "EXTRACT(MONTH FROM d.startAt), d.status, "
				+ "COUNT(d.departureId)" + FROM_TRIP + where
				+ " GROUP BY EXTRACT(YEAR FROM d.startAt), "
				+ "EXTRACT(MONTH FROM d.startAt), d.status")))) {
			result.add(new TourOverview.MonthCount(YearMonth.of(
					(int) toLong(row[0]), (int) toLong(row[1])),
					(String) row[2], toLong(row[3])));
		}
		return result;
	}

	/**
	 * Cộng check-in theo ngày ở CSDL rồi gộp thành tuần, vì cách đánh số tuần
	 * của CSDL phụ thuộc cấu hình máy chủ.
	 * @param where Điều kiện
	 * @return Độ trễ từng tuần có check-in
	 */
	private List<TourOverview.WeekDelay> findWeekDelays(Conditions where) {
		Map<LocalDate, TourOverview.WeekDelay> weeks =
				new TreeMap<LocalDate, TourOverview.WeekDelay>();
		for (Object[] row : rows(where.apply(em.createQuery(
				"SELECT EXTRACT(YEAR FROM c.checkedAt), "
				+ "EXTRACT(MONTH FROM c.checkedAt), "
				+ "EXTRACT(DAY FROM c.checkedAt), COUNT(c.stopId), "
				+ "SUM(CASE WHEN c.delayMinutes <= "
				+ IConstants.LATE_MINUTES + " THEN 1 ELSE 0 END), "
				+ "SUM(c.delayMinutes) "
				+ "FROM StopCheckin c, Departure d, Tour t "
				+ "WHERE c.departureId = d.departureId "
				+ "AND d.tourId = t.tourId "
				+ "AND c.delayMinutes IS NOT NULL" + where
				+ " GROUP BY EXTRACT(YEAR FROM c.checkedAt), "
				+ "EXTRACT(MONTH FROM c.checkedAt), "
				+ "EXTRACT(DAY FROM c.checkedAt)")))) {
			LocalDate week = LocalDate.of((int) toLong(row[0]),
					(int) toLong(row[1]), (int) toLong(row[2]))
					.with(DayOfWeek.MONDAY);
			weeks.merge(week, new TourOverview.WeekDelay(week,
					toLong(row[3]), toLong(row[4]), toLong(row[5])),
					TourOverview.WeekDelay::plus);
		}
		return new ArrayList<TourOverview.WeekDelay>(weeks.values());
	}

	/**
	 * Phạm vi tour theo người xem.
	 * @param actor Người xem
	 * @param tourId Mã tour, null nếu lấy mọi tour
	 * @return Điều kiện trên bảng Tour, tên tắt t
	 */
	private Conditions tourConditions(UserAccount actor, Integer tourId) {
		Conditions where = new Conditions();
		if (!IConstants.ROLE_ADMIN.equals(actor.getRoleName())) {
			where.add("t.creatorId = ?", actor.getUserId());
		}
		if (tourId != null) {
			where.add("t.tourId = ?", tourId);
		}
		return where;
	}

	/**
	 * Phạm vi chuyến theo người xem và bộ lọc.
	 * @param actor Người xem
	 * @param filter Bộ lọc
	 * @return Điều kiện trên Departure (d) và Tour (t)
	 */
	private Conditions tripConditions(UserAccount actor,
			TourStatFilter filter) {
		Conditions where = tourConditions(actor, filter.getTourId());
		if (filter.getFromTime() != null) {
			where.add("d.startAt >= ?", filter.getFromTime());
		}
		if (filter.getToTime() != null) {
			where.add("d.startAt < ?", filter.getToTime());
		}
		if (filter.getStatus() != null) {
			where.add("d.status = ?", filter.getStatus());
		}
		if (filter.isSkipCancelled()) {
			where.add("d.status <> ?", IConstants.DEPARTURE_CANCELLED);
		}
		if (filter.isCheckedOnly()) {
			where.add("d.departureId IN (SELECT k.departureId "
					+ "FROM StopCheckin k WHERE k.delayMinutes IS NOT NULL)");
		}
		return where;
	}

	/**
	 * Xác thực nhân sự có thể được phân công hoặc quản lý tour.
	 * @param actorId Mã người xem
	 * @return Tài khoản hợp lệ
	 */
	private UserAccount requireStaff(Integer actorId) {
		UserAccount actor = actorId == null
				? null : em.find(UserAccount.class, actorId);
		check(actor != null
				&& IConstants.USER_ACTIVE.equals(actor.getStatus())
				&& List.of(IConstants.ROLE_ADMIN, IConstants.ROLE_OPERATOR,
						IConstants.ROLE_GUIDE)
						.contains(actor.getRoleName()),
				TourRules.ERROR_FORBIDDEN);
		return actor;
	}

	/**
	 * Xác thực người tạo tour hoặc Admin.
	 * @param actorId Mã người xem
	 * @return Tài khoản hợp lệ
	 */
	private UserAccount requireManager(Integer actorId) {
		UserAccount actor = requireStaff(actorId);
		check(!IConstants.ROLE_GUIDE.equals(actor.getRoleName()),
				TourRules.ERROR_FORBIDDEN);
		return actor;
	}

	@SuppressWarnings("unchecked")
	private static List<Object[]> rows(Query query) {
		return query.getResultList();
	}

	private static long toLong(Object value) {
		return value == null ? 0 : ((Number) value).longValue();
	}

	/**
	 * Các điều kiện AND với tham số ?1, ?2... Cú pháp này dùng được cho cả
	 * JPQL và SQL thuần nên hai loại truy vấn luôn lọc giống nhau.
	 */
	private static final class Conditions {

		private final StringBuilder text = new StringBuilder();
		private final List<Object> values = new ArrayList<Object>();

		void add(String condition) {
			text.append(" AND ").append(condition);
		}

		void add(String condition, Object value) {
			values.add(value);
			text.append(" AND ").append(condition.replace("?",
					"?" + values.size()));
		}

		<Q extends Query> Q apply(Q query) {
			for (int i = 0; i < values.size(); i++) {
				query.setParameter(i + 1, values.get(i));
			}
			return query;
		}

		@Override
		public String toString() {
			return text.toString();
		}
	}
}
