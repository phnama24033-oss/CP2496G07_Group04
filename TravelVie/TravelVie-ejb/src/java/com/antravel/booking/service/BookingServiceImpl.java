//--------------------------- MAIN ---------------------------//
//  Filename	:	BookingServiceImpl.java
//  Purpose		:	Cai dat BookingService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.booking.service;

import com.antravel.common.AbstractService;
import com.antravel.common.BusinessRules;
import com.antravel.common.IConstants;
import com.antravel.entity.AuditLog;
import com.antravel.entity.Booking;
import com.antravel.entity.BookingDocument;
import com.antravel.entity.CancelPolicy;
import com.antravel.entity.CashEntry;
import com.antravel.entity.Departure;
import com.antravel.entity.DmInsurance;
import com.antravel.entity.DmPartner;
import com.antravel.entity.DmVehicle;
import com.antravel.entity.Notification;
import com.antravel.entity.Passenger;
import com.antravel.entity.Tour;
import com.antravel.entity.TripAssignment;
import com.antravel.entity.UserAccount;
import com.antravel.document.service.DocumentService;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Cài đặt BookingService. Người phụ trách module booking viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class BookingServiceImpl extends AbstractService
		implements BookingService {

	private static final Logger LOGGER =
			Logger.getLogger(BookingServiceImpl.class.getName());
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");
	private static final String SYSTEM_USER_ENV = "ANTRAVEL_SYSTEM_USER_ID";
	private static final String SYSTEM_USER_PROPERTY =
			"antravel.systemUserId";
	private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
	private static final Pattern PHONE_PATTERN = Pattern.compile("^0[0-9]{9}$");
	private static final Pattern EMAIL_PATTERN = Pattern.compile(
			"^[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*@"
			+ "[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

	@EJB
	private BookingExpiryWorker bookingExpiryWorker;

	@EJB
	private DocumentService documentService;

	@EJB
	private BookingService bookingActionService;

	@EJB
	private DepartureCancellationWorker departureCancellationWorker;

	// Methods ---------------------------------------------------

	/**
	 * Kiểm tra đơn còn hiệu lực trên các chuyến chưa kết thúc của tour.
	 * @param tourId Mã tour
	 * @return true nếu có đơn HOLDING, PENDING hoặc CONFIRMED
	 */
	@Override
	public boolean hasActiveBookingsForTour(Integer tourId) {
		check(tourId != null, "Mã tour không hợp lệ.");
		Long count = em.createQuery(
				"SELECT COUNT(b) FROM Booking b, Departure d "
				+ "WHERE b.departureId = d.departureId "
				+ "AND d.tourId = :tourId "
				+ "AND d.status IN :openStatuses "
				+ "AND b.status IN :activeStatuses", Long.class)
				.setParameter("tourId", tourId)
				.setParameter("openStatuses", List.of(
						IConstants.DEPARTURE_SCHEDULED,
						IConstants.DEPARTURE_RUNNING))
				.setParameter("activeStatuses", List.of(
						IConstants.BOOKING_HOLDING,
						IConstants.BOOKING_PENDING,
						IConstants.BOOKING_CONFIRMED))
				.getSingleResult();
		return count > 0;
	}

	@Override
	public Booking createBooking(BookingSource source, Integer customerId,
			Integer createdBy,
			Integer departureId, int adultCount, int childCount,
			String contactName, String contactPhone, String contactEmail,
			Integer insuranceId, List<Passenger> passengerList) {
		validateBookingActor(source, customerId, createdBy);
		Departure departure = departureId == null ? null
				: em.find(Departure.class, departureId);
		check(departure != null,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		return createBooking(source, customerId, createdBy,
				departure.getTourId(), departureId, adultCount, childCount, contactName,
				contactPhone, contactEmail, insuranceId, passengerList);
	}

	@Override
	public Booking createBooking(BookingSource source, Integer customerId,
			Integer createdBy,
			Integer tourId, Integer departureId, int adultCount, int childCount,
			String contactName, String contactPhone, String contactEmail,
			Integer insuranceId, List<Passenger> passengerList) {
		validateBookingActor(source, customerId, createdBy);
		validateCounts(adultCount, childCount);
		if (source == BookingSource.OPERATOR) {
			validateOperatorContact(contactName, contactPhone, contactEmail);
		} else {
			validateContact(contactName, contactPhone, contactEmail);
		}

		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		Departure departure = departureId == null ? null
				: em.find(Departure.class, departureId,
						LockModeType.PESSIMISTIC_WRITE);
		check(departure != null,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		check(Objects.equals(tourId, departure.getTourId()),
				"Chuyến này không thuộc tour đã chọn.");
		Tour tour = requireApprovedGroupTour(departure.getTourId());
		validateDepartureWindow(departure, now);
		validatePassengers(passengerList, adultCount, childCount,
				departure.getStartAt().toLocalDate());

		boolean hasExistingHold = customerId == null
				? hasActiveGuestHold(contactPhone, departureId, now)
				: hasActiveHold(customerId, departureId, now);
		check(!hasExistingHold,
				"Bạn đang có một đơn giữ chỗ cho chuyến này. "
				+ "Vui lòng hoàn tất hoặc hủy đơn đó trước.");

		int freeCount = findFreeCount(departureId);
		int passengerCount = adultCount + childCount;
		check(freeCount > 0, "Chuyến này đã hết chỗ.");
		check(freeCount >= passengerCount,
				"Chuyến này chỉ còn " + freeCount + " chỗ, bạn đang đặt "
				+ passengerCount + " chỗ.");

		InsurancePlan insurance = null;
		BigDecimal insuranceFee = BigDecimal.ZERO;
		if (insuranceId != null) {
			insurance = findInsurancePlan(insuranceId);
			check(insurance != null,
					"Gói bảo hiểm không áp dụng cho hành khách "
					+ passengerList.get(0).getFullName() + ".");
			InsuranceEvaluation evaluation = evaluateInsurance(insurance,
					departure, tour, passengerList, now.toLocalDate());
			check(evaluation.isEligible(), evaluation.getErrorMessage());
			insuranceFee = evaluation.getFee();
		}

		BigDecimal adultFare = departure.getAdultPrice()
				.multiply(BigDecimal.valueOf(adultCount))
				.setScale(0, RoundingMode.HALF_UP);
		BigDecimal childFare = calculateChildUnitPrice(departure)
				.multiply(BigDecimal.valueOf(childCount));
		BigDecimal totalAmount = adultFare.add(childFare).add(insuranceFee)
				.setScale(0, RoundingMode.HALF_UP);

		Booking booking = new Booking();
		booking.setDepartureId(departureId);
		booking.setCustomerId(customerId);
		booking.setCreatedBy(createdBy);
		booking.setContactName(contactName.trim());
		booking.setContactPhone(contactPhone.trim());
		booking.setContactEmail(trimToNull(contactEmail));
		booking.setAdultCount(adultCount);
		booking.setChildCount(childCount);
		booking.setInsuranceId(insurance == null
				? null : insurance.getInsuranceId());
		booking.setInsuranceFee(insuranceFee);
		booking.setTotalAmount(totalAmount);
		booking.setStatus(IConstants.BOOKING_HOLDING);
		booking.setPriority(Short.valueOf((short) 3));
		booking.setHoldUntil(now.plusHours(BusinessRules.HOLD_HOURS));
		booking.setCreatedAt(now);
		em.persist(booking);
		em.flush();

		for (Passenger input : passengerList) {
			Passenger passenger = new Passenger();
			passenger.setBookingId(booking.getBookingId());
			passenger.setFullName(input.getFullName().trim());
			passenger.setBirthDate(input.getBirthDate());
			passenger.setPhone(trimToNull(input.getPhone()));
			em.persist(passenger);
		}

		AuditLog auditLog = new AuditLog();
		auditLog.setUserId(createdBy);
		auditLog.setModuleName("BOOKING");
		auditLog.setActionName(IConstants.ACTION_INSERT);
		auditLog.setRecordId(String.valueOf(booking.getBookingId()));
		auditLog.setOldData("{}");
		auditLog.setNewData("{\"status\":\"HOLDING\",\"source\":\""
				+ source.name() + "\",\"departureId\":"
				+ departureId + ",\"adultCount\":" + adultCount
				+ ",\"childCount\":" + childCount + ",\"totalAmount\":"
				+ totalAmount.toPlainString() + ",\"createdBy\":"
				+ createdBy + ",\"customerId\":"
				+ (customerId == null ? "null" : customerId)
				+ ",\"priority\":3,\"insuranceId\":"
				+ (insurance == null ? "null" : insurance.getInsuranceId())
				+ ",\"insuranceFee\":"
				+ insuranceFee.toPlainString() + ",\"holdUntil\":\""
				+ booking.getHoldUntil() + "\"}");
		auditLog.setCreatedAt(now);
		em.persist(auditLog);

		if (customerId != null) {
			Notification notification = new Notification();
			notification.setDepartureId(departureId);
			notification.setUserId(customerId);
			notification.setSenderId(createdBy);
			notification.setNoticeType(IConstants.NOTICE_BOOKING_INFO);
			notification.setTitle("Giữ chỗ thành công");
			notification.setContent("Đơn đặt tour #" + booking.getBookingId()
					+ " đã được giữ chỗ đến "
					+ booking.getHoldUntil().toString() + ".");
			notification.setCreatedAt(now);
			em.persist(notification);
		}

		return booking;
	}

	@Override
	public List<BookingView.DepartureOption> findBookableDepartures(
			Integer tourId, Integer customerId) {
		requireCustomer(customerId);
		Tour tour = requireApprovedGroupTour(tourId);
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		List<Departure> departures = em.createQuery(
				"SELECT d FROM Departure d WHERE d.tourId = :tourId "
				+ "AND d.status = :status AND d.startAt > :now "
				+ "ORDER BY d.startAt", Departure.class)
				.setParameter("tourId", tourId)
				.setParameter("status", IConstants.DEPARTURE_SCHEDULED)
				.setParameter("now", now)
				.getResultList();

		return departures.stream()
				.map(departure -> toDepartureOption(departure, tour, now))
				.collect(Collectors.toList());
	}

	@Override
	public List<BookingView.DepartureOption> findOperatorBookableDepartures(
			Integer operatorId) {
		requireOperator(operatorId);
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		List<Object[]> rows = em.createQuery(
				"SELECT d, t FROM Departure d, Tour t "
				+ "WHERE d.tourId = t.tourId "
				+ "AND d.status = :departureStatus "
				+ "AND t.status = :tourStatus "
				+ "AND t.tourType = :tourType "
				+ "AND d.startAt > :now ORDER BY d.startAt",
				Object[].class)
				.setParameter("departureStatus",
						IConstants.DEPARTURE_SCHEDULED)
				.setParameter("tourStatus", IConstants.TOUR_APPROVED)
				.setParameter("tourType", IConstants.TOUR_TYPE_GROUP)
				.setParameter("now", now)
				.getResultList();
		List<BookingView.DepartureOption> options = new ArrayList<>();
		for (Object[] row : rows) {
			options.add(toDepartureOption((Departure) row[0],
					(Tour) row[1], now));
		}
		return options;
	}

	private BookingView.DepartureOption toDepartureOption(
			Departure departure, Tour tour, LocalDateTime now) {
		int freeCount = findFreeCount(departure.getDepartureId());
		boolean open = isBookingOpen(departure, now);
		boolean available = freeCount > 0 && open;
		String reason = freeCount <= 0 ? "Chuyến này đã hết chỗ."
				: open ? null : "Chuyến đã đóng đặt chỗ.";
		return new BookingView.DepartureOption(
				departure.getDepartureId(), tour.getTourName(),
				departure.getStartAt(), departure.getEndAt(),
				departure.getAdultPrice(),
				calculateChildUnitPrice(departure),
				departure.getChildRate(), freeCount,
				departure.getSeatCount() == null
						? 0 : departure.getSeatCount(),
				available, reason);
	}

	@Override
	public BookingView.CustomerInfo findBookingCustomer(Integer customerId) {
		UserAccount customer = requireCustomer(customerId);
		return new BookingView.CustomerInfo(customer.getFullName(),
				customer.getPhone(), customer.getEmail());
	}

	@Override
	public List<BookingView.InsuranceOption> findInsuranceOptions(
			Integer departureId, List<Passenger> passengerList,
			Integer customerId) {
		requireCustomer(customerId);
		return buildInsuranceOptions(departureId, passengerList);
	}

	@Override
	public List<BookingView.InsuranceOption> findOperatorInsuranceOptions(
			Integer departureId, List<Passenger> passengerList,
			Integer operatorId) {
		requireOperator(operatorId);
		return buildInsuranceOptions(departureId, passengerList);
	}

	private List<BookingView.InsuranceOption> buildInsuranceOptions(
			Integer departureId, List<Passenger> passengerList) {
		Departure departure = require(Departure.class, departureId,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		Tour tour = requireApprovedGroupTour(departure.getTourId());
		LocalDate today = LocalDate.now(BUSINESS_ZONE);
		List<InsurancePlan> insurances = findVisibleInsurancePlans();
		List<DmPartner> partners = em.createQuery(
				"SELECT p FROM DmPartner p WHERE p.partnerType = :type "
				+ "AND p.isHidden = FALSE", DmPartner.class)
				.setParameter("type", IConstants.PARTNER_INSURANCE)
				.getResultList();
		Map<Integer, String> partnerNames = partners.stream().collect(
				Collectors.toMap(DmPartner::getPartnerId,
						DmPartner::getPartnerName, (first, second) -> first));

		return insurances.stream().map(insurance -> {
			InsuranceEvaluation evaluation = evaluateInsurance(insurance,
					departure, tour, passengerList, today);
			return new BookingView.InsuranceOption(
					insurance.getInsuranceId(), insurance.getPlanName(),
					partnerNames.getOrDefault(insurance.getPartnerId(),
							"Đối tác bảo hiểm"),
					insurance.getBenefits(), evaluation.getFee(),
					evaluation.isEligible(), evaluation.getReason());
		}).collect(Collectors.toList());
	}

	@Override
	public BookingView.Quote calculateBookingQuote(Integer departureId,
			int adultCount, int childCount, Integer insuranceId,
			List<Passenger> passengerList, Integer customerId) {
		requireCustomer(customerId);
		return calculateQuote(departureId, adultCount, childCount,
				insuranceId, passengerList);
	}

	@Override
	public BookingView.Quote calculateOperatorBookingQuote(
			Integer departureId, int adultCount, int childCount,
			Integer insuranceId, List<Passenger> passengerList,
			Integer operatorId) {
		requireOperator(operatorId);
		return calculateQuote(departureId, adultCount, childCount,
				insuranceId, passengerList);
	}

	private BookingView.Quote calculateQuote(Integer departureId,
			int adultCount, int childCount, Integer insuranceId,
			List<Passenger> passengerList) {
		check(departureId != null, "Vui lòng chọn chuyến khởi hành.");
		Departure departure = require(Departure.class, departureId,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		Tour tour = requireApprovedGroupTour(departure.getTourId());
		BigDecimal adultFare = departure.getAdultPrice()
				.multiply(BigDecimal.valueOf(Math.max(0, adultCount)))
				.setScale(0, RoundingMode.HALF_UP);
		BigDecimal childFare = calculateChildUnitPrice(departure)
				.multiply(BigDecimal.valueOf(Math.max(0, childCount)));
		BigDecimal insuranceFee = BigDecimal.ZERO;
		String insuranceMessage = null;

		if (insuranceId != null) {
			InsurancePlan insurance = findInsurancePlan(insuranceId);
			if (insurance == null) {
				insuranceMessage = "Gói bảo hiểm không áp dụng cho hành khách.";
			} else {
				InsuranceEvaluation evaluation = evaluateInsurance(insurance,
						departure, tour, passengerList,
						LocalDate.now(BUSINESS_ZONE));
				if (evaluation.isEligible()) {
					insuranceFee = evaluation.getFee();
				} else {
					insuranceMessage = evaluation.getReason();
				}
			}
		}
		BigDecimal total = adultFare.add(childFare).add(insuranceFee)
				.setScale(0, RoundingMode.HALF_UP);
		return new BookingView.Quote(adultFare, childFare, insuranceFee,
				total, insuranceMessage);
	}

	@Override
	public void validateBookingDetails(Integer tourId, Integer departureId,
			int adultCount, int childCount, String contactName,
			String contactPhone, String contactEmail,
			List<Passenger> passengerList, Integer customerId) {
		requireCustomer(customerId);
		validateCounts(adultCount, childCount);
		validateContact(contactName, contactPhone, contactEmail);
		Departure departure = findSelectedDeparture(tourId, departureId);
		validateDepartureWindow(departure,
				LocalDateTime.now(BUSINESS_ZONE));
		validatePassengers(passengerList, adultCount, childCount,
				departure.getStartAt().toLocalDate());
		int freeCount = findFreeCount(departureId);
		int requestedSeats = adultCount + childCount;
		check(freeCount > 0, "Chuyến này đã hết chỗ.");
		check(freeCount >= requestedSeats,
				"Chuyến này chỉ còn " + freeCount + " chỗ, bạn đang đặt "
				+ requestedSeats + " chỗ.");
	}

	@Override
	public void validateOperatorBookingDetails(Integer departureId,
			int adultCount, int childCount, String contactName,
			String contactPhone, String contactEmail,
			List<Passenger> passengerList, Integer operatorId) {
		requireOperator(operatorId);
		check(departureId != null, "Vui lòng chọn chuyến khởi hành.");
		validateCounts(adultCount, childCount);
		validateOperatorContact(contactName, contactPhone, contactEmail);
		Departure departure = departureId == null ? null
				: em.find(Departure.class, departureId);
		check(departure != null,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		requireApprovedGroupTour(departure.getTourId());
		validateDepartureWindow(departure,
				LocalDateTime.now(BUSINESS_ZONE));
		validatePassengers(passengerList, adultCount, childCount,
				departure.getStartAt().toLocalDate());
		int freeCount = findFreeCount(departureId);
		int requestedSeats = adultCount + childCount;
		check(freeCount > 0, "Chuyến này đã hết chỗ.");
		check(freeCount >= requestedSeats,
				"Chuyến này chỉ còn " + freeCount + " chỗ, bạn đang đặt "
				+ requestedSeats + " chỗ.");
	}

	@Override
	public List<CancelPolicy> findBookingPolicies(Integer tourId,
			Integer customerId) {
		requireCustomer(customerId);
		requireApprovedGroupTour(tourId);
		List<CancelPolicy> policies = em.createQuery(
				"SELECT p FROM CancelPolicy p WHERE p.tourId = :tourId "
				+ "ORDER BY p.minDays DESC", CancelPolicy.class)
				.setParameter("tourId", tourId)
				.getResultList();
		if (!policies.isEmpty()) {
			return policies;
		}
		return em.createQuery(
				"SELECT p FROM CancelPolicy p WHERE p.tourId IS NULL "
				+ "ORDER BY p.minDays DESC", CancelPolicy.class)
				.getResultList();
	}

	@Override
	public List<CancelPolicy> findOperatorBookingPolicies(
			Integer departureId, Integer operatorId) {
		requireOperator(operatorId);
		Departure departure = departureId == null
				? null : em.find(Departure.class, departureId);
		check(departure != null,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		Integer tourId = departure.getTourId();
		requireApprovedGroupTour(tourId);
		List<CancelPolicy> policies = em.createQuery(
				"SELECT p FROM CancelPolicy p WHERE p.tourId = :tourId "
				+ "ORDER BY p.minDays DESC", CancelPolicy.class)
				.setParameter("tourId", tourId)
				.getResultList();
		if (!policies.isEmpty()) {
			return policies;
		}
		return em.createQuery(
				"SELECT p FROM CancelPolicy p WHERE p.tourId IS NULL "
				+ "ORDER BY p.minDays DESC", CancelPolicy.class)
				.getResultList();
	}

	@Override
	public List<BookingView.GuestSuggestion> findRecentOperatorGuests(
			String searchText, Integer operatorId) {
		requireOperator(operatorId);
		String search = trimToNull(searchText);
		StringBuilder queryText = new StringBuilder(
				"SELECT b FROM Booking b WHERE b.createdBy = :operatorId "
				+ "AND b.customerId IS NULL ");
		if (search != null) {
			queryText.append("AND (LOWER(b.contactName) LIKE :search "
					+ "OR LOWER(b.contactPhone) LIKE :search "
					+ "OR LOWER(b.contactEmail) LIKE :search) ");
		}
		queryText.append("ORDER BY b.createdAt DESC");
		jakarta.persistence.TypedQuery<Booking> query = em.createQuery(
				queryText.toString(), Booking.class)
				.setParameter("operatorId", operatorId)
				.setMaxResults(50);
		if (search != null) {
			query.setParameter("search",
					"%" + search.toLowerCase(java.util.Locale.ROOT) + "%");
		}
		List<Booking> bookings = query.getResultList();
		Set<String> seenPhones = new HashSet<>();
		List<BookingView.GuestSuggestion> suggestions = new ArrayList<>();
		for (Booking booking : bookings) {
			String phone = trimToNull(booking.getContactPhone());
			if (phone != null && seenPhones.add(phone)) {
				suggestions.add(new BookingView.GuestSuggestion(
						booking.getContactName(), phone,
						booking.getContactEmail()));
			}
			if (suggestions.size() == 10) {
				break;
			}
		}
		return suggestions;
	}

	@Override
	public List<Passenger> findPreviousOperatorPassengers(
			String contactPhone, Integer operatorId) {
		requireOperator(operatorId);
		check(isValidPhone(contactPhone),
				"Vui lòng nhập số điện thoại người liên hệ.");
		List<Booking> previousBookings = em.createQuery(
				"SELECT b FROM Booking b WHERE b.createdBy = :operatorId "
				+ "AND b.customerId IS NULL AND b.contactPhone = :phone "
				+ "ORDER BY b.createdAt DESC", Booking.class)
				.setParameter("operatorId", operatorId)
				.setParameter("phone", contactPhone.trim())
				.setMaxResults(1)
				.getResultList();
		if (previousBookings.isEmpty()) {
			return new ArrayList<>();
		}
		return em.createQuery(
				"SELECT p FROM Passenger p WHERE p.bookingId = :bookingId "
				+ "ORDER BY p.passengerId", Passenger.class)
				.setParameter("bookingId",
						previousBookings.get(0).getBookingId())
				.getResultList();
	}

	@Override
	public BookingView.OperatorReceipt findOperatorReceipt(
			Integer bookingId, Integer operatorId) {
		requireOperator(operatorId);
		Booking booking = bookingId == null
				? null : em.find(Booking.class, bookingId);
		check(booking != null
				&& Objects.equals(booking.getCreatedBy(), operatorId)
				&& booking.getCustomerId() == null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		Departure departure = em.find(Departure.class,
				booking.getDepartureId());
		check(departure != null,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		Tour tour = em.find(Tour.class, departure.getTourId());
		check(tour != null,
				"Không tìm thấy tour. Có thể dữ liệu đã bị xóa.");
		List<Passenger> passengers = em.createQuery(
				"SELECT p FROM Passenger p WHERE p.bookingId = :bookingId "
				+ "ORDER BY p.passengerId", Passenger.class)
				.setParameter("bookingId", bookingId)
				.getResultList();
		return new BookingView.OperatorReceipt(booking, tour.getTourName(),
				departure.getStartAt(), departure.getEndAt(), passengers);
	}

	@Override
	public Booking findCustomerBooking(Integer bookingId, Integer customerId) {
		requireCustomer(customerId);
		Booking booking = bookingId == null
				? null : em.find(Booking.class, bookingId);
		check(booking != null
				&& Objects.equals(booking.getCustomerId(), customerId),
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		return booking;
	}

	@Override
	public Booking createRequest(Integer customerId, Integer departureId,
			int adultCount, int childCount, String contactName,
			String contactPhone, String contactEmail) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void applyQuote(Integer bookingId, BigDecimal totalAmount) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void openForPayment(Integer bookingId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void confirmBooking(Integer bookingId, Integer staffId) {
		requireOperatorOrAdmin(staffId);
		check(bookingId != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		Booking booking = em.find(Booking.class, bookingId,
				LockModeType.PESSIMISTIC_WRITE);
		check(booking != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		if (!IConstants.BOOKING_PENDING.equals(booking.getStatus())) {
			throw new com.antravel.common.BusinessException(
					"Đơn #" + bookingId
					+ " không còn ở trạng thái chờ xác nhận (hiện là "
					+ (booking.getStatus() == null
							? "không xác định" : booking.getStatus()) + ").");
		}
		BigDecimal paidNet = calculatePaidNet(bookingId);
		check(booking.getTotalAmount() != null
				&& paidNet.compareTo(booking.getTotalAmount()) >= 0,
				"Đơn #" + bookingId
				+ " chưa thanh toán đủ nên chưa thể xác nhận.");
		Departure departure = em.find(Departure.class,
				booking.getDepartureId(), LockModeType.PESSIMISTIC_WRITE);
		check(departure != null,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		check(IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus())
				&& departure.getStartAt() != null
				&& departure.getStartAt().isAfter(
						LocalDateTime.now(BUSINESS_ZONE)),
				"Chuyến đã khởi hành hoặc bị hủy, không thể xác nhận đơn.");

		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		int changed = em.createQuery(
				"UPDATE Booking b SET b.status = :confirmed, "
				+ "b.statusNote = :statusNote "
				+ "WHERE b.bookingId = :bookingId "
				+ "AND b.status = :pending")
				.setParameter("confirmed", IConstants.BOOKING_CONFIRMED)
				.setParameter("statusNote", "Đơn đã được xác nhận")
				.setParameter("bookingId", bookingId)
				.setParameter("pending", IConstants.BOOKING_PENDING)
				.executeUpdate();
		check(changed == 1,
				"Dữ liệu vừa được người khác thay đổi. "
				+ "Vui lòng tải lại trang và thử lại.");
		booking.setStatus(IConstants.BOOKING_CONFIRMED);
		booking.setStatusNote("Đơn đã được xác nhận");
		em.flush();

		BookingDocument contract = documentService.issueContract(bookingId);
		documentService.trySendMail(IConstants.TEMPLATE_CONFIRM_MAIL,
				bookingId);

		if (booking.getCustomerId() != null) {
			Notification notification = new Notification();
			notification.setDepartureId(booking.getDepartureId());
			notification.setUserId(booking.getCustomerId());
			notification.setSenderId(staffId);
			notification.setNoticeType(IConstants.NOTICE_BOOKING_INFO);
			notification.setTitle("Đơn đã được xác nhận");
			notification.setContent("Đơn #" + bookingId
					+ " đã được xác nhận và hợp đồng "
					+ contract.getDocumentCode() + " đã được tạo.");
			notification.setCreatedAt(now);
			em.persist(notification);
		}

		AuditLog audit = new AuditLog();
		audit.setUserId(staffId);
		audit.setModuleName("BOOKING");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(bookingId));
		audit.setOldData("{\"status\":\"PENDING\"}");
		audit.setNewData("{\"status\":\"CONFIRMED\",\"contractCode\":\""
				+ jsonEscapeContract(contract.getDocumentCode()) + "\"}");
		audit.setCreatedAt(now);
		em.persist(audit);
	}

	@Override
	public void rejectBooking(Integer bookingId, Integer staffId,
			String reason) {
		requireOperatorOrAdmin(staffId);
		check(reason != null && reason.trim().length() >= 10,
				"Vui lòng nhập lý do từ chối (ít nhất 10 ký tự).");
		check(bookingId != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		Booking booking = em.find(Booking.class, bookingId,
				LockModeType.PESSIMISTIC_WRITE);
		check(booking != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		if (!IConstants.BOOKING_PENDING.equals(booking.getStatus())) {
			throw new com.antravel.common.BusinessException(
					"Đơn #" + bookingId
					+ " không còn ở trạng thái chờ xác nhận (hiện là "
					+ (booking.getStatus() == null
							? "không xác định" : booking.getStatus()) + ").");
		}

		String normalizedReason = reason.trim();
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		int changed = em.createQuery(
				"UPDATE Booking b SET b.status = :rejected, "
				+ "b.statusNote = :statusNote "
				+ "WHERE b.bookingId = :bookingId "
				+ "AND b.status = :pending")
				.setParameter("rejected", IConstants.BOOKING_REJECTED)
				.setParameter("statusNote", normalizedReason)
				.setParameter("bookingId", bookingId)
				.setParameter("pending", IConstants.BOOKING_PENDING)
				.executeUpdate();
		check(changed == 1,
				"Dữ liệu vừa được người khác thay đổi. "
				+ "Vui lòng tải lại trang và thử lại.");
		booking.setStatus(IConstants.BOOKING_REJECTED);
		booking.setStatusNote(normalizedReason);

		BigDecimal refundAmount = calculatePaidNet(bookingId);
		if (refundAmount.signum() > 0) {
			List<CashEntry> existingRefund = em.createQuery(
					"SELECT c FROM CashEntry c "
					+ "WHERE c.bookingId = :bookingId "
					+ "AND c.direction = :direction "
					+ "AND c.entryType = :entryType "
					+ "AND c.status = :status "
					+ "AND c.note = :note "
					+ "ORDER BY c.entryId",
					CashEntry.class)
					.setParameter("bookingId", bookingId)
					.setParameter("direction", IConstants.CASH_OUT)
					.setParameter("entryType", IConstants.ENTRY_REFUND)
					.setParameter("status", IConstants.CASH_STATUS_PENDING)
					.setParameter("note", "Hoàn tiền do từ chối đơn")
					.setMaxResults(1).getResultList();
			if (existingRefund.isEmpty()) {
				CashEntry refund = new CashEntry();
				refund.setDirection(IConstants.CASH_OUT);
				refund.setEntryType(IConstants.ENTRY_REFUND);
				refund.setStatus(IConstants.CASH_STATUS_PENDING);
				refund.setAmount(refundAmount.setScale(0,
						RoundingMode.HALF_UP));
				refund.setTaxRate(BigDecimal.ZERO);
				refund.setPayMethod("BANK_TRANSFER");
				refund.setReferenceCode("TV-RF-" + bookingId + "-"
						+ UUID.randomUUID().toString()
								.substring(0, 8).toUpperCase());
				refund.setBookingId(bookingId);
				refund.setDepartureId(booking.getDepartureId());
				refund.setCreatedBy(staffId);
				refund.setNote("Hoàn tiền do từ chối đơn");
				refund.setEntryAt(now);
				refund.setReconciledAt(null);
				em.persist(refund);
			}
		}

		if (booking.getCustomerId() != null) {
			Notification notification = new Notification();
			notification.setDepartureId(booking.getDepartureId());
			notification.setUserId(booking.getCustomerId());
			notification.setSenderId(staffId);
			notification.setNoticeType(IConstants.NOTICE_BOOKING_INFO);
			notification.setTitle("Đơn đã bị từ chối");
			notification.setContent("Đơn #" + bookingId
					+ " đã bị từ chối. Lý do: " + normalizedReason);
			notification.setCreatedAt(now);
			em.persist(notification);
		}
		documentService.trySendMail(IConstants.TEMPLATE_CANCEL_MAIL,
				bookingId);

		AuditLog audit = new AuditLog();
		audit.setUserId(staffId);
		audit.setModuleName("BOOKING");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(bookingId));
		audit.setOldData("{\"status\":\"PENDING\"}");
		audit.setNewData("{\"status\":\"REJECTED\",\"statusNote\":\""
				+ jsonEscapeContract(normalizedReason)
				+ "\",\"refundAmount\":\""
				+ refundAmount.toPlainString() + "\"}");
		audit.setCreatedAt(now);
		em.persist(audit);
	}

	@Override
	public void changePriority(Integer bookingId, int priority) {
		changePriority(bookingId, priority, requireSystemUserId());
	}

	@Override
	public void changePriority(Integer bookingId, int priority,
			Integer operatorId) {
		requireOperatorOrAdmin(operatorId);
		check(priority >= 1 && priority <= 5,
				"Mức ưu tiên phải từ 1 đến 5.");
		check(bookingId != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		Booking booking = em.find(Booking.class, bookingId,
				LockModeType.PESSIMISTIC_WRITE);
		check(booking != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		Short oldPriority = booking.getPriority();
		int oldValue = oldPriority == null ? 3 : oldPriority.intValue();
		int changed = em.createQuery(
				"UPDATE Booking b SET b.priority = :priority "
				+ "WHERE b.bookingId = :bookingId")
				.setParameter("priority", Short.valueOf((short) priority))
				.setParameter("bookingId", bookingId)
				.executeUpdate();
		check(changed == 1,
				"Dữ liệu vừa được người khác thay đổi. "
				+ "Vui lòng tải lại trang và thử lại.");
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		AuditLog audit = new AuditLog();
		audit.setUserId(operatorId);
		audit.setModuleName("BOOKING");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(bookingId));
		audit.setOldData("{\"priority\":" + oldValue + "}");
		audit.setNewData("{\"priority\":" + priority + "}");
		audit.setCreatedAt(now);
		em.persist(audit);
	}

	@Override
	public List<BookingView.PendingBookingRow> findPendingQueue(
			Integer operatorId) {
		requireOperatorOrAdmin(operatorId);
		List<Booking> bookings = em.createQuery(
				"SELECT b FROM Booking b WHERE b.status = :status "
				+ "ORDER BY b.priority ASC, "
				+ "CASE WHEN b.resentAt IS NOT NULL THEN 0 ELSE 1 END ASC, "
				+ "b.createdAt ASC, b.bookingId ASC",
				Booking.class)
				.setParameter("status", IConstants.BOOKING_PENDING)
				.getResultList();
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		List<BookingView.PendingBookingRow> rows = new ArrayList<>();
		for (Booking booking : bookings) {
			Departure departure = em.find(Departure.class,
					booking.getDepartureId());
			Tour tour = departure == null ? null
					: em.find(Tour.class, departure.getTourId());
			LocalDateTime waitingFrom = booking.getResentAt() != null
					? booking.getResentAt()
					: booking.getCreatedAt();
			long waitingMinutes = waitingFrom == null ? 0
					: java.time.Duration.between(waitingFrom, now)
							.toMinutes();
			rows.add(new BookingView.PendingBookingRow(
					booking,
					tour == null ? "" : tour.getTourName(),
					departure == null ? null : departure.getStartAt(),
					calculatePaidNet(booking.getBookingId()),
					booking.getResentAt() != null,
					Math.max(0, waitingMinutes)));
		}
		return rows;
	}

	@Override
	public long countPendingQueue(Integer operatorId) {
		requireOperatorOrAdmin(operatorId);
		return em.createQuery(
				"SELECT COUNT(b) FROM Booking b "
				+ "WHERE b.status = :status",
				Long.class)
				.setParameter("status", IConstants.BOOKING_PENDING)
				.getSingleResult();
	}

	@Override
	@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
	public List<BookingView.BatchConfirmResult> confirmPendingBatch(
			List<Integer> bookingIds, Integer operatorId) {
		requireOperatorOrAdmin(operatorId);
		List<BookingView.BatchConfirmResult> results = new ArrayList<>();
		if (bookingIds == null || bookingIds.isEmpty()) {
			return results;
		}
		for (Integer bookingId : bookingIds) {
			try {
				bookingActionService.confirmBooking(bookingId, operatorId);
				results.add(new BookingView.BatchConfirmResult(
						bookingId, true,
						"Đã xác nhận đơn #" + bookingId + "."));
			} catch (com.antravel.common.BusinessException e) {
				results.add(new BookingView.BatchConfirmResult(
						bookingId, false, e.getMessage()));
			} catch (RuntimeException e) {
				results.add(new BookingView.BatchConfirmResult(
						bookingId, false,
						"Dữ liệu vừa được người khác thay đổi. "
						+ "Vui lòng tải lại trang và thử lại."));
			}
		}
		return results;
	}

	@Override
	public void resendRequest(Integer bookingId, Integer customerId) {
		requireCustomer(customerId);
		Booking booking = em.find(Booking.class, bookingId,
				LockModeType.PESSIMISTIC_WRITE);
		check(booking != null
				&& Objects.equals(booking.getCustomerId(), customerId),
				"Không tìm thấy đơn đặt tour. Có thể đơn không thuộc tài khoản của bạn.");
		check(IConstants.BOOKING_PENDING.equals(booking.getStatus()),
				"Chỉ có thể gửi lại yêu cầu cho đơn đang chờ xác nhận.");
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		LocalDateTime latestPaidAt = findLatestPaidTransactionAt(bookingId);
		LocalDateTime waitingMoc = latestPaidAt;
		if (booking.getResentAt() != null
				&& (waitingMoc == null
				|| booking.getResentAt().isAfter(waitingMoc))) {
			waitingMoc = booking.getResentAt();
		}
		if (waitingMoc == null) {
			waitingMoc = booking.getCreatedAt();
		}
		LocalDateTime allowedAt = waitingMoc == null
				? now.minusHours(48)
				: waitingMoc.plusHours(48);
		if (now.isBefore(allowedAt)) {
			if (booking.getResentAt() != null
					&& now.isBefore(booking.getResentAt().plusHours(48))) {
				long remainingMinutes =
						java.time.Duration.between(now, allowedAt).toMinutes();
				long remainingHours = (remainingMinutes + 59) / 60;
				throw new com.antravel.common.BusinessException(
						"Bạn đã gửi lại yêu cầu lúc "
						+ formatServiceDateTime(booking.getResentAt())
						+ ". Vui lòng chờ thêm " + remainingHours + " giờ.");
			}
			throw new com.antravel.common.BusinessException(
					"Đơn chưa đủ 2 ngày chờ xử lý. Bạn có thể gửi lại sau "
					+ formatServiceDateTime(allowedAt) + ".");
		}

		List<UserAccount> operators = em.createQuery(
				"SELECT u FROM UserAccount u "
				+ "WHERE u.roleName = :roleName "
				+ "AND u.status = :status "
				+ "ORDER BY u.userId",
				UserAccount.class)
				.setParameter("roleName", IConstants.ROLE_OPERATOR)
				.setParameter("status", IConstants.USER_ACTIVE)
				.getResultList();
		check(!operators.isEmpty(),
				"Hiện chưa có điều hành viên nào để nhận yêu cầu. "
				+ "Vui lòng liên hệ hotline.");

		String oldResentAt = booking.getResentAt() == null
				? "null"
				: "\"" + booking.getResentAt() + "\"";
		booking.setResentAt(now);
		int changed = em.createQuery(
				"UPDATE Booking b SET b.resentAt = :now "
				+ "WHERE b.bookingId = :bookingId "
				+ "AND b.status = :pending")
				.setParameter("now", now)
				.setParameter("bookingId", bookingId)
				.setParameter("pending", IConstants.BOOKING_PENDING)
				.executeUpdate();
		check(changed == 1,
				"Dữ liệu vừa được người khác thay đổi. "
				+ "Vui lòng tải lại trang và thử lại.");

		long waitingDays = waitingMoc == null ? 0
				: java.time.Duration.between(waitingMoc, now).toDays();
		if (waitingDays < 1) {
			waitingDays = 1;
		}
		for (UserAccount operator : operators) {
			Notification notification = new Notification();
			notification.setDepartureId(booking.getDepartureId());
			notification.setUserId(operator.getUserId());
			notification.setSenderId(customerId);
			notification.setNoticeType(IConstants.NOTICE_BOOKING_INFO);
			notification.setTitle("Khách gửi lại yêu cầu xác nhận");
			notification.setContent(
					"Khách yêu cầu xử lý đơn #" + bookingId
					+ " (đã chờ " + waitingDays + " ngày)");
			notification.setCreatedAt(now);
			em.persist(notification);
		}

		AuditLog audit = new AuditLog();
		audit.setUserId(customerId);
		audit.setModuleName("BOOKING");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(bookingId));
		audit.setOldData("{\"resentAt\":" + oldResentAt + "}");
		audit.setNewData("{\"resentAt\":\"" + now + "\"}");
		audit.setCreatedAt(now);
		em.persist(audit);
	}

	@Override
	public BigDecimal estimateRefund(Integer bookingId) {
		Booking booking = bookingId == null
				? null : em.find(Booking.class, bookingId);
		check(booking != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		return calculateCustomerRefundPreview(booking, null)
				.getRefundAmount();
	}

	@Override
	public void cancelBooking(Integer bookingId, Integer userId,
			String reason) {
		cancelBooking(bookingId, userId, reason, null, true);
	}

	@Override
	public BookingView.RefundPreview previewRefund(Integer bookingId,
			Integer customerId) {
		requireCustomer(customerId);
		Booking booking = bookingId == null
				? null : em.find(Booking.class, bookingId);
		check(booking != null
				&& Objects.equals(booking.getCustomerId(), customerId),
				"Không tìm thấy đơn đặt tour. Có thể đơn không thuộc tài khoản của bạn.");
		return calculateCustomerRefundPreview(booking, customerId);
	}

	@Override
	public void cancelBooking(Integer bookingId, Integer userId,
			String reason, BigDecimal previewedRefundAmount,
			boolean understood) {
		requireCustomer(userId);
		check(understood,
				"Vui lòng xác nhận bạn đã hiểu việc hủy không thể hoàn tác.");
		Booking booking = em.find(Booking.class, bookingId,
				LockModeType.PESSIMISTIC_WRITE);
		check(booking != null
				&& Objects.equals(booking.getCustomerId(), userId),
				"Không tìm thấy đơn đặt tour. Có thể đơn không thuộc tài khoản của bạn.");
		check(!IConstants.BOOKING_CANCELLED.equals(booking.getStatus()),
				"Đơn đã được hủy trước đó.");
		check(IConstants.BOOKING_HOLDING.equals(booking.getStatus())
				|| IConstants.BOOKING_PENDING.equals(booking.getStatus())
				|| IConstants.BOOKING_CONFIRMED.equals(booking.getStatus()),
				"Đơn ở trạng thái " + booking.getStatus()
				+ ", không thể hủy.");
		Departure departure = em.find(Departure.class,
				booking.getDepartureId());
		check(departure != null,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		check(departure.getStartAt() != null
				&& departure.getStartAt().isAfter(LocalDateTime.now(BUSINESS_ZONE)),
				"Chuyến đã khởi hành, bạn không thể hủy đơn này.");

		BookingView.RefundPreview realPreview =
				calculateCustomerRefundPreview(booking, userId);
		if (previewedRefundAmount != null
				&& previewedRefundAmount.compareTo(
						realPreview.getRefundAmount()) != 0) {
			throw new com.antravel.common.BusinessException(
					"Số tiền hoàn đã thay đổi so với lúc bạn xem (từ "
					+ previewedRefundAmount.setScale(0,
							RoundingMode.HALF_UP).toPlainString()
					+ " thành "
					+ realPreview.getRefundAmount().setScale(0,
							RoundingMode.HALF_UP).toPlainString()
					+ "). Vui lòng xem lại và xác nhận.");
		}

		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		String oldStatus = booking.getStatus();
		int changed = em.createQuery(
				"UPDATE Booking b SET b.status = :cancelled, "
				+ "b.statusNote = :statusNote, b.cancelledAt = :cancelledAt "
				+ "WHERE b.bookingId = :bookingId "
				+ "AND b.status = :oldStatus")
				.setParameter("cancelled", IConstants.BOOKING_CANCELLED)
				.setParameter("statusNote",
						reason == null || reason.trim().isEmpty()
								? "Khách hàng hủy tour" : reason.trim())
				.setParameter("cancelledAt", now)
				.setParameter("bookingId", bookingId)
				.setParameter("oldStatus", oldStatus)
				.executeUpdate();
		check(changed == 1,
				"Dữ liệu vừa được người khác thay đổi. "
				+ "Vui lòng tải lại trang và thử lại.");
		booking.setStatus(IConstants.BOOKING_CANCELLED);
		booking.setStatusNote(reason == null || reason.trim().isEmpty()
				? "Khách hàng hủy tour" : reason.trim());
		booking.setCancelledAt(now);
		documentService.cancelDocumentsForBooking(
				bookingId, userId, booking.getStatusNote());
		documentService.trySendMail(IConstants.TEMPLATE_CANCEL_MAIL,
				bookingId);
		if (realPreview.getRefundAmount().signum() > 0) {
			List<CashEntry> existingRefund = em.createQuery(
					"SELECT c FROM CashEntry c "
					+ "WHERE c.bookingId = :bookingId "
					+ "AND c.direction = :direction "
					+ "AND c.entryType = :entryType "
					+ "AND c.status = :status "
					+ "AND c.note = :note",
					CashEntry.class)
					.setParameter("bookingId", bookingId)
					.setParameter("direction", IConstants.CASH_OUT)
					.setParameter("entryType", IConstants.ENTRY_REFUND)
					.setParameter("status", IConstants.CASH_STATUS_PENDING)
					.setParameter("note", "Hủy tour bởi khách")
					.setMaxResults(1).getResultList();
			if (existingRefund.isEmpty()) {
				CashEntry originPaid = findLatestPaidBookingEntry(bookingId);
				CashEntry refund = new CashEntry();
				refund.setDirection(IConstants.CASH_OUT);
				refund.setEntryType(IConstants.ENTRY_REFUND);
				refund.setStatus(IConstants.CASH_STATUS_PENDING);
				refund.setAmount(realPreview.getRefundAmount());
				refund.setTaxRate(originPaid == null
						? BigDecimal.ZERO
						: originPaid.getTaxRate());
				refund.setPayMethod("BANK_TRANSFER");
				refund.setReferenceCode("TV-RF-" + bookingId + "-"
						+ UUID.randomUUID().toString()
								.substring(0, 8).toUpperCase());
				refund.setBookingId(bookingId);
				refund.setDepartureId(booking.getDepartureId());
				refund.setCreatedBy(userId);
				refund.setNote("Hủy tour bởi khách");
				refund.setEntryAt(now);
				refund.setReconciledAt(null);
				em.persist(refund);
			}
		}
		List<UserAccount> notificationRecipients = em.createQuery(
				"SELECT u FROM UserAccount u "
				+ "WHERE u.status = :active "
				+ "AND u.roleName IN (:operator, :accountant)",
				UserAccount.class)
				.setParameter("active", IConstants.USER_ACTIVE)
				.setParameter("operator", IConstants.ROLE_OPERATOR)
				.setParameter("accountant", IConstants.ROLE_ACCOUNTANT)
				.getResultList();
		notificationRecipients.add(0, em.find(UserAccount.class, userId));
		for (UserAccount recipient : notificationRecipients) {
			if (recipient == null) {
				continue;
			}
			Notification notification = new Notification();
			notification.setDepartureId(booking.getDepartureId());
			notification.setUserId(recipient.getUserId());
			notification.setSenderId(userId);
			notification.setNoticeType(IConstants.NOTICE_BOOKING_INFO);
			notification.setTitle("Đơn đặt tour đã được hủy");
			notification.setContent("Khách hàng đã hủy đơn #" + bookingId
					+ ". Số tiền hoàn dự kiến: "
					+ realPreview.getRefundAmount()
							.setScale(0, RoundingMode.HALF_UP)
							.toPlainString() + " ₫.");
			notification.setCreatedAt(now);
			em.persist(notification);
		}
		AuditLog audit = new AuditLog();
		audit.setUserId(userId);
		audit.setModuleName("BOOKING");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(bookingId));
		audit.setOldData("{\"status\":\"" + oldStatus + "\"}");
		audit.setNewData("{\"status\":\"CANCELLED\",\"statusNote\":\""
				+ jsonEscapeContract(booking.getStatusNote())
				+ "\",\"refundAmount\":\""
				+ realPreview.getRefundAmount().toPlainString() + "\"}");
		audit.setCreatedAt(now);
		em.persist(audit);
	}

	@Override
	public void cancelByDeparture(Integer departureId) {
		Integer systemUserId = requireSystemUserId();
		cancelByDeparture(departureId, "Chuyến bị hủy", systemUserId);
	}

	@Override
	@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
	public DepartureCancellationResult cancelByDeparture(
			Integer departureId, String reason, Integer actorId) {
		check(departureId != null,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		Departure departure = em.find(Departure.class, departureId);
		check(departure != null,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		check(IConstants.DEPARTURE_CANCELLED.equals(departure.getStatus()),
				"Chuyến chưa bị hủy nên không thể hủy hàng loạt đơn.");

		UserAccount actor = actorId == null ? null
				: em.find(UserAccount.class, actorId);
		boolean authorized = actor != null
				&& IConstants.USER_ACTIVE.equals(actor.getStatus())
				&& (IConstants.ROLE_ADMIN.equals(actor.getRoleName())
				|| IConstants.ROLE_OPERATOR.equals(actor.getRoleName()));
		check(authorized,
				"Bạn không có quyền hủy đơn của chuyến này.");

		List<Integer> bookingIds = em.createQuery(
				"SELECT b.bookingId FROM Booking b "
				+ "WHERE b.departureId = :departureId "
				+ "AND b.status IN :statuses "
				+ "ORDER BY b.bookingId",
				Integer.class)
				.setParameter("departureId", departureId)
				.setParameter("statuses", List.of(
						IConstants.BOOKING_HOLDING,
						IConstants.BOOKING_PENDING,
						IConstants.BOOKING_CONFIRMED))
				.getResultList();

		int cancelledCount = 0;
		int skippedCount = 0;
		int errorCount = 0;
		BigDecimal totalRefund = BigDecimal.ZERO;
		List<DepartureCancellationResult.BookingCancellationError> errors =
				new ArrayList<>();
		for (Integer bookingId : bookingIds) {
			try {
				DepartureCancellationWorker.DepartureOutcomeResult outcome =
						departureCancellationWorker.cancelBooking(
								bookingId, departureId, actorId,
								reason == null ? "Chuyến bị hủy" : reason.trim());
				if (outcome.getOutcome()
						== DepartureCancellationWorker.DepartureOutcome.CANCELLED) {
					cancelledCount++;
					totalRefund = totalRefund.add(outcome.getRefundAmount())
							.setScale(0, RoundingMode.HALF_UP);
				} else if (outcome.getOutcome()
						== DepartureCancellationWorker.DepartureOutcome.SKIPPED) {
					skippedCount++;
				} else {
					errorCount++;
					errors.add(
							new DepartureCancellationResult
									.BookingCancellationError(
											bookingId,
											outcome.getErrorReason()));
				}
			} catch (RuntimeException e) {
				errorCount++;
				errors.add(
						new DepartureCancellationResult
								.BookingCancellationError(
										bookingId,
										"Lỗi hệ thống khi hủy đơn."));
			}
		}
		return new DepartureCancellationResult(cancelledCount, skippedCount,
				errorCount, totalRefund, errors);
	}

	@Override
	@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
	public int expireHolds() {
		return runExpiryScan().getExpiredCount();
	}

	@Override
	@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
	public BookingExpiryResult expireOverdueHoldings() {
		return runExpiryScan();
	}

	@Override
	public List<Booking> findByCustomer(Integer customerId) {
		requireCustomer(customerId);
		return em.createQuery(
				"SELECT b FROM Booking b WHERE b.customerId = :customerId "
				+ "ORDER BY b.createdAt DESC, b.bookingId DESC",
				Booking.class)
				.setParameter("customerId", customerId)
				.getResultList();
	}

	@Override
	public List<BookingView.CustomerHistoryRow> findByCustomer(
			Integer customerId, String status, LocalDate fromDate,
			LocalDate toDate, String searchText, int first, int pageSize) {
		requireCustomer(customerId);
		check(first >= 0 && pageSize > 0,
				"Tham số phân trang không hợp lệ.");
		StringBuilder jpql = new StringBuilder(
				"SELECT b FROM Booking b WHERE b.customerId = :customerId");
		bindCustomerHistoryFilter(jpql, status, fromDate, toDate, searchText);
		jpql.append(" ORDER BY b.createdAt DESC, b.bookingId DESC");
		jakarta.persistence.TypedQuery<Booking> query = em.createQuery(
				jpql.toString(), Booking.class);
		bindCustomerHistoryParameters(query, customerId, status, fromDate,
				toDate, searchText);
		query.setFirstResult(first).setMaxResults(pageSize);
		List<Booking> bookings = query.getResultList();
		List<BookingView.CustomerHistoryRow> rows = new ArrayList<>();
		Map<Integer, BigDecimal> paidAmounts =
				findPaidBookingAmounts(bookings);
		for (Booking booking : bookings) {
			Departure departure = em.find(Departure.class,
					booking.getDepartureId());
			Tour tour = departure == null ? null
					: em.find(Tour.class, departure.getTourId());
			DmVehicle vehicle = findDepartureVehicle(departure);
			Long transactionCount = em.createQuery(
					"SELECT COUNT(c) FROM CashEntry c "
					+ "WHERE c.bookingId = :bookingId",
					Long.class)
					.setParameter("bookingId", booking.getBookingId())
					.getSingleResult();
			rows.add(new BookingView.CustomerHistoryRow(
					booking,
					tour == null ? null : tour.getTourId(),
					tour == null ? "" : tour.getTourName(),
					tour == null ? null : tour.getImageUrl(),
					departure == null ? null : departure.getStartAt(),
					departure == null ? null : departure.getEndAt(),
					vehicle == null ? null : vehicle.getVehicleName(),
					vehicle == null ? null : vehicle.getPlateNumber(),
					departure == null ? null : departure.getStatus(),
					transactionCount != null && transactionCount > 0,
					findLatestPaidTransactionAt(booking.getBookingId()),
					paidAmounts.get(booking.getBookingId())));
		}
		return rows;
	}

	@Override
	public long countByCustomer(Integer customerId, String status,
			LocalDate fromDate, LocalDate toDate, String searchText) {
		requireCustomer(customerId);
		StringBuilder jpql = new StringBuilder(
				"SELECT COUNT(b) FROM Booking b "
				+ "WHERE b.customerId = :customerId");
		bindCustomerHistoryFilter(jpql, status, fromDate, toDate, searchText);
		jakarta.persistence.TypedQuery<Long> query = em.createQuery(
				jpql.toString(), Long.class);
		bindCustomerHistoryParameters(query, customerId, status, fromDate,
				toDate, searchText);
		return query.getSingleResult();
	}

	@Override
	public BookingView.CustomerBookingDetail getDetail(Integer bookingId,
			Integer customerId) {
		requireCustomer(customerId);
		Booking booking = bookingId == null
				? null : em.find(Booking.class, bookingId);
		check(booking != null
				&& Objects.equals(booking.getCustomerId(), customerId),
				"Không tìm thấy đơn đặt tour. Có thể đơn không thuộc tài khoản của bạn.");
		Departure departure = em.find(Departure.class,
				booking.getDepartureId());
		Tour tour = departure == null ? null
				: em.find(Tour.class, departure.getTourId());
		DmVehicle vehicle = findDepartureVehicle(departure);
		List<Passenger> passengers = em.createQuery(
				"SELECT p FROM Passenger p WHERE p.bookingId = :bookingId "
				+ "ORDER BY p.passengerId", Passenger.class)
				.setParameter("bookingId", bookingId)
				.getResultList();
		DmInsurance insurance = booking.getInsuranceId() == null ? null
				: em.find(DmInsurance.class, booking.getInsuranceId());
		List<CashEntry> transactions = em.createQuery(
				"SELECT c FROM CashEntry c WHERE c.bookingId = :bookingId "
				+ "ORDER BY c.entryAt DESC, c.entryId DESC",
				CashEntry.class)
				.setParameter("bookingId", bookingId)
				.getResultList();
		List<BookingDocument> documents = em.createQuery(
				"SELECT d FROM BookingDocument d "
				+ "WHERE d.bookingId = :bookingId "
				+ "AND d.status <> :cancelled "
				+ "ORDER BY d.issuedAt DESC",
				BookingDocument.class)
				.setParameter("bookingId", bookingId)
				.setParameter("cancelled", IConstants.DOCUMENT_STATUS_CANCELLED)
				.getResultList();
		List<AuditLog> timeline = em.createQuery(
				"SELECT a FROM AuditLog a "
				+ "WHERE a.moduleName = :moduleName "
				+ "AND a.recordId = :recordId "
				+ "ORDER BY a.createdAt ASC, a.logId ASC",
				AuditLog.class)
				.setParameter("moduleName", "BOOKING")
				.setParameter("recordId", String.valueOf(bookingId))
				.getResultList();
		return new BookingView.CustomerBookingDetail(
				booking,
				tour == null ? null : tour.getTourId(),
				tour == null ? "" : tour.getTourName(),
				tour == null ? null : tour.getImageUrl(),
				departure == null ? null : departure.getStartAt(),
				departure == null ? null : departure.getEndAt(),
				departure == null ? null : departure.getMeetingPoint(),
				vehicle == null ? null : vehicle.getVehicleName(),
				vehicle == null ? null : vehicle.getPlateNumber(),
				passengers, insurance, transactions, documents, timeline);
	}

	@Override
	public List<BookingView.DepartureOption> findOperatorDepartureSuggestions(
			String searchText, Integer operatorId) {
		requireOperatorOrAdmin(operatorId);
		String search = searchText == null ? "" : searchText.trim();
		LocalDate searchDate = parseDepartureSearchDate(search);
		String jpql = "SELECT d, t FROM Departure d, Tour t "
				+ "WHERE d.tourId = t.tourId "
				+ "AND d.status = :departureStatus "
				+ "AND t.status = :tourStatus "
				+ "AND t.tourType = :tourType ";
		if (!search.isEmpty() && searchDate == null) {
			jpql += "AND LOWER(t.tourName) LIKE :search ";
		} else if (searchDate != null) {
			jpql += "AND d.startAt >= :dayStart AND d.startAt < :dayEnd ";
		}
		jpql += "ORDER BY d.startAt";
		jakarta.persistence.TypedQuery<Object[]> query = em.createQuery(
				jpql, Object[].class)
				.setParameter("departureStatus",
						IConstants.DEPARTURE_SCHEDULED)
				.setParameter("tourStatus", IConstants.TOUR_APPROVED)
				.setParameter("tourType", IConstants.TOUR_TYPE_GROUP);
		if (!search.isEmpty() && searchDate == null) {
			query.setParameter("search",
					"%" + search.toLowerCase(Locale.ROOT) + "%");
		} else if (searchDate != null) {
			query.setParameter("dayStart", searchDate.atStartOfDay())
					.setParameter("dayEnd", searchDate.plusDays(1)
							.atStartOfDay());
		}
		List<Object[]> rows = query.setMaxResults(60).getResultList();
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		List<BookingView.DepartureOption> options = new ArrayList<>();
		for (Object[] row : rows) {
			Departure departure = (Departure) row[0];
			Tour tour = (Tour) row[1];
			options.add(toDepartureOption(departure, tour, now));
		}
		return options;
	}

	@Override
	public int countFreeSeatsForDeparture(Integer departureId) {
		check(departureId != null,
				"Vui lòng chọn chuyến để xem số chỗ còn.");
		@SuppressWarnings("unchecked")
		List<Object[]> rows = em.createNativeQuery(
				"SELECT soldCount, freeCount FROM vwDepartureSeat "
				+ "WHERE departureId = ?")
				.setParameter(1, departureId).getResultList();
		check(!rows.isEmpty(),
				"Không tìm thấy thông tin chỗ của chuyến.");
		return ((Number) rows.get(0)[1]).intValue();
	}

	@Override
	public BookingView.DepartureSummary findOperatorDepartureSummary(
			Integer departureId, Integer operatorId) {
		requireOperatorOrAdmin(operatorId);
		return buildDepartureSummary(departureId);
	}

	@Override
	public BookingView.DepartureSummary findTourCreatorDepartureSummary(
			Integer departureId, Integer creatorId) {
		UserAccount creator = creatorId == null
				? null : em.find(UserAccount.class, creatorId);
		check(creator != null
				&& IConstants.USER_ACTIVE.equals(creator.getStatus())
				&& (IConstants.ROLE_OPERATOR.equals(creator.getRoleName())
				|| IConstants.ROLE_ADMIN.equals(creator.getRoleName())),
				"Bạn không có quyền xem thông tin chuyến này.");
		Departure departure = requireDeparture(departureId);
		Tour tour = em.find(Tour.class, departure.getTourId());
		check(tour != null
				&& (IConstants.ROLE_ADMIN.equals(creator.getRoleName())
				|| Objects.equals(tour.getCreatorId(), creatorId)),
				"Bạn chỉ được xem chuyến thuộc tour do mình quản lý.");
		return buildDepartureSummary(departureId);
	}

	private BookingView.DepartureSummary buildDepartureSummary(
			Integer departureId) {
		check(departureId != null,
				"Vui lòng chọn chuyến để xem danh sách.");
		Departure departure = em.find(Departure.class, departureId);
		check(departure != null,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		Tour tour = em.find(Tour.class, departure.getTourId());
		check(tour != null,
				"Không tìm thấy tour. Có thể dữ liệu đã bị xóa.");

		@SuppressWarnings("unchecked")
		List<Object[]> seatRows = em.createNativeQuery(
				"SELECT soldCount, freeCount FROM vwDepartureSeat "
				+ "WHERE departureId = ?")
				.setParameter(1, departureId).getResultList();
		check(!seatRows.isEmpty(),
				"Không tìm thấy thông tin chỗ của chuyến.");
		int soldCount = ((Number) seatRows.get(0)[0]).intValue();
		int freeCount = ((Number) seatRows.get(0)[1]).intValue();
		int seatCount = departure.getSeatCount() == null
				? soldCount + freeCount : departure.getSeatCount();

		Map<String, Long> counts = new LinkedHashMap<>();
		for (String status : bookingStatuses()) {
			counts.put(status, 0L);
		}
		List<Object[]> countRows = em.createQuery(
				"SELECT b.status, COUNT(b) FROM Booking b "
				+ "WHERE b.departureId = :departureId GROUP BY b.status",
				Object[].class)
				.setParameter("departureId", departureId).getResultList();
		for (Object[] row : countRows) {
			counts.put((String) row[0], ((Number) row[1]).longValue());
		}

		DmVehicle vehicle = findDepartureVehicle(departure);
		List<String> guideNames = em.createQuery(
				"SELECT u.fullName FROM TripAssignment assignment, UserAccount u "
				+ "WHERE assignment.userId = u.userId "
				+ "AND assignment.departureId = :departureId "
				+ "AND assignment.duty = :duty ORDER BY u.fullName",
				String.class)
				.setParameter("departureId", departureId)
				.setParameter("duty", IConstants.DUTY_GUIDE)
				.getResultList();
		return new BookingView.DepartureSummary(departureId,
				tour.getTourName(), departure.getStartAt(), departure.getEndAt(),
				vehicle == null ? null : vehicle.getVehicleName(),
				vehicle == null ? null : vehicle.getPlateNumber(),
				departure.getDriverName(),
				String.join(", ", guideNames), seatCount, soldCount, freeCount,
				counts);
	}

	@Override
	public List<BookingView.DepartureBookingRow> findByDeparture(
			Integer departureId, String status, String searchText, int first,
			int pageSize, String sortField, boolean ascending,
			Integer operatorId) {
		requireOperatorOrAdmin(operatorId);
		requireDeparture(departureId);
		check(first >= 0 && pageSize > 0 && pageSize <= 100,
				"Tham số phân trang không hợp lệ.");
		List<Booking> bookings = queryDepartureBookings(departureId, status,
				searchText, sortField, ascending, first, pageSize, false);
		Map<Integer, BigDecimal> paidAmounts = findPaidBookingAmounts(bookings);
		List<BookingView.DepartureBookingRow> rows = new ArrayList<>();
		for (Booking booking : bookings) {
			BigDecimal paid = paidAmounts.getOrDefault(booking.getBookingId(),
					BigDecimal.ZERO);
			String paymentLabel = IConstants.BOOKING_PENDING.equals(
					booking.getStatus()) ? "Chờ xác nhận"
					: booking.getTotalAmount() != null
					&& paid.compareTo(booking.getTotalAmount()) >= 0
							? "Đã thu đủ" : "Chưa thu";
			rows.add(new BookingView.DepartureBookingRow(booking, paymentLabel));
		}
		return rows;
	}

	@Override
	public long countByDeparture(Integer departureId, String status,
			String searchText, Integer operatorId) {
		requireOperatorOrAdmin(operatorId);
		requireDeparture(departureId);
		String where = departureBookingWhere(status, searchText);
		jakarta.persistence.TypedQuery<Long> query = em.createQuery(
				"SELECT COUNT(b) FROM Booking b WHERE " + where,
				Long.class);
		bindDepartureBookingFilter(query, departureId, status, searchText);
		return query.getSingleResult();
	}

	@Override
	public List<BookingView.PassengerExportRow> findDeparturePassengerExport(
			Integer departureId, String status, String searchText,
			Integer operatorId) {
		requireOperatorOrAdmin(operatorId);
		requireDeparture(departureId);
		List<Booking> bookings = queryDepartureBookings(departureId, status,
				searchText, "contactName", true, 0, 0, true);
		bookings = new ArrayList<>(bookings);
		bookings.removeIf(booking ->
				IConstants.BOOKING_CANCELLED.equals(booking.getStatus())
				|| IConstants.BOOKING_EXPIRED.equals(booking.getStatus()));
		if (bookings.isEmpty()) {
			return Collections.emptyList();
		}
		List<Integer> bookingIds = bookings.stream()
				.map(Booking::getBookingId).toList();
		List<Passenger> passengers = em.createQuery(
				"SELECT p FROM Passenger p WHERE p.bookingId IN :bookingIds "
				+ "ORDER BY p.fullName, p.birthDate, p.passengerId",
				Passenger.class)
				.setParameter("bookingIds", bookingIds).getResultList();
		Map<Integer, Integer> bookingOrder = new HashMap<>();
		for (int index = 0; index < bookings.size(); index++) {
			bookingOrder.put(bookings.get(index).getBookingId(), index);
		}
		passengers.sort((left, right) -> {
			int order = Integer.compare(
					bookingOrder.get(left.getBookingId()),
					bookingOrder.get(right.getBookingId()));
			return order != 0 ? order
					: String.CASE_INSENSITIVE_ORDER.compare(
							left.getFullName(), right.getFullName());
		});
		List<BookingView.PassengerExportRow> exportRows = new ArrayList<>();
		for (Passenger passenger : passengers) {
			exportRows.add(new BookingView.PassengerExportRow(
					passenger.getFullName(), passenger.getBirthDate(),
					passenger.getPhone(), passenger.getBookingId()));
		}
		return exportRows;
	}

	@Override
	public BookingView.DepartureBookingDetail findDepartureBookingDetail(
			Integer bookingId, Integer departureId, Integer operatorId) {
		requireOperatorOrAdmin(operatorId);
		requireDeparture(departureId);
		Booking booking = bookingId == null
				? null : em.find(Booking.class, bookingId);
		check(booking != null
				&& Objects.equals(departureId, booking.getDepartureId()),
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		List<Passenger> passengers = em.createQuery(
				"SELECT p FROM Passenger p WHERE p.bookingId = :bookingId "
				+ "ORDER BY p.passengerId", Passenger.class)
				.setParameter("bookingId", bookingId).getResultList();
		DmInsurance insurance = booking.getInsuranceId() == null ? null
				: em.find(DmInsurance.class, booking.getInsuranceId());
		List<CashEntry> transactions = em.createQuery(
				"SELECT c FROM CashEntry c WHERE c.bookingId = :bookingId "
				+ "ORDER BY c.entryAt DESC, c.entryId DESC",
				CashEntry.class)
				.setParameter("bookingId", bookingId).getResultList();
		List<BookingDocument> documents = em.createQuery(
				"SELECT d FROM BookingDocument d WHERE d.bookingId = :bookingId "
				+ "ORDER BY d.issuedAt DESC, d.documentId DESC",
				BookingDocument.class)
				.setParameter("bookingId", bookingId).getResultList();
		List<AuditLog> history = em.createQuery(
				"SELECT a FROM AuditLog a WHERE a.moduleName = :moduleName "
				+ "AND a.recordId = :recordId ORDER BY a.createdAt DESC, a.logId DESC",
				AuditLog.class)
				.setParameter("moduleName", "BOOKING")
				.setParameter("recordId", String.valueOf(bookingId))
				.setMaxResults(100).getResultList();
		return new BookingView.DepartureBookingDetail(booking, passengers,
				insurance, transactions, documents, history);
	}

	@Override
	public Booking findBooking(Integer bookingId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Passenger> findPassengers(Integer departureId) {
		check(departureId != null, "Vui lòng chọn chuyến.");
		return em.createQuery("SELECT p FROM Passenger p "
				+ "WHERE p.bookingId IN (SELECT b.bookingId FROM Booking b "
				+ "WHERE b.departureId = :departureId "
				+ "AND b.status = :status) "
				+ "ORDER BY p.fullName, p.passengerId", Passenger.class)
				.setParameter("departureId", departureId)
				.setParameter("status", IConstants.BOOKING_CONFIRMED)
				.getResultList();
	}

	@Override
	public List<Integer> findCustomerIds(Integer departureId) {
		check(departureId != null, "Vui lòng chọn chuyến.");
		return em.createQuery("SELECT DISTINCT b.customerId FROM Booking b "
				+ "WHERE b.departureId = :departureId "
				+ "AND b.status = :status AND b.customerId IS NOT NULL",
				Integer.class)
				.setParameter("departureId", departureId)
				.setParameter("status", IConstants.BOOKING_CONFIRMED)
				.getResultList();
	}

	@Override
	public boolean hasConfirmedBooking(Integer customerId,
			Integer departureId) {
		requireCustomer(customerId);
		check(departureId != null, "Vui lòng chọn chuyến.");
		Long count = em.createQuery(
				"SELECT COUNT(b) FROM Booking b "
				+ "WHERE b.customerId = :customerId "
				+ "AND b.departureId = :departureId "
				+ "AND b.status = :status", Long.class)
				.setParameter("customerId", customerId)
				.setParameter("departureId", departureId)
				.setParameter("status", IConstants.BOOKING_CONFIRMED)
				.getSingleResult();
		return count > 0;
	}

	@Override
	public DmInsurance findInsurance(Integer customerId, Integer departureId) {
		// Implementation go here
		throw notImplemented();
	}

	private List<Booking> queryDepartureBookings(Integer departureId,
			String status, String searchText, String sortField,
			boolean ascending, int first, int pageSize, boolean exportAll) {
		String jpql = "SELECT b FROM Booking b WHERE "
				+ departureBookingWhere(status, searchText)
				+ " ORDER BY " + bookingSortExpression(sortField)
				+ (ascending ? " ASC" : " DESC")
				+ ", b.bookingId ASC";
		jakarta.persistence.TypedQuery<Booking> query = em.createQuery(jpql,
				Booking.class);
		bindDepartureBookingFilter(query, departureId, status, searchText);
		if (!exportAll) {
			query.setFirstResult(first).setMaxResults(pageSize);
		}
		return query.getResultList();
	}

	private long countDepartureBookingsWithoutFilter(Integer departureId) {
		return em.createQuery(
				"SELECT COUNT(b) FROM Booking b "
				+ "WHERE b.departureId = :departureId", Long.class)
				.setParameter("departureId", departureId).getSingleResult();
	}

	private String departureBookingWhere(String status, String searchText) {
		StringBuilder where = new StringBuilder(
				"b.departureId = :departureId");
		if (status != null && !status.trim().isEmpty()) {
			check(bookingStatuses().contains(status),
					"Bộ lọc trạng thái không hợp lệ.");
			where.append(" AND b.status = :status");
		}
		if (searchText != null && !searchText.trim().isEmpty()) {
			where.append(" AND (LOWER(COALESCE(b.contactName, '')) "
					+ "LIKE :keyword "
					+ "OR LOWER(COALESCE(b.contactPhone, '')) LIKE :keyword "
					+ "OR LOWER(COALESCE(b.contactEmail, '')) LIKE :keyword");
			if (parseBookingId(searchText) != null) {
				where.append(" OR b.bookingId = :bookingId");
			}
			where.append(")");
		}
		return where.toString();
	}

	private void bindDepartureBookingFilter(jakarta.persistence.Query query,
			Integer departureId, String status, String searchText) {
		query.setParameter("departureId", departureId);
		if (status != null && !status.trim().isEmpty()) {
			query.setParameter("status", status);
		}
		if (searchText != null && !searchText.trim().isEmpty()) {
			query.setParameter("keyword",
					"%" + searchText.trim().toLowerCase(Locale.ROOT) + "%");
			Integer bookingId = parseBookingId(searchText);
			if (bookingId != null) {
				query.setParameter("bookingId", bookingId);
			}
		}
	}

	private Integer parseBookingId(String value) {
		try {
			String normalized = value == null ? "" : value.trim();
			if (normalized.startsWith("#")) {
				normalized = normalized.substring(1);
			}
			return Integer.valueOf(normalized);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private String bookingSortExpression(String sortField) {
		if ("contactName".equals(sortField)) {
			return "b.contactName";
		}
		if ("adultCount".equals(sortField)) {
			return "b.adultCount";
		}
		if ("childCount".equals(sortField)) {
			return "b.childCount";
		}
		if ("totalAmount".equals(sortField)) {
			return "b.totalAmount";
		}
		if ("status".equals(sortField)) {
			return "b.status";
		}
		if ("priority".equals(sortField)) {
			return "b.priority";
		}
		if ("holdUntil".equals(sortField)) {
			return "b.holdUntil";
		}
		if ("createdAt".equals(sortField)) {
			return "b.createdAt";
		}
		return "b.bookingId";
	}

	private Map<Integer, BigDecimal> findPaidBookingAmounts(
			List<Booking> bookings) {
		if (bookings.isEmpty()) {
			return Collections.emptyMap();
		}
		List<Integer> bookingIds = bookings.stream()
				.map(Booking::getBookingId).toList();
		List<Object[]> amounts = em.createQuery(
				"SELECT c.bookingId, SUM(c.amount) FROM CashEntry c "
				+ "WHERE c.bookingId IN :bookingIds "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status GROUP BY c.bookingId",
				Object[].class)
				.setParameter("bookingIds", bookingIds)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.getResultList();
		Map<Integer, BigDecimal> result = new HashMap<>();
		for (Object[] amount : amounts) {
			result.put((Integer) amount[0],
					amount[1] == null ? BigDecimal.ZERO : (BigDecimal) amount[1]);
		}
		return result;
	}

	private LocalDate parseDepartureSearchDate(String search) {
		if (search == null || search.trim().isEmpty()) {
			return null;
		}
		for (DateTimeFormatter formatter : List.of(
				DateTimeFormatter.ISO_LOCAL_DATE,
				DateTimeFormatter.ofPattern("dd/MM/uuuu"))) {
			try {
				return LocalDate.parse(search.trim(), formatter);
			} catch (DateTimeParseException ignored) {
				// Try the other supported date format.
			}
		}
		return null;
	}

	private List<String> bookingStatuses() {
		return List.of(IConstants.BOOKING_REQUESTED,
				IConstants.BOOKING_HOLDING, IConstants.BOOKING_PENDING,
				IConstants.BOOKING_CONFIRMED, IConstants.BOOKING_REJECTED,
				IConstants.BOOKING_CANCELLED, IConstants.BOOKING_EXPIRED);
	}

	private Departure requireDeparture(Integer departureId) {
		check(departureId != null,
				"Vui lòng chọn chuyến để xem danh sách.");
		Departure departure = em.find(Departure.class, departureId);
		check(departure != null,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		return departure;
	}

	private UserAccount requireOperatorOrAdmin(Integer userId) {
		UserAccount user = userId == null
				? null : em.find(UserAccount.class, userId);
		check(user != null && IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_OPERATOR.equals(user.getRoleName())
				|| IConstants.ROLE_ADMIN.equals(user.getRoleName())),
				"Bạn không có quyền thực hiện thao tác này.");
		return user;
	}

	private void bindCustomerHistoryFilter(StringBuilder jpql, String status,
			LocalDate fromDate, LocalDate toDate, String searchText) {
		if (status != null && !status.trim().isEmpty()) {
			jpql.append(" AND b.status = :status");
		}
		if (fromDate != null) {
			jpql.append(" AND b.createdAt >= :fromDate");
		}
		if (toDate != null) {
			jpql.append(" AND b.createdAt < :toDateExclusive");
		}
		if (searchText != null && !searchText.trim().isEmpty()) {
			jpql.append(" AND (EXISTS (SELECT d FROM Departure d, Tour t "
					+ "WHERE d.departureId = b.departureId "
					+ "AND t.tourId = d.tourId "
					+ "AND LOWER(t.tourName) LIKE :keyword)");
			Integer bookingId = parseBookingId(searchText);
			if (bookingId != null) {
				jpql.append(" OR b.bookingId = :bookingId");
			}
			jpql.append(")");
		}
	}

	private void bindCustomerHistoryParameters(jakarta.persistence.Query query,
			Integer customerId, String status, LocalDate fromDate,
			LocalDate toDate, String searchText) {
		query.setParameter("customerId", customerId);
		if (status != null && !status.trim().isEmpty()) {
			query.setParameter("status", status);
		}
		if (fromDate != null) {
			query.setParameter("fromDate", fromDate.atStartOfDay());
		}
		if (toDate != null) {
			query.setParameter("toDateExclusive",
					toDate.plusDays(1).atStartOfDay());
		}
		if (searchText != null && !searchText.trim().isEmpty()) {
			query.setParameter("keyword",
					"%" + searchText.trim().toLowerCase(Locale.ROOT) + "%");
		}
	}

	private BookingView.RefundPreview calculateCustomerRefundPreview(
			Booking booking, Integer customerId) {
		check(booking != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		check(!IConstants.BOOKING_CANCELLED.equals(booking.getStatus()),
				"Đơn đã được hủy trước đó.");
		check(IConstants.BOOKING_HOLDING.equals(booking.getStatus())
				|| IConstants.BOOKING_PENDING.equals(booking.getStatus())
				|| IConstants.BOOKING_CONFIRMED.equals(booking.getStatus()),
				"Đơn ở trạng thái " + booking.getStatus()
				+ ", không thể hủy.");
		Departure departure = booking.getDepartureId() == null ? null
				: em.find(Departure.class, booking.getDepartureId());
		check(departure != null,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		check(departure.getStartAt() != null
				&& departure.getStartAt().isAfter(now),
				"Chuyến đã khởi hành, bạn không thể hủy đơn này.");

		int daysRemaining = (int) java.time.temporal.ChronoUnit.DAYS.between(
				now.toLocalDate(), departure.getStartAt().toLocalDate());
		daysRemaining = Math.max(0, daysRemaining);
		BigDecimal paidAmount = calculatePaidNet(booking.getBookingId());
		boolean holdingOnly = IConstants.BOOKING_HOLDING.equals(
				booking.getStatus());
		BigDecimal refundRate = BigDecimal.ZERO;
		List<CancelPolicy> policies;
		Tour tour = em.find(Tour.class, departure.getTourId());
		policies = em.createQuery(
				"SELECT p FROM CancelPolicy p "
				+ "WHERE p.tourId = :tourId "
				+ "ORDER BY p.minDays DESC",
				CancelPolicy.class)
				.setParameter("tourId", departure.getTourId())
				.getResultList();
		if (policies.isEmpty()) {
			policies = em.createQuery(
					"SELECT p FROM CancelPolicy p "
					+ "WHERE p.tourId IS NULL "
					+ "ORDER BY p.minDays DESC",
					CancelPolicy.class)
					.getResultList();
		}
		CancelPolicy applied = null;
		for (CancelPolicy policy : policies) {
			int minDays = policy.getMinDays() == null
					? 0 : policy.getMinDays();
			if (minDays <= daysRemaining) {
				applied = policy;
				break;
			}
		}
		if (applied != null && applied.getRefundRate() != null) {
			refundRate = applied.getRefundRate();
		}
		if (holdingOnly) {
			paidAmount = BigDecimal.ZERO;
			refundRate = BigDecimal.ZERO;
		}
		BigDecimal refundAmount = paidAmount
				.multiply(refundRate)
				.divide(ONE_HUNDRED, 0, RoundingMode.HALF_UP)
				.setScale(0, RoundingMode.HALF_UP);
		BigDecimal retainedAmount = paidAmount.subtract(refundAmount)
				.setScale(0, RoundingMode.HALF_UP);
		List<BookingView.RefundPreviewPolicy> previewPolicies =
				new ArrayList<>();
		for (CancelPolicy policy : policies) {
			previewPolicies.add(
					new BookingView.RefundPreviewPolicy(
							policy.getMinDays(),
							policy.getRefundRate(),
							applied != null
							&& Objects.equals(applied.getPolicyId(),
									policy.getPolicyId())));
		}
		return new BookingView.RefundPreview(
				booking, paidAmount, daysRemaining, refundRate,
				refundAmount, retainedAmount, previewPolicies, holdingOnly);
	}

	private CashEntry findLatestPaidBookingEntry(Integer bookingId) {
		List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status "
				+ "ORDER BY c.entryAt DESC, c.entryId DESC",
				CashEntry.class)
				.setParameter("bookingId", bookingId)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.setMaxResults(1)
				.getResultList();
		return entries.isEmpty() ? null : entries.get(0);
	}

	private UserAccount requireCustomer(Integer customerId) {
		check(customerId != null,
				"Bạn không có quyền thực hiện thao tác này.");
		UserAccount customer = em.find(UserAccount.class, customerId);
		check(customer != null
				&& IConstants.ROLE_CUSTOMER.equals(customer.getRoleName())
				&& IConstants.USER_ACTIVE.equals(customer.getStatus()),
				"Bạn không có quyền thực hiện thao tác này.");
		return customer;
	}

	private void validateBookingActor(BookingSource source,
			Integer customerId, Integer createdBy) {
		check(source != null,
				"Bạn không có quyền thực hiện thao tác này.");
		if (source == BookingSource.CUSTOMER) {
			requireCustomer(customerId);
			check(Objects.equals(customerId, createdBy),
					"Bạn không có quyền thực hiện thao tác này.");
			return;
		}
		requireOperator(createdBy);
		check(customerId == null,
				"Tạm thời không thể gắn đơn đặt tour vào tài khoản khách hàng.");
	}

	private UserAccount requireOperator(Integer operatorId) {
		UserAccount operator = operatorId == null
				? null : em.find(UserAccount.class, operatorId);
		check(operator != null
				&& IConstants.ROLE_OPERATOR.equals(operator.getRoleName())
				&& IConstants.USER_ACTIVE.equals(operator.getStatus()),
				"Bạn không có quyền đặt tour hộ.");
		return operator;
	}

	private BookingExpiryResult runExpiryScan() {
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		List<Integer> overdueBookingIds = em.createQuery(
				"SELECT b.bookingId FROM Booking b "
				+ "WHERE b.status = :status AND b.holdUntil < :now "
				+ "ORDER BY b.holdUntil", Integer.class)
				.setParameter("status", IConstants.BOOKING_HOLDING)
				.setParameter("now", now)
				.getResultList();
		List<Integer> reminderBookingIds = em.createQuery(
				"SELECT b.bookingId FROM Booking b "
				+ "WHERE b.status = :status AND b.holdUntil > :now "
				+ "AND b.holdUntil < :reminderLimit "
				+ "ORDER BY b.holdUntil", Integer.class)
				.setParameter("status", IConstants.BOOKING_HOLDING)
				.setParameter("now", now)
				.setParameter("reminderLimit", now.plusHours(
						BusinessRules.BOOKING_EXPIRY_REMINDER_HOURS))
				.getResultList();
		if (overdueBookingIds.isEmpty() && reminderBookingIds.isEmpty()) {
			return new BookingExpiryResult(0, 0, 0, 0, 0);
		}

		Integer systemUserId;
		try {
			systemUserId = requireSystemUserId();
		} catch (RuntimeException e) {
			LOGGER.log(Level.SEVERE,
					"Không thể chạy tác vụ hết hạn do thiếu tài khoản hệ thống.",
					e);
			return new BookingExpiryResult(0, 0, 0,
					overdueBookingIds.size() + reminderBookingIds.size(), 0);
		}

		int expiredCount = 0;
		int skippedPendingCount = 0;
		int skippedCount = 0;
		int errorCount = 0;
		int reminderCount = 0;
		for (Integer bookingId : overdueBookingIds) {
			try {
				BookingExpiryWorker.ExpiryOutcome outcome =
						bookingExpiryWorker.expireHolding(bookingId, now,
								systemUserId);
				if (outcome == BookingExpiryWorker.ExpiryOutcome.EXPIRED) {
					expiredCount++;
				} else if (outcome
						== BookingExpiryWorker.ExpiryOutcome.SKIPPED_PENDING) {
					skippedPendingCount++;
					skippedCount++;
				} else {
					skippedCount++;
				}
			} catch (RuntimeException e) {
				errorCount++;
				LOGGER.log(Level.SEVERE,
						"Lỗi xử lý hết hạn đơn đặt tour #" + bookingId + ".",
						e);
			}
		}
		for (Integer bookingId : reminderBookingIds) {
			try {
				if (bookingExpiryWorker.sendExpiryReminder(bookingId, now,
						systemUserId)) {
					reminderCount++;
				} else {
					skippedCount++;
				}
			} catch (RuntimeException e) {
				errorCount++;
				LOGGER.log(Level.SEVERE,
						"Lỗi gửi nhắc sắp hết hạn đơn đặt tour #"
						+ bookingId + ".", e);
			}
		}
		return new BookingExpiryResult(expiredCount, skippedPendingCount,
				skippedCount, errorCount, reminderCount);
	}

	private Integer requireSystemUserId() {
		String value = System.getenv(SYSTEM_USER_ENV);
		if (value == null || value.trim().isEmpty()) {
			value = System.getProperty(SYSTEM_USER_PROPERTY);
		}
		try {
			Integer userId = value == null || value.trim().isEmpty()
					? null : Integer.valueOf(value.trim());
			check(userId != null
					&& em.find(UserAccount.class, userId) != null,
					"Hệ thống chưa cấu hình tài khoản xử lý giao dịch.");
			return userId;
		} catch (NumberFormatException e) {
			throw new com.antravel.common.BusinessException(
					"Hệ thống chưa cấu hình tài khoản xử lý giao dịch.");
		}
	}

	private Tour requireApprovedGroupTour(Integer tourId) {
		Tour tour = tourId == null ? null : em.find(Tour.class, tourId);
		check(tour != null,
				"Không tìm thấy tour. Có thể dữ liệu đã bị xóa.");
		check(IConstants.TOUR_TYPE_GROUP.equals(tour.getTourType())
				&& IConstants.TOUR_APPROVED.equals(tour.getStatus()),
				"Tour này hiện chưa mở đặt chỗ.");
		return tour;
	}

	private Departure findSelectedDeparture(Integer tourId,
			Integer departureId) {
		check(departureId != null, "Vui lòng chọn chuyến khởi hành.");
		Departure departure = em.find(Departure.class, departureId);
		check(departure != null,
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		check(Objects.equals(tourId, departure.getTourId()),
				"Chuyến này không thuộc tour đã chọn.");
		requireApprovedGroupTour(tourId);
		check(IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus()),
				"Chuyến đã đóng đặt chỗ.");
		return departure;
	}

	private void validateDepartureWindow(Departure departure,
			LocalDateTime now) {
		check(IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus()),
				"Chuyến đã đóng đặt chỗ.");
		check(isBookingOpen(departure, now),
				"Chuyến đã đóng đặt chỗ.");
	}

	private boolean isBookingOpen(Departure departure, LocalDateTime now) {
		return departure.getStartAt() != null
				&& departure.getStartAt().isAfter(
						now.plusHours(BusinessRules.BOOKING_CLOSE_HOURS));
	}

	private BigDecimal calculateChildUnitPrice(Departure departure) {
		return departure.getAdultPrice()
				.multiply(departure.getChildRate())
				.divide(ONE_HUNDRED, 0, RoundingMode.HALF_UP);
	}

	private int findFreeCount(Integer departureId) {
		@SuppressWarnings("unchecked")
		List<Number> rows = em.createNativeQuery(
				"SELECT freeCount FROM vwDepartureSeat "
				+ "WHERE departureId = ?")
				.setParameter(1, departureId)
				.getResultList();
		check(!rows.isEmpty(),
				"Không tìm thấy chuyến khởi hành. Có thể dữ liệu đã bị xóa.");
		return rows.get(0).intValue();
	}

	private boolean hasActiveHold(Integer customerId, Integer departureId,
			LocalDateTime now) {
		Long count = em.createQuery(
				"SELECT COUNT(b) FROM Booking b WHERE "
				+ "b.customerId = :customerId "
				+ "AND b.departureId = :departureId "
				+ "AND b.status = :status AND b.holdUntil > :now",
				Long.class)
				.setParameter("customerId", customerId)
				.setParameter("departureId", departureId)
				.setParameter("status", IConstants.BOOKING_HOLDING)
				.setParameter("now", now)
				.getSingleResult();
		return count != null && count > 0;
	}

	private boolean hasActiveGuestHold(String contactPhone,
			Integer departureId, LocalDateTime now) {
		Long count = em.createQuery(
				"SELECT COUNT(b) FROM Booking b WHERE "
				+ "b.customerId IS NULL AND b.contactPhone = :contactPhone "
				+ "AND b.departureId = :departureId "
				+ "AND b.status = :status AND b.holdUntil > :now",
				Long.class)
				.setParameter("contactPhone", contactPhone.trim())
				.setParameter("departureId", departureId)
				.setParameter("status", IConstants.BOOKING_HOLDING)
				.setParameter("now", now)
				.getSingleResult();
		return count != null && count > 0;
	}

	private void validateCounts(int adultCount, int childCount) {
		int total = adultCount + childCount;
		check(adultCount >= 0 && childCount >= 0 && total >= 1
				&& total <= BusinessRules.MAX_PASSENGERS_PER_BOOKING,
				"Tổng số hành khách phải từ 1 đến "
				+ BusinessRules.MAX_PASSENGERS_PER_BOOKING + ".");
		check(childCount == 0 || adultCount > 0,
				"Trẻ em phải đi cùng ít nhất 1 người lớn.");
	}

	private void validateContact(String contactName, String contactPhone,
			String contactEmail) {
		check(contactName != null && !contactName.trim().isEmpty(),
				"Vui lòng nhập họ tên người liên hệ.");
		check(isValidPhone(contactPhone),
				"Số điện thoại không hợp lệ (10 số, bắt đầu bằng 0).");
		check(contactEmail != null
				&& EMAIL_PATTERN.matcher(contactEmail.trim()).matches(),
				"Email không hợp lệ.");
	}

	private void validateOperatorContact(String contactName,
			String contactPhone, String contactEmail) {
		check(contactName != null && !contactName.trim().isEmpty(),
				"Vui lòng nhập họ tên người liên hệ.");
		check(contactPhone != null && !contactPhone.trim().isEmpty(),
				"Vui lòng nhập số điện thoại người liên hệ.");
		check(isValidPhone(contactPhone),
				"Số điện thoại không hợp lệ (10 số, bắt đầu bằng 0).");
		check(contactEmail == null || contactEmail.trim().isEmpty()
				|| EMAIL_PATTERN.matcher(contactEmail.trim()).matches(),
				"Email không hợp lệ.");
	}

	private void validatePassengers(List<Passenger> passengerList,
			int adultCount, int childCount, LocalDate departureDate) {
		int total = adultCount + childCount;
		check(passengerList != null && passengerList.size() == total,
				"Vui lòng nhập đủ thông tin hành khách.");
		for (int index = 0; index < total; index++) {
			int passengerNumber = index + 1;
			Passenger passenger = passengerList.get(index);
			String name = passenger == null ? null : passenger.getFullName();
			check(name != null && !name.trim().isEmpty(),
					"Họ tên hành khách " + passengerNumber
					+ " không được để trống.");
			LocalDate birthDate = passenger.getBirthDate();
			check(birthDate != null
					&& !birthDate.isAfter(LocalDate.now(BUSINESS_ZONE))
					&& !birthDate.isAfter(departureDate),
					"Ngày sinh hành khách " + passengerNumber
					+ " không hợp lệ.");
			int age = birthDate.until(departureDate).getYears();
			boolean expectedAdult = index < adultCount;
			boolean isAdult = age >= BusinessRules.CHILD_MAX_AGE_EXCLUSIVE;
			check(expectedAdult == isAdult,
					"Ngày sinh hành khách " + passengerNumber
					+ " cho thấy là "
					+ (isAdult ? "người lớn" : "trẻ em")
					+ ", không khớp với nhóm bạn đã chọn.");
			String phone = passenger.getPhone();
			check(phone == null || phone.trim().isEmpty()
					|| isValidPhone(phone),
					"Số điện thoại không hợp lệ (10 số, bắt đầu bằng 0).");
		}
	}

	private BigDecimal calculatePaidNet(Integer bookingId) {
		if (bookingId == null) {
			return BigDecimal.ZERO;
		}
		BigDecimal paid = sumCashAmount(bookingId, IConstants.CASH_IN,
				IConstants.ENTRY_BOOKING);
		BigDecimal refunded = sumCashAmount(bookingId, IConstants.CASH_OUT,
				IConstants.ENTRY_REFUND);
		return paid.subtract(refunded).setScale(0, RoundingMode.HALF_UP);
	}

	private BigDecimal sumCashAmount(Integer bookingId, String direction,
			String entryType) {
		List<Number> rows = em.createNativeQuery(
				"SELECT COALESCE(SUM(amount), 0) FROM CashEntry "
				+ "WHERE bookingId = ? AND direction = ? "
				+ "AND entryType = ? AND status = ?")
				.setParameter(1, bookingId)
				.setParameter(2, direction)
				.setParameter(3, entryType)
				.setParameter(4, IConstants.CASH_STATUS_PAID)
				.getResultList();
		if (rows.isEmpty() || rows.get(0) == null) {
			return BigDecimal.ZERO;
		}
		Object value = rows.get(0);
		if (value instanceof BigDecimal) {
			return (BigDecimal) value;
		}
		if (value instanceof Number) {
			return new BigDecimal(((Number) value).toString())
					.setScale(0, RoundingMode.HALF_UP);
		}
		return BigDecimal.ZERO;
	}

	private String jsonEscapeContract(String value) {
		if (value == null) {
			return "";
		}
		return value.replace("\\", "\\\\").replace("\"", "\\\"")
				.replace("\r", "\\r").replace("\n", "\\n");
	}

	private LocalDateTime findLatestPaidTransactionAt(Integer bookingId) {
		List<LocalDateTime> dates = em.createQuery(
				"SELECT c.entryAt FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.direction = :direction "
				+ "AND c.status = :status "
				+ "AND c.entryAt IS NOT NULL "
				+ "ORDER BY c.entryAt DESC",
				LocalDateTime.class)
				.setParameter("bookingId", bookingId)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.setMaxResults(1)
				.getResultList();
		return dates.isEmpty() ? null : dates.get(0);
	}

	private String formatServiceDateTime(LocalDateTime value) {
		return value == null ? ""
				: value.format(DateTimeFormatter.ofPattern(
						"dd/MM/yyyy HH:mm"));
	}

	private boolean isValidPhone(String phone) {
		return phone != null
				&& PHONE_PATTERN.matcher(phone.trim()).matches();
	}

	private String trimToNull(String value) {
		return value == null || value.trim().isEmpty()
				? null : value.trim();
	}

	private InsurancePlan findInsurancePlan(Integer insuranceId) {
		@SuppressWarnings("unchecked")
		List<Object[]> rows = em.createNativeQuery(
				"SELECT insuranceId, partnerId, planName, benefits, feeType, "
				+ "feeAmount, minAge, maxAge, validFrom, validTo "
				+ "FROM DmInsurance WHERE insuranceId = ? AND isHidden = 0")
				.setParameter(1, insuranceId)
				.getResultList();
		return rows.isEmpty() ? null : toInsurancePlan(rows.get(0));
	}

	private List<InsurancePlan> findVisibleInsurancePlans() {
		@SuppressWarnings("unchecked")
		List<Object[]> rows = em.createNativeQuery(
				"SELECT insuranceId, partnerId, planName, benefits, feeType, "
				+ "feeAmount, minAge, maxAge, validFrom, validTo "
				+ "FROM DmInsurance WHERE isHidden = 0 "
				+ "ORDER BY priority DESC, planName")
				.getResultList();
		return rows.stream().map(this::toInsurancePlan)
				.collect(Collectors.toList());
	}

	private InsurancePlan toInsurancePlan(Object[] row) {
		return new InsurancePlan(
				((Number) row[0]).intValue(),
				row[1] == null ? null : ((Number) row[1]).intValue(),
				(String) row[2],
				(String) row[3],
				(String) row[4],
				(BigDecimal) row[5],
				row[6] == null ? null : ((Number) row[6]).intValue(),
				row[7] == null ? null : ((Number) row[7]).intValue(),
				toLocalDate(row[8]), toLocalDate(row[9]));
	}

	private LocalDate toLocalDate(Object value) {
		if (value == null) {
			return null;
		}
		if (value instanceof LocalDate) {
			return (LocalDate) value;
		}
		if (value instanceof java.sql.Date) {
			return ((java.sql.Date) value).toLocalDate();
		}
		throw new IllegalStateException(
				"Kiểu dữ liệu ngày bảo hiểm từ SQL Server không hợp lệ.");
	}

	private InsuranceEvaluation evaluateInsurance(InsurancePlan insurance,
			Departure departure, Tour tour, List<Passenger> passengerList,
			LocalDate today) {
		if ("ANNUAL".equals(insurance.getFeeType())) {
			if (insurance.getValidFrom() != null
					&& today.isBefore(insurance.getValidFrom())
					|| insurance.getValidTo() != null
					&& today.isAfter(insurance.getValidTo())) {
				return InsuranceEvaluation.invalid(
						"Gói bảo hiểm đã hết thời gian mở bán.");
			}
			if (departure.getStartAt() != null
					&& (insurance.getValidFrom() != null
							&& departure.getStartAt().toLocalDate()
									.isBefore(insurance.getValidFrom())
							|| insurance.getValidTo() != null
									&& departure.getStartAt().toLocalDate()
											.isAfter(insurance.getValidTo()))) {
				return InsuranceEvaluation.invalid(
						"Chuyến đi nằm ngoài thời hạn hiệu lực của gói.");
			}
		} else if (departure.getStartAt() == null
				|| departure.getEndAt() == null
				|| insurance.getValidFrom() != null
				&& departure.getStartAt().toLocalDate()
						.isBefore(insurance.getValidFrom())
				|| insurance.getValidTo() != null
				&& departure.getEndAt().toLocalDate()
						.isAfter(insurance.getValidTo())) {
			return InsuranceEvaluation.invalid(
					"Chuyến đi nằm ngoài thời hạn hiệu lực của gói.");
		}
		if (insurance.getFeeAmount() == null
				|| insurance.getFeeAmount().signum() < 0) {
			return InsuranceEvaluation.invalid(
					"Gói bảo hiểm không áp dụng cho hành khách.");
		}
		if ("PER_DAY".equals(insurance.getFeeType())
				&& (tour.getDurationDays() == null
				|| tour.getDurationDays() < 1)) {
			return InsuranceEvaluation.invalid(
					"Gói bảo hiểm không áp dụng cho hành khách.");
		}
		if (!"PER_DAY".equals(insurance.getFeeType())
				&& !"PER_TRIP".equals(insurance.getFeeType())
				&& !"ANNUAL".equals(insurance.getFeeType())) {
			return InsuranceEvaluation.invalid(
					"Gói bảo hiểm không áp dụng cho hành khách.");
		}
		int minimumAge = insurance.getMinAge() == null
				? 0 : insurance.getMinAge();
		int maximumAge = insurance.getMaxAge() == null
				? Integer.MAX_VALUE : insurance.getMaxAge();
		if (passengerList == null || passengerList.isEmpty()) {
			return InsuranceEvaluation.invalid(
					"Vui lòng nhập thông tin hành khách để kiểm tra bảo hiểm.");
		}
		for (int index = 0; index < passengerList.size(); index++) {
			Passenger passenger = passengerList.get(index);
			if (passenger == null || passenger.getBirthDate() == null
					|| passenger.getBirthDate().isAfter(today)
					|| passenger.getBirthDate().isAfter(
							departure.getStartAt().toLocalDate())) {
				return InsuranceEvaluation.invalid(
						"Vui lòng nhập ngày sinh hành khách " + (index + 1)
						+ " để kiểm tra bảo hiểm.");
			}
			int age = passenger.getBirthDate()
					.until(departure.getStartAt().toLocalDate()).getYears();
			if (age < minimumAge || age > maximumAge) {
				String fullName = passenger.getFullName() == null
						|| passenger.getFullName().trim().isEmpty()
						? "số " + (index + 1)
						: passenger.getFullName().trim();
				return InsuranceEvaluation.invalid(
						"Hành khách " + fullName + " (" + age
						+ " tuổi) vượt độ tuổi áp dụng.",
						"Gói bảo hiểm không áp dụng cho hành khách "
						+ fullName + ".");
			}
		}
		BigDecimal fee = insurance.getFeeAmount()
				.multiply(BigDecimal.valueOf(passengerList.size()));
		if ("PER_DAY".equals(insurance.getFeeType())) {
			fee = fee.multiply(BigDecimal.valueOf(tour.getDurationDays()));
		}
		fee = fee.setScale(0, RoundingMode.HALF_UP);
		return InsuranceEvaluation.valid(fee);
	}

	private static final class InsurancePlan {

		private final Integer insuranceId;
		private final Integer partnerId;
		private final String planName;
		private final String benefits;
		private final String feeType;
		private final BigDecimal feeAmount;
		private final Integer minAge;
		private final Integer maxAge;
		private final LocalDate validFrom;
		private final LocalDate validTo;

		private InsurancePlan(Integer insuranceId, Integer partnerId,
				String planName, String benefits, String feeType,
				BigDecimal feeAmount, Integer minAge, Integer maxAge,
				LocalDate validFrom, LocalDate validTo) {
			this.insuranceId = insuranceId;
			this.partnerId = partnerId;
			this.planName = planName;
			this.benefits = benefits;
			this.feeType = feeType;
			this.feeAmount = feeAmount;
			this.minAge = minAge;
			this.maxAge = maxAge;
			this.validFrom = validFrom;
			this.validTo = validTo;
		}

		private Integer getInsuranceId() {
			return insuranceId;
		}

		private Integer getPartnerId() {
			return partnerId;
		}

		private String getPlanName() {
			return planName;
		}

		private String getBenefits() {
			return benefits;
		}

		private String getFeeType() {
			return feeType;
		}

		private BigDecimal getFeeAmount() {
			return feeAmount;
		}

		private Integer getMinAge() {
			return minAge;
		}

		private Integer getMaxAge() {
			return maxAge;
		}

		private LocalDate getValidFrom() {
			return validFrom;
		}

		private LocalDate getValidTo() {
			return validTo;
		}
	}

	private static final class InsuranceEvaluation {

		private final boolean eligible;
		private final BigDecimal fee;
		private final String reason;
		private final String errorMessage;

		private InsuranceEvaluation(boolean eligible, BigDecimal fee,
				String reason, String errorMessage) {
			this.eligible = eligible;
			this.fee = fee;
			this.reason = reason;
			this.errorMessage = errorMessage;
		}

		private static InsuranceEvaluation valid(BigDecimal fee) {
			return new InsuranceEvaluation(true, fee, null, null);
		}

		private static InsuranceEvaluation invalid(String reason) {
			return invalid(reason, reason);
		}

		private static InsuranceEvaluation invalid(String reason,
				String errorMessage) {
			return new InsuranceEvaluation(false, BigDecimal.ZERO, reason,
					errorMessage);
		}

		private boolean isEligible() {
			return eligible;
		}

		private BigDecimal getFee() {
			return fee;
		}

		private String getReason() {
			return reason;
		}

		private String getErrorMessage() {
			return errorMessage;
		}
	}

	private DmVehicle findDepartureVehicle(Departure departure) {
		return departure == null || departure.getVehicleId() == null
				? null : em.find(DmVehicle.class, departure.getVehicleId());
	}
}
