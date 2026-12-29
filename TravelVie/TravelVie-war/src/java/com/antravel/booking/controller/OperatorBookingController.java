package com.antravel.booking.controller;

import com.antravel.booking.service.BookingService;
import com.antravel.booking.service.BookingSource;
import com.antravel.booking.service.BookingView;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.BusinessRules;
import com.antravel.common.IConstants;
import com.antravel.entity.Booking;
import com.antravel.entity.CancelPolicy;
import com.antravel.entity.Passenger;
import com.antravel.finance.service.PaymentService;
import com.antravel.finance.service.PaymentView;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import org.primefaces.PrimeFaces;
import java.io.Serializable;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Tạo đơn giữ chỗ hộ khách và ghi nhận thanh toán ngoại tuyến.
 */
@Named
@ViewScoped
public class OperatorBookingController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");
	private static final DateTimeFormatter DATE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	@EJB
	private BookingService bookingService;

	@EJB
	private PaymentService paymentService;

	private List<BookingView.DepartureOption> departureOptions =
			new ArrayList<>();
	private List<BookingView.InsuranceOption> insuranceOptions =
			new ArrayList<>();
	private List<BookingView.GuestSuggestion> guestSuggestions =
			new ArrayList<>();
	private List<CancelPolicy> cancellationPolicies = new ArrayList<>();
	private List<Passenger> passengerList = new ArrayList<>();
	private Integer selectedDepartureId;
	private Integer selectedInsuranceId;
	private Integer adultCount = 1;
	private Integer childCount = 0;
	private String contactName;
	private String contactPhone;
	private String contactEmail;
	private String guestSearch;
	private String payMethod = BusinessRules.PAYMENT_METHOD_CASH;
	private String offlineReferenceCode;
	private String paymentNote;
	private BigDecimal receivedAmount;
	private LocalDateTime receivedAt;
	private String requestToken;
	private String submittedRequestToken;
	private Booking heldBooking;
	private BookingView.OperatorReceipt receipt;
	private PaymentView.OfflineReceipt offlineReceipt;
	private Integer receiptBookingId;
	private BookingView.Quote quote = emptyQuote();
	private boolean initialized;
	private boolean bookingCreated;
	private boolean paymentRecorded;
	private int synchronizedAdultCount = 1;

	public String initialize() {
		if (initialized) {
			return null;
		}
		initialized = true;
		if (!IConstants.ROLE_OPERATOR.equals(getCurrentRole())
				|| getCurrentUserId() == null) {
			addError(getCurrentUserId() == null
					? "Phiên làm việc đã hết hạn. Vui lòng đăng nhập lại."
					: "Bạn không có quyền đặt tour hộ.");
			return null;
		}
		try {
			departureOptions = bookingService.findOperatorBookableDepartures(
					getCurrentUserId());
			passengerList.add(new Passenger());
			requestToken = UUID.randomUUID().toString();
			submittedRequestToken = requestToken;
			refreshQuote();
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	public void selectDeparture() {
		selectedInsuranceId = null;
		insuranceOptions = new ArrayList<>();
		cancellationPolicies = new ArrayList<>();
		try {
			if (selectedDepartureId != null) {
				BookingView.DepartureOption selected =
						findDepartureOption(selectedDepartureId);
				if (selected == null || !selected.isBookable()) {
					addError(selected == null
							? "Chuyến đã đóng đặt chỗ."
							: selected.getUnavailableReason());
					selectedDepartureId = null;
					refreshQuote();
					return;
				}
				insuranceOptions = bookingService
						.findOperatorInsuranceOptions(selectedDepartureId,
								passengerList, getCurrentUserId());
				cancellationPolicies = bookingService
						.findOperatorBookingPolicies(selectedDepartureId,
								getCurrentUserId());
			}
			refreshQuote();
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void updatePassengerCount() {
		synchronizePassengers();
		refreshInsuranceOptions();
		refreshQuote();
	}

	public void updateQuote() {
		refreshInsuranceOptions();
		refreshQuote();
	}

	public void refreshGuestSuggestions() {
		try {
			if (guestSearch == null || guestSearch.trim().length() < 2) {
				guestSuggestions = new ArrayList<>();
				return;
			}
			guestSuggestions = bookingService.findRecentOperatorGuests(
					guestSearch, getCurrentUserId());
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public String useGuestSuggestion(BookingView.GuestSuggestion suggestion) {
		if (suggestion == null) {
			return null;
		}
		contactName = suggestion.getContactName();
		contactPhone = suggestion.getContactPhone();
		contactEmail = suggestion.getContactEmail();
		guestSearch = suggestion.getDisplayName();
		guestSuggestions = new ArrayList<>();
		return null;
	}

	public String copyPreviousPassengers() {
		try {
			List<Passenger> previous =
					bookingService.findPreviousOperatorPassengers(
							contactPhone, getCurrentUserId());
			if (previous.isEmpty()) {
				addError("Không tìm thấy danh sách hành khách trước đây "
						+ "cho số điện thoại này.");
				return null;
			}
			LocalDate departureDate = getSelectedDepartureDate();
			if (departureDate == null) {
				addError("Vui lòng chọn chuyến khởi hành.");
				return null;
			}
			passengerList = new ArrayList<>();
			int adults = 0;
			for (Passenger oldPassenger : previous) {
				Passenger copy = new Passenger();
				copy.setFullName(oldPassenger.getFullName());
				copy.setBirthDate(oldPassenger.getBirthDate());
				copy.setPhone(oldPassenger.getPhone());
				passengerList.add(copy);
				if (departureDate != null
						&& oldPassenger.getBirthDate() != null
						&& oldPassenger.getBirthDate().until(
								departureDate).getYears()
								>= BusinessRules.CHILD_MAX_AGE_EXCLUSIVE) {
					adults++;
				}
			}
			adultCount = adults;
			childCount = passengerList.size() - adults;
			synchronizedAdultCount = adults;
			refreshInsuranceOptions();
			refreshQuote();
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	public String copyContactToFirstPassenger() {
		synchronizePassengers();
		if (!passengerList.isEmpty()) {
			Passenger passenger = passengerList.get(0);
			passenger.setFullName(contactName);
			passenger.setPhone(contactPhone);
		}
		refreshQuote();
		return null;
	}

	public String chooseInsurance(Integer insuranceId) {
		if (insuranceId == null) {
			selectedInsuranceId = null;
			refreshQuote();
			return null;
		}
		for (BookingView.InsuranceOption option : insuranceOptions) {
			if (insuranceId.equals(option.getInsuranceId())
					&& option.isEligible()) {
				selectedInsuranceId = insuranceId;
				refreshQuote();
				return null;
			}
		}
		addError("Gói bảo hiểm không áp dụng cho hành khách.");
		return null;
	}

	public String createBooking() {
		if (requestToken == null
				|| !requestToken.equals(submittedRequestToken)) {
			addError("Yêu cầu đã được gửi hoặc không hợp lệ. "
					+ "Vui lòng tải lại trang.");
			return null;
		}
		try {
			bookingService.validateOperatorBookingDetails(
					selectedDepartureId, safeCount(adultCount),
					safeCount(childCount), contactName, contactPhone,
					contactEmail, passengerList, getCurrentUserId());
			if (selectedInsuranceId != null
					&& !isSelectedInsuranceEligible()) {
				addError(getSelectedInsuranceReason());
				return null;
			}
			heldBooking = bookingService.createBooking(
					BookingSource.OPERATOR, null, getCurrentUserId(),
					selectedDepartureId, safeCount(adultCount),
					safeCount(childCount), contactName, contactPhone,
					contactEmail, selectedInsuranceId, passengerList);
			bookingCreated = true;
			requestToken = null;
			addInfo("Đã tạo đơn giữ chỗ #" + heldBooking.getBookingId() + ".");
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	public String prepareOfflinePayment() {
		if (heldBooking == null || paymentRecorded) {
			addError("Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
			return null;
		}
		payMethod = BusinessRules.PAYMENT_METHOD_CASH;
		paymentNote = null;
		receivedAmount = heldBooking.getTotalAmount();
		receivedAt = LocalDateTime.now(BUSINESS_ZONE);
		offlineReferenceCode = null;
		try {
			offlineReferenceCode = paymentService
					.suggestCashReceiptReference(getCurrentUserId());
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	public void prepareOfflinePaymentForBooking(Integer bookingId,
			Integer departureId) {
		if (!IConstants.ROLE_OPERATOR.equals(getCurrentRole())) {
			addError("Bạn không có quyền thực hiện thao tác này.");
			return;
		}
		try {
			BookingView.DepartureBookingDetail detail =
					bookingService.findDepartureBookingDetail(bookingId,
							departureId, getCurrentUserId());
			heldBooking = detail.getBooking();
			paymentRecorded = false;
			offlineReceipt = null;
			prepareOfflinePayment();
			if (heldBooking != null) {
				PrimeFaces.current().executeScript(
						"PF('operatorPaymentDialog').show()");
			}
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void updateOfflinePaymentMethod() {
		if (!BusinessRules.PAYMENT_METHOD_CASH.equals(payMethod)) {
			offlineReferenceCode = null;
			return;
		}
		try {
			offlineReferenceCode = paymentService
					.suggestCashReceiptReference(getCurrentUserId());
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public String recordOfflinePayment() {
		if (heldBooking == null || paymentRecorded) {
			return null;
		}
		try {
			offlineReceipt =
					paymentService.recordOfflinePayment(
							heldBooking.getBookingId(), getCurrentUserId(),
							payMethod, receivedAmount, offlineReferenceCode,
							receivedAt, paymentNote);
			paymentRecorded = true;
			PrimeFaces.current().ajax().addCallbackParam(
					"paymentSaved", true);
			addInfo("Đã ghi nhận thanh toán "
					+ formatMoney(offlineReceipt.getTransaction().getAmount())
					+ " cho đơn #" + heldBooking.getBookingId()
					+ " và phát hành hóa đơn "
					+ offlineReceipt.getInvoice().getDocumentCode() + ".");
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	public String initializeOfflineReceipt() {
		if (receiptBookingId == null) {
			receiptBookingId = readBookingId();
		}
		try {
			if (receiptBookingId == null) {
				addError("Không tìm thấy đơn đặt tour. "
						+ "Có thể dữ liệu đã bị xóa.");
				return null;
			}
			offlineReceipt = paymentService.findOperatorOfflineReceipt(
					receiptBookingId, getCurrentUserId());
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	public String initializeReceipt() {
		Integer bookingId = readBookingId();
		try {
			if (bookingId == null) {
				addError("Không tìm thấy đơn đặt tour. "
						+ "Có thể dữ liệu đã bị xóa.");
				return null;
			}
			receipt = bookingService.findOperatorReceipt(bookingId,
					getCurrentUserId());
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	public String resetForm() {
		selectedDepartureId = null;
		selectedInsuranceId = null;
		adultCount = 1;
		childCount = 0;
		contactName = null;
		contactPhone = null;
		contactEmail = null;
		guestSearch = null;
		guestSuggestions = new ArrayList<>();
		insuranceOptions = new ArrayList<>();
		cancellationPolicies = new ArrayList<>();
		passengerList = new ArrayList<>();
		passengerList.add(new Passenger());
		synchronizedAdultCount = 1;
		quote = emptyQuote();
		bookingCreated = false;
		paymentRecorded = false;
		heldBooking = null;
		offlineReceipt = null;
		offlineReferenceCode = null;
		paymentNote = null;
		receivedAmount = null;
		receivedAt = null;
		requestToken = UUID.randomUUID().toString();
		submittedRequestToken = requestToken;
		try {
			departureOptions = bookingService.findOperatorBookableDepartures(
					getCurrentUserId());
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		return null;
	}

	private Integer readBookingId() {
		String value = FacesContext.getCurrentInstance().getExternalContext()
				.getRequestParameterMap().get("bookingId");
		try {
			return value == null ? null : Integer.valueOf(value);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private void refreshInsuranceOptions() {
		if (selectedDepartureId == null) {
			insuranceOptions = new ArrayList<>();
			return;
		}
		try {
			insuranceOptions = bookingService.findOperatorInsuranceOptions(
					selectedDepartureId, passengerList, getCurrentUserId());
			if (selectedInsuranceId != null
					&& !isSelectedInsuranceEligible()) {
				selectedInsuranceId = null;
			}
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	private void refreshQuote() {
		if (selectedDepartureId == null) {
			quote = emptyQuote();
			return;
		}
		try {
			quote = bookingService.calculateOperatorBookingQuote(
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

	private String formatDateTime(LocalDateTime dateTime) {
		return dateTime == null ? ""
				: DATE_TIME_FORMAT.format(dateTime);
	}

	public String getFormattedTotal() {
		return formatMoney(quote.getTotal());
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

	public String getFormattedHeldTotal() {
		return formatMoney(heldBooking == null
				? BigDecimal.ZERO : heldBooking.getTotalAmount());
	}

	public String getFormattedReceivedAmount() {
		return formatMoney(receivedAmount);
	}

	public String getFormattedOfflineReceiptAmount() {
		return offlineReceipt == null ? ""
				: formatMoney(offlineReceipt.getTransaction().getAmount());
	}

	public String getFormattedOfflineReceiptTime() {
		return offlineReceipt == null ? ""
				: formatDateTime(offlineReceipt.getTransaction().getEntryAt());
	}

	public String getFormattedOfflineInvoiceTime() {
		return offlineReceipt == null ? ""
				: formatDateTime(offlineReceipt.getInvoice().getIssuedAt());
	}

	public String getOfflineReceiptMethodLabel() {
		if (offlineReceipt == null) {
			return "";
		}
		return BusinessRules.PAYMENT_METHOD_CASH.equals(
				offlineReceipt.getTransaction().getPayMethod())
				? "Tiền mặt" : "Chuyển khoản";
	}

	public String getOfflinePaymentSuccessMessage() {
		if (!paymentRecorded || offlineReceipt == null) {
			return "";
		}
		return "Đã ghi nhận thanh toán "
				+ getFormattedOfflineReceiptAmount() + " cho đơn #"
				+ offlineReceipt.getTransaction().getBookingId()
				+ " và phát hành hóa đơn "
				+ offlineReceipt.getInvoice().getDocumentCode() + ".";
	}

	public String getFormattedHeldUntil() {
		return heldBooking == null ? ""
				: formatDateTime(heldBooking.getHoldUntil());
	}

	public long getHeldUntilEpochMillis() {
		if (heldBooking == null || heldBooking.getHoldUntil() == null) {
			return 0L;
		}
		return heldBooking.getHoldUntil().atZone(BUSINESS_ZONE)
				.toInstant().toEpochMilli();
	}

	public LocalDate getSelectedDepartureDate() {
		BookingView.DepartureOption departure = getSelectedDeparture();
		return departure == null ? null : departure.getStartAt().toLocalDate();
	}

	public boolean isDepartureSoon() {
		BookingView.DepartureOption departure = getSelectedDeparture();
		return departure != null && departure.getStartAt() != null
				&& !departure.getStartAt().isAfter(
						LocalDateTime.now(BUSINESS_ZONE).plusHours(48));
	}

	public long getHoursToDeparture() {
		BookingView.DepartureOption departure = getSelectedDeparture();
		if (departure == null || departure.getStartAt() == null) {
			return 0;
		}
		return Math.max(0, java.time.Duration.between(
				LocalDateTime.now(BUSINESS_ZONE),
				departure.getStartAt()).toHours());
	}

	public BookingView.DepartureOption getSelectedDeparture() {
		if (selectedDepartureId == null) {
			return null;
		}
		return findDepartureOption(selectedDepartureId);
	}

	private BookingView.DepartureOption findDepartureOption(
			Integer departureId) {
		for (BookingView.DepartureOption option : departureOptions) {
			if (departureId.equals(option.getDepartureId())) {
				return option;
			}
		}
		return null;
	}

	public int getPassengerCount() {
		return safeCount(adultCount) + safeCount(childCount);
	}

	public List<BookingView.DepartureOption> getDepartureOptions() {
		return departureOptions;
	}

	public List<BookingView.InsuranceOption> getInsuranceOptions() {
		return insuranceOptions;
	}

	public List<BookingView.GuestSuggestion> getGuestSuggestions() {
		return guestSuggestions;
	}

	public List<CancelPolicy> getCancellationPolicies() {
		return cancellationPolicies;
	}

	public List<Passenger> getPassengerList() {
		return passengerList;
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

	public String getGuestSearch() {
		return guestSearch;
	}

	public void setGuestSearch(String guestSearch) {
		this.guestSearch = guestSearch;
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

	public BookingView.Quote getQuote() {
		return quote;
	}

	public Booking getHeldBooking() {
		return heldBooking;
	}

	public BookingView.OperatorReceipt getReceipt() {
		return receipt;
	}

	public PaymentView.OfflineReceipt getOfflineReceipt() {
		return offlineReceipt;
	}

	public Integer getReceiptBookingId() {
		return receiptBookingId;
	}

	public void setReceiptBookingId(Integer receiptBookingId) {
		this.receiptBookingId = receiptBookingId;
	}

	public String getPayMethod() {
		return payMethod;
	}

	public String getCashPayMethod() {
		return BusinessRules.PAYMENT_METHOD_CASH;
	}

	public String getBankTransferPayMethod() {
		return BusinessRules.PAYMENT_METHOD_BANK_TRANSFER;
	}

	public void setPayMethod(String payMethod) {
		this.payMethod = payMethod;
	}

	public String getOfflineReferenceCode() {
		return offlineReferenceCode;
	}

	public void setOfflineReferenceCode(String offlineReferenceCode) {
		this.offlineReferenceCode = offlineReferenceCode;
	}

	public String getPaymentNote() {
		return paymentNote;
	}

	public void setPaymentNote(String paymentNote) {
		this.paymentNote = paymentNote;
	}

	public BigDecimal getReceivedAmount() {
		return receivedAmount;
	}

	public void setReceivedAmount(BigDecimal receivedAmount) {
		this.receivedAmount = receivedAmount;
	}

	public LocalDateTime getReceivedAt() {
		return receivedAt;
	}

	public void setReceivedAt(LocalDateTime receivedAt) {
		this.receivedAt = receivedAt;
	}

	public boolean isBookingCreated() {
		return bookingCreated;
	}

	public boolean isPaymentRecorded() {
		return paymentRecorded;
	}
}
