//--------------------------- MAIN ---------------------------//
//  Filename	:	TourPlanner.java
//  Purpose		:	Thuật toán ghép lịch trình, tính giá và tìm cảnh báo
//  Create date	:	31/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.common.BusinessRules;
import com.antravel.common.IConstants;
import com.antravel.entity.DmPlace;
import com.antravel.entity.DmVehicle;
import com.antravel.entity.TourDay;
import com.antravel.entity.TourStop;
import com.antravel.tour.service.TourPlanWarning.Level;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Tính phương án tour từ dữ liệu danh mục đã nạp sẵn. Không truy cập cơ sở dữ
 * liệu nên kiểm thử được độc lập.
 * @author Project Team
 */
final class TourPlanner {

	private static final BigDecimal HUNDRED = new BigDecimal("100");
	private static final BigDecimal PRICE_STEP = new BigDecimal("10000");
	private static final double EARTH_RADIUS_KM = 6371;
	/** Đường bộ thường dài hơn đường chim bay khoảng 30%. */
	private static final double ROAD_FACTOR = 1.3;
	private static final double SPEED_KMH = 45;
	private static final double NEARBY_KM = 25;
	private static final int UNKNOWN_TRAVEL_MINUTES = 30;
	private static final int LONG_TRAVEL_MINUTES = 180;
	private static final int DAY_START = 8 * 60;
	private static final int LUNCH_EARLIEST = 11 * 60;
	private static final int LUNCH_LATEST = 13 * 60;
	private static final int CHECKIN_EARLIEST = 14 * 60;
	private static final int DINNER_EARLIEST = 18 * 60;
	private static final int DAY_LATEST = 21 * 60;
	private static final int MEAL_MINUTES = 75;
	private static final int CHECKIN_MINUTES = 30;
	private static final int TIME_STEP = 15;
	private static final int GUESTS_PER_ROOM = 2;
	private static final int MAX_ATTRACTIONS_PER_DAY = 4;
	private static final int MIN_FILL_PERCENT = 60;
	private static final int MIN_SIMILAR_TOURS = 3;
	private static final int MARKET_GAP_PERCENT = 25;
	private static final int MAX_NAMED_PROVINCES = 3;

	private static final Map<MonthDay, String> HOLIDAYS = Map.of(
			MonthDay.of(1, 1), "Tết Dương lịch",
			MonthDay.of(4, 30), "lễ 30/4 - 1/5",
			MonthDay.of(5, 1), "lễ 30/4 - 1/5",
			MonthDay.of(9, 2), "lễ Quốc khánh");
	/** Mùng 1 Tết Âm lịch, cần bổ sung khi mở chuyến cho các năm sau. */
	private static final List<LocalDate> LUNAR_NEW_YEARS = List.of(
			LocalDate.of(2027, 2, 6), LocalDate.of(2028, 1, 26),
			LocalDate.of(2029, 2, 13));

	private final TourPlanRequest request;
	private final String tourType;
	private final Map<Integer, DmPlace> places =
			new LinkedHashMap<Integer, DmPlace>();
	private final List<DmVehicle> vehicles;
	private final Set<Integer> busyVehicleIds;
	private final Integer freeGuideCount;
	private final List<BigDecimal> similarPrices;

	/**
	 * @param request Tiêu chí đã kiểm tra hợp lệ
	 * @param tourType Loại tour
	 * @param places Địa điểm đang hiện trong danh mục, ưu tiên cao xếp trước
	 * @param vehicles Phương tiện đang hoạt động
	 * @param busyVehicleIds Xe đã xếp chuyến trong ngày đi dự kiến
	 * @param freeGuideCount Số hướng dẫn viên rảnh, null nếu chưa chọn ngày
	 * @param similarPrices Giá các tour đang bán cùng loại, cùng số ngày
	 */
	TourPlanner(TourPlanRequest request, String tourType,
			Collection<DmPlace> places, List<DmVehicle> vehicles,
			Set<Integer> busyVehicleIds, Integer freeGuideCount,
			List<BigDecimal> similarPrices) {
		this.request = request;
		this.tourType = tourType;
		for (DmPlace place : places) {
			this.places.put(place.getPlaceId(), place);
		}
		this.vehicles = vehicles.stream()
				.filter(vehicle -> vehicle.getSeatCount() != null
						&& vehicle.getSeatCount() > 0)
				.sorted(Comparator.comparing(DmVehicle::getSeatCount))
				.toList();
		this.busyVehicleIds = busyVehicleIds;
		this.freeGuideCount = freeGuideCount;
		this.similarPrices = similarPrices.stream().sorted().toList();
	}

	// Tạo phương án ----------------------------------------------

	/**
	 * Tạo phương án cho từng mức dịch vụ, bỏ phương án trùng giá vì danh mục
	 * không đủ địa điểm để tạo khác biệt.
	 * @return Các phương án, giá tăng dần, có một phương án khuyên dùng
	 */
	List<TourPlan> suggest() {
		List<TourPlan> plans = new ArrayList<TourPlan>();
		for (TourPlanTier tier : TourPlanTier.values()) {
			TourPlan plan = build(tier);
			if (plans.stream().noneMatch(other ->
					other.price.compareTo(plan.price) == 0)) {
				plans.add(plan);
			}
		}
		// Không phương án nào vừa ngân sách thì khuyên phương án vượt ít nhất
		plans.stream().min(Comparator.comparing(TourPlan::getDangerCount)
				.thenComparing(TourPlan::isOverBudget)
				.thenComparing(plan -> plan.overBudget ? plan.price
						: BigDecimal.ZERO)
				.thenComparing(plan -> plan.tier != TourPlanTier.STANDARD))
				.ifPresent(plan -> plan.recommended = true);
		plans.sort(Comparator.comparing(TourPlan::getPrice));
		return plans;
	}

	private TourPlan build(TourPlanTier tier) {
		int dayCount = request.getDurationDays();
		int wanted = tier.getAttractionsPerDay() * dayCount;
		List<DmPlace> attractions = sortByRoute(pickAttractions(wanted));
		TourPlan plan = new TourPlan(tier, new ArrayList<TourDay>(),
				new ArrayList<TourStop>());
		if (attractions.size() < wanted) {
			plan.warn(Level.WARNING, "Danh mục chỉ có " + attractions.size()
					+ " điểm tham quan phù hợp, mức " + tier.getLabel()
					+ " cần " + wanted + " điểm cho " + dayCount
					+ " ngày. Hãy nhờ quản trị viên bổ sung địa điểm hoặc "
					+ "giảm số ngày.");
		}

		Set<Integer> usedRestaurants = new HashSet<Integer>();
		DmPlace start = null;
		int next = 0;
		for (int number = 1; number <= dayCount; number++) {
			int remainingDays = dayCount - number + 1;
			int size = (attractions.size() - next + remainingDays - 1)
					/ remainingDays;
			DayBuilder day = new DayBuilder(plan, number, start,
					usedRestaurants);
			start = day.fill(attractions.subList(next, next + size),
					number == dayCount);
			next += size;
		}

		String provinces = request.getProvinces().stream()
				.limit(MAX_NAMED_PROVINCES)
				.collect(Collectors.joining(" - "));
		String duration = dayCount + " ngày"
				+ (dayCount > 1 ? " " + (dayCount - 1) + " đêm" : "");
		plan.tourName = shorten("Khám phá " + provinces + " " + duration
				+ " - " + tier.getLabel(), TourRules.MAX_NAME_LENGTH);
		evaluate(plan, null);
		plan.description = describe(plan, duration);
		return plan;
	}

	/**
	 * Chọn lần lượt mỗi tỉnh một điểm để tỉnh nào đã chọn cũng được ghé. Nơi
	 * không đủ sức chứa chỉ dùng khi hết nơi khác.
	 * @param wanted Số điểm cần
	 * @return Các điểm tham quan ưu tiên cao nhất
	 */
	private List<DmPlace> pickAttractions(int wanted) {
		List<List<DmPlace>> byProvince = new ArrayList<List<DmPlace>>();
		for (String province : request.getProvinces()) {
			byProvince.add(findPlaces(IConstants.PLACE_ATTRACTION).stream()
					.filter(place -> province.equals(place.getProvince()))
					.sorted(Comparator.comparing(place -> !hasRoom(place)))
					.toList());
		}
		List<DmPlace> picked = new ArrayList<DmPlace>();
		boolean found = true;
		for (int i = 0; found && picked.size() < wanted; i++) {
			found = false;
			for (List<DmPlace> group : byProvince) {
				if (i < group.size() && picked.size() < wanted) {
					picked.add(group.get(i));
					found = true;
				}
			}
		}
		return picked;
	}

	/**
	 * Xếp điểm theo thứ tự gần nhau nhất để giảm quãng đường quay lại.
	 * @param source Các điểm chưa xếp
	 * @return Các điểm theo thứ tự ghé
	 */
	private List<DmPlace> sortByRoute(List<DmPlace> source) {
		List<DmPlace> remaining = new ArrayList<DmPlace>(source);
		List<DmPlace> route = new ArrayList<DmPlace>();
		while (!remaining.isEmpty()) {
			DmPlace last = route.isEmpty() ? null
					: route.get(route.size() - 1);
			DmPlace nearest = last == null ? remaining.get(0)
					: remaining.stream().min(Comparator.comparingInt(
							place -> travelMinutes(last, place)))
							.orElseThrow();
			remaining.remove(nearest);
			route.add(nearest);
		}
		return route;
	}

	private List<DmPlace> findPlaces(String placeType) {
		return places.values().stream()
				.filter(place -> placeType.equals(place.getPlaceType())
						&& request.getProvinces().contains(
								place.getProvince()))
				.toList();
	}

	/**
	 * Các nơi đủ sức chứa; nếu không nơi nào đủ thì trả về tất cả và để bước
	 * cảnh báo nhắc người dùng.
	 */
	private List<DmPlace> findSuitable(String placeType) {
		List<DmPlace> all = findPlaces(placeType);
		List<DmPlace> enough = all.stream()
				.filter(this::hasRoom).toList();
		return enough.isEmpty() ? all : enough;
	}

	private boolean hasRoom(DmPlace place) {
		return place.getCapacity() == null
				|| place.getCapacity() >= request.getGuestCount();
	}

	private DmPlace pickHotel(DmPlace from) {
		return findSuitable(IConstants.PLACE_HOTEL).stream()
				.min(Comparator.comparingInt(
						place -> travelMinutes(from, place)))
				.orElse(null);
	}

	/**
	 * Chọn nhà hàng gần đó, chưa ăn trước, theo mức giá của phương án.
	 */
	private DmPlace pickRestaurant(TourPlanTier tier, DmPlace from,
			Set<Integer> used) {
		List<DmPlace> options = findSuitable(IConstants.PLACE_RESTAURANT);
		if (options.isEmpty()) {
			return null;
		}
		List<DmPlace> nearby = options.stream().filter(place -> {
			Double distance = roadKm(from, place);
			return distance == null || distance <= NEARBY_KM;
		}).toList();
		if (nearby.isEmpty()) {
			return options.stream().min(Comparator.comparingInt(
					place -> travelMinutes(from, place))).orElseThrow();
		}
		List<DmPlace> fresh = nearby.stream()
				.filter(place -> !used.contains(place.getPlaceId())).toList();
		List<DmPlace> sorted = (fresh.isEmpty() ? nearby : fresh).stream()
				.sorted(Comparator.comparing(this::mealPriceOf)).toList();
		int index = tier == TourPlanTier.ECONOMY ? 0
				: tier == TourPlanTier.PREMIUM ? sorted.size() - 1
				: sorted.size() / 2;
		return sorted.get(index);
	}

	private String describe(TourPlan plan, String duration) {
		List<String> visited = plan.stops.stream()
				.map(stop -> places.get(stop.getPlaceId()))
				.filter(place -> IConstants.PLACE_ATTRACTION.equals(
						place.getPlaceType()))
				.map(DmPlace::getPlaceName).distinct().toList();
		long meals = countStops(plan, IConstants.PLACE_RESTAURANT);
		StringBuilder text = new StringBuilder("Hành trình ")
				.append(duration).append(" tại ")
				.append(String.join(", ", request.getProvinces()))
				.append('.');
		if (!visited.isEmpty()) {
			text.append(" Điểm tham quan: ")
					.append(String.join(", ", visited)).append('.');
		}
		text.append(" Giá gồm xe đưa đón");
		if (!visited.isEmpty()) {
			text.append(", vé tham quan");
		}
		if (meals > 0) {
			text.append(", ").append(meals).append(" bữa ăn");
		}
		if (countStops(plan, IConstants.PLACE_HOTEL) > 0) {
			text.append(", ").append(plan.days.size() - 1)
					.append(" đêm khách sạn");
		}
		text.append(" và hướng dẫn viên. Bảo hiểm du lịch chọn thêm khi "
				+ "đặt chỗ.");
		return shorten(text.toString(), TourRules.MAX_DESCRIPTION_LENGTH);
	}

	// Tính giá ---------------------------------------------------

	/**
	 * Tính giá vốn, giá đề xuất và cảnh báo của một lịch trình.
	 * @param plan Phương án đã có ngày và điểm dừng
	 * @param currentPrice Giá người dùng đang nhập, null khi tạo gợi ý
	 */
	void evaluate(TourPlan plan, BigDecimal currentPrice) {
		plan.placeNames = plan.stops.stream()
				.map(stop -> places.get(stop.getPlaceId()))
				.filter(place -> place != null)
				.collect(Collectors.toMap(DmPlace::getPlaceId,
						DmPlace::getPlaceName, (first, second) -> first,
						HashMap::new));
		int guests = request.getGuestCount();
		Fleet fleet = pickFleet(guests);
		plan.guestCount = guests;
		plan.vehicleLabel = fleet.label();
		plan.lines.addAll(costLines(plan, guests, fleet));
		BigDecimal total = sum(plan.lines);
		plan.costPerGuest = perGuest(total, guests);
		plan.price = sellingPrice(total, guests);
		plan.commissionPerGuest = percentOf(plan.price,
				BusinessRules.COMMISSION_RATE_PERCENT);
		plan.profitPerGuest = plan.price.subtract(plan.commissionPerGuest)
				.subtract(plan.costPerGuest);
		plan.breakEvenGuests = findBreakEven(plan, fleet);

		boolean pricing = currentPrice != null && currentPrice.signum() > 0;
		checkCatalog(plan);
		checkTimes(plan);
		checkFleet(plan, fleet);
		checkCalendar(plan);
		checkBudget(plan, pricing ? currentPrice : plan.price);
		checkMarket(plan, pricing ? currentPrice : plan.price);
		if (pricing) {
			checkCurrentPrice(plan, currentPrice);
		}
		plan.sortWarnings();
	}

	private List<TourPlanLine> costLines(TourPlan plan, int guests,
			Fleet fleet) {
		int days = plan.days.size();
		int nights = Math.max(0, days - 1);
		BigDecimal people = BigDecimal.valueOf(guests);
		List<TourPlanLine> lines = new ArrayList<TourPlanLine>();
		lines.add(new TourPlanLine("Xe đưa đón", fleet.seats() + " chỗ × "
				+ days + " ngày × " + money(request.getSeatPrice()),
				request.getSeatPrice().multiply(BigDecimal.valueOf(
						(long) fleet.seats() * days)), true));
		if (nights > 0) {
			int rooms = (guests + GUESTS_PER_ROOM - 1) / GUESTS_PER_ROOM;
			BigDecimal room = round(request.getRoomPrice()
					.multiply(plan.tier.getHotelFactor()));
			lines.add(new TourPlanLine("Khách sạn", rooms + " phòng đôi × "
					+ nights + " đêm × " + money(room), room.multiply(
							BigDecimal.valueOf((long) rooms * nights)),
					true));
		}
		long visits = countStops(plan, IConstants.PLACE_ATTRACTION);
		if (visits > 0) {
			lines.add(new TourPlanLine("Vé tham quan", visits + " điểm × "
					+ guests + " khách × " + money(request.getTicketPrice()),
					request.getTicketPrice().multiply(people)
							.multiply(BigDecimal.valueOf(visits)), true));
		}
		addMealLine(plan, guests, lines);
		lines.add(new TourPlanLine("Nước uống, cầu đường", guests
				+ " khách × " + days + " ngày × "
				+ money(request.getOtherPrice()),
				request.getOtherPrice().multiply(people)
						.multiply(BigDecimal.valueOf(days)), true));
		BigDecimal reserve = percentOf(sum(lines), request.getReserveRate());
		if (reserve.signum() > 0) {
			lines.add(new TourPlanLine("Dự phòng phát sinh",
					request.getReserveRate().stripTrailingZeros()
							.toPlainString() + "% các khoản trên",
					reserve, true));
		}
		return lines;
	}

	private void addMealLine(TourPlan plan, int guests,
			List<TourPlanLine> lines) {
		BigDecimal perGuest = BigDecimal.ZERO;
		int count = 0;
		boolean estimated = false;
		for (TourStop stop : plan.stops) {
			DmPlace place = places.get(stop.getPlaceId());
			if (place != null && IConstants.PLACE_RESTAURANT.equals(
					place.getPlaceType())) {
				perGuest = perGuest.add(mealPriceOf(place));
				estimated |= !hasMealPrice(place);
				count++;
			}
		}
		if (count > 0) {
			lines.add(new TourPlanLine("Ăn uống", count + " bữa, "
					+ money(perGuest) + "/khách × " + guests + " khách",
					perGuest.multiply(BigDecimal.valueOf(guests)),
					estimated));
		}
	}

	/**
	 * Giá bán đủ bù chi phí, hoa hồng hướng dẫn viên và lợi nhuận. Hoa hồng và
	 * lợi nhuận tính trên giá bán nên phải chia, không cộng thêm phần trăm.
	 */
	private BigDecimal sellingPrice(BigDecimal totalCost, int guests) {
		BigDecimal kept = HUNDRED
				.subtract(BusinessRules.COMMISSION_RATE_PERCENT)
				.subtract(request.getProfitRate());
		BigDecimal steps = totalCost.multiply(HUNDRED).divide(
				kept.multiply(BigDecimal.valueOf(guests))
						.multiply(PRICE_STEP), 0, RoundingMode.CEILING);
		return steps.multiply(PRICE_STEP);
	}

	private int findBreakEven(TourPlan plan, Fleet fleet) {
		for (int guests = 1; guests <= Math.max(fleet.seats(),
				plan.guestCount); guests++) {
			BigDecimal income = plan.price.subtract(plan.commissionPerGuest)
					.multiply(BigDecimal.valueOf(guests));
			if (income.compareTo(sum(costLines(plan, guests, fleet))) >= 0) {
				return guests;
			}
		}
		return 0;
	}

	/**
	 * Chọn xe nhỏ nhất đủ chỗ và còn trống trong ngày đi.
	 */
	private Fleet pickFleet(int guests) {
		if (vehicles.isEmpty()) {
			return new Fleet("Chưa có xe trong danh mục", guests, 1, true);
		}
		DmVehicle fallback = null;
		for (DmVehicle vehicle : vehicles) {
			if (vehicle.getSeatCount() < guests) {
				continue;
			}
			if (!busyVehicleIds.contains(vehicle.getVehicleId())) {
				return new Fleet(vehicleLabel(vehicle),
						vehicle.getSeatCount(), 1, true);
			}
			fallback = fallback == null ? vehicle : fallback;
		}
		if (fallback != null) {
			return new Fleet(vehicleLabel(fallback),
					fallback.getSeatCount(), 1, false);
		}
		int largest = vehicles.get(vehicles.size() - 1).getSeatCount();
		int count = (guests + largest - 1) / largest;
		return new Fleet(count + " xe " + largest + " chỗ",
				count * largest, count, true);
	}

	private static String vehicleLabel(DmVehicle vehicle) {
		String seats = vehicle.getSeatCount() + " chỗ";
		String name = vehicle.getVehicleName();
		return name.contains(seats) ? name : name + " (" + seats + ")";
	}

	// Cảnh báo ---------------------------------------------------

	private void checkCatalog(TourPlan plan) {
		int guests = plan.guestCount;
		Set<Integer> seen = new HashSet<Integer>();
		for (TourStop stop : plan.stops) {
			String where = "Ngày " + stop.getDayNumber() + ", điểm dừng "
					+ stop.getStopOrder() + ": ";
			if (stop.getPlaceId() == null) {
				plan.warn(Level.DANGER, where + "chưa chọn địa điểm.");
				continue;
			}
			DmPlace place = places.get(stop.getPlaceId());
			if (place == null) {
				plan.warn(Level.WARNING, where + "địa điểm đã bị ẩn khỏi "
						+ "danh mục, nên thay bằng nơi khác.");
				continue;
			}
			boolean first = seen.add(place.getPlaceId());
			if (!first && IConstants.PLACE_ATTRACTION.equals(
					place.getPlaceType())) {
				plan.warn(Level.WARNING, where + place.getPlaceName()
						+ " đã có trong lịch trình trước đó.");
			}
			if (first && place.getCapacity() != null
					&& place.getCapacity() < guests) {
				plan.warn(Level.WARNING, place.getPlaceName()
						+ " chỉ chứa " + place.getCapacity()
						+ " người, đoàn dự kiến " + guests + " khách.");
			}
			if (first && (place.getLatitude() == null
					|| place.getLongitude() == null)) {
				plan.warn(Level.INFO, place.getPlaceName() + " chưa có tọa "
						+ "độ nên không tính được quãng đường.");
			}
		}
		for (TourDay day : plan.days) {
			List<TourStop> stops = plan.stopsOf(day.getDayNumber());
			String prefix = "Ngày " + day.getDayNumber() + " ";
			if (stops.isEmpty()) {
				plan.warn(Level.DANGER, prefix + "chưa có điểm dừng nên "
						+ "không gửi duyệt được.");
				continue;
			}
			long visits = countType(stops, IConstants.PLACE_ATTRACTION);
			if (visits == 0) {
				plan.warn(Level.WARNING, prefix
						+ "không có điểm tham quan nào.");
			} else if (visits > MAX_ATTRACTIONS_PER_DAY) {
				plan.warn(Level.WARNING, prefix + "có " + visits
						+ " điểm tham quan, lịch quá dày.");
			}
			if (countType(stops, IConstants.PLACE_RESTAURANT) == 0) {
				plan.warn(Level.WARNING, prefix + "chưa có nhà hàng, giá "
						+ "chưa gồm bữa ăn của ngày này.");
			}
		}
		long nights = plan.days.size() - 1L;
		if (nights > countStops(plan, IConstants.PLACE_HOTEL)) {
			plan.warn(Level.WARNING, "Tour có " + nights + " đêm nhưng lịch "
					+ "trình thiếu điểm dừng khách sạn. Tiền phòng vẫn được "
					+ "tính vào giá.");
		}
	}

	private void checkTimes(TourPlan plan) {
		TourStop previous = null;
		for (TourDay day : plan.days) {
			for (TourStop stop : plan.stopsOf(day.getDayNumber())) {
				checkLeg(plan, previous, stop);
				previous = stop;
			}
			if (previous != null && previous.getPlannedTime() != null
					&& day.getDayNumber().equals(previous.getDayNumber())
					&& previous.getPlannedTime().isAfter(
							clock(DAY_LATEST))) {
				plan.warn(Level.WARNING, "Ngày " + day.getDayNumber()
						+ " có điểm dừng sau 21:00, khách dễ mệt.");
			}
		}
	}

	private void checkLeg(TourPlan plan, TourStop from, TourStop to) {
		if (to.getPlannedTime() == null) {
			plan.warn(Level.DANGER, "Ngày " + to.getDayNumber()
					+ ", điểm dừng " + to.getStopOrder()
					+ ": chưa nhập giờ dự kiến.");
		}
		DmPlace start = from == null ? null : places.get(from.getPlaceId());
		DmPlace end = places.get(to.getPlaceId());
		Double distance = roadKm(start, end);
		if (distance == null) {
			return;
		}
		int minutes = travelMinutes(start, end);
		String leg = "Ngày " + to.getDayNumber() + ": "
				+ start.getPlaceName() + " đến " + end.getPlaceName()
				+ " khoảng " + Math.round(distance) + " km, cần "
				+ minutes + " phút";
		boolean sameDay = to.getDayNumber().equals(from.getDayNumber());
		if (sameDay && from.getPlannedTime() != null
				&& to.getPlannedTime() != null) {
			int gap = to.getPlannedTime().toSecondOfDay() / 60
					- from.getPlannedTime().toSecondOfDay() / 60;
			if (gap <= 0) {
				plan.warn(Level.DANGER, "Ngày " + to.getDayNumber()
						+ ": giờ của điểm dừng " + to.getStopOrder()
						+ " phải sau điểm dừng " + from.getStopOrder()
						+ ".");
				return;
			}
			if (gap < minutes) {
				plan.warn(Level.WARNING, leg + " nhưng lịch chỉ dành "
						+ gap + " phút.");
				return;
			}
		}
		if (minutes > LONG_TRAVEL_MINUTES) {
			plan.warn(Level.WARNING, leg + ", chặng xe quá dài.");
		}
	}

	private void checkFleet(TourPlan plan, Fleet fleet) {
		int guests = plan.guestCount;
		if (vehicles.isEmpty()) {
			plan.warn(Level.DANGER, "Danh mục chưa có xe đang hoạt động nên "
					+ "chưa mở chuyến được.");
			return;
		}
		if (fleet.count() > 1) {
			plan.warn(Level.DANGER, "Không có xe nào đủ " + guests
					+ " chỗ. Mỗi chuyến chỉ xếp được một xe, hãy chia thành "
					+ fleet.count() + " chuyến hoặc giảm số khách.");
		} else if (!fleet.free()) {
			plan.warn(Level.DANGER, "Các xe đủ " + guests + " chỗ đều đã xếp "
					+ "chuyến khác trong ngày đi dự kiến. Hãy đổi ngày.");
		}
		int percent = guests * 100 / fleet.seats();
		if (percent < MIN_FILL_PERCENT) {
			plan.warn(Level.WARNING, "Đoàn chỉ lấp " + percent + "% xe "
					+ fleet.seats() + " chỗ nên tiền xe mỗi khách cao.");
		}
		if (IConstants.TOUR_TYPE_FAMILY.equals(tourType)
				&& guests > BusinessRules.MAX_PASSENGERS_PER_BOOKING) {
			plan.warn(Level.WARNING, "Mỗi đơn đặt tối đa "
					+ BusinessRules.MAX_PASSENGERS_PER_BOOKING
					+ " khách, tour gia đình " + guests
					+ " khách phải đặt nhiều đơn.");
		}
	}

	private void checkCalendar(TourPlan plan) {
		LocalDate start = request.getStartDate();
		if (start == null) {
			plan.warn(Level.INFO, "Chưa chọn ngày đi dự kiến nên chưa kiểm "
					+ "tra được xe, hướng dẫn viên và ngày lễ.");
			return;
		}
		if (freeGuideCount != null && freeGuideCount == 0) {
			plan.warn(Level.DANGER, "Không còn hướng dẫn viên rảnh trong "
					+ "ngày đi dự kiến.");
		}
		Set<String> holidays = new HashSet<String>();
		for (int i = 0; i < plan.days.size(); i++) {
			LocalDate date = start.plusDays(i);
			String holiday = HOLIDAYS.get(MonthDay.from(date));
			if (holiday != null) {
				holidays.add(holiday);
			}
			for (LocalDate newYear : LUNAR_NEW_YEARS) {
				if (!date.isBefore(newYear.minusDays(1))
						&& !date.isAfter(newYear.plusDays(4))) {
					holidays.add("Tết Nguyên đán");
				}
			}
		}
		for (String holiday : holidays) {
			plan.warn(Level.WARNING, "Lịch đi trùng " + holiday + ", giá xe "
					+ "và phòng thường tăng. Hãy hỏi lại đối tác trước khi "
					+ "chốt giá.");
		}
	}

	private void checkBudget(TourPlan plan, BigDecimal price) {
		BigDecimal budget = request.getBudget();
		if (budget == null || budget.signum() <= 0
				|| price.compareTo(budget) <= 0) {
			return;
		}
		plan.overBudget = true;
		StringBuilder text = new StringBuilder("Giá ").append(money(price))
				.append(" vượt ngân sách ").append(money(
						price.subtract(budget))).append("/khách.");
		int needed = findGuestsForBudget(plan, budget);
		if (needed > plan.guestCount) {
			text.append(" Cần đoàn ít nhất ").append(needed)
					.append(" khách để giá về trong ngân sách.");
		} else if (needed == 0) {
			text.append(" Tăng số khách cũng không đủ, hãy giảm dịch vụ "
					+ "hoặc tăng ngân sách.");
		}
		plan.warn(Level.WARNING, text.toString());
	}

	/**
	 * Tìm số khách ít nhất, không nhỏ hơn dự kiến, để giá đề xuất vừa ngân
	 * sách và vẫn đi chung một xe.
	 * @return Số khách, 0 nếu không có
	 */
	private int findGuestsForBudget(TourPlan plan, BigDecimal budget) {
		int largest = vehicles.isEmpty() ? 0
				: vehicles.get(vehicles.size() - 1).getSeatCount();
		for (int guests = plan.guestCount; guests <= largest; guests++) {
			BigDecimal total = sum(costLines(plan, guests,
					pickFleet(guests)));
			if (sellingPrice(total, guests).compareTo(budget) <= 0) {
				return guests;
			}
		}
		return 0;
	}

	private void checkMarket(TourPlan plan, BigDecimal price) {
		if (similarPrices.size() < MIN_SIMILAR_TOURS) {
			plan.warn(Level.INFO, "Chưa đủ tour cùng loại, cùng số ngày đang "
					+ "bán để so sánh giá.");
			return;
		}
		// Dùng trung vị vì một tour nhập giá sai có thể làm lệch trung bình
		int middle = similarPrices.size() / 2;
		BigDecimal median = similarPrices.size() % 2 == 1
				? similarPrices.get(middle)
				: similarPrices.get(middle - 1).add(similarPrices.get(middle))
						.divide(BigDecimal.valueOf(2));
		if (median.signum() <= 0) {
			return;
		}
		int gap = price.subtract(median).multiply(HUNDRED)
				.divide(median, 0, RoundingMode.HALF_UP).intValue();
		String compared = Math.abs(gap) + "% so với mức giữa "
				+ money(round(median)) + " của " + similarPrices.size()
				+ " tour cùng loại, cùng số ngày.";
		if (gap > MARKET_GAP_PERCENT) {
			plan.warn(Level.WARNING, "Giá cao hơn " + compared);
		} else if (gap < -MARKET_GAP_PERCENT) {
			plan.warn(Level.WARNING, "Giá thấp hơn " + compared);
		}
	}

	private void checkCurrentPrice(TourPlan plan, BigDecimal price) {
		BigDecimal profit = price.subtract(percentOf(price,
				BusinessRules.COMMISSION_RATE_PERCENT))
				.subtract(plan.costPerGuest);
		if (profit.signum() < 0) {
			plan.warn(Level.DANGER, "Giá đang nhập " + money(price)
					+ " bị lỗ " + money(profit.negate())
					+ "/khách sau khi trả chi phí và hoa hồng.");
			return;
		}
		BigDecimal rate = profit.multiply(HUNDRED)
				.divide(price, 1, RoundingMode.HALF_UP);
		if (rate.compareTo(request.getProfitRate()) < 0) {
			plan.warn(Level.WARNING, "Giá đang nhập " + money(price)
					+ " chỉ lãi " + rate.toPlainString().replace('.', ',')
					+ "%, thấp hơn mức mong muốn "
					+ request.getProfitRate().stripTrailingZeros()
							.toPlainString() + "%.");
		}
	}

	// Hàm phụ ----------------------------------------------------

	private long countStops(TourPlan plan, String placeType) {
		return countType(plan.stops, placeType);
	}

	private long countType(List<TourStop> stops, String placeType) {
		return stops.stream().map(stop -> places.get(stop.getPlaceId()))
				.filter(place -> place != null
						&& placeType.equals(place.getPlaceType())).count();
	}

	private boolean hasMealPrice(DmPlace place) {
		return place.getMealPrice() != null
				&& place.getMealPrice().signum() > 0;
	}

	private BigDecimal mealPriceOf(DmPlace place) {
		return hasMealPrice(place) ? place.getMealPrice()
				: request.getMealPrice();
	}

	/**
	 * Quãng đường bộ ước tính theo công thức haversine.
	 * @return Số km, null nếu thiếu tọa độ
	 */
	static Double roadKm(DmPlace from, DmPlace to) {
		if (from == null || to == null || from.getLatitude() == null
				|| from.getLongitude() == null || to.getLatitude() == null
				|| to.getLongitude() == null) {
			return null;
		}
		double lat1 = Math.toRadians(from.getLatitude().doubleValue());
		double lat2 = Math.toRadians(to.getLatitude().doubleValue());
		double deltaLng = Math.toRadians(to.getLongitude().subtract(
				from.getLongitude()).doubleValue());
		double a = Math.pow(Math.sin((lat2 - lat1) / 2), 2)
				+ Math.cos(lat1) * Math.cos(lat2)
				* Math.pow(Math.sin(deltaLng / 2), 2);
		return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1, Math.sqrt(a)))
				* ROAD_FACTOR;
	}

	private static int travelMinutes(DmPlace from, DmPlace to) {
		if (from == null) {
			return 0;
		}
		Double distance = roadKm(from, to);
		return distance == null ? UNKNOWN_TRAVEL_MINUTES
				: (int) Math.ceil(distance / SPEED_KMH * 60);
	}

	private static LocalTime clock(int minutes) {
		return LocalTime.of(minutes / 60, minutes % 60);
	}

	private static BigDecimal sum(List<TourPlanLine> lines) {
		return lines.stream().map(TourPlanLine::getTotal)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private static BigDecimal round(BigDecimal value) {
		return value.setScale(0, RoundingMode.HALF_UP);
	}

	private static BigDecimal perGuest(BigDecimal total, int guests) {
		return total.divide(BigDecimal.valueOf(guests), 0,
				RoundingMode.HALF_UP);
	}

	private static BigDecimal percentOf(BigDecimal value, BigDecimal rate) {
		return value.multiply(rate).divide(HUNDRED, 0, RoundingMode.HALF_UP);
	}

	private static String money(BigDecimal value) {
		return String.format(Locale.ROOT, "%,d", round(value).longValue())
				.replace(',', '.') + " ₫";
	}

	private static String shorten(String text, int maxLength) {
		return text.length() <= maxLength ? text
				: text.substring(0, maxLength - 1).trim() + "…";
	}

	/**
	 * Xe được chọn cho đoàn.
	 * @param label Tên hiển thị
	 * @param seats Tổng số chỗ phải thuê
	 * @param count Số xe
	 * @param free false nếu xe đã bận trong ngày đi
	 */
	private record Fleet(String label, int seats, int count, boolean free) {
	}

	/**
	 * Xếp giờ cho một ngày: tham quan, ăn trưa, nhận phòng, ăn tối.
	 */
	private final class DayBuilder {

		private final TourPlan plan;
		private final int dayNumber;
		private final Set<Integer> usedRestaurants;
		private DmPlace position;
		private int minutes = DAY_START;
		private int order;

		DayBuilder(TourPlan plan, int dayNumber, DmPlace start,
				Set<Integer> usedRestaurants) {
			this.plan = plan;
			this.dayNumber = dayNumber;
			this.position = start;
			this.usedRestaurants = usedRestaurants;
		}

		/**
		 * @param attractions Điểm tham quan của ngày
		 * @param lastDay true nếu là ngày cuối, không ở lại đêm
		 * @return Nơi kết thúc ngày
		 */
		DmPlace fill(List<DmPlace> attractions, boolean lastDay) {
			int visitMinutes = plan.tier.getVisitMinutes();
			boolean hadLunch = false;
			List<String> visited = new ArrayList<String>();
			for (DmPlace place : attractions) {
				if (!hadLunch && arrival(place, 0) + visitMinutes
						> LUNCH_LATEST) {
					eat("Ăn trưa", LUNCH_EARLIEST);
					hadLunch = true;
				}
				if (add(place, "Tham quan khoảng " + visitMinutes / 60
						+ " giờ", 0, visitMinutes)) {
					visited.add(place.getPlaceName());
				}
			}
			if (!hadLunch) {
				eat("Ăn trưa", LUNCH_EARLIEST);
			}
			if (!lastDay) {
				DmPlace hotel = pickHotel(position);
				if (hotel != null) {
					add(hotel, "Nhận phòng, nghỉ đêm", CHECKIN_EARLIEST,
							CHECKIN_MINUTES);
				}
				if (plan.tier.isDinnerIncluded()) {
					eat("Ăn tối", DINNER_EARLIEST);
				}
				position = hotel == null ? position : hotel;
			}
			TourDay day = new TourDay();
			day.setDayNumber(dayNumber);
			day.setTitle(shorten(visited.isEmpty() ? "Tự do nghỉ ngơi"
					: String.join(" - ", visited),
					TourRules.MAX_DAY_TITLE_LENGTH));
			plan.days.add(day);
			return position;
		}

		private void eat(String activity, int earliest) {
			DmPlace restaurant = pickRestaurant(plan.tier, position,
					usedRestaurants);
			if (restaurant != null && add(restaurant, activity, earliest,
					MEAL_MINUTES)) {
				usedRestaurants.add(restaurant.getPlaceId());
			}
		}

		private int arrival(DmPlace place, int earliest) {
			int arrival = Math.max(earliest,
					minutes + travelMinutes(position, place));
			return (arrival + TIME_STEP - 1) / TIME_STEP * TIME_STEP;
		}

		private boolean add(DmPlace place, String activity, int earliest,
				int stayMinutes) {
			int arrival = arrival(place, earliest);
			if (arrival > DAY_LATEST) {
				plan.warn(Level.WARNING, "Ngày " + dayNumber + " không đủ "
						+ "giờ để ghé " + place.getPlaceName()
						+ " nên đã bỏ khỏi lịch trình.");
				return false;
			}
			TourStop stop = new TourStop();
			stop.setDayNumber(dayNumber);
			stop.setStopOrder(++order);
			stop.setPlaceId(place.getPlaceId());
			stop.setPlannedTime(clock(arrival));
			stop.setActivity(activity);
			plan.stops.add(stop);
			position = place;
			minutes = arrival + stayMinutes;
			return true;
		}
	}
}
