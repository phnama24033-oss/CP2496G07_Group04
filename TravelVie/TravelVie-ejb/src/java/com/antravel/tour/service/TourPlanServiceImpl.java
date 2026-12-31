//--------------------------- MAIN ---------------------------//
//  Filename	:	TourPlanServiceImpl.java
//  Purpose		:	Cài đặt TourPlanService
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

import com.antravel.catalog.service.PlaceService;
import com.antravel.catalog.service.VehicleService;
import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.DmPlace;
import com.antravel.entity.Tour;
import com.antravel.entity.TourDay;
import com.antravel.entity.TourStop;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Cài đặt TourPlanService: kiểm tra tiêu chí, nạp dữ liệu rồi giao cho
 * TourPlanner tính.
 * @author Project Team
 */
@Stateless
public class TourPlanServiceImpl extends AbstractService
		implements TourPlanService {

	private static final int MAX_GUESTS = 500;
	private static final BigDecimal MAX_PROFIT_RATE = new BigDecimal("60");
	private static final BigDecimal MAX_RESERVE_RATE = new BigDecimal("50");
	private static final List<String> OPEN_STATUSES = List.of(
			IConstants.DEPARTURE_SCHEDULED, IConstants.DEPARTURE_RUNNING);

	@EJB
	private PlaceService placeService;

	@EJB
	private VehicleService vehicleService;

	// Methods ---------------------------------------------------

	@Override
	public List<String> findProvinces() {
		return placeService.findByType(IConstants.PLACE_ATTRACTION, false)
				.stream().map(DmPlace::getProvince)
				.filter(province -> province != null
						&& !province.trim().isEmpty())
				.distinct().sorted().toList();
	}

	@Override
	public List<TourPlan> suggest(Integer creatorId,
			TourPlanRequest request) {
		requireTourCreator(creatorId);
		validateCost(request);
		check(request.getProvinces() != null
				&& !request.getProvinces().isEmpty(),
				"Vui lòng chọn ít nhất một tỉnh thành muốn đi.");
		check(request.getDurationDays() != null
				&& request.getDurationDays() >= TourRules.MIN_DURATION_DAYS
				&& request.getDurationDays() <= TourRules.MAX_DURATION_DAYS,
				TourRules.ERROR_DURATION_INVALID);
		TourPlanner planner = buildPlanner(request, request.getTourType(),
				request.getDurationDays(), null);
		return planner.suggest();
	}

	@Override
	public TourPlan review(Integer creatorId, TourPlanRequest request,
			TourPlanTier tier, Tour tour, List<TourDay> days,
			List<TourStop> stops) {
		requireTourCreator(creatorId);
		validateCost(request);
		check(tour != null, TourRules.ERROR_TOUR_REQUIRED);
		check(days != null && !days.isEmpty() && stops != null,
				TourRules.ERROR_LIST_REQUIRED);
		TourPlan plan = new TourPlan(tier, new ArrayList<TourDay>(days),
				new ArrayList<TourStop>(stops));
		buildPlanner(request, tour.getTourType(), days.size(),
				tour.getTourId()).evaluate(plan, tour.getBasePrice());
		return plan;
	}

	private TourPlanner buildPlanner(TourPlanRequest request,
			String tourType, int days, Integer tourId) {
		List<DmPlace> places = new ArrayList<DmPlace>();
		for (String placeType : TourRules.PLACE_TYPES) {
			places.addAll(placeService.findByType(placeType, false));
		}
		Set<Integer> busyVehicles = new HashSet<Integer>();
		Integer freeGuides = null;
		if (request.getStartDate() != null) {
			LocalDateTime from = request.getStartDate().atStartOfDay();
			LocalDateTime to = from.plusDays(days);
			busyVehicles.addAll(findBusyVehicles(from, to));
			freeGuides = countFreeGuides(from, to);
		}
		return new TourPlanner(request, tourType, places,
				vehicleService.findUsable(), busyVehicles, freeGuides,
				findSimilarPrices(tourType, days, tourId));
	}

	private List<Integer> findBusyVehicles(LocalDateTime from,
			LocalDateTime to) {
		return em.createQuery("SELECT DISTINCT d.vehicleId FROM Departure d "
				+ "WHERE d.vehicleId IS NOT NULL AND d.status IN :statuses "
				+ "AND d.startAt < :toTime AND d.endAt > :fromTime",
				Integer.class)
				.setParameter("statuses", OPEN_STATUSES)
				.setParameter("fromTime", from)
				.setParameter("toTime", to)
				.getResultList();
	}

	private int countFreeGuides(LocalDateTime from, LocalDateTime to) {
		return em.createQuery("SELECT COUNT(u) FROM UserAccount u "
				+ "WHERE u.roleName = :guide AND u.status = :active "
				+ "AND u.userId NOT IN (SELECT a.userId "
				+ "FROM TripAssignment a, Departure d "
				+ "WHERE a.departureId = d.departureId "
				+ "AND d.status IN :statuses "
				+ "AND d.startAt < :toTime AND d.endAt > :fromTime)",
				Long.class)
				.setParameter("guide", IConstants.ROLE_GUIDE)
				.setParameter("active", IConstants.USER_ACTIVE)
				.setParameter("statuses", OPEN_STATUSES)
				.setParameter("fromTime", from)
				.setParameter("toTime", to)
				.getSingleResult().intValue();
	}

	private List<BigDecimal> findSimilarPrices(String tourType, int days,
			Integer tourId) {
		return em.createQuery("SELECT t.basePrice FROM Tour t "
				+ "WHERE t.status = :approved AND t.tourType = :tourType "
				+ "AND t.durationDays = :days AND t.basePrice > 0 "
				+ "AND t.tourId <> :tourId", BigDecimal.class)
				.setParameter("approved", IConstants.TOUR_APPROVED)
				.setParameter("tourType", tourType)
				.setParameter("days", days)
				.setParameter("tourId", tourId == null ? 0 : tourId)
				.getResultList();
	}

	/**
	 * Kiểm tra số khách, ngày đi, đơn giá và tỷ lệ.
	 * @param request Tiêu chí người dùng nhập
	 */
	private void validateCost(TourPlanRequest request) {
		check(request != null, "Vui lòng nhập tiêu chí gợi ý tour.");
		check(request.getGuestCount() != null && request.getGuestCount() >= 1
				&& request.getGuestCount() <= MAX_GUESTS,
				"Số khách dự kiến phải từ 1 đến " + MAX_GUESTS + ".");
		check(request.getBudget() == null
				|| request.getBudget().signum() >= 0,
				"Ngân sách mỗi khách phải lớn hơn hoặc bằng 0.");
		check(isBetween(request.getProfitRate(), MAX_PROFIT_RATE),
				"Lợi nhuận mong muốn phải từ 0 đến 60%.");
		check(isBetween(request.getReserveRate(), MAX_RESERVE_RATE),
				"Dự phòng phát sinh phải từ 0 đến 50%.");
		for (BigDecimal price : new BigDecimal[] {request.getSeatPrice(),
				request.getRoomPrice(), request.getTicketPrice(),
				request.getMealPrice(), request.getOtherPrice()}) {
			check(isBetween(price, TourRules.MAX_PRICE),
					"Vui lòng nhập đủ các đơn giá ước tính, không âm.");
		}
		LocalDate start = request.getStartDate();
		LocalDate today = LocalDate.now(TourRules.BUSINESS_ZONE);
		check(start == null || start.isAfter(today) && start.isBefore(
				today.plusDays(TourRules.MAX_DEPARTURE_ADVANCE_DAYS)),
				"Ngày đi dự kiến phải từ ngày mai và trong vòng 2 năm tới.");
	}

	private boolean isBetween(BigDecimal value, BigDecimal max) {
		return value != null && value.signum() >= 0
				&& value.compareTo(max) <= 0;
	}

	private void requireTourCreator(Integer creatorId) {
		UserAccount actor = creatorId == null ? null
				: em.find(UserAccount.class, creatorId);
		check(actor != null
				&& IConstants.USER_ACTIVE.equals(actor.getStatus())
				&& IConstants.ROLE_OPERATOR.equals(actor.getRoleName()),
				TourRules.ERROR_FORBIDDEN);
	}
}
