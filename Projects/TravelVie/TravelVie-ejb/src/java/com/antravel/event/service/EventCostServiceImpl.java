//--------------------------- MAIN ---------------------------//
//  Filename	:	EventCostServiceImpl.java
//  Purpose		:	Cai dat EventCostService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	14/12/2026
//  Content		:	Cài đặt báo giá, dự toán, xác nhận với đối tác
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.catalog.service.PartnerService;
import com.antravel.catalog.service.PlaceService;
import com.antravel.common.IConstants;
import com.antravel.entity.DmPartner;
import com.antravel.entity.DmPlace;
import com.antravel.entity.EventCost;
import com.antravel.entity.EventPlan;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cài đặt EventCostService: báo giá của đối tác, so sánh và chọn, dự toán,
 * xác nhận hoặc ghi nhận đối tác từ chối.
 * @author Project Team
 */
@Stateless
public class EventCostServiceImpl extends AbstractEventService
		implements EventCostService {

	private static final int MAX_ITEM_LENGTH = 200;
	private static final int MAX_NOTE_LENGTH = 500;

	@EJB
	private PartnerService partnerService;

	@EJB
	private PlaceService placeService;


	// Methods ---------------------------------------------------

	@Override
	public EventCost addQuote(EventCost cost) {
		EventPlan plan = null;
		EventCost target = null;
		String itemName = null;
		String note = null;
		boolean extra = false;

		check(cost != null, "Thiếu thông tin báo giá.");
		plan = requireEvent(cost.getEventId());
		extra = LIVE_STATUS_LIST.contains(plan.getStatus());
		check(PLANNING_STATUS_LIST.contains(plan.getStatus()) || (extra
				&& cost.getCostId() == null),
				"Chỉ sửa báo giá khi đang soạn kế hoạch; sau khi duyệt "
				+ "chỉ thêm được khoản phát sinh.");
		itemName = cost.getItemName() == null ? ""
				: cost.getItemName().trim();
		note = cost.getNote() == null ? "" : cost.getNote().trim();
		check(!itemName.isEmpty() && itemName.length() <= MAX_ITEM_LENGTH,
				"Tên hạng mục không được trống và tối đa "
				+ MAX_ITEM_LENGTH + " ký tự.");
		check(cost.getAmount() != null && cost.getAmount().signum() >= 0,
				"Số tiền phải từ 0 trở lên.");
		check(note.length() <= MAX_NOTE_LENGTH,
				"Ghi chú tối đa " + MAX_NOTE_LENGTH + " ký tự.");
		check(cost.getPartnerId() != null || cost.getPlaceId() != null,
				"Hãy chọn đối tác hoặc địa điểm báo giá.");
		checkPartnerAndPlace(cost, plan);
		if (cost.getCostId() == null) {
			target = new EventCost();
			target.setEventId(plan.getEventId());
			target.setIsSelected(extra);
			em.persist(target);
		} else {
			target = require(EventCost.class, cost.getCostId(),
					"Không tìm thấy dòng báo giá.");
			check(target.getEventId().equals(plan.getEventId()),
					"Dòng báo giá không thuộc sự kiện này.");
			// Đổi giá hoặc đối tác thì phải xác nhận lại
			target.setConfirmedAt(null);
		}
		target.setPartnerId(cost.getPartnerId());
		target.setPlaceId(cost.getPlaceId());
		target.setItemName(itemName);
		target.setAmount(cost.getAmount());
		target.setNote(note.isEmpty() ? null : note);
		return target;
	}

	@Override
	public void deleteQuote(Integer costId) {
		EventCost cost = requireCost(costId);

		checkStatus(requireEvent(cost.getEventId()), PLANNING_STATUS_LIST,
				"Chỉ xóa báo giá khi đang soạn kế hoạch.");
		em.remove(cost);
	}

	@Override
	public List<EventCost> findCosts(Integer eventId) {
		return em.createQuery("SELECT c FROM EventCost c "
				+ "WHERE c.eventId = :eventId "
				+ "ORDER BY c.itemName, c.amount, c.costId", EventCost.class)
				.setParameter("eventId", eventId).getResultList();
	}

	@Override
	public void chooseQuote(Integer costId, boolean selected) {
		EventCost cost = requireCost(costId);
		EventPlan plan = requireEvent(cost.getEventId());

		checkStatus(plan, PLANNING_STATUS_LIST,
				"Chỉ chọn báo giá khi đang soạn kế hoạch.");
		if (!selected) {
			cost.setIsSelected(false);
			cost.setConfirmedAt(null);
			return;
		}
		check(cost.getNote() == null
				|| !cost.getNote().startsWith(PARTNER_REJECTED),
				"Đối tác đã từ chối báo giá này, hãy chọn đối tác khác.");
		if (cost.getPlaceId() != null) {
			check(plan.getPlaceId() != null
					&& plan.getPlaceId().equals(cost.getPlaceId()),
					"Dòng này thuộc địa điểm khác với địa điểm đang chọn.");
		}
		// Mỗi hạng mục chỉ giữ một báo giá được chọn
		for (EventCost other : findCosts(plan.getEventId())) {
			if (!other.getCostId().equals(cost.getCostId())
					&& sameItem(other, cost)
					&& Boolean.TRUE.equals(other.getIsSelected())) {
				other.setIsSelected(false);
				other.setConfirmedAt(null);
			}
		}
		cost.setIsSelected(true);
	}

	@Override
	public BigDecimal estimateBudget(Integer eventId) {
		return sumAmount(eventId, false);
	}

	@Override
	public BigDecimal actualCost(Integer eventId) {
		return sumAmount(eventId, true);
	}

	@Override
	public void confirmWithPartner(Integer costId) {
		EventCost cost = requireCost(costId);
		EventPlan plan = requireEvent(cost.getEventId());

		checkStatus(plan, EXECUTION_STATUS_LIST,
				"Chỉ xác nhận với đối tác sau khi kế hoạch được duyệt.");
		check(Boolean.TRUE.equals(cost.getIsSelected()),
				"Dòng này chưa được chọn vào dự toán.");
		check(cost.getConfirmedAt() == null, "Dòng này đã được xác nhận.");
		if (cost.getPlaceId() != null) {
			check(countVenueConflicts(cost.getPlaceId(), plan.getStartAt(),
					plan.getEndAt(), plan.getEventId()) == 0,
					"Địa điểm không còn trống, hãy đưa kế hoạch về soạn "
					+ "lại và chọn địa điểm khác.");
		}
		cost.setConfirmedAt(LocalDateTime.now());
	}

	@Override
	public void rejectByPartner(Integer costId, String reason) {
		EventCost cost = requireCost(costId);
		EventPlan plan = requireEvent(cost.getEventId());
		String text = reason == null ? "" : reason.trim();

		checkStatus(plan, List.of(IConstants.EVENT_APPROVED),
				"Chỉ ghi nhận đối tác từ chối khi kế hoạch vừa được duyệt.");
		check(!text.isEmpty(), "Hãy ghi lý do đối tác từ chối.");
		check(PARTNER_REJECTED.length() + text.length() <= MAX_NOTE_LENGTH,
				"Lý do quá dài.");
		cost.setIsSelected(false);
		cost.setConfirmedAt(null);
		cost.setNote(PARTNER_REJECTED + text);
		reopenForRework(plan, "đối tác từ chối \"" + cost.getItemName()
				+ "\": " + text);
	}


	// Private methods -------------------------------------------

	private EventCost requireCost(Integer costId) {
		check(costId != null, "Thiếu mã dòng chi phí.");
		return require(EventCost.class, costId,
				"Không tìm thấy dòng báo giá.");
	}

	private boolean sameItem(EventCost first, EventCost second) {
		return first.getItemName().trim()
				.equalsIgnoreCase(second.getItemName().trim());
	}

	/**
	 * Tổng tiền các dòng được chọn.
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @param confirmedOnly true chỉ tính dòng đối tác đã xác nhận
	 * @return Số tiền
	 */
	private BigDecimal sumAmount(Integer eventId, boolean confirmedOnly) {
		String jpql = "SELECT COALESCE(SUM(c.amount), 0) FROM EventCost c "
				+ "WHERE c.eventId = :eventId AND c.isSelected = true"
				+ (confirmedOnly ? " AND c.confirmedAt IS NOT NULL" : "");

		return em.createQuery(jpql, BigDecimal.class)
				.setParameter("eventId", eventId).getSingleResult();
	}

	/**
	 * Đối tác và địa điểm của dòng báo giá phải còn trong danh mục; địa
	 * điểm phải là địa điểm của sự kiện.
	 * @author Project Team
	 * @param cost Dòng cần kiểm tra
	 * @param plan Sự kiện chứa dòng
	 */
	private void checkPartnerAndPlace(EventCost cost, EventPlan plan) {
		DmPartner partner = null;
		DmPlace place = null;

		if (cost.getPartnerId() != null) {
			partner = partnerService.find(cost.getPartnerId());
			check(partner != null
					&& !Boolean.TRUE.equals(partner.getIsHidden()),
					"Đối tác không còn trong danh mục.");
		}
		if (cost.getPlaceId() != null) {
			place = placeService.find(cost.getPlaceId());
			check(place != null, "Địa điểm không còn trong danh mục.");
			check(plan.getPlaceId() != null
					&& plan.getPlaceId().equals(cost.getPlaceId()),
					"Chi phí địa điểm phải thuộc địa điểm đã chọn.");
		}
	}
}
