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

import com.antravel.account.service.AccountService;
import com.antravel.catalog.service.PartnerService;
import com.antravel.catalog.service.PlaceService;
import com.antravel.common.IConstants;
import com.antravel.entity.AuditLog;
import com.antravel.entity.DmPartner;
import com.antravel.entity.DmPlace;
import com.antravel.entity.EventCost;
import com.antravel.entity.EventPlan;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
	private static final int MAX_REFERENCE_LENGTH = 200;
	private static final BigDecimal MAX_DATABASE_AMOUNT =
			new BigDecimal("9999999999999999.99");

	@EJB
	private PartnerService partnerService;

	@EJB
	private PlaceService placeService;

	@EJB
	private AccountService accountService;


	// Methods ---------------------------------------------------

	@Override
	public EventCost addQuote(EventCost cost, Integer actorId) {
		EventPlan plan = null;
		EventCost target = null;
		String itemName = null;
		String note = null;
		boolean extra = false;

		check(cost != null, "Thiếu thông tin báo giá.");
		plan = requireEventForUpdate(cost.getEventId());
		requireOperator(plan, actorId,
				"Chỉ điều hành phụ trách được sửa báo giá.");
		extra = IConstants.EVENT_PREPARING.equals(plan.getStatus());
		check(PLANNING_STATUS_LIST.contains(plan.getStatus()) || (extra
				&& cost.getCostId() == null),
				"Chỉ sửa báo giá khi đang soạn kế hoạch; sau khi duyệt "
				+ "chỉ thêm được khoản phát sinh trong giai đoạn chuẩn bị.");
		itemName = cost.getItemName() == null ? ""
				: cost.getItemName().trim();
		note = cost.getNote() == null ? "" : cost.getNote().trim();
		check(!itemName.isEmpty() && itemName.length() <= MAX_ITEM_LENGTH,
				"Tên hạng mục không được trống và tối đa "
				+ MAX_ITEM_LENGTH + " ký tự.");
		check(cost.getAmount() != null && cost.getAmount().signum() >= 0,
				"Số tiền phải từ 0 trở lên.");
		check(cost.getAmount().compareTo(MAX_DATABASE_AMOUNT) <= 0
				&& Math.max(0, cost.getAmount().stripTrailingZeros().scale())
				<= 2,
				"Số tiền không được vượt giới hạn DECIMAL(18,2) của hệ "
				+ "thống.");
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
			if (target.getConfirmedAt() != null) {
				logEvent(actorId, plan.getEventId(),
						IConstants.ACTION_UPDATE, "CONFIRM_RESET",
						"Sửa báo giá \"" + target.getItemName()
						+ "\" nên xác nhận của đối tác bị hủy", null);
			}
			target.setConfirmedAt(null);
		}
		target.setPartnerId(cost.getPartnerId());
		target.setPlaceId(cost.getPlaceId());
		target.setItemName(itemName);
		target.setAmount(cost.getAmount());
		target.setNote(note.isEmpty() ? null : note);
		if (extra && cost.getCostId() == null) {
			logEvent(actorId, plan.getEventId(), IConstants.ACTION_UPDATE,
					"EXTRA_COST", "Khoản phát sinh \"" + itemName + "\": "
					+ cost.getAmount().toPlainString() + " đ", null);
		}
		return target;
	}

	@Override
	public void deleteQuote(Integer costId, Integer actorId) {
		EventCost cost = requireCost(costId);
		EventPlan plan = requireEventForUpdate(cost.getEventId());

		requireOperator(plan, actorId,
				"Chỉ điều hành phụ trách được xóa báo giá.");
		checkStatus(plan, PLANNING_STATUS_LIST,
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
	public void chooseQuote(Integer costId, boolean selected,
			Integer actorId) {
		EventCost cost = requireCost(costId);
		EventPlan plan = requireEventForUpdate(cost.getEventId());

		requireOperator(plan, actorId,
				"Chỉ điều hành phụ trách được chọn báo giá.");
		checkStatus(plan, PLANNING_STATUS_LIST,
				"Chỉ chọn báo giá khi đang soạn kế hoạch.");
		if (!selected) {
			if (cost.getConfirmedAt() != null) {
				logEvent(actorId, plan.getEventId(),
						IConstants.ACTION_UPDATE, "CONFIRM_RESET",
						"Bỏ chọn \"" + cost.getItemName()
						+ "\" nên xác nhận của đối tác bị hủy", null);
			}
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
	public BigDecimal committedCost(Integer eventId) {
		return sumAmount(eventId, true);
	}

	@Override
	public void confirmWithPartner(Integer costId, Integer actorId,
			String channel, String reference) {
		EventCost cost = requireCost(costId);
		EventPlan plan = requireEventForUpdate(cost.getEventId());
		String ref = reference == null ? "" : reference.trim();
		Map<String, Object> extra = new LinkedHashMap<String, Object>();

		requireOperator(plan, actorId,
				"Chỉ điều hành phụ trách được ghi nhận xác nhận của đối tác.");
		checkStatus(plan, List.of(IConstants.EVENT_APPROVED,
				IConstants.EVENT_PREPARING),
				"Chỉ ghi nhận xác nhận của đối tác trước khi sự kiện bắt đầu.");
		check(Boolean.TRUE.equals(cost.getIsSelected()),
				"Dòng này chưa được chọn vào dự toán.");
		check(cost.getConfirmedAt() == null, "Dòng này đã được xác nhận.");
		// Đối tác không có tài khoản nên phải ghi lại bằng chứng xác nhận
		check(channel != null && CHANNEL_LIST.contains(channel),
				"Hãy chọn kênh đã liên hệ với đối tác.");
		check(!ref.isEmpty() && ref.length() <= MAX_REFERENCE_LENGTH,
				"Hãy ghi mã hoặc nội dung bằng chứng xác nhận (số hợp đồng, "
				+ "email ngày "
				+ "nào, người nghe điện thoại...), tối đa "
				+ MAX_REFERENCE_LENGTH + " ký tự.");
		if (cost.getPlaceId() != null) {
			lockPlace(cost.getPlaceId());
			check(countVenueConflicts(cost.getPlaceId(), plan.getStartAt(),
					plan.getEndAt(), plan.getEventId()) == 0,
					"Địa điểm không còn trống, hãy đưa kế hoạch về soạn "
					+ "lại và chọn địa điểm khác.");
		}
		cost.setConfirmedAt(LocalDateTime.now());
		extra.put("costId", cost.getCostId());
		extra.put("channel", channel);
		extra.put("reference", ref);
		extra.put("by", userName(actorId));
		logEvent(actorId, plan.getEventId(), IConstants.ACTION_UPDATE,
				"PARTNER_CONFIRM", describe(cost) + " - qua " + channel
				+ " - tham chiếu: " + ref, extra);
	}

	@Override
	public void rejectByPartner(Integer costId, Integer actorId,
			String channel, String reason) {
		EventCost cost = requireCost(costId);
		EventPlan plan = requireEventForUpdate(cost.getEventId());
		String text = reason == null ? "" : reason.trim();
		Map<String, Object> extra = new LinkedHashMap<String, Object>();

		requireOperator(plan, actorId,
				"Chỉ điều hành phụ trách được ghi nhận đối tác từ chối.");
		checkStatus(plan, List.of(IConstants.EVENT_APPROVED),
				"Chỉ ghi nhận đối tác từ chối khi kế hoạch vừa được duyệt.");
		check(channel != null && CHANNEL_LIST.contains(channel),
				"Hãy chọn kênh đối tác đã báo từ chối.");
		check(!text.isEmpty(), "Hãy ghi lý do đối tác từ chối.");
		check(PARTNER_REJECTED.length() + text.length() <= MAX_NOTE_LENGTH,
				"Lý do quá dài.");
		cost.setIsSelected(false);
		cost.setConfirmedAt(null);
		cost.setNote(PARTNER_REJECTED + text);
		reopenForRework(plan, "đối tác từ chối \"" + cost.getItemName()
				+ "\": " + text);
		extra.put("costId", cost.getCostId());
		extra.put("channel", channel);
		extra.put("by", userName(actorId));
		logEvent(actorId, plan.getEventId(), IConstants.ACTION_UPDATE,
				"PARTNER_REJECT", describe(cost) + " - qua " + channel
				+ " - lý do: " + text, extra);
	}

	@Override
	public Map<Integer, String> findConfirmations(Integer eventId) {
		Map<Integer, String> result = new HashMap<Integer, String>();
		Set<Integer> handledSet = new HashSet<Integer>();
		Set<Integer> confirmedSet = new HashSet<Integer>();
		Map<String, Object> data = null;
		String action = null;
		Integer costId = null;
		DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM HH:mm");

		for (EventCost cost : findCosts(eventId)) {
			if (Boolean.TRUE.equals(cost.getIsSelected())
					&& cost.getConfirmedAt() != null) {
				confirmedSet.add(cost.getCostId());
			}
		}
		if (confirmedSet.isEmpty()) {
			return result;
		}
		// Nhật ký mới nhất trước: lần ghi nhận gần nhất của mỗi dòng
		for (AuditLog log : auditService.findLogsByRecord(AUDIT_MODULE,
				String.valueOf(eventId))) {
			try {
				data = AiJson.asMap(AiJson.parse(log.getNewData()));
			} catch (RuntimeException e) {
				continue;
			}
			action = AiJson.text(data, "action");
			costId = (int) AiJson.number(data, "costId", 0);
			if (!confirmedSet.contains(costId) || handledSet.contains(costId)) {
				continue;
			}
			if ("PARTNER_CONFIRM".equals(action)) {
				handledSet.add(costId);
				result.put(costId, AiJson.text(data, "channel") + " - "
						+ AiJson.text(data, "reference") + " - "
						+ AiJson.text(data, "by") + " - "
						+ log.getCreatedAt().format(format));
			} else if ("PARTNER_REJECT".equals(action)) {
				handledSet.add(costId);
			}
		}
		return result;
	}


	// Private methods -------------------------------------------

	private String userName(Integer userId) {
		UserAccount user = userId == null ? null
				: accountService.findUser(userId);

		return user == null ? "Không rõ" : user.getFullName();
	}

	/** Tên hạng mục kèm tên đối tác, dùng khi ghi lịch sử */
	private String describe(EventCost cost) {
		DmPartner partner = cost.getPartnerId() == null ? null
				: partnerService.find(cost.getPartnerId());

		return cost.getItemName() + (partner == null ? ""
				: " (" + partner.getPartnerName() + ")");
	}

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
