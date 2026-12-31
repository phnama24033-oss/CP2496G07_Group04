package com.antravel.tour.service;

import com.antravel.common.IConstants;
import com.antravel.entity.DmPlace;
import com.antravel.entity.DmVehicle;
import com.antravel.entity.TourDay;
import com.antravel.entity.TourStop;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class TourPlannerTest {

	private static final String CAN_THO = "Cần Thơ";
	private static final String SOC_TRANG = "Sóc Trăng";

	private TourPlannerTest() {
	}

	public static void main(String[] args) {
		fullCatalogGivesThreeOptions();
		priceCoversCostCommissionAndProfit();
		smallCatalogWarnsInsteadOfInventing();
		everyProvinceIsVisited();
		smallPlaceIsUsedLast();
		emptyCatalogDoesNotFail();
		oneDayTourHasNoHotel();
		vehicleAndGuideWarnings();
		budgetWarningSuggestsGuests();
		holidayAndMarketWarnings();
		reviewFindsLossAndTightSchedule();
		System.out.println("TourPlannerTest PASS");
	}

	private static void fullCatalogGivesThreeOptions() {
		List<TourPlan> plans = planner(request(3, 20), fullCatalog(),
				vehicles(), Set.of(), null, List.of()).suggest();
		check(plans.size() == 3, "Phải có 3 phương án");
		check(plans.stream().filter(TourPlan::isRecommended).count() == 1,
				"Chỉ khuyên dùng một phương án");
		for (int i = 1; i < plans.size(); i++) {
			check(plans.get(i).getPrice().compareTo(
					plans.get(i - 1).getPrice()) > 0, "Giá phải tăng dần");
		}
		for (TourPlan plan : plans) {
			check(plan.getDays().size() == 3, "Đủ 3 ngày");
			check(plan.getDangerCount() == 0, "Không có lỗi nặng: "
					+ messages(plan));
			checkValidForSave(plan);
		}
	}

	private static void priceCoversCostCommissionAndProfit() {
		TourPlanRequest request = request(2, 16);
		for (TourPlan plan : planner(request, fullCatalog(), vehicles(),
				Set.of(), null, List.of()).suggest()) {
			BigDecimal wanted = plan.getPrice().multiply(
					new BigDecimal("0.15"));
			check(plan.getProfitPerGuest().add(BigDecimal.ONE)
					.compareTo(wanted) >= 0, "Lãi phải đạt 15% giá bán");
			check(plan.getPrice().remainder(new BigDecimal("10000"))
					.signum() == 0, "Giá làm tròn 10.000");
			check(plan.getBreakEvenGuests() > 0
					&& plan.getBreakEvenGuests() < 16, "Điểm hòa vốn");
			BigDecimal total = plan.getLines().stream()
					.map(TourPlanLine::getTotal)
					.reduce(BigDecimal.ZERO, BigDecimal::add);
			check(total.divide(new BigDecimal("16"), 0,
					java.math.RoundingMode.HALF_UP)
					.compareTo(plan.getCostPerGuest()) == 0,
					"Tổng các khoản khớp giá vốn");
		}
		// Tính tay cho mức tiêu chuẩn, 16 khách, 2 ngày 1 đêm
		TourPlan standard = planner(request, fullCatalog(), vehicles(),
				Set.of(), null, List.of()).suggest().stream()
				.filter(p -> p.getTier() == TourPlanTier.STANDARD)
				.findFirst().orElseThrow();
		check(standard.getLines().get(0).getTotal()
				.compareTo(new BigDecimal("3200000")) == 0, "Tiền xe");
		check(standard.getLines().get(1).getTotal()
				.compareTo(new BigDecimal("4000000")) == 0, "Tiền phòng");
		check(standard.getLines().get(2).getTotal()
				.compareTo(new BigDecimal("7680000")) == 0,
				"Vé 6 điểm × 16 khách × 80.000");
	}

	private static void smallCatalogWarnsInsteadOfInventing() {
		List<DmPlace> places = List.of(
				place(1, IConstants.PLACE_ATTRACTION, CAN_THO, 10.034, 105.787),
				place(2, IConstants.PLACE_HOTEL, CAN_THO, 10.0345, 105.785));
		for (TourPlan plan : planner(request(3, 20), places, vehicles(),
				Set.of(), null, List.of()).suggest()) {
			check(plan.getStops().stream().allMatch(stop ->
					stop.getPlaceId() == 1 || stop.getPlaceId() == 2),
					"Không bịa địa điểm");
			checkWarning(plan, "Danh mục chỉ có 1 điểm tham quan");
			checkWarning(plan, "chưa có nhà hàng");
			checkWarning(plan, "Ngày 3 chưa có điểm dừng");
			checkValidForSave(plan);
		}
	}

	private static void everyProvinceIsVisited() {
		TourPlanRequest request = request(1, 20);
		request.setProvinces(List.of(CAN_THO, SOC_TRANG));
		for (TourPlan plan : planner(request, fullCatalog(), vehicles(),
				Set.of(), null, List.of()).suggest()) {
			check(plan.getStops().stream().anyMatch(stop ->
					stop.getPlaceId() >= 50), "Phải ghé Sóc Trăng");
			checkValidForSave(plan);
		}
	}

	private static void smallPlaceIsUsedLast() {
		List<DmPlace> places = fullCatalog();
		places.get(0).setCapacity(10);
		TourPlan economy = planner(request(2, 20), places, vehicles(),
				Set.of(), null, List.of()).suggest().get(0);
		check(economy.getStops().stream().noneMatch(stop ->
				stop.getPlaceId() == 1), "Phải tránh nơi không đủ chỗ");
	}

	private static void emptyCatalogDoesNotFail() {
		for (TourPlan plan : planner(request(2, 20), List.of(), List.of(),
				Set.of(), 0, List.of()).suggest()) {
			check(plan.getStops().isEmpty(), "Không có điểm dừng");
			check(plan.getDangerCount() >= 3, "Phải có lỗi nặng");
		}
	}

	private static void oneDayTourHasNoHotel() {
		for (TourPlan plan : planner(request(1, 20), fullCatalog(),
				vehicles(), Set.of(), null, List.of()).suggest()) {
			check(plan.getLines().stream().noneMatch(line ->
					line.getLabel().equals("Khách sạn")), "Không có phòng");
			check(!plan.getTourName().contains("đêm"), "Tên không có đêm");
		}
	}

	private static void vehicleAndGuideWarnings() {
		TourPlanRequest request = request(2, 60);
		TourPlan plan = first(request, vehicles(), Set.of(), null);
		checkWarning(plan, "Không có xe nào đủ 60 chỗ");
		request = request(2, 20);
		request.setStartDate(LocalDate.of(2027, 3, 10));
		plan = first(request, vehicles(), Set.of(2), 0);
		checkWarning(plan, "đều đã xếp chuyến khác");
		checkWarning(plan, "Không còn hướng dẫn viên rảnh");
		plan = first(request(2, 5), vehicles(), Set.of(), null);
		checkWarning(plan, "Đoàn chỉ lấp 31%");
	}

	private static void budgetWarningSuggestsGuests() {
		TourPlanRequest request = request(2, 17);
		TourPlan plan = first(request, vehicles(), Set.of(), null);
		check(!plan.isOverBudget(), "Không đặt ngân sách thì không cảnh báo");
		request.setBudget(plan.getPrice().subtract(new BigDecimal("40000")));
		plan = first(request, vehicles(), Set.of(), null);
		check(plan.isOverBudget(), "Phải vượt ngân sách");
		checkWarning(plan, "Cần đoàn ít nhất");
		request.setBudget(new BigDecimal("1000"));
		plan = first(request, vehicles(), Set.of(), null);
		checkWarning(plan, "Tăng số khách cũng không đủ");
		check(plan.isRecommended(), "Khuyên phương án vượt ít nhất");
	}

	private static void holidayAndMarketWarnings() {
		TourPlanRequest request = request(2, 20);
		request.setStartDate(LocalDate.of(2027, 2, 6));
		TourPlan plan = planner(request, fullCatalog(), vehicles(), Set.of(),
				5, List.of(new BigDecimal("900000"), new BigDecimal("950000"),
						new BigDecimal("123456789"))).suggest().get(0);
		checkWarning(plan, "Tết Nguyên đán");
		checkWarning(plan, "mức giữa 950.000 ₫ của 3 tour");
	}

	private static void reviewFindsLossAndTightSchedule() {
		TourDay day = new TourDay();
		day.setDayNumber(1);
		List<TourStop> stops = List.of(stop(1, 1, "08:00"),
				stop(50, 2, "08:30"), stop(999, 3, "10:00"),
				stop(null, 4, null));
		TourPlan plan = new TourPlan(TourPlanTier.STANDARD, List.of(day),
				stops);
		planner(request(1, 20), fullCatalog(), vehicles(), Set.of(), null,
				List.of()).evaluate(plan, new BigDecimal("50000"));
		checkWarning(plan, "bị lỗ");
		checkWarning(plan, "nhưng lịch chỉ dành 30 phút");
		checkWarning(plan, "địa điểm đã bị ẩn");
		checkWarning(plan, "chưa chọn địa điểm");
		checkWarning(plan, "chưa nhập giờ dự kiến");
		check(plan.getWarnings().get(0).getLevel()
				== TourPlanWarning.Level.DANGER, "Lỗi nặng xếp trước");
	}

	// Hàm phụ ----------------------------------------------------

	/** Lịch trình phải qua được các kiểm tra khi lưu của TourServiceImpl. */
	private static void checkValidForSave(TourPlan plan) {
		check(plan.getTourName().length() <= TourRules.MAX_NAME_LENGTH,
				"Tên quá dài");
		for (TourDay day : plan.getDays()) {
			check(day.getTitle() != null && day.getTitle().length()
					<= TourRules.MAX_DAY_TITLE_LENGTH, "Tiêu đề ngày");
			LocalTime previous = null;
			int order = 1;
			for (TourStop stop : plan.stopsOf(day.getDayNumber())) {
				check(stop.getStopOrder() == order++, "Thứ tự liên tục");
				check(previous == null || stop.getPlannedTime()
						.isAfter(previous), "Giờ tăng dần");
				previous = stop.getPlannedTime();
			}
		}
	}

	private static TourPlan first(TourPlanRequest request,
			List<DmVehicle> vehicles, Set<Integer> busy, Integer guides) {
		return planner(request, fullCatalog(), vehicles, busy, guides,
				List.of()).suggest().get(0);
	}

	private static TourPlanner planner(TourPlanRequest request,
			List<DmPlace> places, List<DmVehicle> vehicles,
			Set<Integer> busy, Integer guides, List<BigDecimal> prices) {
		return new TourPlanner(request, request.getTourType(), places,
				vehicles, busy, guides, prices);
	}

	private static TourPlanRequest request(int days, int guests) {
		TourPlanRequest request = new TourPlanRequest();
		request.setProvinces(List.of(CAN_THO));
		request.setDurationDays(days);
		request.setGuestCount(guests);
		return request;
	}

	private static List<DmPlace> fullCatalog() {
		List<DmPlace> places = new ArrayList<DmPlace>();
		for (int i = 1; i <= 12; i++) {
			places.add(place(i, IConstants.PLACE_ATTRACTION, CAN_THO,
					10.0 + i * 0.01, 105.75 + i % 3 * 0.02));
		}
		places.add(place(20, IConstants.PLACE_HOTEL, CAN_THO, 10.03, 105.78));
		for (int i = 0; i < 4; i++) {
			DmPlace restaurant = place(30 + i, IConstants.PLACE_RESTAURANT,
					CAN_THO, 10.03 + i * 0.01, 105.77);
			restaurant.setMealPrice(new BigDecimal(120000 + i * 60000));
			places.add(restaurant);
		}
		places.add(place(50, IConstants.PLACE_ATTRACTION, SOC_TRANG, 9.584,
				105.975));
		return places;
	}

	private static List<DmVehicle> vehicles() {
		List<DmVehicle> vehicles = new ArrayList<DmVehicle>();
		int[] seats = {16, 29};
		for (int i = 0; i < seats.length; i++) {
			DmVehicle vehicle = new DmVehicle();
			vehicle.setVehicleId(i + 1);
			vehicle.setVehicleName("Xe " + seats[i]);
			vehicle.setSeatCount(seats[i]);
			vehicles.add(vehicle);
		}
		return vehicles;
	}

	private static DmPlace place(int id, String type, String province,
			double latitude, double longitude) {
		DmPlace place = new DmPlace();
		place.setPlaceId(id);
		place.setPlaceType(type);
		place.setPlaceName(type + " " + id);
		place.setProvince(province);
		place.setLatitude(BigDecimal.valueOf(latitude));
		place.setLongitude(BigDecimal.valueOf(longitude));
		return place;
	}

	private static TourStop stop(Integer placeId, int order, String time) {
		TourStop stop = new TourStop();
		stop.setDayNumber(1);
		stop.setPlaceId(placeId);
		stop.setStopOrder(order);
		stop.setPlannedTime(time == null ? null : LocalTime.parse(time));
		return stop;
	}

	private static String messages(TourPlan plan) {
		return plan.getWarnings().stream().map(warning -> warning.getLevel()
				+ " " + warning.getMessage()).toList().toString();
	}

	private static void checkWarning(TourPlan plan, String text) {
		check(plan.getWarnings().stream().anyMatch(warning ->
				warning.getMessage().contains(text)),
				"Thiếu cảnh báo [" + text + "] trong " + messages(plan));
	}

	private static void check(boolean valid, String message) {
		if (!valid) {
			throw new AssertionError(message);
		}
	}
}
