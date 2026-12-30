//--------------------------- MAIN ---------------------------//
//  Filename	:	ShareLinkController.java
//  Purpose		:	Backing bean của link theo dõi chuyến cho người thân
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

import com.antravel.catalog.service.PlaceService;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.entity.Departure;
import com.antravel.entity.DmPlace;
import com.antravel.entity.Notification;
import com.antravel.entity.ShareLink;
import com.antravel.entity.Tour;
import com.antravel.entity.TourStop;
import com.antravel.tour.controller.FieldController.DepartureOption;
import com.antravel.tour.service.DepartureService;
import com.antravel.tour.service.ShareLinkService;
import com.antravel.tour.service.TourService;
import com.antravel.tour.service.TripItinerary;
import com.antravel.tour.service.TripStop;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Backing bean: Link theo dõi chuyến cho người thân.
 * @author Project Team
 */
@Named
@ViewScoped
public class ShareLinkController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private ShareLinkService shareLinkService;

	@EJB
	private DepartureService departureService;

	@EJB
	private TourService tourService;

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Link theo dõi chuyến hiển thị các điểm dừng từ danh mục DmPlace.
	@EJB
	private PlaceService placeService;

	private static final String PUBLIC_PAGE = "/TR_TheoDoiCongKhai.xhtml";
	private static final List<Integer> AVAILABLE_HOURS =
			List.of(1, 6, 12, 24, 72, 168, 720);
	private static final DateTimeFormatter DATE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	// Trang quản lý link của khách
	private List<DepartureOption> confirmedDepartures =
			new ArrayList<DepartureOption>();
	private List<ShareLink> links = new ArrayList<ShareLink>();
	private Integer selectedDepartureId;
	private String recipientLabel;
	private Integer validHours = 24;
	private Integer createdLinkId;
	private String createdPath;

	// Trang công khai mở bằng mã
	private String secretCode;
	private Departure publicDeparture;
	private Tour publicTour;
	private TripItinerary publicItinerary;
	private List<Notification> publicNotices = new ArrayList<Notification>();
	private String publicMapJson;
	private String publicLatestLocation;


	// Constructors -------------------------------------------------

	public ShareLinkController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	/**
	 * Tải các chuyến có thể chia sẻ và link khách đã tạo.
	 */
	public void initializeLinks() {
		runAction(() -> {
			loadConfirmedDepartures();
			loadLinks();
		}, null);
	}

	/**
	 * Tạo link mới, đường dẫn chỉ hiện một lần sau khi tạo.
	 */
	public void actionCreateLink() {
		createdLinkId = null;
		createdPath = null;
		if (validHours == null) {
			addError("Vui lòng chọn thời hạn link.");
			return;
		}
		if (runAction(() -> {
			ShareLink link = shareLinkService.createLink(getCurrentUserId(),
					selectedDepartureId, recipientLabel, validHours);
			createdLinkId = link.getLinkId();
			createdPath = FacesContext.getCurrentInstance()
					.getExternalContext().getRequestContextPath()
					+ PUBLIC_PAGE + "?code=" + link.getSecretCode();
		}, "Đã tạo link theo dõi.")) {
			recipientLabel = null;
			runAction(this::loadLinks, null);
		}
	}

	/**
	 * Thu hồi link, người đang xem bị ngắt ngay.
	 * @param link Link cần thu hồi
	 */
	public void actionRevoke(ShareLink link) {
		if (link == null) {
			addError("Không tìm thấy link cần thu hồi.");
			return;
		}
		if (runAction(() -> shareLinkService.revokeLink(getCurrentUserId(),
				link.getLinkId()), "Đã thu hồi link theo dõi.")
				&& Objects.equals(link.getLinkId(), createdLinkId)) {
			createdLinkId = null;
			createdPath = null;
		}
		runAction(this::loadLinks, null);
	}

	/**
	 * Mở trang công khai bằng mã trên đường dẫn.
	 */
	public void initializePublic() {
		loadPublicTrip();
	}

	/**
	 * Làm mới trang công khai, mã được kiểm tra lại từ đầu.
	 */
	public void refreshPublic() {
		loadPublicTrip();
	}

	// Methods ---------------------------------------------------

	/**
	 * Tải các chuyến khách có đơn đã xác nhận, chưa kết thúc.
	 */
	private void loadConfirmedDepartures() {
		confirmedDepartures = new ArrayList<DepartureOption>();
		for (Departure departure : departureService.findConfirmedDepartures(
				getCurrentUserId())) {
			Tour tour = tourService.findTour(departure.getTourId());
			confirmedDepartures.add(new DepartureOption(departure,
					tour == null ? "Tour #" + departure.getTourId()
							: tour.getTourName()));
		}
		if (selectedDepartureId == null && !confirmedDepartures.isEmpty()) {
			selectedDepartureId = confirmedDepartures.get(0).getDepartureId();
		}
	}

	private void loadLinks() {
		links = shareLinkService.findLinks(getCurrentUserId());
	}

	/**
	 * Tải hành trình theo mã. Mỗi hàm ...ByCode của service đều kiểm tra lại
	 * mã; mã sai, hết hạn hoặc bị thu hồi thì xóa sạch dữ liệu đang giữ.
	 */
	private void loadPublicTrip() {
		clearPublicTrip();
		try {
			Departure departure = shareLinkService.findByCode(secretCode);
			List<TourStop> stops = tourService.findStops(
					departure.getTourId());
			Map<Integer, DmPlace> places = new HashMap<Integer, DmPlace>();
			for (TourStop stop : stops) {
				places.computeIfAbsent(stop.getPlaceId(),
						placeService::find);
			}
			publicItinerary = new TripItinerary(departure, stops, places,
					shareLinkService.findCheckinsByCode(secretCode));
			TourMapData map = new TourMapData();
			for (TripStop stop : publicItinerary.getStops()) {
				map.addStop(stop.getStop(), stop.getPlace(),
						stop.getCheckin());
			}
			var track = shareLinkService.findTrackByCode(secretCode);
			publicMapJson = map.toJson(track);
			publicLatestLocation = TourMapData.latestLabel(track);
			publicNotices = shareLinkService.findNotificationsByCode(
					secretCode);
			publicTour = tourService.findTour(departure.getTourId());
			publicDeparture = departure;
		} catch (BusinessException e) {
			// Trang tự hiện khối "Link không còn hiệu lực"
			clearPublicTrip();
		}
	}

	private void clearPublicTrip() {
		publicDeparture = null;
		publicTour = null;
		publicItinerary = null;
		publicNotices = new ArrayList<Notification>();
		publicMapJson = null;
		publicLatestLocation = null;
	}

	/**
	 * Trạng thái hiển thị của link. Chuyến đã kết thúc, bị hủy hoặc đơn
	 * không còn xác nhận thì link không mở được nữa nên coi như hết hạn.
	 * @param link Link cần xem
	 * @return Nhãn trạng thái
	 */
	public String linkStatus(ShareLink link) {
		if (link.getRevokedAt() != null) {
			return text("share.status.revoked");
		}
		return text(canRevoke(link)
				? "share.status.active" : "share.status.expired");
	}

	/**
	 * @param link Link cần kiểm tra
	 * @return true khi link còn hiệu lực
	 */
	public boolean canRevoke(ShareLink link) {
		return link.getRevokedAt() == null && link.getExpiresAt() != null
				&& link.getExpiresAt().isAfter(
						LocalDateTime.now(BUSINESS_ZONE))
				&& confirmedDepartures.stream().anyMatch(option ->
						Objects.equals(option.getDepartureId(),
								link.getDepartureId()));
	}

	/**
	 * Định dạng thời điểm.
	 * @param value Thời điểm
	 * @return Chuỗi dd/MM/yyyy HH:mm
	 */
	public String formatDateTime(LocalDateTime value) {
		return value == null ? "" : value.format(DATE_TIME_FORMAT);
	}

	private String text(String key) {
		FacesContext context = FacesContext.getCurrentInstance();
		return context.getApplication().getResourceBundle(context, "msg")
				.getString(key);
	}

	// Getters and Setters ----------------------------------------

	public List<DepartureOption> getConfirmedDepartures() {
		return confirmedDepartures;
	}

	public List<ShareLink> getLinks() {
		return links;
	}

	public List<Integer> getAvailableHours() {
		return AVAILABLE_HOURS;
	}

	public Integer getSelectedDepartureId() {
		return selectedDepartureId;
	}

	public void setSelectedDepartureId(Integer selectedDepartureId) {
		this.selectedDepartureId = selectedDepartureId;
	}

	public String getRecipientLabel() {
		return recipientLabel;
	}

	public void setRecipientLabel(String recipientLabel) {
		this.recipientLabel = recipientLabel;
	}

	public Integer getValidHours() {
		return validHours;
	}

	public void setValidHours(Integer validHours) {
		this.validHours = validHours;
	}

	public String getCreatedPath() {
		return createdPath;
	}

	public String getSecretCode() {
		return secretCode;
	}

	public void setSecretCode(String secretCode) {
		this.secretCode = secretCode;
	}

	/**
	 * @return true khi mã còn hiệu lực ở lần tải gần nhất
	 */
	public boolean isPublicAvailable() {
		return publicDeparture != null;
	}

	public Departure getPublicDeparture() {
		return publicDeparture;
	}

	public Tour getPublicTour() {
		return publicTour;
	}

	/**
	 * @return Hành trình theo thứ tự điểm dừng
	 */
	public TripItinerary getPublicItinerary() {
		return publicItinerary;
	}

	public List<Notification> getPublicNotices() {
		return publicNotices;
	}

	public String getPublicMapJson() {
		return publicMapJson;
	}

	public String getPublicLatestLocation() {
		return publicLatestLocation;
	}

}
