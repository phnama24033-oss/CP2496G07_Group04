//--------------------------- MAIN ---------------------------//
//  Filename	:	ShareLinkController.java
//  Purpose		:	Backing bean cua link theo dõi chuyến cho người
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
import com.antravel.common.IConstants;
import com.antravel.common.BaseController;
import com.antravel.entity.Departure;
import com.antravel.entity.DmPlace;
import com.antravel.entity.Notification;
import com.antravel.entity.ShareLink;
import com.antravel.entity.StopCheckin;
import com.antravel.entity.Tour;
import com.antravel.entity.TourStop;
import com.antravel.entity.TripLocation;
import com.antravel.tour.service.DepartureService;
import com.antravel.tour.service.ShareLinkService;
import com.antravel.tour.service.TourService;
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

	@EJB
	private PlaceService placeService;

	private List<DepartureOption> confirmedDepartures =
			new ArrayList<DepartureOption>();
	private List<ShareLink> links = new ArrayList<ShareLink>();
	private List<PublicStopRow> publicStops =
			new ArrayList<PublicStopRow>();
	private List<FieldController.TrackPoint> publicTrackPoints =
			new ArrayList<FieldController.TrackPoint>();
	private List<Notification> publicNotices =
			new ArrayList<Notification>();
	private Integer selectedDepartureId;
	private Integer validHours = 24;
	private String recipientLabel;
	private String createdPath;
	private String secretCode;
	private Departure publicDeparture;
	private Tour publicTour;
	private boolean linksInitialized;
	private boolean publicInitialized;

	private static final DateTimeFormatter DATE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	// Constructors -------------------------------------------------

	public ShareLinkController() {
	}


	// Listeners -------------------------------------------------

	/**
	 * Tải các chuyến đã đặt và danh sách link của khách hàng.
	 */
	public void initializeLinks() {
		if (linksInitialized) {
			return;
		}
		linksInitialized = true;
		runAction(() -> {
			loadRunningDepartures();
			loadLinks();
		}, null);
	}

	/**
	 * Tải dữ liệu công khai; mã được xác thực lại ở mỗi lần làm mới.
	 */
	public void initializePublic() {
		if (publicInitialized) {
			return;
		}
		publicInitialized = true;
		refreshPublic();
	}

	/**
	 * Tạo link bảo mật cho một chuyến đã xác nhận đặt.
	 */
	public void actionCreateLink() {
		if (selectedDepartureId == null) {
			addError("Vui lòng chọn chuyến đã đặt cần chia sẻ.");
			return;
		}
		if (validHours == null) {
			addError("Vui lòng chọn thời hạn của link.");
			return;
		}
		final ShareLink[] created = new ShareLink[1];
		if (runAction(() -> created[0] = shareLinkService.createLink(
				getCurrentUserId(), selectedDepartureId, recipientLabel,
				validHours), null)) {
			createdPath = FacesContext.getCurrentInstance()
					.getExternalContext().getRequestContextPath()
					+ "/TR_TheoDoiCongKhai.xhtml?code="
					+ created[0].getSecretCode();
			addInfo("Đã tạo link theo dõi. Hãy sao chép và gửi cho người nhận.");
			recipientLabel = null;
			runAction(this::loadLinks, null);
		}
	}

	/**
	 * Thu hồi link do khách hàng hiện tại tạo.
	 * @param link Link cần thu hồi
	 */
	public void actionRevoke(ShareLink link) {
		if (link == null || link.getLinkId() == null) {
			addError("Không tìm thấy link cần thu hồi.");
			return;
		}
		if (runAction(() -> shareLinkService.revokeLink(
				getCurrentUserId(), link.getLinkId()),
				"Đã thu hồi link theo dõi.")) {
			runAction(this::loadLinks, null);
		}
	}

	/**
	 * Làm mới dữ liệu công khai và kiểm tra lại hạn dùng, thu hồi, trạng thái.
	 */
	public void refreshPublic() {
		clearPublicData();
		if (!runAction(this::loadPublicData, null)) {
			clearPublicData();
		}
	}

	// Methods ---------------------------------------------------

	/**
	 * Tải các chuyến sắp khởi hành hoặc đang chạy khách hàng có thể chia sẻ.
	 */
	private void loadRunningDepartures() {
		confirmedDepartures = new ArrayList<DepartureOption>();
		selectedDepartureId = null;
		for (Departure departure
				: departureService.findConfirmedDepartures(
						getCurrentUserId())) {
			Tour tour = tourService.findTour(departure.getTourId());
			confirmedDepartures.add(new DepartureOption(departure,
					tour == null ? "Tour #" + departure.getTourId()
							: tour.getTourName()));
		}
		if (!confirmedDepartures.isEmpty()) {
			selectedDepartureId = confirmedDepartures.get(0).getDepartureId();
		}
	}

	/**
	 * Tải riêng các link do khách hàng hiện tại tạo.
	 */
	private void loadLinks() {
		links = shareLinkService.findLinks(getCurrentUserId());
	}

	/**
	 * Tải hành trình, điểm dừng, thông báo và GPS bằng mã bảo mật hiện tại.
	 */
	private void loadPublicData() {
		publicDeparture = shareLinkService.findByCode(secretCode);
		publicTour = tourService.findTour(publicDeparture.getTourId());
		Map<Integer, StopCheckin> checkins = new HashMap<Integer, StopCheckin>();
		for (StopCheckin checkin
				: shareLinkService.findCheckinsByCode(secretCode)) {
			checkins.put(checkin.getStopId(), checkin);
		}
		publicStops = new ArrayList<PublicStopRow>();
		for (TourStop stop : tourService.findStops(publicDeparture.getTourId())) {
			DmPlace place = placeService.find(stop.getPlaceId());
			publicStops.add(new PublicStopRow(stop,
					place == null ? "Địa điểm #" + stop.getPlaceId()
							: place.getPlaceName(),
					checkins.get(stop.getStopId())));
		}
		publicTrackPoints = FieldController.buildTrackPoints(
				shareLinkService.findTrackByCode(secretCode));
		publicNotices = shareLinkService.findNotificationsByCode(secretCode);
	}

	/**
	 * Xóa dữ liệu cũ để link hết hạn hoặc bị thu hồi không tiếp tục hiển thị.
	 */
	private void clearPublicData() {
		publicDeparture = null;
		publicTour = null;
		publicStops = new ArrayList<PublicStopRow>();
		publicTrackPoints = new ArrayList<FieldController.TrackPoint>();
		publicNotices = new ArrayList<Notification>();
	}

	/**
	 * Hiển thị trạng thái của link cho chủ sở hữu.
	 * @param link Link cần kiểm tra
	 * @return Trạng thái tiếng Việt
	 */
	public String linkStatus(ShareLink link) {
		if (link == null) {
			return "";
		}
		if (link.getRevokedAt() != null) {
			return "Đã thu hồi";
		}
		if (link.getExpiresAt() == null
				|| !link.getExpiresAt().isAfter(
						LocalDateTime.now(BUSINESS_ZONE))) {
			return "Đã hết hạn";
		}
		Departure departure = departureService.findDeparture(
				link.getDepartureId());
		if (!IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus())
				&& !IConstants.DEPARTURE_RUNNING.equals(
						departure.getStatus())) {
			return "Chuyến đã kết thúc";
		}
		return "Đang hiệu lực";
	}

	/**
	 * Kiểm tra link còn hiệu lực để cho phép thu hồi.
	 * @param link Link cần kiểm tra
	 * @return true khi link chưa bị thu hồi và chưa hết hạn
	 */
	public boolean canRevoke(ShareLink link) {
		return link != null && link.getRevokedAt() == null
				&& link.getExpiresAt() != null
				&& link.getExpiresAt().isAfter(
						LocalDateTime.now(BUSINESS_ZONE))
				&& linkDepartureIsActive(link);
	}

	/**
	 * Kiểm tra chuyến của link chưa kết thúc hoặc bị hủy.
	 * @param link Link cần kiểm tra
	 * @return true khi chuyến còn hiệu lực
	 */
	private boolean linkDepartureIsActive(ShareLink link) {
		Departure departure = departureService.findDeparture(
				link.getDepartureId());
		return IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus())
				|| IConstants.DEPARTURE_RUNNING.equals(
						departure.getStatus());
	}

	/**
	 * Định dạng ngày giờ.
	 * @param value Thời điểm
	 * @return Chuỗi ngày giờ
	 */
	public String formatDateTime(LocalDateTime value) {
		return value == null ? "" : value.format(DATE_TIME_FORMAT);
	}

	/**
	 * Tính phần trăm tiến độ công khai.
	 * @return Phần trăm điểm dừng đã check-in
	 */
	public int getPublicProgressPercent() {
		if (publicStops.isEmpty()) {
			return 0;
		}
		long checked = publicStops.stream()
				.filter(row -> row.getCheckin() != null).count();
		return (int) Math.min(100, checked * 100 / publicStops.size());
	}

	/**
	 * @return Link thuộc khách hàng hiện tại
	 */
	public List<ShareLink> getLinks() {
		return links;
	}

	/**
	 * @return Các chuyến đã xác nhận đặt có thể chọn
	 */
	public List<DepartureOption> getConfirmedDepartures() {
		return confirmedDepartures;
	}

	/**
	 * @return Số giờ hiệu lực được chọn
	 */
	public Integer getValidHours() {
		return validHours;
	}

	/**
	 * Chọn thời hạn link.
	 * @param validHours Số giờ, tối đa 720
	 */
	public void setValidHours(Integer validHours) {
		this.validHours = validHours;
	}

	/**
	 * @return Nhãn người nhận
	 */
	public String getRecipientLabel() {
		return recipientLabel;
	}

	/**
	 * Nhập nhãn người nhận link.
	 * @param recipientLabel Nhãn người nhận
	 */
	public void setRecipientLabel(String recipientLabel) {
		this.recipientLabel = recipientLabel;
	}

	/**
	 * @return Mã chuyến được chọn
	 */
	public Integer getSelectedDepartureId() {
		return selectedDepartureId;
	}

	/**
	 * Chọn chuyến cần chia sẻ.
	 * @param selectedDepartureId Mã chuyến
	 */
	public void setSelectedDepartureId(Integer selectedDepartureId) {
		this.selectedDepartureId = selectedDepartureId;
	}

	/**
	 * @return Đường dẫn tương đối của link vừa tạo
	 */
	public String getCreatedPath() {
		return createdPath;
	}

	/**
	 * Gán mã bảo mật từ tham số URL công khai.
	 * @param secretCode Mã bảo mật
	 */
	public void setSecretCode(String secretCode) {
		this.secretCode = secretCode;
	}

	/**
	 * @return Mã bảo mật trên URL
	 */
	public String getSecretCode() {
		return secretCode;
	}

	/**
	 * @return Chuyến công khai đang xem
	 */
	public Departure getPublicDeparture() {
		return publicDeparture;
	}

	/**
	 * @return Tour công khai đang xem
	 */
	public Tour getPublicTour() {
		return publicTour;
	}

	/**
	 * @return Điểm dừng và check-in công khai
	 */
	public List<PublicStopRow> getPublicStops() {
		return publicStops;
	}

	/**
	 * @return Đường GPS công khai
	 */
	public List<FieldController.TrackPoint> getPublicTrackPoints() {
		return publicTrackPoints;
	}

	/**
	 * @return Chuỗi tọa độ đường GPS SVG
	 */
	public String getPublicPolyline() {
		return FieldController.polylinePoints(publicTrackPoints);
	}

	/**
	 * @return Thông báo của chuyến
	 */
	public List<Notification> getPublicNotices() {
		return publicNotices;
	}

	/**
	 * @return true nếu link công khai đã được xác thực
	 */
	public boolean isPublicAvailable() {
		return publicDeparture != null;
	}

	/**
	 * @return Các thời hạn link có thể chọn
	 */
	public List<Integer> getAvailableHours() {
		return List.of(1, 6, 12, 24, 72, 168, 720);
	}

	/**
	 * Chuyến đã xác nhận đặt dùng trong danh sách chọn.
	 */
	public static final class DepartureOption implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Integer departureId;
		private final String label;

		/**
		 * Tạo lựa chọn chuyến.
		 * @param departure Chuyến
		 * @param tourName Tên tour
		 */
		public DepartureOption(Departure departure, String tourName) {
			departureId = departure.getDepartureId();
			label = tourName + " - "
					+ (departure.getStartAt() == null ? ""
					: departure.getStartAt().format(DATE_TIME_FORMAT));
		}

		/**
		 * @return Mã chuyến
		 */
		public Integer getDepartureId() {
			return departureId;
		}

		/**
		 * @return Nhãn chuyến
		 */
		public String getLabel() {
			return label;
		}
	}

	/**
	 * Điểm dừng hiển thị trong trang theo dõi công khai.
	 */
	public static final class PublicStopRow implements Serializable {

		private static final long serialVersionUID = 1L;
		private final TourStop stop;
		private final String placeName;
		private final StopCheckin checkin;

		/**
		 * Tạo dòng điểm dừng.
		 * @param stop Điểm dừng
		 * @param placeName Tên địa điểm
		 * @param checkin Trạng thái check-in
		 */
		public PublicStopRow(TourStop stop, String placeName,
				StopCheckin checkin) {
			this.stop = stop;
			this.placeName = placeName;
			this.checkin = checkin;
		}

		/**
		 * @return Điểm dừng
		 */
		public TourStop getStop() {
			return stop;
		}

		/**
		 * @return Tên địa điểm
		 */
		public String getPlaceName() {
			return placeName;
		}

		/**
		 * @return Check-in hoặc null
		 */
		public StopCheckin getCheckin() {
			return checkin;
		}
	}


	// Getters and Setters ----------------------------------------

}
