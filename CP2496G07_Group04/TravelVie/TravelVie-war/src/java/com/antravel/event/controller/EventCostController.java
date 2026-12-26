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

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Gom báo giá theo hạng mục có thanh so sánh, biểu đồ tỷ
//				trọng chi phí, tiến độ xác nhận của đối tác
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
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Backing bean: Báo giá đối tác và dự toán chi phí. Danh sách chỉ nạp khi
 * trang cần dùng (gọi invalidate() để nạp lại ở lần hiển thị kế tiếp).
 * @author Nhóm event
 */
@Named
@ViewScoped
public class EventCostController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final int SHARE_MAX = 5;

	// Private variables ---------------------------------------------

	@EJB
	private EventCostService eventCostService;

	@EJB
	private PartnerService partnerService;

	@Inject
	private EventController eventController;

	private List<EventCost> costList = new ArrayList<EventCost>();
	private List<QuoteGroup> groupList = new ArrayList<QuoteGroup>();
	private List<DmPartner> partnerList = new ArrayList<DmPartner>();
	private Map<Integer, String> partnerNameMap =
			new HashMap<Integer, String>();
	private EventCost updateCost = new EventCost();
	private EventCost rejectCost;
	private String rejectReason;
	private String rejectChannel;
	private EventCost confirmCost;
	private String confirmChannel;
	private String confirmReference;
	private Map<Integer, String> evidenceMap =
			new HashMap<Integer, String>();
	private boolean venueLine;
	private boolean showEdit;
	private boolean showReject;
	private boolean showConfirm;
	private boolean loaded;


	// Constructors -------------------------------------------------

	public EventCostController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	/**
	 * Khi người dùng nhấn nút Thêm báo giá
	 * @author Nhóm event
	 * @param itemName Hạng mục gợi ý sẵn, null nếu thêm hạng mục mới
	 */
	public void preAddQuote(String itemName) {
		updateCost = new EventCost();
		updateCost.setEventId(eventController.getEventId());
		updateCost.setItemName(itemName);
		venueLine = false;
		showEdit = true;
	}

	/**
	 * Khi người dùng nhấn nút Sửa báo giá
	 * @author Nhóm event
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
	 * @author Nhóm event
	 */
	public void actionSaveQuote() {
		boolean saved = false;

		updateCost.setPlaceId(venueLine
				? eventController.getEvent().getPlaceId() : null);
		saved = runAction(() -> eventCostService.addQuote(updateCost,
				getCurrentUserId()),
				"Đã lưu báo giá.");
		if (saved) {
			showEdit = false;
		}
		afterChange();
	}

	/**
	 * Khi người dùng nhấn nút Hủy ở biểu mẫu
	 * @author Nhóm event
	 */
	public void actionCancelEdit() {
		showEdit = false;
	}

	/**
	 * Khi người dùng nhấn nút Xóa báo giá
	 * @author Nhóm event
	 * @param cost Dòng được chọn
	 */
	public void actionDeleteQuote(EventCost cost) {
		runAction(() -> eventCostService.deleteQuote(cost.getCostId(),
				getCurrentUserId()), "Đã xóa báo giá.");
		afterChange();
	}

	/**
	 * Chọn hoặc bỏ chọn báo giá vào dự toán
	 * @author Nhóm event
	 * @param cost Dòng được chọn
	 */
	public void actionChoose(EventCost cost) {
		boolean selected = !Boolean.TRUE.equals(cost.getIsSelected());

		runAction(() -> eventCostService.chooseQuote(cost.getCostId(),
				selected, getCurrentUserId()), null);
		afterChange();
	}

	/**
	 * Khi người dùng ghi nhận phản hồi xác nhận của đối tác, mở khung nhập
	 * kênh liên hệ và bằng chứng (đối tác không có tài khoản hệ thống).
	 * @author Nhóm event
	 * @param cost Dòng được chọn
	 */
	public void preConfirm(EventCost cost) {
		confirmCost = cost;
		confirmChannel = null;
		confirmReference = null;
		showConfirm = true;
	}

	/**
	 * Ghi nhận đối tác đã xác nhận dịch vụ, kèm bằng chứng
	 * @author Nhóm event
	 */
	public void actionConfirm() {
		boolean done = runAction(() -> eventCostService.confirmWithPartner(
				confirmCost.getCostId(), getCurrentUserId(), confirmChannel,
				confirmReference), "Đã ghi nhận đối tác xác nhận dịch vụ.");

		if (done) {
			showConfirm = false;
		}
		afterChange();
	}

	/**
	 * Khi người dùng nhấn nút Hủy ở khung xác nhận
	 * @author Nhóm event
	 */
	public void actionCancelConfirm() {
		showConfirm = false;
	}

	/**
	 * Khi người dùng nhấn nút Đối tác từ chối
	 * @author Nhóm event
	 * @param cost Dòng được chọn
	 */
	public void preReject(EventCost cost) {
		rejectCost = cost;
		rejectReason = null;
		rejectChannel = null;
		showReject = true;
	}

	/**
	 * Ghi nhận đối tác từ chối, kế hoạch quay lại bước soạn
	 * @author Nhóm event
	 */
	public void actionReject() {
		boolean done = runAction(() -> eventCostService.rejectByPartner(
				rejectCost.getCostId(), getCurrentUserId(), rejectChannel,
				rejectReason),
				"Đã ghi nhận đối tác từ chối. Hãy chọn đối tác khác và "
				+ "gửi duyệt lại.");

		if (done) {
			showReject = false;
		}
		afterChange();
	}

	/**
	 * Khi người dùng nhấn nút Hủy ở khung từ chối
	 * @author Nhóm event
	 */
	public void actionCancelReject() {
		showReject = false;
	}


	// Methods ---------------------------------------------------

	/**
	 * Đánh dấu cần nạp lại danh sách ở lần hiển thị kế tiếp.
	 * @author Nhóm event
	 */
	public void invalidate() {
		loaded = false;
	}

	/**
	 * Tên đối tác theo mã
	 * @author Nhóm event
	 * @param partnerId Mã đối tác
	 * @return Tên đối tác, rỗng nếu không có
	 */
	public String partnerName(Integer partnerId) {
		String name = null;

		getCostList();
		name = partnerId == null ? null : partnerNameMap.get(partnerId);
		return name == null ? "" : name;
	}

	/**
	 * Bằng chứng xác nhận của một dòng: kênh, mã tham chiếu, người ghi, lúc
	 * @author Nhóm event
	 * @param cost Dòng báo giá
	 * @return Chữ mô tả, rỗng nếu chưa có
	 */
	public String evidence(EventCost cost) {
		String text = null;

		getCostList();
		text = cost == null ? null : evidenceMap.get(cost.getCostId());
		return text == null ? "" : text;
	}

	private boolean isRejectedLine(EventCost cost) {
		return cost.getNote() != null
				&& cost.getNote().startsWith(EventCostService.PARTNER_REJECTED);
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
			groupList = new ArrayList<QuoteGroup>();
			return;
		}
		costList = eventCostService.findCosts(eventController.getEventId());
		evidenceMap = eventCostService.findConfirmations(
				eventController.getEventId());
		partnerList = new ArrayList<DmPartner>();
		for (DmPartner partner : partnerService.findAll(true)) {
			partnerNameMap.put(partner.getPartnerId(),
					partner.getPartnerName());
			if (!Boolean.TRUE.equals(partner.getIsHidden())) {
				partnerList.add(partner);
			}
		}
		buildGroups();
	}

	/** Gom các báo giá cùng hạng mục và tính độ dài thanh so sánh */
	private void buildGroups() {
		Map<String, QuoteGroup> groupMap =
				new LinkedHashMap<String, QuoteGroup>();

		for (EventCost cost : costList) {
			String key = cost.getItemName().trim().toLowerCase(Locale.ROOT);
			QuoteGroup group = groupMap.get(key);

			if (group == null) {
				group = new QuoteGroup(cost.getItemName().trim());
				groupMap.put(key, group);
			}
			group.add(new QuoteLine(cost, partnerName(cost.getPartnerId()),
					isRejectedLine(cost)));
		}
		groupList = new ArrayList<QuoteGroup>(groupMap.values());
		for (QuoteGroup group : groupList) {
			group.layout();
		}
	}


	// Getters and Setters ----------------------------------------

	/** @return true nếu còn soạn kế hoạch: được sửa báo giá và dự toán */
	public boolean isCanPlan() {
		return eventController.isPlanning() && eventController.isOwner();
	}

	/** @return true nếu được ghi nhận đối tác xác nhận (kể cả khoản phát sinh) */
	public boolean isCanConfirm() {
		return (eventController.isApproved() || eventController.isPreparing())
				&& eventController.isOwner();
	}

	/** @return true nếu được ghi nhận đối tác từ chối (chỉ khi vừa duyệt) */
	public boolean isCanReject() {
		return eventController.isApproved() && eventController.isOwner();
	}

	/** @return true nếu được thêm khoản phát sinh */
	public boolean isCanAddExtra() {
		return eventController.isPreparing() && eventController.isOwner();
	}

	/** @return true nếu được thêm hoặc sửa báo giá */
	public boolean isCanEdit() {
		return isCanPlan() || isCanAddExtra();
	}

	/** @return true nếu được sửa hoặc xóa một báo giá đã có */
	public boolean isCanEditExistingQuote() {
		return isCanPlan();
	}

	/** @return Các hạng mục, mỗi hạng mục có các báo giá để so sánh */
	public List<QuoteGroup> getGroupList() {
		ensureLoaded();
		return groupList;
	}

	/** @return Tỷ trọng các hạng mục đã chọn trong dự toán (biểu tròn) */
	public List<ChartSlice> getShareSliceList() {
		List<ChartSlice> sliceList = new ArrayList<ChartSlice>();
		BigDecimal other = BigDecimal.ZERO;
		int index = 0;

		for (QuoteGroup group : getGroupList()) {
			QuoteLine line = group.getSelectedLine();

			if (line == null) {
				continue;
			}
			if (index < SHARE_MAX) {
				sliceList.add(new ChartSlice(group.getItemName(),
						"c" + index, line.getCost().getAmount()));
			} else {
				other = other.add(line.getCost().getAmount());
			}
			index++;
		}
		if (other.signum() > 0) {
			sliceList.add(new ChartSlice("Khác", "c" + SHARE_MAX, other));
		}
		ChartSlice.layoutDonut(sliceList);
		return sliceList;
	}

	/** @return true nếu đã có ít nhất một khoản được chọn vào dự toán */
	public boolean isHasSelected() {
		for (QuoteGroup group : getGroupList()) {
			if (group.getSelectedLine() != null) {
				return true;
			}
		}
		return false;
	}

	/** @return Tiến độ đối tác xác nhận, ví dụ "50.0%" */
	public String getConfirmWidth() {
		int selected = 0;
		int confirmed = 0;

		for (QuoteGroup group : getGroupList()) {
			if (group.getSelectedLine() != null) {
				selected++;
				if (group.getSelectedLine().getCost().getConfirmedAt()
						!= null) {
					confirmed++;
				}
			}
		}
		return String.format(Locale.ROOT, "%.1f%%", selected == 0 ? 0.0
				: confirmed * 100.0 / selected);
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

	public String getRejectChannel() {
		return rejectChannel;
	}

	public void setRejectChannel(String rejectChannel) {
		this.rejectChannel = rejectChannel;
	}

	public EventCost getConfirmCost() {
		return confirmCost;
	}

	public String getConfirmChannel() {
		return confirmChannel;
	}

	public void setConfirmChannel(String confirmChannel) {
		this.confirmChannel = confirmChannel;
	}

	public String getConfirmReference() {
		return confirmReference;
	}

	public void setConfirmReference(String confirmReference) {
		this.confirmReference = confirmReference;
	}

	public boolean isShowConfirm() {
		return showConfirm;
	}

	/** @return Các kênh liên hệ để chọn khi ghi nhận xác nhận hoặc từ chối */
	public List<String> getChannelList() {
		return EventCostService.CHANNEL_LIST;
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


	// Nested classes ---------------------------------------------

	/**
	 * Một báo giá kèm dữ liệu vẽ thanh so sánh.
	 * @author Nhóm event
	 */
	public static class QuoteLine implements Serializable {

		private static final long serialVersionUID = 1L;

		private EventCost cost;
		private String partnerName;
		private String widthText = "0%";
		private boolean rejected;
		private boolean lowest;

		/**
		 * Tạo một dòng báo giá
		 * @author Nhóm event
		 * @param cost Báo giá
		 * @param partnerName Tên đối tác
		 * @param rejected true nếu đối tác đã từ chối
		 */
		public QuoteLine(EventCost cost, String partnerName,
				boolean rejected) {
			this.cost = cost;
			this.partnerName = partnerName;
			this.rejected = rejected;
		}

		public EventCost getCost() {
			return cost;
		}

		public String getPartnerName() {
			return partnerName;
		}

		public String getWidthText() {
			return widthText;
		}

		public boolean isRejected() {
			return rejected;
		}

		public boolean isLowest() {
			return lowest;
		}

		/** @return true nếu đã chọn và đối tác đã xác nhận */
		public boolean isConfirmed() {
			return Boolean.TRUE.equals(cost.getIsSelected())
					&& cost.getConfirmedAt() != null;
		}

		/** @return true nếu đã được chọn vào dự toán */
		public boolean isSelected() {
			return Boolean.TRUE.equals(cost.getIsSelected());
		}
	}

	/**
	 * Các báo giá của cùng một hạng mục.
	 * @author Nhóm event
	 */
	public static class QuoteGroup implements Serializable {

		private static final long serialVersionUID = 1L;

		private String itemName;
		private List<QuoteLine> lineList = new ArrayList<QuoteLine>();

		/**
		 * Tạo một hạng mục
		 * @author Nhóm event
		 * @param itemName Tên hạng mục
		 */
		public QuoteGroup(String itemName) {
			this.itemName = itemName;
		}

		/**
		 * Thêm một báo giá vào hạng mục
		 * @author Nhóm event
		 * @param line Dòng báo giá
		 */
		public void add(QuoteLine line) {
			lineList.add(line);
		}

		/**
		 * Tính độ dài thanh (giá cao nhất = 100%) và đánh dấu giá thấp
		 * nhất khi hạng mục có từ 2 báo giá trở lên.
		 * @author Nhóm event
		 */
		public void layout() {
			BigDecimal max = BigDecimal.ZERO;
			BigDecimal min = null;

			for (QuoteLine line : lineList) {
				BigDecimal amount = line.cost.getAmount();

				max = amount.max(max);
				min = min == null ? amount : amount.min(min);
			}
			for (QuoteLine line : lineList) {
				BigDecimal amount = line.cost.getAmount();
				double rate = max.signum() <= 0 ? 0 : amount
						.multiply(new BigDecimal("100"))
						.divide(max, 2, RoundingMode.HALF_UP).doubleValue();

				line.widthText = String.format(Locale.ROOT, "%.1f%%",
						Math.max(rate, 3.0));
				line.lowest = lineList.size() > 1
						&& amount.compareTo(min) == 0;
			}
		}

		/** @return Báo giá đã chọn của hạng mục, null nếu chưa chọn */
		public QuoteLine getSelectedLine() {
			for (QuoteLine line : lineList) {
				if (line.isSelected()) {
					return line;
				}
			}
			return null;
		}

		/** @return NONE, WAIT hoặc DONE: chưa chọn, chờ xác nhận, xong */
		public String getState() {
			QuoteLine line = getSelectedLine();

			if (line == null) {
				return "NONE";
			}
			return line.isConfirmed() ? "DONE" : "WAIT";
		}

		public String getItemName() {
			return itemName;
		}

		public List<QuoteLine> getLineList() {
			return lineList;
		}
	}
}
