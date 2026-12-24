package com.antravel.booking.controller;

import com.antravel.booking.service.BookingService;
import com.antravel.booking.service.BookingView;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.document.service.DocumentService;
import com.antravel.entity.BookingDocument;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.primefaces.PrimeFaces;

@Named
@ViewScoped
public class PendingBookingController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final DateTimeFormatter DATE_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	@EJB
	private BookingService bookingService;

	@EJB
	private DocumentService documentService;

	private List<BookingView.PendingBookingRow> queue = new ArrayList<>();
	private Set<Integer> selectedBookingIds = new LinkedHashSet<>();
	private List<BookingView.BatchConfirmResult> batchResults =
			new ArrayList<>();
	private Map<Integer, Short> priorityUndo = new HashMap<>();
	private Integer rejectingBookingId;
	private String rejectReason;
	private boolean initialized;

	public void initialize() {
		if (initialized) {
			return;
		}
		initialized = true;
		if (!IConstants.ROLE_OPERATOR.equals(getCurrentRole())) {
			addError(getCurrentUserId() == null
					? "Phiên làm việc đã hết hạn. Vui lòng đăng nhập lại."
					: "Bạn không có quyền thực hiện thao tác này.");
			return;
		}
		refresh();
	}

	public void refresh() {
		try {
			queue = bookingService.findPendingQueue(getCurrentUserId());
		} catch (BusinessException e) {
			queue = new ArrayList<>();
			addError(e.getMessage());
		}
	}

	public void confirmBooking(Integer bookingId) {
		try {
			bookingService.confirmBooking(bookingId, getCurrentUserId());
			String contractCode = "";
			try {
				List<BookingDocument> documents =
						documentService.findDocuments(bookingId);
				for (BookingDocument document : documents) {
					if (IConstants.DOCUMENT_CONTRACT.equals(
							document.getDocumentType())) {
						contractCode = document.getDocumentCode();
						break;
					}
				}
			} catch (RuntimeException ignored) {
				contractCode = "";
			}
			selectedBookingIds.remove(bookingId);
			refresh();
			addInfo("Đã xác nhận đơn #" + bookingId
					+ (contractCode.isEmpty() ? "." : " và tạo hợp đồng "
							+ contractCode + "."));
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void openRejectDialog(Integer bookingId) {
		rejectingBookingId = bookingId;
		rejectReason = null;
		PrimeFaces.current().executeScript("PF('rejectDialog').show()");
	}

	public void rejectBooking() {
		if (rejectingBookingId == null) {
			return;
		}
		try {
			bookingService.rejectBooking(rejectingBookingId,
					getCurrentUserId(), rejectReason);
			Integer rejectedId = rejectingBookingId;
			rejectingBookingId = null;
			rejectReason = null;
			selectedBookingIds.remove(rejectedId);
			refresh();
			PrimeFaces.current().executeScript("PF('rejectDialog').hide()");
			addInfo("Đã từ chối đơn #" + rejectedId
					+ ". Yêu cầu hoàn tiền đã gửi cho Kế toán.");
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void changePriority(Integer bookingId, Integer priority) {
		if (priority == null) {
			addError("Mức ưu tiên phải từ 1 đến 5.");
			return;
		}
		try {
			BookingView.PendingBookingRow row = findRow(bookingId);
			Short oldPriority = row == null || row.getBooking().getPriority() == null
					? Short.valueOf((short) 3)
					: row.getBooking().getPriority();
			priorityUndo.put(bookingId, oldPriority);
			bookingService.changePriority(bookingId, priority,
					getCurrentUserId());
			refresh();
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void restorePriority(Integer bookingId) {
		Short oldPriority = priorityUndo.get(bookingId);
		if (oldPriority == null) {
			return;
		}
		try {
			bookingService.changePriority(bookingId,
					oldPriority.intValue(), getCurrentUserId());
			priorityUndo.remove(bookingId);
			refresh();
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void confirmSelected() {
		batchResults = new ArrayList<>();
		if (selectedBookingIds.isEmpty()) {
			addError("Chưa chọn đơn nào.");
			return;
		}
		try {
			batchResults = bookingService.confirmPendingBatch(
					new ArrayList<>(selectedBookingIds),
					getCurrentUserId());
			selectedBookingIds.clear();
			refresh();
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public boolean isSelected(Integer bookingId) {
		return selectedBookingIds.contains(bookingId);
	}

	public void toggleSelection(Integer bookingId) {
		if (bookingId == null) {
			return;
		}
		if (selectedBookingIds.contains(bookingId)) {
			selectedBookingIds.remove(bookingId);
		} else {
			selectedBookingIds.add(bookingId);
		}
	}

	public void useRejectSuggestion(String suggestion) {
		rejectReason = suggestion;
	}

	public boolean hasPriorityUndo(Integer bookingId) {
		return priorityUndo.containsKey(bookingId);
	}

	public boolean isOverdue(BookingView.PendingBookingRow row) {
		return row.getWaitingMinutes() > 2 * 24 * 60;
	}

	public String waitingLabel(BookingView.PendingBookingRow row) {
		long minutes = row.getWaitingMinutes();
		if (minutes < 60) {
			return minutes + " phút";
		}
		long hours = minutes / 60;
		if (hours < 48) {
			return hours + " giờ";
		}
		return (hours / 24) + " ngày";
	}

	public String getFormattedDepartureStart(
			BookingView.PendingBookingRow row) {
		return row.getDepartureStartAt() == null ? ""
				: row.getDepartureStartAt().format(DATE_FORMAT);
	}

	private BookingView.PendingBookingRow findRow(Integer bookingId) {
		for (BookingView.PendingBookingRow row : queue) {
			if (row.getBooking().getBookingId().equals(bookingId)) {
				return row;
			}
		}
		return null;
	}

	public List<BookingView.PendingBookingRow> getQueue() { return queue; }
	public Set<Integer> getSelectedBookingIds() { return selectedBookingIds; }
	public void setSelectedBookingIds(Set<Integer> value) {
		selectedBookingIds = value == null
				? new LinkedHashSet<>() : new LinkedHashSet<>(value);
	}
	public List<BookingView.BatchConfirmResult> getBatchResults() {
		return batchResults;
	}
	public Integer getRejectingBookingId() { return rejectingBookingId; }
	public String getRejectReason() { return rejectReason; }
	public void setRejectReason(String value) { rejectReason = value; }
	public long getQueueCount() {
		try {
			return bookingService.countPendingQueue(getCurrentUserId());
		} catch (RuntimeException e) {
			return queue.size();
		}
	}
}
