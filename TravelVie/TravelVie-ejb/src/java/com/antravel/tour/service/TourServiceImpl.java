//--------------------------- MAIN ---------------------------//
//  Filename	:	TourServiceImpl.java
//  Purpose		:	Cai dat TourService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.account.service.AuditService;
import com.antravel.booking.service.BookingService;
import com.antravel.catalog.service.CategoryService;
import com.antravel.catalog.service.PlaceService;
import com.antravel.common.AbstractService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.CancelPolicy;
import com.antravel.entity.Departure;
import com.antravel.entity.DmPlace;
import com.antravel.entity.Tour;
import com.antravel.entity.TourDay;
import com.antravel.entity.TourStop;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Cài đặt TourService. Người phụ trách module tour viết code trong file này.
 * @author Project Team
 */
@Stateless
public class TourServiceImpl extends AbstractService
		implements TourService {

	@EJB
	private AuditService auditService;

	@EJB
	private BookingService bookingService;

	@EJB
	private CategoryService categoryService;

	@EJB
	private PlaceService placeService;

	@EJB
	private DepartureStateWorker departureStateWorker;

	// Methods ---------------------------------------------------

	/**
	 * Chặn API cũ vì chữ ký không cung cấp danh tính người thực hiện.
	 * @param tour Thông tin tour
	 * @param dayList Danh sách ngày
	 * @param stopList Danh sách điểm dừng
	 * @param policyList Danh sách mốc hủy
	 * @return Không trả về vì không thể xác thực người thực hiện
	 */
	@Override
	@Deprecated
	public Tour saveTour(Tour tour, List<TourDay> dayList,
			List<TourStop> stopList, List<CancelPolicy> policyList) {
		throw new BusinessException(TourRules.ERROR_ACTOR_REQUIRED);
	}

	/**
	 * Tạo hoặc cập nhật tour cùng toàn bộ lịch trình và chính sách hủy.
	 * @param creatorId Mã người đang thao tác
	 * @param tour Thông tin tour
	 * @param dayList Danh sách ngày
	 * @param stopList Danh sách điểm dừng
	 * @param policyList Danh sách mốc hủy
	 * @return Tour đã lưu
	 */
	@Override
	public Tour saveTour(Integer creatorId, Tour tour,
			List<TourDay> dayList, List<TourStop> stopList,
			List<CancelPolicy> policyList) {
		UserAccount actor = requireTourCreator(creatorId);
		check(tour != null, TourRules.ERROR_TOUR_REQUIRED);
		check(dayList != null && stopList != null && policyList != null,
				TourRules.ERROR_LIST_REQUIRED);

		Tour savedTour;
		List<TourDay> oldDays = new ArrayList<TourDay>();
		List<TourStop> oldStops = new ArrayList<TourStop>();
		List<CancelPolicy> oldPolicies = new ArrayList<CancelPolicy>();
		String oldData = null;
		boolean creating = tour.getTourId() == null;

		if (creating) {
			validateTour(tour, actor.getUserId());
			validateItinerary(tour, dayList, stopList, policyList,
					new ArrayList<TourStop>());
			savedTour = new Tour();
			copyEditableFields(tour, savedTour);
			savedTour.setCreatorId(actor.getUserId());
			savedTour.setStatus(IConstants.TOUR_DRAFT);
			savedTour.setPendingAction(null);
			savedTour.setCreatedAt(LocalDateTime.now(TourRules.BUSINESS_ZONE));
			em.persist(savedTour);
			em.flush();
		} else {
			savedTour = em.find(Tour.class, tour.getTourId(),
					LockModeType.PESSIMISTIC_WRITE);
			check(savedTour != null, TourRules.ERROR_TOUR_NOT_FOUND);
			check(actor.getUserId().equals(savedTour.getCreatorId()),
					TourRules.ERROR_NOT_OWNER);
			// Khóa chuyến trước khi đếm đơn để không có đơn mới chen vào
			List<Departure> scheduled = lockOpenDepartures(
					savedTour.getTourId(), TourRules.ERROR_EDIT_RUNNING);
			checkEditable(savedTour);
			validateTour(tour, actor.getUserId());
			oldDays = findDays(savedTour.getTourId());
			oldStops = findStops(savedTour.getTourId());
			oldPolicies = findTourPolicies(savedTour.getTourId());
			// Chuyến đã mở có ngày về tính theo số ngày của tour
			check(scheduled.isEmpty()
					|| tour.getDurationDays().equals(
							savedTour.getDurationDays())
					&& tour.getTourType().equals(savedTour.getTourType()),
					TourRules.ERROR_EDIT_OPEN_DEPARTURE);
			validateItinerary(tour, dayList, stopList, policyList, oldStops);
			oldData = tourJson(savedTour, oldDays, oldStops,
					findPolicies(savedTour.getTourId()));
			copyEditableFields(tour, savedTour);
			if (!IConstants.TOUR_REJECTED.equals(savedTour.getStatus())) {
				// Tour từng mở bán phải được duyệt lại sau khi sửa
				savedTour.setStatus(IConstants.TOUR_DRAFT);
			}
		}

		replaceItinerary(savedTour.getTourId(), oldDays, oldStops,
				oldPolicies, dayList, stopList, policyList);
		em.flush();
		auditService.writeLog(actor.getUserId(), TourRules.MODULE_NAME,
				creating ? IConstants.ACTION_INSERT : IConstants.ACTION_UPDATE,
				String.valueOf(savedTour.getTourId()), oldData,
				tourJson(savedTour, dayList, stopList, policyList));
		return savedTour;
	}

	/**
	 * Gửi tour nháp hoặc bị từ chối sang trạng thái chờ duyệt.
	 * @param tourId Mã tour
	 * @param creatorId Mã người tạo tour
	 */
	@Override
	public void submitTour(Integer tourId, Integer creatorId) {
		UserAccount actor = requireTourCreator(creatorId);
		Tour tour = tourId == null ? null
				: em.find(Tour.class, tourId, LockModeType.PESSIMISTIC_WRITE);
		check(tour != null, TourRules.ERROR_TOUR_NOT_FOUND);
		check(actor.getUserId().equals(tour.getCreatorId()),
				TourRules.ERROR_NOT_OWNER);
		check(IConstants.TOUR_DRAFT.equals(tour.getStatus())
				|| IConstants.TOUR_REJECTED.equals(tour.getStatus()),
				TourRules.ERROR_TOUR_NOT_SUBMITTABLE);
		check(tour.getPendingAction() == null,
				TourRules.ERROR_PENDING_ACTION);

		List<TourDay> days = findDays(tourId);
		List<TourStop> stops = findStops(tourId);
		validateForSubmit(tour, days, stops);

		String oldData = stateJson(tour, tour.getStatus(),
				tour.getPendingAction());
		int updated = em.createQuery(
				"UPDATE Tour t SET t.status = :newStatus "
				+ "WHERE t.tourId = :tourId AND t.creatorId = :creatorId "
				+ "AND t.status = :oldStatus AND t.pendingAction IS NULL")
				.setParameter("newStatus", IConstants.TOUR_PENDING)
				.setParameter("tourId", tourId)
				.setParameter("creatorId", creatorId)
				.setParameter("oldStatus", tour.getStatus())
				.executeUpdate();
		check(updated == 1, TourRules.ERROR_STATE_CHANGED);
		tour.setStatus(IConstants.TOUR_PENDING);
		auditService.writeLog(creatorId, TourRules.MODULE_NAME,
				IConstants.ACTION_UPDATE, String.valueOf(tourId), oldData,
				stateJson(tour, tour.getStatus(), tour.getPendingAction()));
	}

	/**
	 * Quản trị viên duyệt hoặc từ chối kèm lý do.
	 * @param tourId Mã tour
	 * @param adminId Mã quản trị viên
	 * @param approved true nếu đồng ý
	 * @param reason Lý do
	 */
	@Override
	public void reviewTour(Integer tourId, Integer adminId, boolean approved,
			String reason) {
		UserAccount admin = requireAdmin(adminId);
		check(tourId != null, TourRules.ERROR_TOUR_NOT_FOUND);
		Tour tour = em.find(Tour.class, tourId,
				LockModeType.PESSIMISTIC_WRITE);
		check(tour != null, TourRules.ERROR_TOUR_NOT_FOUND);
		check(IConstants.TOUR_PENDING.equals(tour.getStatus())
				&& tour.getPendingAction() == null,
				TourRules.ERROR_REVIEW_NOT_PENDING);

		String normalizedReason = normalizeReason(reason);
		check(approved || !normalizedReason.isEmpty(),
				TourRules.ERROR_REVIEW_REASON_REQUIRED);
		validateReviewReasonLength(normalizedReason);
		String oldData = reviewJson(tour.getStatus(), tour.getReviewerId(),
				tour.getReviewNote(), tour.getReviewedAt(),
				tour.getPendingAction());
		String newStatus = approved
				? IConstants.TOUR_APPROVED : IConstants.TOUR_REJECTED;
		String newReason = normalizedReason.isEmpty()
				? null : normalizedReason;
		LocalDateTime reviewedAt = LocalDateTime.now(TourRules.BUSINESS_ZONE);

		int updated = em.createQuery(
				"UPDATE Tour t SET t.status = :newStatus, "
				+ "t.reviewerId = :reviewerId, t.reviewNote = :reviewNote, "
				+ "t.reviewedAt = :reviewedAt "
				+ "WHERE t.tourId = :tourId AND t.status = :oldStatus "
				+ "AND t.pendingAction IS NULL")
				.setParameter("newStatus", newStatus)
				.setParameter("reviewerId", admin.getUserId())
				.setParameter("reviewNote", newReason)
				.setParameter("reviewedAt", reviewedAt)
				.setParameter("tourId", tourId)
				.setParameter("oldStatus", IConstants.TOUR_PENDING)
				.executeUpdate();
		check(updated == 1, TourRules.ERROR_STATE_CHANGED);

		tour.setStatus(newStatus);
		tour.setReviewerId(admin.getUserId());
		tour.setReviewNote(newReason);
		tour.setReviewedAt(reviewedAt);
		auditService.writeLog(admin.getUserId(), TourRules.MODULE_NAME,
				IConstants.ACTION_UPDATE, String.valueOf(tourId), oldData,
				reviewJson(newStatus, admin.getUserId(), newReason,
						reviewedAt, tour.getPendingAction()));
	}

	/**
	 * Tạm dừng tour vi phạm.
	 * @param tourId Mã tour
	 * @param adminId Mã quản trị viên
	 * @param reason Lý do
	 */
	@Override
	public void suspendTour(Integer tourId, Integer adminId, String reason) {
		UserAccount admin = requireAdmin(adminId);
		check(tourId != null, TourRules.ERROR_TOUR_NOT_FOUND);
		Tour tour = em.find(Tour.class, tourId,
				LockModeType.PESSIMISTIC_WRITE);
		check(tour != null, TourRules.ERROR_TOUR_NOT_FOUND);
		check((IConstants.TOUR_APPROVED.equals(tour.getStatus())
				|| IConstants.TOUR_PAUSED.equals(tour.getStatus()))
				&& tour.getPendingAction() == null,
				TourRules.ERROR_TOUR_NOT_SUSPENDABLE);
		String normalizedReason = normalizeReason(reason);
		check(!normalizedReason.isEmpty(),
				TourRules.ERROR_SUSPEND_REASON_REQUIRED);
		validateReviewReasonLength(normalizedReason);

		String oldData = reviewJson(tour.getStatus(), tour.getReviewerId(),
				tour.getReviewNote(), tour.getReviewedAt(),
				tour.getPendingAction());
		LocalDateTime reviewedAt = LocalDateTime.now(TourRules.BUSINESS_ZONE);
		int updated = em.createQuery(
				"UPDATE Tour t SET t.status = :newStatus, "
				+ "t.reviewerId = :reviewerId, t.reviewNote = :reviewNote, "
				+ "t.reviewedAt = :reviewedAt "
				+ "WHERE t.tourId = :tourId AND t.status = :oldStatus "
				+ "AND t.pendingAction IS NULL")
				.setParameter("newStatus", IConstants.TOUR_SUSPENDED)
				.setParameter("reviewerId", admin.getUserId())
				.setParameter("reviewNote", normalizedReason)
				.setParameter("reviewedAt", reviewedAt)
				.setParameter("tourId", tourId)
				.setParameter("oldStatus", tour.getStatus())
				.executeUpdate();
		check(updated == 1, TourRules.ERROR_STATE_CHANGED);

		tour.setStatus(IConstants.TOUR_SUSPENDED);
		tour.setReviewerId(admin.getUserId());
		tour.setReviewNote(normalizedReason);
		tour.setReviewedAt(reviewedAt);
		auditService.writeLog(admin.getUserId(), TourRules.MODULE_NAME,
				IConstants.ACTION_UPDATE, String.valueOf(tourId), oldData,
				reviewJson(tour.getStatus(), admin.getUserId(),
						normalizedReason, reviewedAt,
						tour.getPendingAction()));
	}

	/**
	 * Tạm dừng hoặc xóa mềm tour của người tạo.
	 * @param tourId Mã tour
	 * @param creatorId Mã người tạo tour
	 * @param action PAUSE hoặc DELETE
	 */
	@Override
	public void requestChange(Integer tourId, Integer creatorId,
			String action) {
		UserAccount actor = requireTourCreator(creatorId);
		Tour tour = tourId == null ? null
				: em.find(Tour.class, tourId, LockModeType.PESSIMISTIC_WRITE);
		check(tour != null, TourRules.ERROR_TOUR_NOT_FOUND);
		check(actor.getUserId().equals(tour.getCreatorId()),
				TourRules.ERROR_NOT_OWNER);
		check(IConstants.TOUR_ACTION_PAUSE.equals(action)
				|| IConstants.TOUR_ACTION_DELETE.equals(action),
				TourRules.ERROR_ACTION_INVALID);
		check(tour.getPendingAction() == null,
				TourRules.ERROR_PENDING_ACTION);

		if (IConstants.TOUR_ACTION_PAUSE.equals(action)) {
			check(IConstants.TOUR_APPROVED.equals(tour.getStatus()),
					TourRules.ERROR_TOUR_NOT_PAUSABLE);
		} else {
			check(!IConstants.TOUR_DELETED.equals(tour.getStatus()),
					TourRules.ERROR_TOUR_ALREADY_DELETED);
		}

		boolean deleting = IConstants.TOUR_ACTION_DELETE.equals(action);
		List<Departure> scheduled = deleting
				? lockOpenDepartures(tourId,
						TourRules.ERROR_DELETE_RUNNING) : List.of();
		String oldStatus = tour.getStatus();
		String oldPendingAction = tour.getPendingAction();
		String oldData = stateJson(tour, oldStatus, oldPendingAction);
		boolean hasActiveBookings = bookingService
				.hasActiveBookingsForTour(tourId);
		String newStatus = hasActiveBookings ? oldStatus
				: (IConstants.TOUR_ACTION_PAUSE.equals(action)
				? IConstants.TOUR_PAUSED : IConstants.TOUR_DELETED);
		String newPendingAction = hasActiveBookings ? action : null;

		int updated = em.createQuery(
				"UPDATE Tour t SET t.status = :newStatus, "
				+ "t.pendingAction = :newPendingAction "
				+ "WHERE t.tourId = :tourId AND t.creatorId = :creatorId "
				+ "AND t.status = :oldStatus AND t.pendingAction IS NULL")
				.setParameter("newStatus", newStatus)
				.setParameter("newPendingAction", newPendingAction)
				.setParameter("tourId", tourId)
				.setParameter("creatorId", creatorId)
				.setParameter("oldStatus", oldStatus)
				.executeUpdate();
		check(updated == 1, TourRules.ERROR_STATE_CHANGED);

		tour.setStatus(newStatus);
		tour.setPendingAction(newPendingAction);
		if (deleting && !hasActiveBookings) {
			departureStateWorker.cancelWithTour(scheduled, creatorId,
					TourRules.REASON_TOUR_DELETED);
		}
		auditService.writeLog(creatorId, TourRules.MODULE_NAME,
				hasActiveBookings ? IConstants.ACTION_UPDATE
				: (IConstants.TOUR_ACTION_DELETE.equals(action)
				? IConstants.ACTION_DELETE : IConstants.ACTION_UPDATE),
				String.valueOf(tourId), oldData,
				stateJson(tour, newStatus, newPendingAction));
	}

	/**
	 * Quản trị viên duyệt hoặc từ chối yêu cầu thay đổi.
	 * @param tourId Mã tour
	 * @param adminId Mã quản trị viên
	 * @param approved true nếu đồng ý
	 */
	@Override
	public void decideChange(Integer tourId, Integer adminId,
			boolean approved) {
		UserAccount admin = requireAdmin(adminId);
		Tour tour = tourId == null ? null
				: em.find(Tour.class, tourId, LockModeType.PESSIMISTIC_WRITE);
		check(tour != null, TourRules.ERROR_TOUR_NOT_FOUND);
		String action = tour.getPendingAction();
		check(action != null
				&& !IConstants.TOUR_DELETED.equals(tour.getStatus()),
				TourRules.ERROR_NO_PENDING_ACTION);
		boolean deleting = approved
				&& IConstants.TOUR_ACTION_DELETE.equals(action);
		List<Departure> scheduled = deleting
				? lockOpenDepartures(tourId,
						TourRules.ERROR_DELETE_RUNNING) : List.of();
		// Còn đơn thì phải hủy chuyến trước để khách được hoàn tiền
		check(!deleting || !bookingService.hasActiveBookingsForTour(tourId),
				TourRules.ERROR_DELETE_HAS_BOOKING);

		String oldStatus = tour.getStatus();
		String newStatus = oldStatus;
		if (approved) {
			newStatus = IConstants.TOUR_ACTION_DELETE.equals(action)
					? IConstants.TOUR_DELETED : IConstants.TOUR_PAUSED;
		}
		String oldData = stateJson(tour, oldStatus, action);
		LocalDateTime reviewedAt = LocalDateTime.now(TourRules.BUSINESS_ZONE);
		int updated = em.createQuery(
				"UPDATE Tour t SET t.status = :newStatus, "
				+ "t.pendingAction = NULL, t.reviewerId = :reviewerId, "
				+ "t.reviewedAt = :reviewedAt "
				+ "WHERE t.tourId = :tourId AND t.status = :oldStatus "
				+ "AND t.pendingAction = :action")
				.setParameter("newStatus", newStatus)
				.setParameter("reviewerId", admin.getUserId())
				.setParameter("reviewedAt", reviewedAt)
				.setParameter("tourId", tourId)
				.setParameter("oldStatus", oldStatus)
				.setParameter("action", action)
				.executeUpdate();
		check(updated == 1, TourRules.ERROR_STATE_CHANGED);

		tour.setStatus(newStatus);
		tour.setPendingAction(null);
		tour.setReviewerId(admin.getUserId());
		tour.setReviewedAt(reviewedAt);
		if (deleting) {
			departureStateWorker.cancelWithTour(scheduled, admin.getUserId(),
					TourRules.REASON_TOUR_DELETED);
		}
		auditService.writeLog(admin.getUserId(), TourRules.MODULE_NAME,
				IConstants.TOUR_DELETED.equals(newStatus)
				? IConstants.ACTION_DELETE : IConstants.ACTION_UPDATE,
				String.valueOf(tourId), oldData,
				stateJson(tour, newStatus, null));
	}

	/**
	 * Mở bán lại tour đang tạm dừng. Nội dung không đổi nên không cần duyệt lại.
	 * @param tourId Mã tour
	 * @param creatorId Mã người tạo tour
	 */
	@Override
	public void resumeTour(Integer tourId, Integer creatorId) {
		UserAccount actor = requireTourCreator(creatorId);
		Tour tour = tourId == null ? null
				: em.find(Tour.class, tourId, LockModeType.PESSIMISTIC_WRITE);
		check(tour != null, TourRules.ERROR_TOUR_NOT_FOUND);
		check(actor.getUserId().equals(tour.getCreatorId()),
				TourRules.ERROR_NOT_OWNER);
		check(tour.getPendingAction() == null,
				TourRules.ERROR_PENDING_ACTION);
		check(IConstants.TOUR_PAUSED.equals(tour.getStatus()),
				TourRules.ERROR_TOUR_NOT_RESUMABLE);
		String oldData = stateJson(tour, tour.getStatus(), null);
		tour.setStatus(IConstants.TOUR_APPROVED);
		em.flush();
		auditService.writeLog(creatorId, TourRules.MODULE_NAME,
				IConstants.ACTION_UPDATE, String.valueOf(tourId), oldData,
				stateJson(tour, tour.getStatus(), null));
	}

	/**
	 * Tìm và lọc tour dành cho khách.
	 * @param tourType Loại tour
	 * @param categoryId Mã danh mục
	 * @param province Tỉnh thành
	 * @param maxPrice Giá tối đa
	 * @param keyword Từ khóa
	 * @return Danh sách tour phù hợp
	 */
	@Override
	public List<Tour> findTours(String tourType, Integer categoryId,
			String province, BigDecimal maxPrice, String keyword) {
		String normalizedType = tourType == null
				? "" : tourType.trim().toUpperCase(Locale.ROOT);
		check(normalizedType.isEmpty()
				|| IConstants.TOUR_TYPE_GROUP.equals(normalizedType)
				|| IConstants.TOUR_TYPE_FAMILY.equals(normalizedType),
				"Loại tour tìm kiếm không hợp lệ.");
		check(maxPrice == null || maxPrice.signum() >= 0,
				"Giá tối đa phải lớn hơn hoặc bằng 0.");
		String normalizedProvince = province == null
				? "" : province.trim().toLowerCase(Locale.ROOT);
		String normalizedKeyword = keyword == null
				? "" : keyword.trim().toLowerCase(Locale.ROOT);

		StringBuilder jpql = new StringBuilder(
				"SELECT t FROM Tour t WHERE t.status = :approved");
		if (!normalizedType.isEmpty()) {
			jpql.append(" AND t.tourType = :tourType");
		}
		if (categoryId != null) {
			jpql.append(" AND t.categoryId = :categoryId");
		}
		if (!normalizedProvince.isEmpty()) {
			jpql.append(" AND EXISTS (SELECT s.stopId FROM TourStop s, "
					+ "DmPlace p WHERE s.tourId = t.tourId "
					+ "AND p.placeId = s.placeId "
					+ "AND LOWER(p.province) = :province "
					+ "AND p.isHidden = false)");
		}
		if (maxPrice != null) {
			jpql.append(" AND t.basePrice <= :maxPrice");
		}
		if (!normalizedKeyword.isEmpty()) {
			jpql.append(" AND (LOWER(t.tourName) LIKE :keyword "
					+ "OR LOWER(COALESCE(t.description, '')) LIKE :keyword)");
		}
		jpql.append(" ORDER BY t.createdAt DESC, t.tourId DESC");

		jakarta.persistence.TypedQuery<Tour> query = em.createQuery(
				jpql.toString(), Tour.class)
				.setParameter("approved", IConstants.TOUR_APPROVED);
		if (!normalizedType.isEmpty()) {
			query.setParameter("tourType", normalizedType);
		}
		if (categoryId != null) {
			query.setParameter("categoryId", categoryId);
		}
		if (!normalizedProvince.isEmpty()) {
			query.setParameter("province", normalizedProvince);
		}
		if (maxPrice != null) {
			query.setParameter("maxPrice", maxPrice);
		}
		if (!normalizedKeyword.isEmpty()) {
			query.setParameter("keyword", "%" + normalizedKeyword + "%");
		}
		return query.getResultList();
	}

	/**
	 * Tìm danh sách tour của một người tạo, không gồm tour đã xóa.
	 * @param creatorId Mã người tạo tour
	 * @return Danh sách tour
	 */
	@Override
	public List<Tour> findToursOf(Integer creatorId) {
		requireTourCreator(creatorId);
		return em.createQuery(
				"SELECT t FROM Tour t WHERE t.creatorId = :creatorId "
				+ "AND t.status <> :deleted ORDER BY t.createdAt DESC, "
				+ "t.tourId DESC", Tour.class)
				.setParameter("creatorId", creatorId)
				.setParameter("deleted", IConstants.TOUR_DELETED)
				.getResultList();
	}

	/**
	 * Tìm mọi tour của người tạo, gồm cả tour đã xóa mềm.
	 * @param creatorId Mã người tạo tour
	 * @return Danh sách tour
	 */
	@Override
	public List<Tour> findToursForOperation(Integer creatorId) {
		requireTourCreator(creatorId);
		return em.createQuery(
				"SELECT t FROM Tour t WHERE t.creatorId = :creatorId "
				+ "ORDER BY t.createdAt DESC, t.tourId DESC", Tour.class)
				.setParameter("creatorId", creatorId)
				.getResultList();
	}

	/**
	 * Tìm toàn bộ tour cho quản trị viên tra cứu ở chế độ chỉ đọc.
	 * @param adminId Mã quản trị viên
	 * @return Danh sách tour, bao gồm cả tour đã xóa mềm
	 */
	@Override
	public List<Tour> findAllToursForAdmin(Integer adminId) {
		requireAdmin(adminId);
		return em.createQuery(
				"SELECT t FROM Tour t ORDER BY t.createdAt DESC, "
				+ "t.tourId DESC", Tour.class)
				.getResultList();
	}

	/**
	 * Tìm một tour theo mã.
	 * @param tourId Mã tour
	 * @return Tour hoặc null nếu không tồn tại
	 */
	@Override
	public Tour findTour(Integer tourId) {
		return tourId == null ? null : em.find(Tour.class, tourId);
	}

	/**
	 * Tìm tour còn được phép sửa của đúng người tạo để mở form.
	 * @param tourId Mã tour
	 * @param creatorId Mã người tạo tour
	 * @return Tour có thể sửa
	 */
	@Override
	public Tour findEditableTour(Integer tourId, Integer creatorId) {
		UserAccount actor = requireTourCreator(creatorId);
		check(tourId != null, TourRules.ERROR_NOT_EDITABLE);
		Tour tour = require(Tour.class, tourId, TourRules.ERROR_NOT_EDITABLE);
		check(actor.getUserId().equals(tour.getCreatorId()),
				TourRules.ERROR_NOT_EDITABLE);
		checkEditable(tour);
		return tour;
	}

	/**
	 * Tìm tour để xem chi tiết trước khi xử lý.
	 * @param tourId Mã tour
	 * @param actorId Mã người xem, là quản trị viên hoặc người tạo tour
	 * @return Tour ở mọi trạng thái
	 */
	@Override
	public Tour findManagedTour(Integer tourId, Integer actorId) {
		Tour tour = require(Tour.class, tourId,
				TourRules.ERROR_TOUR_NOT_FOUND);
		if (!actorIsOwner(tour, actorId)) {
			requireAdmin(actorId);
		}
		return tour;
	}

	private boolean actorIsOwner(Tour tour, Integer actorId) {
		return actorId != null && actorId.equals(tour.getCreatorId())
				&& actorId.equals(requireTourCreator(actorId).getUserId());
	}

	/**
	 * Tìm lịch trình theo ngày của tour.
	 * @param tourId Mã tour
	 * @return Danh sách ngày
	 */
	@Override
	public List<TourDay> findDays(Integer tourId) {
		check(tourId != null, TourRules.ERROR_TOUR_ID_INVALID);
		return em.createQuery(
				"SELECT d FROM TourDay d WHERE d.tourId = :tourId "
				+ "ORDER BY d.dayNumber", TourDay.class)
				.setParameter("tourId", tourId)
				.getResultList();
	}

	/**
	 * Tìm các điểm dừng của tour theo ngày và thứ tự.
	 * @param tourId Mã tour
	 * @return Danh sách điểm dừng
	 */
	@Override
	public List<TourStop> findStops(Integer tourId) {
		check(tourId != null, TourRules.ERROR_TOUR_ID_INVALID);
		return em.createQuery(
				"SELECT s FROM TourStop s WHERE s.tourId = :tourId "
				+ "ORDER BY s.dayNumber, s.stopOrder", TourStop.class)
				.setParameter("tourId", tourId)
				.getResultList();
	}

	/**
	 * Tìm chính sách riêng của tour; nếu không có thì lấy chính sách mặc định.
	 * @param tourId Mã tour, null để lấy chính sách mặc định
	 * @return Danh sách mốc hoàn tiền
	 */
	@Override
	public List<CancelPolicy> findPolicies(Integer tourId) {
		if (tourId != null) {
			List<CancelPolicy> policies = findTourPolicies(tourId);
			if (!policies.isEmpty()) {
				return policies;
			}
		}
		return findDefaultPolicies();
	}

	/**
	 * Kế toán cấu hình chính sách hoàn hủy.
	 * @param policy Chính sách hủy
	 * @return Chính sách đã lưu
	 */
	@Override
	public CancelPolicy savePolicy(CancelPolicy policy) {
		throw notImplemented();
	}

	/**
	 * Xóa một mốc chính sách hủy.
	 * @param policyId Mã chính sách
	 */
	@Override
	public void deletePolicy(Integer policyId) {
		throw notImplemented();
	}

	/**
	 * Kiểm tra tài khoản đang hoạt động và có vai trò được phép tạo tour.
	 * @param creatorId Mã người dùng
	 * @return Tài khoản hợp lệ
	 */
	private UserAccount requireTourCreator(Integer creatorId) {
		UserAccount actor = creatorId == null ? null
				: em.find(UserAccount.class, creatorId);
		check(actor != null
				&& IConstants.USER_ACTIVE.equals(actor.getStatus())
				&& IConstants.ROLE_OPERATOR.equals(actor.getRoleName()),
				TourRules.ERROR_FORBIDDEN);
		return actor;
	}

	/**
	 * Kiểm tra tài khoản quản trị viên đang hoạt động.
	 * @param adminId Mã người dùng
	 * @return Tài khoản quản trị viên hợp lệ
	 */
	private UserAccount requireAdmin(Integer adminId) {
		UserAccount actor = adminId == null ? null
				: em.find(UserAccount.class, adminId);
		check(actor != null
				&& IConstants.USER_ACTIVE.equals(actor.getStatus())
				&& IConstants.ROLE_ADMIN.equals(actor.getRoleName()),
				TourRules.ERROR_FORBIDDEN);
		return actor;
	}

	/**
	 * Kiểm tra các trường bắt buộc và danh mục của tour.
	 * @param tour Tour cần kiểm tra
	 * @param creatorId Mã người tạo, dùng để kiểm tra trùng tên
	 */
	private void validateTour(Tour tour, Integer creatorId) {
		check(tour.getTourName() != null
				&& !tour.getTourName().trim().isEmpty(),
				TourRules.ERROR_NAME_REQUIRED);
		String name = tour.getTourName().trim().replaceAll("\\s+", " ");
		check(name.length() >= TourRules.MIN_NAME_LENGTH
				&& name.length() <= TourRules.MAX_NAME_LENGTH,
				TourRules.ERROR_NAME_LENGTH);
		check(!hasDuplicateName(name, tour.getTourId(), creatorId),
				TourRules.ERROR_NAME_DUPLICATE);
		check(IConstants.TOUR_TYPE_GROUP.equals(tour.getTourType())
				|| IConstants.TOUR_TYPE_FAMILY.equals(tour.getTourType()),
				TourRules.ERROR_TYPE_INVALID);
		check(tour.getCategoryId() != null
				&& categoryService.find(tour.getCategoryId()) != null,
				TourRules.ERROR_CATEGORY_INVALID);
		check(tour.getDurationDays() != null
				&& tour.getDurationDays() >= TourRules.MIN_DURATION_DAYS
				&& tour.getDurationDays() <= TourRules.MAX_DURATION_DAYS,
				TourRules.ERROR_DURATION_INVALID);
		check(tour.getDescription() == null || tour.getDescription().length()
				<= TourRules.MAX_DESCRIPTION_LENGTH,
				TourRules.ERROR_DESCRIPTION_TOO_LONG);
		check(tour.getBasePrice() != null
				&& tour.getBasePrice().compareTo(BigDecimal.ZERO) >= 0,
				TourRules.ERROR_PRICE_INVALID);
		check(tour.getBasePrice().compareTo(TourRules.MAX_PRICE) <= 0,
				TourRules.ERROR_PRICE_TOO_HIGH);
		tour.setTourName(name);
	}

	/**
	 * Kiểm tra người tạo đã có tour khác chưa xóa trùng tên hay chưa.
	 * @param name Tên tour đã chuẩn hóa
	 * @param tourId Mã tour đang sửa, null nếu tạo mới
	 * @param creatorId Mã người tạo
	 * @return true nếu bị trùng
	 */
	private boolean hasDuplicateName(String name, Integer tourId,
			Integer creatorId) {
		return em.createQuery("SELECT COUNT(t) FROM Tour t "
				+ "WHERE t.creatorId = :creatorId "
				+ "AND t.status <> :deleted AND t.tourId <> :tourId "
				+ "AND LOWER(t.tourName) = :name", Long.class)
				.setParameter("creatorId", creatorId)
				.setParameter("deleted", IConstants.TOUR_DELETED)
				.setParameter("tourId", tourId == null ? 0 : tourId)
				.setParameter("name", name.toLowerCase(Locale.ROOT))
				.getSingleResult() > 0;
	}

	/**
	 * Tour gửi duyệt phải đủ mô tả, giá bán và điểm dừng cho từng ngày.
	 * @param tour Tour cần gửi
	 * @param days Lịch trình đã lưu
	 * @param stops Điểm dừng đã lưu
	 */
	private void validateForSubmit(Tour tour, List<TourDay> days,
			List<TourStop> stops) {
		check(tour.getDescription() != null
				&& !tour.getDescription().trim().isEmpty(),
				TourRules.ERROR_SUBMIT_DESCRIPTION);
		check(tour.getBasePrice() != null
				&& tour.getBasePrice().signum() > 0,
				TourRules.ERROR_SUBMIT_PRICE);
		Set<Integer> daysWithStop = new HashSet<Integer>();
		for (TourStop stop : stops) {
			daysWithStop.add(stop.getDayNumber());
		}
		check(!days.isEmpty() && !stops.isEmpty()
				&& tour.getDurationDays() != null
				&& days.size() == tour.getDurationDays(),
				TourRules.ERROR_INCOMPLETE_ITINERARY);
		for (TourDay day : days) {
			check(daysWithStop.contains(day.getDayNumber()),
					"Ngày " + day.getDayNumber() + " chưa có điểm dừng. "
					+ TourRules.ERROR_INCOMPLETE_ITINERARY);
		}
	}

	/**
	 * Giờ dự kiến trong một ngày phải tăng dần theo thứ tự điểm dừng.
	 * @param stopList Danh sách điểm dừng đã kiểm tra thứ tự
	 */
	private void validateStopTimes(List<TourStop> stopList) {
		List<TourStop> sorted = new ArrayList<TourStop>(stopList);
		sorted.sort(Comparator.comparing(TourStop::getDayNumber)
				.thenComparing(TourStop::getStopOrder));
		TourStop previous = null;
		for (TourStop stop : sorted) {
			if (previous != null && previous.getDayNumber()
					.equals(stop.getDayNumber())) {
				check(stop.getPlannedTime().isAfter(
						previous.getPlannedTime()),
						"Ngày " + stop.getDayNumber() + ": giờ của điểm dừng "
						+ stop.getStopOrder() + " phải sau điểm dừng "
						+ previous.getStopOrder() + ".");
			}
			previous = stop;
		}
	}

	/**
	 * Hủy càng sớm thì tỷ lệ hoàn tiền không được thấp hơn hủy muộn.
	 * @param policyList Danh sách chính sách đã kiểm tra từng mốc
	 */
	private void validatePolicyOrder(List<CancelPolicy> policyList) {
		List<CancelPolicy> sorted = new ArrayList<CancelPolicy>(policyList);
		sorted.sort(Comparator.comparing(CancelPolicy::getMinDays));
		for (int i = 1; i < sorted.size(); i++) {
			check(sorted.get(i).getRefundRate().compareTo(
					sorted.get(i - 1).getRefundRate()) >= 0,
					TourRules.ERROR_POLICY_NOT_INCREASING);
		}
	}

	/**
	 * Kiểm tra ngày, điểm dừng, địa điểm và chính sách trước khi ghi dữ liệu.
	 * @param tour Tour chứa thông tin tổng quát
	 * @param dayList Danh sách ngày
	 * @param stopList Danh sách điểm dừng
	 * @param policyList Danh sách chính sách
	 * @param existingStops Điểm dừng cũ được phép giữ nguyên tài nguyên đã ẩn
	 */
	private void validateItinerary(Tour tour, List<TourDay> dayList,
			List<TourStop> stopList, List<CancelPolicy> policyList,
			List<TourStop> existingStops) {
		Set<Integer> dayNumbers = new HashSet<Integer>();
		for (TourDay day : dayList) {
			check(day != null && day.getDayNumber() != null
					&& day.getDayNumber() >= 1
					&& day.getDayNumber() <= tour.getDurationDays(),
					TourRules.ERROR_DAY_INVALID);
			check(dayNumbers.add(day.getDayNumber()),
					TourRules.ERROR_DAY_DUPLICATE);
			String prefix = "Ngày " + day.getDayNumber() + ": ";
			check(day.getTitle() != null && !day.getTitle().trim().isEmpty(),
					prefix + "vui lòng nhập tiêu đề.");
			day.setTitle(day.getTitle().trim());
			check(day.getTitle().length() <= TourRules.MAX_DAY_TITLE_LENGTH,
					prefix + "tiêu đề không được vượt quá 150 ký tự.");
			check(day.getContent() == null || day.getContent().length()
					<= TourRules.MAX_DAY_CONTENT_LENGTH,
					prefix + "nội dung không được vượt quá 2.000 ký tự.");
		}

		Map<Integer, Set<Integer>> stopOrders =
				new HashMap<Integer, Set<Integer>>();
		Set<Integer> selectedPlaceIds = new HashSet<Integer>();
		for (TourStop stop : stopList) {
			check(stop != null && stop.getDayNumber() != null
					&& dayNumbers.contains(stop.getDayNumber()),
					TourRules.ERROR_STOP_DAY_INVALID);
			check(stop.getStopOrder() != null && stop.getStopOrder() >= 1,
					TourRules.ERROR_STOP_ORDER_INVALID);
			String prefix = "Ngày " + stop.getDayNumber() + ", điểm dừng "
					+ stop.getStopOrder() + ": ";
			check(stop.getPlaceId() != null,
					prefix + "vui lòng chọn địa điểm.");
			check(stop.getPlannedTime() != null,
					prefix + "vui lòng nhập giờ dự kiến.");
			check(stop.getActivity() == null || stop.getActivity().length()
					<= TourRules.MAX_ACTIVITY_LENGTH,
					prefix + "hoạt động không được vượt quá 255 ký tự.");
			selectedPlaceIds.add(stop.getPlaceId());
			Set<Integer> orders = stopOrders.get(stop.getDayNumber());
			if (orders == null) {
				orders = new HashSet<Integer>();
				stopOrders.put(stop.getDayNumber(), orders);
			}
			check(orders.add(stop.getStopOrder()),
					TourRules.ERROR_STOP_ORDER_DUPLICATE);
		}
		for (Set<Integer> orders : stopOrders.values()) {
			for (int expected = 1; expected <= orders.size(); expected++) {
				check(orders.contains(expected),
						TourRules.ERROR_STOP_ORDER_GAP);
			}
		}
		validateStopTimes(stopList);
		validateVisiblePlaces(selectedPlaceIds, existingStops);

		Set<Integer> policyDays = new HashSet<Integer>();
		for (CancelPolicy policy : policyList) {
			check(policy != null && policy.getMinDays() != null
					&& policy.getMinDays() >= 0
					&& policy.getMinDays() <= TourRules.MAX_POLICY_DAYS,
					TourRules.ERROR_POLICY_DAYS_INVALID);
			check(policyDays.add(policy.getMinDays()),
					TourRules.ERROR_POLICY_DAYS_DUPLICATE);
			check(policy.getRefundRate() != null
					&& policy.getRefundRate().compareTo(BigDecimal.ZERO) >= 0
					&& policy.getRefundRate().compareTo(
							TourRules.MAX_REFUND_RATE) <= 0,
					TourRules.ERROR_REFUND_RATE_INVALID);
		}
		validatePolicyOrder(policyList);
	}

	/**
	 * Xác nhận địa điểm đang hoạt động, trừ tài nguyên đã gắn với tour hiện tại.
	 * @param selectedPlaceIds Mã các địa điểm cần kiểm tra
	 * @param existingStops Điểm dừng đã lưu của tour hiện tại
	 */
	private void validateVisiblePlaces(Set<Integer> selectedPlaceIds,
			List<TourStop> existingStops) {
		if (selectedPlaceIds.isEmpty()) {
			return;
		}
		Set<Integer> visiblePlaceIds = new HashSet<Integer>();
		Set<Integer> existingPlaceIds = new HashSet<Integer>();
		if (existingStops != null) {
			for (TourStop stop : existingStops) {
				if (stop != null && stop.getPlaceId() != null) {
					existingPlaceIds.add(stop.getPlaceId());
				}
			}
		}
		for (String placeType : TourRules.PLACE_TYPES) {
			List<DmPlace> places = placeService.findByType(placeType, false);
			for (DmPlace place : places) {
				visiblePlaceIds.add(place.getPlaceId());
			}
		}
		for (Integer placeId : selectedPlaceIds) {
			check(visiblePlaceIds.contains(placeId)
					|| existingPlaceIds.contains(placeId),
					TourRules.ERROR_PLACE_INVALID);
		}
	}

	/**
	 * Sao chép các trường mà người tạo được phép chỉnh sửa.
	 * @param source Dữ liệu gửi lên
	 * @param target Tour đang lưu
	 */
	private void copyEditableFields(Tour source, Tour target) {
		target.setTourType(source.getTourType());
		target.setCategoryId(source.getCategoryId());
		target.setTourName(source.getTourName());
		target.setDescription(source.getDescription());
		target.setImageUrl(source.getImageUrl());
		target.setDurationDays(source.getDurationDays());
		target.setBasePrice(source.getBasePrice());
	}

	/**
	 * Thay lịch trình và chính sách. Điểm dừng cũ được cập nhật tại chỗ để giữ
	 * lịch sử check-in, điểm danh của các chuyến đã chạy.
	 * @param tourId Mã tour
	 * @param oldDays Danh sách ngày đang lưu
	 * @param oldStops Danh sách điểm dừng đang lưu
	 * @param oldPolicies Danh sách chính sách riêng đang lưu
	 * @param dayList Danh sách ngày mới
	 * @param stopList Danh sách điểm dừng mới
	 * @param policyList Danh sách chính sách mới
	 */
	private void replaceItinerary(Integer tourId,
			List<TourDay> oldDays, List<TourStop> oldStops,
			List<CancelPolicy> oldPolicies, List<TourDay> dayList,
			List<TourStop> stopList, List<CancelPolicy> policyList) {
		Map<Integer, TourStop> keptStops = new HashMap<Integer, TourStop>();
		Set<Integer> submittedIds = new HashSet<Integer>();
		for (TourStop stop : stopList) {
			if (stop.getStopId() != null) {
				submittedIds.add(stop.getStopId());
			}
		}
		for (TourStop oldStop : oldStops) {
			if (submittedIds.contains(oldStop.getStopId())) {
				// Dời thứ tự tạm để không vướng ràng buộc duy nhất khi đổi chỗ
				oldStop.setStopOrder(oldStop.getStopOrder()
						+ TourRules.REORDER_OFFSET);
				keptStops.put(oldStop.getStopId(), oldStop);
			} else {
				check(!hasStopHistory(oldStop.getStopId()),
						TourRules.ERROR_STOP_HAS_HISTORY);
				em.remove(oldStop);
			}
		}
		for (CancelPolicy policy : oldPolicies) {
			em.remove(policy);
		}
		em.flush();

		Map<Integer, TourDay> removedDays = new HashMap<Integer, TourDay>();
		for (TourDay oldDay : oldDays) {
			removedDays.put(oldDay.getDayNumber(), oldDay);
		}
		for (TourDay day : dayList) {
			TourDay target = removedDays.remove(day.getDayNumber());
			boolean isNew = target == null;
			if (isNew) {
				target = new TourDay();
				target.setTourId(tourId);
				target.setDayNumber(day.getDayNumber());
			}
			target.setTitle(day.getTitle());
			target.setContent(day.getContent());
			if (isNew) {
				em.persist(target);
			}
		}
		em.flush();

		for (TourStop stop : stopList) {
			TourStop target = stop.getStopId() == null ? null
					: keptStops.get(stop.getStopId());
			boolean isNew = target == null;
			if (isNew) {
				target = new TourStop();
				target.setTourId(tourId);
			}
			target.setDayNumber(stop.getDayNumber());
			target.setPlaceId(stop.getPlaceId());
			target.setStopOrder(stop.getStopOrder());
			target.setPlannedTime(stop.getPlannedTime());
			target.setActivity(stop.getActivity());
			if (isNew) {
				em.persist(target);
			}
		}
		em.flush();
		for (TourDay day : removedDays.values()) {
			em.remove(day);
		}
		for (CancelPolicy policy : policyList) {
			CancelPolicy target = new CancelPolicy();
			target.setTourId(tourId);
			target.setMinDays(policy.getMinDays());
			target.setRefundRate(policy.getRefundRate());
			em.persist(target);
		}
	}

	/**
	 * Kiểm tra điểm dừng đã có check-in hoặc điểm danh.
	 * @param stopId Mã điểm dừng
	 * @return true nếu có lịch sử
	 */
	private boolean hasStopHistory(Integer stopId) {
		Long checkins = em.createQuery("SELECT COUNT(c) FROM StopCheckin c "
				+ "WHERE c.stopId = :stopId", Long.class)
				.setParameter("stopId", stopId).getSingleResult();
		Long attendances = em.createQuery("SELECT COUNT(a) FROM Attendance a "
				+ "WHERE a.stopId = :stopId", Long.class)
				.setParameter("stopId", stopId).getSingleResult();
		return checkins + attendances > 0;
	}

	/**
	 * Khóa các chuyến chưa kết thúc trước khi sửa hoặc xóa tour, để không có
	 * đơn mới chen vào và hướng dẫn viên không bắt đầu chuyến giữa chừng.
	 * @param tourId Mã tour cần sửa hoặc xóa
	 * @param runningMessage Thông báo khi tour đang có chuyến chạy
	 * @return Các chuyến đang lên lịch
	 */
	private List<Departure> lockOpenDepartures(Integer tourId,
			String runningMessage) {
		List<Integer> departureIds = em.createQuery(
				"SELECT d.departureId FROM Departure d "
				+ "WHERE d.tourId = :tourId AND d.status IN :statuses "
				+ "ORDER BY d.departureId", Integer.class)
				.setParameter("tourId", tourId)
				.setParameter("statuses", List.of(
						IConstants.DEPARTURE_SCHEDULED,
						IConstants.DEPARTURE_RUNNING))
				.getResultList();
		List<Departure> departures = new ArrayList<>();
		for (Integer departureId : departureIds) {
			Departure departure = em.find(Departure.class, departureId,
					LockModeType.PESSIMISTIC_WRITE);
			// Trạng thái có thể đã đổi trong lúc chờ khóa.
			em.refresh(departure);
			departures.add(departure);
		}
		check(departures.stream().noneMatch(departure ->
				IConstants.DEPARTURE_RUNNING.equals(departure.getStatus())),
				runningMessage);
		return departures.stream().filter(departure ->
				IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus()))
				.toList();
	}

	/**
	 * Kiểm tra tour có được phép sửa hay không. Tour đã duyệt vẫn sửa được khi
	 * chưa có khách đăng ký, vì khách đã đặt theo lịch trình cũ.
	 * @param tour Tour cần sửa
	 */
	private void checkEditable(Tour tour) {
		check(!IConstants.TOUR_PENDING.equals(tour.getStatus())
				&& !IConstants.TOUR_DELETED.equals(tour.getStatus()),
				TourRules.ERROR_TOUR_NOT_EDITABLE);
		check(tour.getPendingAction() == null,
				TourRules.ERROR_PENDING_ACTION);
		Long running = em.createQuery("SELECT COUNT(d) FROM Departure d "
				+ "WHERE d.tourId = :tourId AND d.status = :running",
				Long.class)
				.setParameter("tourId", tour.getTourId())
				.setParameter("running", IConstants.DEPARTURE_RUNNING)
				.getSingleResult();
		check(running == 0, TourRules.ERROR_EDIT_RUNNING);
		check(!bookingService.hasActiveBookingsForTour(tour.getTourId()),
				TourRules.ERROR_EDIT_HAS_BOOKING);
	}

	/**
	 * Lấy các chính sách gắn riêng với một tour.
	 * @param tourId Mã tour
	 * @return Danh sách chính sách riêng
	 */
	private List<CancelPolicy> findTourPolicies(Integer tourId) {
		return em.createQuery(
				"SELECT p FROM CancelPolicy p WHERE p.tourId = :tourId "
				+ "ORDER BY p.minDays", CancelPolicy.class)
				.setParameter("tourId", tourId)
				.getResultList();
	}

	/**
	 * Lấy chính sách hủy mặc định chưa gắn với tour.
	 * @return Danh sách chính sách mặc định
	 */
	private List<CancelPolicy> findDefaultPolicies() {
		return em.createQuery(
				"SELECT p FROM CancelPolicy p WHERE p.tourId IS NULL "
				+ "ORDER BY p.minDays", CancelPolicy.class)
				.getResultList();
	}

	/**
	 * Tạo JSON kiểm toán chứa tour, lịch trình, điểm dừng và chính sách.
	 * @param tour Tour cần chụp dữ liệu
	 * @param days Danh sách ngày
	 * @param stops Danh sách điểm dừng
	 * @param policies Danh sách chính sách
	 * @return JSON mô tả dữ liệu
	 */
	private String tourJson(Tour tour, List<TourDay> days,
			List<TourStop> stops, List<CancelPolicy> policies) {
		StringBuilder json = new StringBuilder("{");
		json.append("\"tourId\":").append(tour.getTourId())
				.append(",\"creatorId\":").append(tour.getCreatorId())
				.append(",\"tourType\":").append(jsonString(tour.getTourType()))
				.append(",\"categoryId\":").append(tour.getCategoryId())
				.append(",\"tourName\":").append(jsonString(tour.getTourName()))
				.append(",\"description\":")
				.append(jsonString(tour.getDescription()))
				.append(",\"imageUrl\":").append(jsonString(tour.getImageUrl()))
				.append(",\"durationDays\":").append(tour.getDurationDays())
				.append(",\"basePrice\":")
				.append(tour.getBasePrice() == null ? "null"
						: tour.getBasePrice().toPlainString())
				.append(",\"status\":").append(jsonString(tour.getStatus()))
				.append(",\"pendingAction\":")
				.append(jsonString(tour.getPendingAction()))
				.append(",\"days\":[");
		for (int i = 0; i < days.size(); i++) {
			TourDay day = days.get(i);
			if (i > 0) {
				json.append(',');
			}
			json.append("{\"dayNumber\":").append(day.getDayNumber())
					.append(",\"title\":").append(jsonString(day.getTitle()))
					.append(",\"content\":")
					.append(jsonString(day.getContent())).append('}');
		}
		json.append("],\"stops\":[");
		for (int i = 0; i < stops.size(); i++) {
			TourStop stop = stops.get(i);
			if (i > 0) {
				json.append(',');
			}
			json.append("{\"dayNumber\":").append(stop.getDayNumber())
					.append(",\"placeId\":").append(stop.getPlaceId())
					.append(",\"stopOrder\":").append(stop.getStopOrder())
					.append(",\"plannedTime\":")
					.append(jsonString(stop.getPlannedTime() == null ? null
							: stop.getPlannedTime().toString()))
					.append(",\"activity\":")
					.append(jsonString(stop.getActivity())).append('}');
		}
		json.append("],\"policies\":[");
		for (int i = 0; i < policies.size(); i++) {
			CancelPolicy policy = policies.get(i);
			if (i > 0) {
				json.append(',');
			}
			json.append("{\"minDays\":").append(policy.getMinDays())
					.append(",\"refundRate\":")
					.append(policy.getRefundRate() == null ? "null"
							: policy.getRefundRate().toPlainString())
					.append('}');
		}
		return json.append("]}").toString();
	}

	/**
	 * Tạo JSON gọn cho các lần chuyển trạng thái.
	 * @param tour Tour được thay đổi
	 * @param status Trạng thái cần ghi
	 * @param pendingAction Yêu cầu đang chờ duyệt
	 * @return JSON trạng thái
	 */
	private String stateJson(Tour tour, String status,
			String pendingAction) {
		return "{\"tourId\":" + tour.getTourId()
				+ ",\"status\":" + jsonString(status)
				+ ",\"pendingAction\":" + jsonString(pendingAction) + "}";
	}

	/**
	 * Tạo JSON kiểm toán cho quyết định duyệt hoặc đình chỉ tour.
	 * @param status Trạng thái tour
	 * @param reviewerId Mã quản trị viên
	 * @param reviewNote Lý do xử lý
	 * @param reviewedAt Thời điểm xử lý
	 * @param pendingAction Yêu cầu thay đổi đang chờ
	 * @return JSON trạng thái kiểm duyệt
	 */
	private String reviewJson(String status, Integer reviewerId,
			String reviewNote, LocalDateTime reviewedAt,
			String pendingAction) {
		return "{\"status\":" + jsonString(status)
				+ ",\"reviewerId\":"
				+ (reviewerId == null ? "null" : reviewerId)
				+ ",\"reviewNote\":" + jsonString(reviewNote)
				+ ",\"reviewedAt\":"
				+ jsonString(reviewedAt == null ? null
						: reviewedAt.toString())
				+ ",\"pendingAction\":" + jsonString(pendingAction) + "}";
	}

	/**
	 * Chuẩn hóa nội dung lý do do quản trị viên nhập.
	 * @param reason Lý do đầu vào
	 * @return Lý do đã bỏ khoảng trắng đầu/cuối
	 */
	private String normalizeReason(String reason) {
		return reason == null ? "" : reason.trim();
	}

	/**
	 * Kiểm tra lý do trong giới hạn độ dài mặc định của cột String.
	 * @param reason Lý do đã chuẩn hóa
	 */
	private void validateReviewReasonLength(String reason) {
		check(reason.length() <= TourRules.MAX_REVIEW_NOTE_LENGTH,
				TourRules.ERROR_REVIEW_REASON_TOO_LONG);
	}

	/**
	 * Mã hóa chuỗi theo quy tắc JSON, bao gồm các ký tự điều khiển.
	 * @param value Chuỗi cần mã hóa
	 * @return Giá trị JSON
	 */
	private String jsonString(String value) {
		if (value == null) {
			return "null";
		}
		StringBuilder json = new StringBuilder("\"");
		for (int i = 0; i < value.length(); i++) {
			char character = value.charAt(i);
			switch (character) {
				case '"':
					json.append("\\\"");
					break;
				case '\\':
					json.append("\\\\");
					break;
				case '\b':
					json.append("\\b");
					break;
				case '\f':
					json.append("\\f");
					break;
				case '\n':
					json.append("\\n");
					break;
				case '\r':
					json.append("\\r");
					break;
				case '\t':
					json.append("\\t");
					break;
				default:
					if (character < 0x20) {
						json.append(String.format("\\u%04x",
								(int) character));
					} else {
						json.append(character);
					}
			}
		}
		return json.append('"').toString();
	}
}
