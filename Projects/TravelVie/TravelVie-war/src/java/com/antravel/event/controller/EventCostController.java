//--------------------------- MAIN ---------------------------//
//  Filename	:	EventCostController.java
//  Purpose		:	Backing bean cua báo giá đối tác và dự toán chi
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	14/12/2026
//  Content		:	Nhận báo giá, so sánh, chọn, xác nhận hoặc ghi nhận đối
//				tác từ chối
//  ChangedSign	:	@event
package com.antravel.event.controller;

import com.antravel.catalog.service.PartnerService;
import com.antravel.common.BaseController;
import com.antravel.entity.DmPartner;
import com.antravel.entity.EventCost;
import com.antravel.event.service.EventCostService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Backing bean: Báo giá đối tác và dự toán chi phí. Danh sách chỉ nạp khi
 * trang cần dùng (gọi invalidate() để nạp lại ở lần hiển thị kế tiếp).
 * @author Project Team
 */
@Named
@ViewScoped
public class EventCostController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private EventCostService eventCostService;

	@EJB
	private PartnerService partnerService;

	@Inject
	private EventController eventController;

	private List<EventCost> costList = new ArrayList<EventCost>();
	private List<DmPartner> partnerList = new ArrayList<DmPartner>();
	private Map<Integer, String> partnerNameMap =
			new HashMap<Integer, String>();
	private EventCost updateCost = new EventCost();
	private EventCost rejectCost;
	private String rejectReason;
	private boolean venueLine;
	private boolean showEdit;
	private boolean showReject;
	private boolean loaded;


	// Constructors -------------------------------------------------

	public EventCostController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	/**
	 * Khi người dùng nhấn nút Thêm báo giá
	 * @author Project Team
	 */
	public void preAddQuote() {
		updateCost = new EventCost();
		updateCost.setEventId(eventController.getEventId());
		venueLine = false;
		showEdit = true;
	}

	/**
	 * Khi người dùng nhấn nút Sửa báo giá
	 * @author Project Team
	 * @param cost Dòng được chọn
	 */
	public void preEditQuote(EventCost cost) {
		// Sửa trên bản sao để bấm Hủy thì dòng trong bảng không bị đổi
		EventCost copy = new EventCost();

		copy.setCostId(cost.getCostId());
		copy.setEventId(cost.getEventId());
		copy.setPartnerId(cost.getPartnerId());
		copy.setPlaceId(cost.getPlaceId());
		copy.setItemName(cost.getItemName());
		copy.setAmount(cost.getAmount());
		copy.setNote(cost.getNote());
		updateCost = copy;
		venueLine = cost.getPlaceId() != null;
		showEdit = true;
	}

	/**
	 * Khi người dùng nhấn nút Lưu báo giá
	 * @author Project Team
	 */
	public void actionSaveQuote() {
		boolean saved = false;

		updateCost.setPlaceId(venueLine
				? eventController.getEvent().getPlaceId() : null);
		saved = runAction(() -> eventCostService.addQuote(updateCost),
				"Đã lưu báo giá.");
		if (saved) {
			showEdit = false;
		}
		afterChange();
	}

	/**
	 * Khi người dùng nhấn nút Hủy ở biểu mẫu
	 * @author Project Team
	 */
	public void actionCancelEdit() {
		showEdit = false;
	}

	/**
	 * Khi người dùng nhấn nút Xóa báo giá
	 * @author Project Team
	 * @param cost Dòng được chọn
	 */
	public void actionDeleteQuote(EventCost cost) {
		runAction(() -> eventCostService.deleteQuote(cost.getCostId()),
				"Đã xóa báo giá.");
		afterChange();
	}

	/**
	 * Chọn hoặc bỏ chọn báo giá vào dự toán
	 * @author Project Team
	 * @param cost Dòng được chọn
	 */
	public void actionChoose(EventCost cost) {
		boolean selected = !Boolean.TRUE.equals(cost.getIsSelected());

		runAction(() -> eventCostService.chooseQuote(cost.getCostId(),
				selected), null);
		afterChange();
	}

	/**
	 * Ghi nhận đối tác đã xác nhận dịch vụ
	 * @author Project Team
	 * @param cost Dòng được chọn
	 */
	public void actionConfirm(EventCost cost) {
		runAction(() -> eventCostService.confirmWithPartner(
				cost.getCostId()), "Đối tác đã xác nhận dịch vụ.");
		afterChange();
	}

	/**
	 * Khi người dùng nhấn nút Đối tác từ chối
	 * @author Project Team
	 * @param cost Dòng được chọn
	 */
	public void preReject(EventCost cost) {
		rejectCost = cost;
		rejectReason = null;
		showReject = true;
	}

	/**
	 * Ghi nhận đối tác từ chối, kế hoạch quay lại bước soạn
	 * @author Project Team
	 */
	public void actionReject() {
		boolean done = runAction(() -> eventCostService.rejectByPartner(
				rejectCost.getCostId(), rejectReason),
				"Đã ghi nhận đối tác từ chối. Hãy chọn đối tác khác và "
				+ "gửi duyệt lại.");

		if (done) {
			showReject = false;
		}
		afterChange();
	}

	/**
	 * Khi người dùng nhấn nút Hủy ở khung từ chối
	 * @author Project Team
	 */
	public void actionCancelReject() {
		showReject = false;
	}


	// Methods ---------------------------------------------------

	/**
	 * Đánh dấu cần nạp lại danh sách ở lần hiển thị kế tiếp.
	 * @author Project Team
	 */
	public void invalidate() {
		loaded = false;
	}

	/**
	 * Dòng báo giá đã bị đối tác từ chối
	 * @author Project Team
	 * @param cost Dòng cần kiểm tra
	 * @return true nếu bị từ chối
	 */
	public boolean isRejected(EventCost cost) {
		return cost.getNote() != null
				&& cost.getNote().startsWith(EventCostService.PARTNER_REJECTED);
	}

	/**
	 * Báo giá thấp nhất trong nhóm cùng hạng mục (có từ 2 báo giá trở lên)
	 * @author Project Team
	 * @param cost Dòng cần kiểm tra
	 * @return true nếu là giá thấp nhất
	 */
	public boolean isLowest(EventCost cost) {
		int sameCount = 0;
		BigDecimal min = cost.getAmount();

		for (EventCost other : getCostList()) {
			if (other.getItemName().trim()
					.equalsIgnoreCase(cost.getItemName().trim())) {
				sameCount++;
				if (other.getAmount().compareTo(min) < 0) {
					min = other.getAmount();
				}
			}
		}
		return sameCount > 1 && cost.getAmount().compareTo(min) == 0;
	}

	/**
	 * Tên đối tác theo mã
	 * @author Project Team
	 * @param partnerId Mã đối tác
	 * @return Tên đối tác, rỗng nếu không có
	 */
	public String partnerName(Integer partnerId) {
		String name = null;

		getCostList();
		name = partnerId == null ? null : partnerNameMap.get(partnerId);
		return name == null ? "" : name;
	}

	private void afterChange() {
		invalidate();
		eventController.refresh();
	}

	private void ensureLoaded() {
		if (loaded) {
			return;
		}
		loaded = true;
		if (eventController.getEventId() == null) {
			costList = new ArrayList<EventCost>();
			return;
		}
		costList = eventCostService.findCosts(eventController.getEventId());
		partnerList = new ArrayList<DmPartner>();
		for (DmPartner partner : partnerService.findAll(true)) {
			partnerNameMap.put(partner.getPartnerId(),
					partner.getPartnerName());
			if (!Boolean.TRUE.equals(partner.getIsHidden())) {
				partnerList.add(partner);
			}
		}
	}


	// Getters and Setters ----------------------------------------

	/** @return true nếu còn soạn kế hoạch: được sửa báo giá và dự toán */
	public boolean isCanPlan() {
		return eventController.isPlanning() && eventController.isOwner();
	}

	/** @return true nếu đã duyệt: ghi nhận đối tác xác nhận hoặc từ chối */
	public boolean isCanConfirm() {
		return eventController.isApproved() && eventController.isOwner();
	}

	/** @return true nếu được thêm khoản phát sinh */
	public boolean isCanAddExtra() {
		return (eventController.isPreparing() || eventController.isRunning())
				&& eventController.isOwner();
	}

	/** @return Các dòng đã chọn và được đối tác xác nhận (chi phí thực tế) */
	public List<EventCost> getActualLineList() {
		List<EventCost> lineList = new ArrayList<EventCost>();

		for (EventCost cost : getCostList()) {
			if (Boolean.TRUE.equals(cost.getIsSelected())
					&& cost.getConfirmedAt() != null) {
				lineList.add(cost);
			}
		}
		return lineList;
	}

	/** @return Các dòng đã chọn vào dự toán (để người duyệt xem) */
	public List<EventCost> getSelectedLineList() {
		List<EventCost> lineList = new ArrayList<EventCost>();

		for (EventCost cost : getCostList()) {
			if (Boolean.TRUE.equals(cost.getIsSelected())) {
				lineList.add(cost);
			}
		}
		return lineList;
	}

	public List<EventCost> getCostList() {
		ensureLoaded();
		return costList;
	}

	public List<DmPartner> getPartnerList() {
		ensureLoaded();
		return partnerList;
	}

	public EventCost getUpdateCost() {
		return updateCost;
	}

	public boolean getVenueLine() {
		return venueLine;
	}

	public void setVenueLine(boolean venueLine) {
		this.venueLine = venueLine;
	}

	public String getRejectReason() {
		return rejectReason;
	}

	public void setRejectReason(String rejectReason) {
		this.rejectReason = rejectReason;
	}

	public EventCost getRejectCost() {
		return rejectCost;
	}

	public boolean getShowEdit() {
		return showEdit;
	}

	public boolean getShowReject() {
		return showReject;
	}
}
