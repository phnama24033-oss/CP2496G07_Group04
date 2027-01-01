//--------------------------- MAIN ---------------------------//
//  Filename	:	TourController.java
//  Purpose		:	Backing bean cua quản lý tour, duyệt tour,
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.controller;

import com.antravel.account.service.AccountService;
import com.antravel.catalog.service.CategoryService;
import com.antravel.catalog.service.PlaceService;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.CancelPolicy;
import com.antravel.entity.DmCategory;
import com.antravel.entity.DmPlace;
import com.antravel.entity.Tour;
import com.antravel.entity.TourDay;
import com.antravel.entity.TourStop;
import com.antravel.entity.UserAccount;
import com.antravel.tour.service.TourService;
import com.antravel.tour.service.TourStatFilter;
import com.antravel.tour.service.TourStatService;
import com.antravel.tour.service.TripStat;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.primefaces.PrimeFaces;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.file.UploadedFile;

/**
 * Backing bean cho danh sách tour của tôi và form chỉnh sửa tour.
 * @author Project Team
 */
@Named
@ViewScoped
public class TourController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	private static final int MAX_DAYS = 30;

	// Private variables ---------------------------------------------

	@EJB
	private TourService tourService;

	@EJB
	private CategoryService categoryService;

	@EJB
	private PlaceService placeService;

	@EJB
	private AccountService accountService;

	@EJB
	private TourStatService tourStatService;

	private List<Tour> tourList = new ArrayList<Tour>();
	private List<DmCategory> categoryList = new ArrayList<DmCategory>();
	private List<DmPlace> placeList = new ArrayList<DmPlace>();
	private List<TourDay> dayList = new ArrayList<TourDay>();
	private List<TourStop> stopList = new ArrayList<TourStop>();
	private List<CancelPolicy> policyList = new ArrayList<CancelPolicy>();
	private Tour current = new Tour();
	private Integer expectedHotelGuestCount;
	private Integer tourId;
	private boolean formReady;
	private boolean formInitialized;
	private boolean lookupsLoaded;
	private Tour selectedReviewTour;
	private String reviewMode;
	private String reviewReason;
	private boolean reviewDialogVisible;
	private Tour detailTour;
	private DmCategory detailCategory;
	private UserAccount detailCreator;
	private List<TourDetailController.DayView> detailDays;
	private List<CancelPolicy> detailPolicies;
	private List<TripStat> detailTrips;
	// Bộ lọc trên đường dẫn, mở từ thẻ số liệu của trang tổng quan
	private String filterStatus;
	private String filterTourId;

	// Listeners -------------------------------------------------

	/**
	 * Khởi tạo danh sách tour cho trang người tạo.
	 */
	public void initializeList() {
		loadTourList();
	}

	/**
	 * Tải tour, lịch trình và chính sách khi mở trang tạo hoặc sửa.
	 */
	public void initializeForm() {
		if (formInitialized) {
			return;
		}
		formInitialized = true;
		formReady = runAction(() -> {
			loadLookups();
			if (tourId == null) {
				current = new Tour();
				current.setDurationDays(1);
				dayList = new ArrayList<TourDay>();
				TourDay firstDay = new TourDay();
				firstDay.setDayNumber(1);
				dayList.add(firstDay);
				stopList = new ArrayList<TourStop>();
				policyList = tourService.findPolicies(null);
			} else {
				current = tourService.findEditableTour(tourId,
						getCurrentUserId());
				current.setImageUrl(TourImageStorage.normalizeImageUrl(
						current.getImageUrl()));
				dayList = tourService.findDays(tourId);
				stopList = tourService.findStops(tourId);
				includeExistingStopPlaces();
				policyList = tourService.findPolicies(tourId);
			}
		}, null);
	}

	/**
	 * Lưu ảnh đại diện được chọn từ máy và gắn đường dẫn vào tour hiện tại.
	 * @param event Sự kiện tải ảnh từ PrimeFaces
	 */
	public void handleTourImageUpload(FileUploadEvent event) {
		if (!IConstants.ROLE_OPERATOR.equals(getCurrentRole())) {
			addError("Bạn không có quyền tải ảnh tour lên.");
			return;
		}
		UploadedFile file = event == null ? null : event.getFile();
		if (file == null) {
			addError("Vui lòng chọn ảnh từ máy.");
			return;
		}
		try {
			String fileName = TourImageStorage.store(file.getContent());
			current.setImageUrl("/tour-image/" + fileName);
			addInfo("Đã tải ảnh đại diện lên.");
		} catch (BusinessException e) {
			addError(e.getMessage());
		} catch (IOException e) {
			addError("Không thể lưu ảnh. Vui lòng thử lại.");
		}
	}

	/**
	 * Mở form tạo tour mới.
	 * @return Outcome trang nhập tour
	 */
	public String openNew() {
		return "UI_TR_CNTour?faces-redirect=true";
	}

	/**
	 * Mở form sửa một tour trong danh sách.
	 * @param tour Tour được chọn
	 * @return Outcome trang nhập tour
	 */
	public String openEdit(Tour tour) {
		if (tour == null || tour.getTourId() == null) {
			addError("Không tìm thấy tour cần sửa.");
			return null;
		}
		if (!runAction(() -> tourService.findEditableTour(tour.getTourId(),
				getCurrentUserId()), null)) {
			return null;
		}
		return "UI_TR_CNTour?faces-redirect=true&tourId="
				+ tour.getTourId();
	}

	/**
	 * Lưu thông tin tour và thay thế lịch trình, điểm dừng, chính sách.
	 * @return Outcome trang danh sách nếu lưu thành công
	 */
	public String actionSave() {
		if (!formReady) {
			addError("Không thể lưu khi form tour chưa được tải hợp lệ.");
			return null;
		}
		if (!validateHotelGuestCapacity()) {
			return null;
		}
		String message = isOnSale() ? TourText.get("tour.edit.onSale.saved")
				: "Đã lưu tour.";
		boolean saved = runAction(() -> current = tourService.saveTour(
				getCurrentUserId(), current, dayList, stopList, policyList),
				message);
		if (!saved) {
			return null;
		}
		FacesContext.getCurrentInstance().getExternalContext()
				.getFlash().setKeepMessages(true);
		return "TR_DSTour?faces-redirect=true";
	}

	/**
	 * Gửi một tour để quản trị viên duyệt.
	 * @param tour Tour cần gửi
	 */
	public void actionSubmit(Tour tour) {
		if (tour == null || tour.getTourId() == null) {
			addError("Không tìm thấy tour cần gửi duyệt.");
			return;
		}
		if (runAction(() -> tourService.submitTour(tour.getTourId(),
				getCurrentUserId()), "Đã gửi tour để duyệt.")) {
			loadTourList();
		}
	}

	/**
	 * Gửi yêu cầu tạm dừng hoặc xóa tour.
	 * @param tour Tour cần thay đổi
	 * @param action PAUSE hoặc DELETE
	 */
	public void actionRequestChange(Tour tour, String action) {
		if (tour == null || tour.getTourId() == null) {
			addError("Không tìm thấy tour cần thay đổi.");
			return;
		}
		if (runAction(() -> tourService.requestChange(tour.getTourId(),
				getCurrentUserId(), action),
				null)) {
			Tour updated = tourService.findTour(tour.getTourId());
			boolean waiting = updated != null
					&& updated.getPendingAction() != null;
			if (waiting && IConstants.TOUR_ACTION_DELETE.equals(action)) {
				addInfo("Tour còn đơn đặt nên cần quản trị viên duyệt xóa. "
						+ "Hãy hủy các chuyến còn đơn trước để khách được "
						+ "hoàn tiền.");
			} else {
				addInfo(waiting
						? "Tour đang có đơn đặt nên yêu cầu đã được gửi để "
								+ "quản trị viên duyệt."
						: "Đã cập nhật trạng thái tour.");
			}
			loadTourList();
		}
	}

	/**
	 * Mở bán lại tour đang tạm dừng.
	 * @param tour Tour cần mở lại
	 */
	public void actionResume(Tour tour) {
		if (tour == null || tour.getTourId() == null) {
			addError("Không tìm thấy tour cần mở bán lại.");
			return;
		}
		if (runAction(() -> tourService.resumeTour(tour.getTourId(),
				getCurrentUserId()), "Đã mở bán lại tour.")) {
			loadTourList();
		}
	}

	/**
	 * Quản trị viên quyết định yêu cầu tạm dừng hoặc xóa tour đã có đơn.
	 * @param tour Tour có yêu cầu
	 * @param approved true nếu đồng ý
	 */
	public void actionDecideChange(Tour tour, boolean approved) {
		if (tour == null || tour.getTourId() == null) {
			addError("Không tìm thấy tour cần xử lý.");
			return;
		}
		if (runAction(() -> tourService.decideChange(tour.getTourId(),
				getCurrentUserId(), approved), approved
				? "Đã đồng ý yêu cầu thay đổi tour."
				: "Đã từ chối yêu cầu thay đổi tour.")) {
			loadTourList();
		}
	}

	/**
	 * Tour ở trạng thái cho phép người tạo sửa.
	 * @param tour Tour cần kiểm tra
	 * @return true nếu hiện nút Sửa
	 */
	public boolean canEdit(Tour tour) {
		return tour.getPendingAction() == null && Arrays.asList(
				IConstants.TOUR_DRAFT, IConstants.TOUR_REJECTED,
				IConstants.TOUR_APPROVED, IConstants.TOUR_PAUSED,
				IConstants.TOUR_SUSPENDED).contains(tour.getStatus());
	}

	/**
	 * Tải nội dung tour để xem trước khi xử lý.
	 * @param tour Tour được chọn
	 */
	public void openDetail(Tour tour) {
		boolean found = tour != null && runAction(() -> {
			Integer id = tour.getTourId();
			detailTour = tourService.findManagedTour(id, getCurrentUserId());
			detailTour.setImageUrl(TourImageStorage.normalizeImageUrl(
					detailTour.getImageUrl()));
			detailCategory = categoryService.find(detailTour.getCategoryId());
			detailCreator = accountService.findUser(
					detailTour.getCreatorId());
			detailDays = TourDetailController.buildDayViews(
					tourService.findDays(id), tourService.findStops(id),
					placeService::find);
			detailPolicies = tourService.findPolicies(id);
			detailTrips = new ArrayList<TripStat>();
			for (TripStat trip : tourStatService.findTripSeats(
					getCurrentUserId(), TourStatFilter.ofTour(id))) {
				if (!IConstants.DEPARTURE_FINISHED.equals(
						trip.getDeparture().getStatus())) {
					detailTrips.add(trip);
				}
			}
		}, null);
		PrimeFaces.current().ajax().addCallbackParam("found", found);
	}

	/**
	 * Mở hộp thoại để duyệt, từ chối hoặc đình chỉ tour.
	 * @param tour Tour được chọn
	 * @param mode APPROVE, REJECT hoặc SUSPEND
	 */
	public void prepareReview(Tour tour, String mode) {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Bạn không có quyền xử lý duyệt tour.");
			return;
		}
		if (tour == null || tour.getTourId() == null
				|| !("APPROVE".equals(mode) || "REJECT".equals(mode)
				|| "SUSPEND".equals(mode))) {
			addError("Thông tin xử lý tour không hợp lệ.");
			return;
		}
		selectedReviewTour = tour;
		reviewMode = mode;
		reviewReason = "";
		reviewDialogVisible = true;
	}

	/**
	 * Ghi nhận quyết định duyệt/từ chối hoặc đình chỉ của quản trị viên.
	 */
	public void confirmReview() {
		if (selectedReviewTour == null
				|| selectedReviewTour.getTourId() == null) {
			addError("Không tìm thấy tour cần xử lý.");
			return;
		}
		boolean completed = runAction(() -> {
			if ("APPROVE".equals(reviewMode)) {
				tourService.reviewTour(selectedReviewTour.getTourId(),
						getCurrentUserId(), true, reviewReason);
			} else if ("REJECT".equals(reviewMode)) {
				tourService.reviewTour(selectedReviewTour.getTourId(),
						getCurrentUserId(), false, reviewReason);
			} else if ("SUSPEND".equals(reviewMode)) {
				tourService.suspendTour(selectedReviewTour.getTourId(),
						getCurrentUserId(), reviewReason);
			} else {
				throw new BusinessException(
						"Thao tác kiểm duyệt không hợp lệ.");
			}
		}, "Đã cập nhật quyết định xử lý tour.");
		if (completed) {
			reviewDialogVisible = false;
			selectedReviewTour = null;
			reviewMode = null;
			reviewReason = null;
			loadTourList();
		}
	}

	/**
	 * Đóng hộp thoại xử lý và bỏ dữ liệu chưa gửi.
	 */
	public void cancelReview() {
		reviewDialogVisible = false;
		selectedReviewTour = null;
		reviewMode = null;
		reviewReason = null;
	}

	/**
	 * Thêm ngày tiếp theo vào lịch trình.
	 */
	public void addDay() {
		if (dayList == null) {
			dayList = new ArrayList<TourDay>();
		}
		if (dayList.size() >= MAX_DAYS) {
			addError("Tour chỉ được tối đa " + MAX_DAYS + " ngày.");
			return;
		}
		int nextDay = 1;
		for (TourDay day : dayList) {
			if (day.getDayNumber() != null
					&& day.getDayNumber() >= nextDay) {
				nextDay = day.getDayNumber() + 1;
			}
		}
		TourDay day = new TourDay();
		day.setDayNumber(nextDay);
		dayList.add(day);
		current.setDurationDays(Math.max(
				current.getDurationDays() == null ? 1
						: current.getDurationDays(), nextDay));
	}

	/**
	 * Xóa một ngày và đánh lại số thứ tự các ngày còn lại.
	 * @param day Ngày cần xóa
	 */
	public void removeDay(TourDay day) {
		if (dayList.size() <= 1) {
			addError("Tour phải có ít nhất một ngày.");
			return;
		}
		if (day == null || !dayList.remove(day)) {
			return;
		}
		Integer removedNumber = day.getDayNumber();
		if (removedNumber == null) {
			current.setDurationDays(Math.max(1, dayList.size()));
			return;
		}
		List<TourStop> remainingStops = new ArrayList<TourStop>();
		for (TourStop stop : stopList) {
			if (stop.getDayNumber() == null) {
				remainingStops.add(stop);
				continue;
			}
			if (removedNumber.equals(stop.getDayNumber())) {
				continue;
			}
			if (stop.getDayNumber() > removedNumber) {
				stop.setDayNumber(stop.getDayNumber() - 1);
			}
			remainingStops.add(stop);
		}
		stopList = remainingStops;
		for (TourDay remainingDay : dayList) {
			if (remainingDay.getDayNumber() > removedNumber) {
				remainingDay.setDayNumber(remainingDay.getDayNumber() - 1);
			}
		}
		current.setDurationDays(Math.max(1, dayList.size()));
	}

	/**
	 * Thêm một điểm dừng ở cuối ngày đã chọn.
	 * @param day Ngày nhận điểm dừng
	 */
	public void addStop(TourDay day) {
		if (day == null || day.getDayNumber() == null) {
			return;
		}
		TourStop stop = new TourStop();
		stop.setDayNumber(day.getDayNumber());
		stop.setStopOrder(stopsByDay(day.getDayNumber()).size() + 1);
		stopList.add(stop);
	}

	/**
	 * Xóa một điểm dừng và đánh lại thứ tự trong ngày.
	 * @param stop Điểm dừng cần xóa
	 */
	public void removeStop(TourStop stop) {
		if (stop != null && stopList.remove(stop)) {
			renumberStops(stop.getDayNumber());
		}
	}

	/**
	 * Đổi vị trí một điểm dừng lên hoặc xuống trong ngày.
	 * @param stop Điểm dừng cần di chuyển
	 * @param direction -1 để lên, 1 để xuống
	 */
	public void moveStop(TourStop stop, int direction) {
		if (stop == null || (direction != -1 && direction != 1)) {
			return;
		}
		List<TourStop> stops = stopsByDay(stop.getDayNumber());
		int currentIndex = stops.indexOf(stop);
		int targetIndex = currentIndex + direction;
		if (currentIndex < 0 || targetIndex < 0
				|| targetIndex >= stops.size()) {
			return;
		}
		TourStop target = stops.get(targetIndex);
		Integer oldOrder = stop.getStopOrder();
		stop.setStopOrder(target.getStopOrder());
		target.setStopOrder(oldOrder);
	}

	/**
	 * Thêm một mốc chính sách hủy.
	 */
	public void addPolicy() {
		CancelPolicy policy = new CancelPolicy();
		policyList.add(policy);
	}

	/**
	 * Xóa một mốc chính sách hủy khỏi form.
	 * @param policy Mốc cần xóa
	 */
	public void removePolicy(CancelPolicy policy) {
		if (policy != null) {
			policyList.remove(policy);
		}
	}

	/**
	 * Lấy các điểm dừng của một ngày, sắp xếp theo thứ tự.
	 * @param dayNumber Số ngày
	 * @return Điểm dừng thuộc ngày đó
	 */
	public List<TourStop> stopsByDay(Integer dayNumber) {
		List<TourStop> result = new ArrayList<TourStop>();
		if (dayNumber == null) {
			return result;
		}
		for (TourStop stop : stopList) {
			if (dayNumber.equals(stop.getDayNumber())) {
				result.add(stop);
			}
		}
		result.sort((first, second) -> {
			Integer firstOrder = first.getStopOrder();
			Integer secondOrder = second.getStopOrder();
			if (firstOrder == null) {
				return secondOrder == null ? 0 : 1;
			}
			return secondOrder == null ? -1
					: firstOrder.compareTo(secondOrder);
		});
		return result;
	}

	/**
	 * Tạo nhãn địa điểm và cảnh báo nếu địa điểm đã bị ẩn.
	 * @param place Địa điểm trong danh sách lựa chọn
	 * @return Nhãn địa điểm
	 */
	public String placeOptionLabel(DmPlace place) {
		if (place == null) {
			return "";
		}
		String label = place.getPlaceName() + " - " + place.getProvince();
		if (IConstants.PLACE_HOTEL.equals(place.getPlaceType())) {
			label += " · Sức chứa "
					+ (place.getCapacity() == null
							? "chưa cập nhật"
							: place.getCapacity() + " khách")
					+ " · Ưu tiên "
					+ (place.getPriority() == null ? 0 : place.getPriority())
					+ "/5";
			if (expectedHotelGuestCount != null
					&& expectedHotelGuestCount > 0
					&& (place.getCapacity() == null
							|| place.getCapacity() < expectedHotelGuestCount)) {
				label += " (sức chứa không đủ - lựa chọn hiện tại)";
			}
		}
		return label + (Boolean.TRUE.equals(place.getIsHidden())
				? " (đã ẩn - không thể lưu)" : "");
	}

	private boolean validateHotelGuestCapacity() {
		if (expectedHotelGuestCount == null || expectedHotelGuestCount <= 0) {
			return true;
		}
		for (TourStop stop : stopList) {
			if (stop == null || stop.getPlaceId() == null) {
				continue;
			}
			DmPlace place = placeList.stream()
					.filter(item -> stop.getPlaceId().equals(item.getPlaceId()))
					.findFirst()
					.orElse(null);
			if (place != null
					&& IConstants.PLACE_HOTEL.equals(place.getPlaceType())
					&& (place.getCapacity() == null
							|| place.getCapacity()
									< expectedHotelGuestCount)) {
				addError("Khách sạn " + place.getPlaceName()
						+ " không đủ sức chứa cho "
						+ expectedHotelGuestCount
						+ " khách. Vui lòng chọn khách sạn khác.");
				return false;
			}
		}
		return true;
	}

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Dùng sức chứa/ưu tiên từ danh mục khách sạn
	// qua PlaceService; giữ các loại điểm dừng khác nguyên trạng.
	public List<DmPlace> placeOptions(TourStop stop) {
		if (expectedHotelGuestCount == null || expectedHotelGuestCount <= 0) {
			return placeList;
		}
		Integer existingPlaceId = stop == null ? null : stop.getPlaceId();
		return placeList.stream()
				.filter(place -> !IConstants.PLACE_HOTEL.equals(
						place.getPlaceType())
						|| (existingPlaceId != null
								&& existingPlaceId.equals(place.getPlaceId()))
						|| (place.getCapacity() != null
								&& place.getCapacity()
										>= expectedHotelGuestCount))
				.toList();
	}

	public String getHotelSuggestionHint() {
		if (expectedHotelGuestCount == null || expectedHotelGuestCount <= 0) {
			return "Nhập số khách dự kiến để lọc khách sạn đủ sức chứa; "
					+ "khách sạn được sắp theo ưu tiên. Đánh giá hiện chưa "
					+ "gắn riêng với từng khách sạn.";
		}
		long matches = placeList.stream()
				.filter(place -> IConstants.PLACE_HOTEL.equals(
						place.getPlaceType()))
				.filter(place -> !Boolean.TRUE.equals(place.getIsHidden()))
				.filter(place -> place.getCapacity() != null
						&& place.getCapacity() >= expectedHotelGuestCount)
				.count();
		String result = matches == 0
				? "Chưa có khách sạn đang hoạt động đủ sức chứa "
						+ expectedHotelGuestCount + " khách."
				: "Có " + matches + " khách sạn đủ sức chứa "
						+ expectedHotelGuestCount + " khách.";
		return result + " Danh sách xếp ưu tiên cao trước. Đánh giá hiện "
				+ "chưa gắn riêng với từng khách sạn nên chưa dùng để xếp hạng.";
	}

	/**
	 * Hiển thị nhãn tiếng Việt cho trạng thái tour.
	 * @param status Trạng thái lưu trong cơ sở dữ liệu
	 * @return Nhãn tiếng Việt
	 */
	public String statusLabel(String status) {
		if (IConstants.TOUR_DRAFT.equals(status)) {
			return "Nháp";
		}
		if (IConstants.TOUR_PENDING.equals(status)) {
			return "Chờ duyệt";
		}
		if (IConstants.TOUR_APPROVED.equals(status)) {
			return "Đã duyệt";
		}
		if (IConstants.TOUR_REJECTED.equals(status)) {
			return "Bị từ chối";
		}
		if (IConstants.TOUR_PAUSED.equals(status)) {
			return "Đã tạm dừng";
		}
		if (IConstants.TOUR_SUSPENDED.equals(status)) {
			return "Bị đình chỉ";
		}
		if (IConstants.TOUR_DELETED.equals(status)) {
			return "Đã xóa";
		}
		return status == null ? "" : status;
	}

	private static boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}

	/**
	 * @return true nếu trang được mở với bộ lọc
	 */
	public boolean isFiltered() {
		return !isBlank(filterStatus) || !isBlank(filterTourId);
	}

	/**
	 * @return Mô tả bộ lọc và số tour tìm được
	 */
	public String getFilterLabel() {
		String count = TourText.get("tour.filter.count", tourList.size());
		return TourText.TOUR_STATUSES.contains(filterStatus)
				? TourText.get("tour.status." + filterStatus) + " · " + count
				: count;
	}

	public String getFilterStatus() {
		return filterStatus;
	}

	public void setFilterStatus(String filterStatus) {
		this.filterStatus = filterStatus;
	}

	public String getFilterTourId() {
		return filterTourId;
	}

	public void setFilterTourId(String filterTourId) {
		this.filterTourId = filterTourId;
	}

	/**
	 * Tải các danh mục và địa điểm đang hiển thị cho form.
	 */
	private void loadLookups() {
		if (lookupsLoaded) {
			return;
		}
		categoryList = categoryService.findAll(false);
		placeList = new ArrayList<DmPlace>();
		for (String placeType : Arrays.asList(IConstants.PLACE_ATTRACTION,
				IConstants.PLACE_HOTEL, IConstants.PLACE_VENUE,
				IConstants.PLACE_RESTAURANT, IConstants.PLACE_OTHER)) {
			placeList.addAll(placeService.findByType(placeType, false));
		}
		lookupsLoaded = true;
	}

	private void includeExistingStopPlaces() {
		for (TourStop stop : stopList) {
			if (stop == null || stop.getPlaceId() == null) {
				continue;
			}
			boolean alreadyListed = placeList.stream().anyMatch(place ->
					stop.getPlaceId().equals(place.getPlaceId()));
			if (!alreadyListed) {
				DmPlace place = placeService.find(stop.getPlaceId());
				if (place != null) {
					placeList.add(place);
				}
			}
		}
	}

	/**
	 * Nạp lại danh sách tour của người dùng đang đăng nhập.
	 */
	private void loadTourList() {
		tourList = new ArrayList<Tour>();
		runAction(() -> {
			if (IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
				tourList = tourService.findAllToursForAdmin(
						getCurrentUserId());
			} else {
				tourList = tourService.findToursOf(getCurrentUserId());
			}
			if (isFiltered()) {
				tourList = tourList.stream().filter(tour ->
						isBlank(filterStatus)
						|| filterStatus.equals(tour.getStatus()))
						.filter(tour -> isBlank(filterTourId)
						|| filterTourId.equals(String.valueOf(
								tour.getTourId())))
						.toList();
			}
		}, null);
	}

	/**
	 * Đánh lại thứ tự các điểm dừng của một ngày từ 1 đến hết.
	 * @param dayNumber Số ngày
	 */
	private void renumberStops(Integer dayNumber) {
		List<TourStop> stops = stopsByDay(dayNumber);
		for (int i = 0; i < stops.size(); i++) {
			stops.get(i).setStopOrder(i + 1);
		}
	}

	/**
	 * Hiển thị nhãn tiếng Việt cho yêu cầu đang chờ duyệt.
	 * @param action Yêu cầu lưu trong tour
	 * @return Nhãn tiếng Việt
	 */
	public String pendingActionLabel(String action) {
		if (IConstants.TOUR_ACTION_PAUSE.equals(action)) {
			return "yêu cầu tạm dừng";
		}
		if (IConstants.TOUR_ACTION_DELETE.equals(action)) {
			return "yêu cầu xóa";
		}
		return action == null ? "" : action;
	}

	/**
	 * Nhãn tiêu đề hộp thoại theo thao tác quản trị viên chọn.
	 * @return Tiêu đề thao tác
	 */
	public String getReviewDialogTitle() {
		if ("APPROVE".equals(reviewMode)) {
			return "Duyệt tour";
		}
		if ("REJECT".equals(reviewMode)) {
			return "Từ chối tour";
		}
		if ("SUSPEND".equals(reviewMode)) {
			return "Đình chỉ tour";
		}
		return "Xử lý tour";
	}

	/**
	 * @return true nếu thao tác hiện tại bắt buộc nhập lý do
	 */
	public boolean isReviewReasonRequired() {
		return "REJECT".equals(reviewMode) || "SUSPEND".equals(reviewMode);
	}

	// Getters and Setters ----------------------------------------

	/**
	 * @return true nếu đang sửa tour đã duyệt, lưu xong phải duyệt lại
	 */
	public boolean isOnSale() {
		return current != null
				&& IConstants.TOUR_APPROVED.equals(current.getStatus());
	}

	/**
	 * @return Tour đang xem chi tiết
	 */
	public Tour getDetailTour() {
		return detailTour;
	}

	public DmCategory getDetailCategory() {
		return detailCategory;
	}

	public UserAccount getDetailCreator() {
		return detailCreator;
	}

	public List<TourDetailController.DayView> getDetailDays() {
		return detailDays;
	}

	public List<CancelPolicy> getDetailPolicies() {
		return detailPolicies;
	}

	/**
	 * @return Chuyến chưa kết thúc của tour đang xem
	 */
	public List<TripStat> getDetailTrips() {
		return detailTrips;
	}

	/**
	 * @return Danh sách tour của người dùng hiện tại
	 */
	public List<Tour> getTourList() {
		return tourList;
	}

	/**
	 * @return Danh mục tour đang hiển thị
	 */
	public List<DmCategory> getCategoryList() {
		return categoryList;
	}

	/**
	 * @return Địa điểm đang hiển thị
	 */
	public List<DmPlace> getPlaceList() {
		return placeList;
	}

	public Integer getExpectedHotelGuestCount() {
		return expectedHotelGuestCount;
	}

	public void setExpectedHotelGuestCount(Integer expectedHotelGuestCount) {
		this.expectedHotelGuestCount = expectedHotelGuestCount;
	}

	/**
	 * @return Các ngày trong lịch trình
	 */
	public List<TourDay> getDayList() {
		return dayList;
	}

	/**
	 * @return Các điểm dừng trong lịch trình
	 */
	public List<TourStop> getStopList() {
		return stopList;
	}

	/**
	 * @return Các mốc chính sách hủy
	 */
	public List<CancelPolicy> getPolicyList() {
		return policyList;
	}

	/**
	 * @return Tour hiện được mở trong form
	 */
	public Tour getCurrent() {
		return current;
	}

	/**
	 * @return Mã tour truyền qua tham số trang
	 */
	public Integer getTourId() {
		return tourId;
	}

	/**
	 * Gán mã tour truyền qua tham số trang.
	 * @param tourId Mã tour
	 */
	public void setTourId(Integer tourId) {
		this.tourId = tourId;
	}

	/**
	 * @return true nếu dữ liệu form đã tải và được phép hiển thị
	 */
	public boolean isFormReady() {
		return formReady;
	}

	/**
	 * @return Tour được chọn để quản trị viên xử lý
	 */
	public Tour getSelectedReviewTour() {
		return selectedReviewTour;
	}

	/**
	 * @return Lý do duyệt/từ chối/đình chỉ
	 */
	public String getReviewReason() {
		return reviewReason;
	}

	/**
	 * Gán lý do duyệt/từ chối/đình chỉ do quản trị viên nhập.
	 * @param reviewReason Lý do xử lý
	 */
	public void setReviewReason(String reviewReason) {
		this.reviewReason = reviewReason;
	}

	/**
	 * @return true nếu hộp thoại xử lý tour đang mở
	 */
	public boolean isReviewDialogVisible() {
		return reviewDialogVisible;
	}
}
