//--------------------------- MAIN ---------------------------//
//  Filename	:	BookingController.java
//  Purpose		:	Wizard đặt tour GROUP và giữ chỗ
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events
package com.antravel.booking.controller;

import com.antravel.booking.service.BookingService;
import com.antravel.booking.service.BookingSource;
import com.antravel.booking.service.BookingView;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.BusinessRules;
import com.antravel.entity.Booking;
import com.antravel.entity.CancelPolicy;
import com.antravel.entity.Passenger;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Backing bean cho wizard đặt tour GROUP và giữ chỗ.
 * @author Project Team
 */
@Named
@ViewScoped
public class BookingController extends BaseController implements Serializable {

	private static final long serialVersionUID = 1L;

	@EJB
	private BookingService bookingService;

	private Integer tourId;
	private Integer bookingId;
	private Integer selectedDepartureId;
	private Integer selectedInsuranceId;
	private Integer adultCount = 1;
	private Integer childCount = 0;
	private String contactName;
	private String contactPhone;
	private String contactEmail;
	private List<Passenger> passengerList = new ArrayList<>();
	private List<BookingView.DepartureOption> departureOptions =
			new ArrayList<>();
	private List<BookingView.InsuranceOption> insuranceOptions =
			new ArrayList<>();
	private List<CancelPolicy> cancellationPolicies = new ArrayList<>();
	private BookingView.CustomerInfo customerInfo;
	private BookingView.Quote quote = emptyQuote();
	private Booking heldBooking;
	private String requestToken;
	private String submittedRequestToken;
	private int currentStep;
	private boolean initialized;
	private boolean termsAccepted;
	private boolean bookingCreated;
	private int synchronizedAdultCount = 1;

	public String initialize() {
		if (initialized) {
			return null;
		}
		initialized = true;
		if (getCurrentUserId() == null) {
			addError("Phiên làm việc đã hết hạn. Vui lòng đăng nhập lại.");
			return null;
		}
		try {
			if (bookingId != null) {
				heldBooking = bookingService.findCustomerBooking(bookingId,
						getCurrentUserId());
				bookingCreated = true;
				return null;
			}
			if (tourId == null) {
				String requestedTourId = FacesContext.getCurrentInstance()
						.getExternalContext().getRequestParameterMap()
						.get("tourId");
				if (requestedTourId != null) {
					tourId = Integer.valueOf(requestedTourId);
				}
			}
			if (tourId == null) {
				addError("Không tìm thấy tour. Có thể dữ liệu đã bị xóa.");
				return null;
			}
			customerInfo = bookingService.findBookingCustomer(
					getCurrentUserId());
			contactName = customerInfo.getFullName();
			contactPhone = customerInfo.getPhone();
			contactEmail = customerInfo.getEmail();
			passengerList.add(new Passenger());
			requestToken = UUID.randomUUID().toString();
			submittedRequestToken = requestToken;
			refreshDepartures();
			cancellationPolicies = bookingService.findBookingPolicies(tourId,
					getCurrentUserId());
		} catch (NumberFormatException e) {
			addError("Không tìm thấy tour. Có thể dữ liệu đã bị xóa.");
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	public String nextStep() {
		try {
			if (currentStep == 0) {
				if (!refreshSelectedDeparture()) {
					return null;
				}
				currentStep = 1;
			} else if (currentStep == 1) {
				bookingService.validateBookingDetails(tourId,
						selectedDepartureId, adultCount, childCount,
						contactName, contactPhone, contactEmail,
						passengerList, getCurrentUserId());
				refreshInsuranceOptions();
				currentStep = 2;
			} else if (currentStep == 2) {
				bookingService.validateBookingDetails(tourId,
						selectedDepartureId, adultCount, childCount,
						contactName, contactPhone, contactEmail,
						passengerList, getCurrentUserId());
				if (selectedInsuranceId != null
						&& !isSelectedInsuranceEligible()) {
					addError(getSelectedInsuranceReason());
					return null;
				}
				currentStep = 3;
			}
			recalculateQuote();
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	public String previousStep() {
		if (currentStep > 0) {
			currentStep--;
		}
		return null;
	}

	public String selectDeparture(Integer departureId) {
		for (BookingView.DepartureOption option : departureOptions) {
			if (departureId != null
					&& departureId.equals(option.getDepartureId())) {
				if (!option.isBookable()) {
					addError(option.getUnavailableReason());
				} else {
					selectedDepartureId = departureId;
					recalculateQuote();
				}
				return null;
			}
		}
		addError("Vui lòng chọn chuyến khởi hành.");
		return null;
	}

	public void updatePassengerCount() {
		synchronizePassengers();
		recalculateQuote();
		if (currentStep >= 2 && selectedDepartureId != null) {
			try {
				refreshInsuranceOptions();
			} catch (BusinessException e) {
				addError(e.getMessage());
			}
		}
	}

	public void updateQuote() {
		recalculateQuote();
	}

	public String chooseInsurance(Integer insuranceId) {
		if (insuranceId == null) {
			selectedInsuranceId = null;
			recalculateQuote();
			return null;
		}
		for (BookingView.InsuranceOption option : insuranceOptions) {
			if (insuranceId.equals(option.getInsuranceId())
					&& option.isEligible()) {
				selectedInsuranceId = insuranceId;
				recalculateQuote();
				return null;
			}
		}
		addError("Gói bảo hiểm không áp dụng cho hành khách.");
		return null;
	}

	public String copyContactToFirstPassenger() {
		synchronizePassengers();
		if (!passengerList.isEmpty()) {
			Passenger firstPassenger = passengerList.get(0);
			firstPassenger.setFullName(contactName);
			firstPassenger.setPhone(contactPhone);
			recalculateQuote();
		}
		return null;
	}

	public String actionCreateBooking() {
		if (!termsAccepted) {
			addError("Vui lòng đồng ý với điều khoản đặt tour.");
			return null;
		}
		if (requestToken == null
				|| !requestToken.equals(submittedRequestToken)) {
			addError("Yêu cầu đã được gửi hoặc không hợp lệ. "
					+ "Vui lòng tải lại trang.");
			return null;
		}
		try {
			bookingService.validateBookingDetails(tourId,
					selectedDepartureId, adultCount, childCount,
					contactName, contactPhone, contactEmail,
					passengerList, getCurrentUserId());
			if (selectedInsuranceId != null
					&& !isSelectedInsuranceEligible()) {
				addError(getSelectedInsuranceReason());
				return null;
			}
			Booking booking = bookingService.createBooking(
					BookingSource.CUSTOMER, getCurrentUserId(),
					getCurrentUserId(), tourId,
					selectedDepartureId, adultCount, childCount,
					contactName, contactPhone, contactEmail,
					selectedInsuranceId, passengerList);
			bookingCreated = true;
			FacesContext.getCurrentInstance().getExternalContext()
					.getFlash().setKeepMessages(true);
			addInfo("Đã giữ chỗ thành công cho đơn #" + booking.getBookingId()
					+ ".");
			return "BK_ThanhToan?faces-redirect=true&bookingId="
					+ booking.getBookingId();
		} catch (BusinessException e) {
			addError(e.getMessage());
			return null;
		}
	}

	private void refreshDepartures() {
		departureOptions = bookingService.findBookableDepartures(tourId,
				getCurrentUserId());
	}

	private boolean refreshSelectedDeparture() {
		if (selectedDepartureId == null) {
			addError("Vui lòng chọn chuyến khởi hành.");
			return false;
		}
		refreshDepartures();
		BookingView.DepartureOption option = getSelectedDeparture();
		if (option == null) {
			addError("Vui lòng chọn chuyến khởi hành.");
			return false;
		}
		if (!option.isBookable()) {
			addError(option.getUnavailableReason());
			return false;
		}
		return true;
	}

	private void refreshInsuranceOptions() {
		if (selectedDepartureId == null) {
			insuranceOptions = new ArrayList<>();
			return;
		}
		insuranceOptions = bookingService.findInsuranceOptions(
				selectedDepartureId, passengerList, getCurrentUserId());
		if (selectedInsuranceId != null && !isSelectedInsuranceEligible()) {
			selectedInsuranceId = null;
		}
	}

	private void recalculateQuote() {
		if (selectedDepartureId == null) {
			quote = emptyQuote();
			return;
		}
		try {
			quote = bookingService.calculateBookingQuote(
					selectedDepartureId, safeCount(adultCount),
					safeCount(childCount), selectedInsuranceId,
					passengerList, getCurrentUserId());
		} catch (BusinessException e) {
			addError(e.getMessage());
			quote = emptyQuote();
		}
	}

	private boolean isSelectedInsuranceEligible() {
		if (selectedInsuranceId == null) {
			return true;
		}
		for (BookingView.InsuranceOption option : insuranceOptions) {
			if (selectedInsuranceId.equals(option.getInsuranceId())) {
				return option.isEligible();
			}
		}
		return false;
	}

	private String getSelectedInsuranceReason() {
		for (BookingView.InsuranceOption option : insuranceOptions) {
			if (selectedInsuranceId != null
					&& selectedInsuranceId.equals(option.getInsuranceId())) {
				return option.getReason();
			}
		}
		return "Gói bảo hiểm không áp dụng cho hành khách.";
	}

	private void synchronizePassengers() {
		int adults = boundedCount(adultCount);
		int children = boundedCount(childCount);
		List<Passenger> oldPassengers = passengerList;
		List<Passenger> updated = new ArrayList<>();
		int oldAdultCount = Math.min(synchronizedAdultCount,
				oldPassengers.size());

		for (int index = 0; index < adults; index++) {
			updated.add(index < oldAdultCount
					? oldPassengers.get(index) : new Passenger());
		}
		for (int index = 0; index < children; index++) {
			int oldIndex = oldAdultCount + index;
			updated.add(oldIndex < oldPassengers.size()
					? oldPassengers.get(oldIndex) : new Passenger());
		}
		passengerList = updated;
		synchronizedAdultCount = adults;
	}

	private int boundedCount(Integer count) {
		return Math.max(0, Math.min(BusinessRules.MAX_PASSENGERS_PER_BOOKING,
				safeCount(count)));
	}

	private int safeCount(Integer count) {
		return count == null ? 0 : count;
	}

	private static BookingView.Quote emptyQuote() {
		return new BookingView.Quote(BigDecimal.ZERO, BigDecimal.ZERO,
				BigDecimal.ZERO, BigDecimal.ZERO, null);
	}

	private String formatMoney(BigDecimal amount) {
		NumberFormat formatter = NumberFormat.getNumberInstance(
				Locale.forLanguageTag("vi-VN"));
		formatter.setMaximumFractionDigits(0);
		formatter.setMinimumFractionDigits(0);
		return formatter.format(amount == null ? BigDecimal.ZERO : amount)
				+ " ₫";
	}

	private String formatDateTime(java.time.LocalDateTime dateTime) {
		return dateTime == null ? "" : dateTime.format(
				java.time.format.DateTimeFormatter.ofPattern(
						"dd/MM/yyyy HH:mm"));
	}

	public String getFormattedAdultFare() {
		return formatMoney(quote.getAdultFare());
	}

	public String getFormattedChildFare() {
		return formatMoney(quote.getChildFare());
	}

	public String getFormattedInsuranceFee() {
		return formatMoney(quote.getInsuranceFee());
	}

	public String getFormattedTotal() {
		return formatMoney(quote.getTotal());
	}

	public String getFormattedHeldTotal() {
		return formatMoney(heldBooking == null
				? BigDecimal.ZERO : heldBooking.getTotalAmount());
	}

	public String getFormattedHeldUntil() {
		return heldBooking == null ? ""
				: formatDateTime(heldBooking.getHoldUntil());
	}

	public long getHeldUntilEpochMillis() {
		if (heldBooking == null || heldBooking.getHoldUntil() == null) {
			return 0L;
		}
		return heldBooking.getHoldUntil()
				.atZone(ZoneId.of("Asia/Ho_Chi_Minh"))
				.toInstant().toEpochMilli();
	}

	public LocalDate getSelectedDepartureDate() {
		BookingView.DepartureOption departure = getSelectedDeparture();
		return departure == null ? null : departure.getStartAt().toLocalDate();
	}

	public BookingView.DepartureOption getSelectedDeparture() {
		if (selectedDepartureId == null) {
			return null;
		}
		for (BookingView.DepartureOption option : departureOptions) {
			if (selectedDepartureId.equals(option.getDepartureId())) {
				return option;
			}
		}
		return null;
	}

	public int getPassengerCount() {
		return safeCount(adultCount) + safeCount(childCount);
	}

	public Integer getTourId() {
		return tourId;
	}

	public void setTourId(Integer tourId) {
		this.tourId = tourId;
	}

	public Integer getBookingId() {
		return bookingId;
	}

	public void setBookingId(Integer bookingId) {
		this.bookingId = bookingId;
	}

	public Integer getSelectedDepartureId() {
		return selectedDepartureId;
	}

	public void setSelectedDepartureId(Integer selectedDepartureId) {
		this.selectedDepartureId = selectedDepartureId;
	}

	public Integer getSelectedInsuranceId() {
		return selectedInsuranceId;
	}

	public Integer getAdultCount() {
		return adultCount;
	}

	public void setAdultCount(Integer adultCount) {
		this.adultCount = adultCount;
	}

	public Integer getChildCount() {
		return childCount;
	}

	public void setChildCount(Integer childCount) {
		this.childCount = childCount;
	}

	public String getContactName() {
		return contactName;
	}

	public void setContactName(String contactName) {
		this.contactName = contactName;
	}

	public String getContactPhone() {
		return contactPhone;
	}

	public void setContactPhone(String contactPhone) {
		this.contactPhone = contactPhone;
	}

	public String getContactEmail() {
		return contactEmail;
	}

	public void setContactEmail(String contactEmail) {
		this.contactEmail = contactEmail;
	}

	public List<Passenger> getPassengerList() {
		return passengerList;
	}

	public List<BookingView.DepartureOption> getDepartureOptions() {
		return departureOptions;
	}

	public List<BookingView.InsuranceOption> getInsuranceOptions() {
		return insuranceOptions;
	}

	public List<CancelPolicy> getCancellationPolicies() {
		return cancellationPolicies;
	}

	public BookingView.Quote getQuote() {
		return quote;
	}

	public Booking getHeldBooking() {
		return heldBooking;
	}

	public String getRequestToken() {
		return requestToken;
	}

	public String getSubmittedRequestToken() {
		return submittedRequestToken;
	}

	public void setSubmittedRequestToken(String submittedRequestToken) {
		this.submittedRequestToken = submittedRequestToken;
	}

	public int getCurrentStep() {
		return currentStep;
	}

	public boolean isTermsAccepted() {
		return termsAccepted;
	}

	public void setTermsAccepted(boolean termsAccepted) {
		this.termsAccepted = termsAccepted;
	}

	public boolean isBookingCreated() {
		return bookingCreated;
	}
}
