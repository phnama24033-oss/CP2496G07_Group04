//--------------------------- MAIN ---------------------------//
//  Filename	:	DocumentController.java
//  Purpose		:	Backing bean cua hợp đồng, hóa đơn điện tử, gửi
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.document.controller;

// [BỔ SUNG CỦA LOAN - HỢP ĐỒNG VÀ BIỂU MẪU]
// Xuất hợp đồng snapshot ra file Word-compatible HTML; hỗ trợ
// xuất từ tài khoản khách và trang quản lý hợp đồng.

import com.antravel.common.BaseController;
import com.antravel.document.service.DocumentService;
import com.antravel.document.service.DocumentView;
import com.antravel.common.IConstants;
import com.antravel.entity.BookingDocument;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;

/**
 * Backing bean: Hợp đồng, hóa đơn điện tử, gửi email.
 * @author Project Team
 */
@Named
@ViewScoped
public class DocumentController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private DocumentService documentService;

	private Integer documentId;
	private String statusFilter;
	private String searchText;
	private LazyDataModel<DocumentView.CustomerContractRow> contractModel;
	private DocumentView.CustomerContractDetail selectedContract;
	private long totalCount;
	private boolean initialized;
	private LazyDataModel<DocumentView.ManagementContractRow> managementModel;
	private DocumentView.ManagementContractDetail selectedManagementDetail;
	private LocalDate fromDate;
	private LocalDate toDate;
	private Map<String, Long> statusCounts = Map.of();
	private String cancelReason;
	private Integer cancellingDocumentId;
	private Integer markingDocumentId;
	private java.util.Set<Integer> selectedDocumentIds =
			new java.util.LinkedHashSet<>();
	private java.util.List<DocumentView.InvoiceRow> invoices =
			new java.util.ArrayList<>();
	private String invoiceStatusFilter;
	private LocalDate invoiceFromDate;
	private LocalDate invoiceToDate;
	private String invoiceSearchText;
	private Integer cancellingInvoiceId;
	private String invoiceCancelReason;
	private BookingDocument selectedInvoice;


	// Constructors -------------------------------------------------

	public DocumentController() {
	}


	// Listeners -------------------------------------------------


	public void initialize() {
		if (IConstants.ROLE_ACCOUNTANT.equals(getCurrentRole())
				|| IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			initializeManagement();
			return;
		}
		if (!IConstants.ROLE_CUSTOMER.equals(getCurrentRole())) {
			addError(getCurrentUserId() == null
					? "Phiên làm việc đã hết hạn. Vui lòng đăng nhập lại."
					: "Bạn không có quyền thực hiện thao tác này.");
			return;
		}
		if (!initialized) {
			initialized = true;
			contractModel = createLazyModel();
			refreshCount();
		}
		if (documentId == null) {
			documentId = readIntegerParameter("documentId");
		}
		if (documentId != null) {
			openContract(documentId);
		}
	}

	private void initializeManagement() {
		if (!initialized) {
			initialized = true;
			managementModel = createManagementLazyModel();
			refreshManagement();
		}
	}

	public void applyManagementFilter() {
		selectedManagementDetail = null;
		refreshManagement();
	}

	private void refreshManagement() {
		try {
			invoices = documentService.searchInvoices(
					getCurrentUserId(), invoiceStatusFilter,
					invoiceFromDate, invoiceToDate, invoiceSearchText);
			statusCounts = documentService.countContractsByStatus(
					getCurrentUserId());
			long count = documentService.countContracts(
					getCurrentUserId(), statusFilter, fromDate, toDate,
					searchText);
			if (managementModel != null) {
				managementModel.setRowCount((int) Math.min(
						Integer.MAX_VALUE, count));
			}
		} catch (com.antravel.common.BusinessException e) {
			addError(e.getMessage());
		}
	}

	private LazyDataModel<DocumentView.ManagementContractRow>
			createManagementLazyModel() {
		return new LazyDataModel<DocumentView.ManagementContractRow>() {
			private static final long serialVersionUID = 1L;

			@Override
			public int count(Map<String, FilterMeta> filterBy) {
				return (int) Math.min(Integer.MAX_VALUE,
						documentService.countContracts(getCurrentUserId(),
								statusFilter, fromDate, toDate, searchText));
			}

			@Override
			public List<DocumentView.ManagementContractRow> load(int first,
					int pageSize, Map<String, SortMeta> sortBy,
					Map<String, FilterMeta> filterBy) {
				String sortField = "issuedAt";
				boolean ascending = false;
				if (sortBy != null && !sortBy.isEmpty()) {
					org.primefaces.model.SortMeta sortMeta =
							sortBy.values().iterator().next();
					sortField = sortMeta.getField();
					ascending = sortMeta.getOrder()
							== org.primefaces.model.SortOrder.ASCENDING;
				}
				return documentService.searchContracts(getCurrentUserId(),
						statusFilter, fromDate, toDate, searchText,
						first, pageSize, sortField, ascending);
			}
		};
	}

	public void openManagementDetail(Integer id) {
		try {
			selectedManagementDetail =
					documentService.getManagementDetail(
							id, getCurrentUserId());
		} catch (com.antravel.common.BusinessException e) {
			selectedManagementDetail = null;
			addError(e.getMessage());
		}
	}

	public void exportSelectedContract() {
		if (selectedContract == null) {
			addError("Không tìm thấy hợp đồng để xuất.");
			return;
		}
		exportWordDocument(
				selectedContract.getDocument().getDocumentCode(),
				selectedContract.getSanitizedContent());
	}

	public void exportManagementContract(Integer id) {
		try {
			DocumentView.ManagementContractDetail detail =
					documentService.getManagementDetail(id, getCurrentUserId());
			exportWordDocument(detail.getDocument().getDocumentCode(),
					detail.getSanitizedContent());
		} catch (com.antravel.common.BusinessException e) {
			addError(e.getMessage());
		}
	}

	private void exportWordDocument(String documentCode, String contractContent) {
		try {
			String safeCode = documentCode == null
					? "HopDong"
					: documentCode.replaceAll("[^A-Za-z0-9_-]", "_");
			String html = "<!DOCTYPE html><html><head>"
					+ "<meta charset=\"UTF-8\">"
					+ "<title>" + escapeHtml(documentCode) + "</title>"
					+ "<style>"
					+ "@page{size:A4;margin:18mm;} "
					+ "body{font-family:'Times New Roman',serif;color:#111;font-size:13pt;line-height:1.55;} "
					+ ".document-sheet{max-width:170mm;margin:0 auto;} "
					+ "table{border-collapse:collapse;} td,th{padding:4px 6px;} "
					+ "h1,h2,h3{text-align:center;}"
					+ "</style></head><body><div class=\"document-sheet\">"
					+ (contractContent == null ? "" : contractContent)
					+ "</div></body></html>";
			FacesContext context = FacesContext.getCurrentInstance();
			context.getExternalContext().responseReset();
			context.getExternalContext().setResponseContentType(
					"application/msword;charset=UTF-8");
			context.getExternalContext().setResponseHeader(
					"Content-Disposition",
					"attachment; filename=\"" + safeCode + ".doc\"");
			context.getExternalContext().setResponseCharacterEncoding("UTF-8");
			context.getExternalContext().getResponseOutputStream()
					.write(html.getBytes(java.nio.charset.StandardCharsets.UTF_8));
			context.responseComplete();
		} catch (java.io.IOException e) {
			addError("Không thể xuất file hợp đồng.");
		}
	}

	private String escapeHtml(String value) {
		if (value == null) {
			return "";
		}
		return value.replace("&", "&amp;")
				.replace("<", "&lt;")
				.replace(">", "&gt;")
				.replace("\"", "&quot;");
	}

	public void openMarkSignedDialog(Integer id) {
		markingDocumentId = id;
	}

	public void confirmMarkSigned() {
		if (markingDocumentId != null) {
			markSigned(markingDocumentId);
			markingDocumentId = null;
		}
	}

	public void markSigned(Integer id) {
		try {
			String code;
			DocumentView.ManagementContractDetail detail =
					documentService.getManagementDetail(
							id, getCurrentUserId());
			code = detail.getDocument().getDocumentCode();
			documentService.markSigned(id, getCurrentUserId());
			refreshManagement();
			addInfo("Đã đánh dấu hợp đồng " + code + " là đã ký.");
		} catch (com.antravel.common.BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void openCancelDialog(Integer id) {
		cancellingDocumentId = id;
		cancelReason = null;
	}

	public void cancelContract() {
		if (cancellingDocumentId == null) {
			return;
		}
		try {
			DocumentView.ManagementContractDetail detail =
					documentService.getManagementDetail(
							cancellingDocumentId, getCurrentUserId());
			documentService.cancelContract(cancellingDocumentId,
					getCurrentUserId(), cancelReason);
			String code = detail.getDocument().getDocumentCode();
			cancellingDocumentId = null;
			cancelReason = null;
			refreshManagement();
			addInfo("Đã hủy hợp đồng " + code + ".");
		} catch (com.antravel.common.BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void applyInvoiceFilter() {
		refreshManagement();
	}

	public void openInvoiceDetail(Integer documentId) {
		selectedInvoice = null;
		for (DocumentView.InvoiceRow row : invoices) {
			if (documentId.equals(row.getDocument().getDocumentId())) {
				selectedInvoice = row.getDocument();
				break;
			}
		}
	}

	public void openCancelInvoiceDialog(Integer documentId) {
		cancellingInvoiceId = documentId;
		invoiceCancelReason = null;
	}

	public void cancelInvoice() {
		if (cancellingInvoiceId == null) {
			return;
	 }
	 try {
			BookingDocument invoice =
					documentService.cancelInvoice(cancellingInvoiceId,
							getCurrentUserId(), invoiceCancelReason);
			addInfo("Đã hủy hóa đơn " + invoice.getDocumentCode() + ".");
			cancellingInvoiceId = null;
			invoiceCancelReason = null;
			refreshManagement();
	 } catch (com.antravel.common.BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void reissueInvoice(Integer documentId) {
		try {
			BookingDocument invoice = documentService.reissueInvoice(
					documentId, getCurrentUserId());
			addInfo("Đã lập hóa đơn mới " + invoice.getDocumentCode() + ".");
			refreshManagement();
	 } catch (com.antravel.common.BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void exportInvoiceRegister() {
		try {
			if (invoiceFromDate == null && invoiceToDate == null) {
				addError("Vui lòng chọn tháng hoặc khoảng ngày.");
				return;
		 }
			java.util.List<DocumentView.InvoiceRow> rows =
					documentService.searchInvoices(getCurrentUserId(),
							invoiceStatusFilter, invoiceFromDate,
							invoiceToDate, invoiceSearchText);
			StringBuilder csv = new StringBuilder(
					"Mã HDDT,Mã đơn,Khách hàng,Ngày lập,"
					+ "Tiền trước thuế,Thuế,Tổng tiền,Đã thu,Trạng thái\r\n");
			for (DocumentView.InvoiceRow row : rows) {
				csv.append(csvField(row.getDocument().getDocumentCode()))
						.append(',').append(csvField(row.getBookingId()))
						.append(',').append(csvField(row.getCustomerName()))
						.append(',').append(csvField(formatDate(
								row.getDocument().getIssuedAt())))
						.append(',').append(csvField(row.getAmountBeforeTax()))
						.append(',').append(csvField(row.getTaxAmount()))
						.append(',').append(csvField(row.getTotalAmount()))
						.append(',').append(csvField(row.getPaidAmount()))
						.append(',').append(csvField(statusLabel(
								row.getDocument().getStatus())))
						.append("\r\n");
		 }
			byte[] content = csv.toString().getBytes(
					java.nio.charset.StandardCharsets.UTF_8);
			FacesContext context = FacesContext.getCurrentInstance();
			context.getExternalContext().responseReset();
			context.getExternalContext().setResponseContentType(
					"application/vnd.ms-excel");
			context.getExternalContext().setResponseHeader(
					"Content-Disposition",
					"attachment; filename=\"BangKeHoaDonBanRa.xls\"");
			context.getExternalContext().setResponseContentLength(
					content.length);
			context.getExternalContext().getResponseOutputStream()
					.write(content);
			context.responseComplete();
	 } catch (java.io.IOException e) {
			addError("Không thể xuất bảng kê hóa đơn.");
	 } catch (com.antravel.common.BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void exportExcel() {
		try {
			List<DocumentView.ManagementContractRow> rows =
					documentService.searchContracts(getCurrentUserId(),
							statusFilter, fromDate, toDate, searchText,
							0, 100000, "issuedAt", false);
			StringBuilder csv = new StringBuilder(
					"Mã HD,Mã đơn,Khách hàng,Điện thoại,Tên tour,"
					+ "Ngày khởi hành,Ngày phát hành,Trạng thái,Tổng tiền\r\n");
			for (DocumentView.ManagementContractRow row : rows) {
				csv.append(csvField(row.getDocument().getDocumentCode()))
						.append(',').append(csvField(
								String.valueOf(row.getBookingId())))
						.append(',').append(csvField(row.getContactName()))
						.append(',').append(csvField(row.getContactPhone()))
						.append(',').append(csvField(row.getTourName()))
						.append(',').append(csvField(formatDate(row.getStartAt())))
						.append(',').append(csvField(formatDate(
								row.getDocument().getIssuedAt())))
						.append(',').append(csvField(statusLabel(
								row.getDocument().getStatus())))
						.append(',').append(csvField(row.getTotalAmount() == null
								? "" : row.getTotalAmount().toPlainString()))
						.append("\r\n");
			}
			byte[] content = csv.toString().getBytes(
					java.nio.charset.StandardCharsets.UTF_8);
			FacesContext context = FacesContext.getCurrentInstance();
			context.getExternalContext().responseReset();
			context.getExternalContext().setResponseContentType(
					"application/vnd.ms-excel");
			context.getExternalContext().setResponseHeader(
					"Content-Disposition",
					"attachment; filename=\"DanhSachHopDong.xls\"");
			context.getExternalContext().setResponseContentLength(
					content.length);
			context.getExternalContext().getResponseOutputStream()
					.write(content);
			context.responseComplete();
		} catch (com.antravel.common.BusinessException e) {
			addError(e.getMessage());
		} catch (java.io.IOException e) {
			addError("Không thể xuất danh sách hợp đồng.");
		}
	}

	private String csvField(String value) {
		String safe = value == null ? "" : value.replace("\"", "\"\"");
		return "\"" + safe.replace(",", " ").replace("\r", " ")
				.replace("\n", " ") + "\"";
	}

	private String csvField(Object value) {
		if (value == null) {
			return "\"\"";
	 }
	 if (value instanceof java.math.BigDecimal) {
			return "\""
					+ ((java.math.BigDecimal) value).toPlainString()
					+ "\"";
	 }
	 return csvField(String.valueOf(value));
	}

	public void toggleSelection(Integer id) {
		if (id == null) {
			return;
		}
		if (selectedDocumentIds.contains(id)) {
			selectedDocumentIds.remove(id);
		} else {
			selectedDocumentIds.add(id);
		}
	}

	public boolean isSelected(Integer id) {
		return selectedDocumentIds.contains(id);
	}

	public void applyFilter() {
		selectedContract = null;
		refreshCount();
	}

	private void refreshCount() {
		try {
			totalCount = documentService.countContractsByCustomer(
					getCurrentUserId(), statusFilter, searchText);
			if (contractModel != null) {
				contractModel.setRowCount((int) Math.min(
						Integer.MAX_VALUE, totalCount));
			}
		} catch (com.antravel.common.BusinessException e) {
			totalCount = 0;
			addError(e.getMessage());
		}
	}

	private LazyDataModel<DocumentView.CustomerContractRow> createLazyModel() {
		return new LazyDataModel<DocumentView.CustomerContractRow>() {
			private static final long serialVersionUID = 1L;

			@Override
			public int count(Map<String, FilterMeta> filterBy) {
				if (getCurrentUserId() == null) {
					return 0;
				}
				return (int) Math.min(Integer.MAX_VALUE,
						documentService.countContractsByCustomer(
								getCurrentUserId(), statusFilter, searchText));
			}

			@Override
			public List<DocumentView.CustomerContractRow> load(int first,
					int pageSize, Map<String, SortMeta> sortBy,
					Map<String, FilterMeta> filterBy) {
				if (getCurrentUserId() == null) {
					return List.of();
				}
				return documentService.findContractsByCustomer(
						getCurrentUserId(), statusFilter, searchText,
						first, pageSize);
			}
		};
	}

	public void openContract(Integer id) {
		try {
			selectedContract = documentService.getContract(
					id, getCurrentUserId());
		} catch (com.antravel.common.BusinessException e) {
			selectedContract = null;
			addError(e.getMessage());
		}
	}

	private Integer readIntegerParameter(String name) {
		String value = FacesContext.getCurrentInstance()
				.getExternalContext().getRequestParameterMap().get(name);
		if (value == null || value.trim().isEmpty()) {
			return null;
		}
		try {
			return Integer.valueOf(value.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

	public String statusLabel(String status) {
		if (IConstants.DOCUMENT_STATUS_ISSUED.equals(status)) {
			return "Đã phát hành";
		}
		if (IConstants.DOCUMENT_STATUS_SIGNED.equals(status)) {
			return "Đã ký";
		}
		if (IConstants.DOCUMENT_STATUS_CANCELLED.equals(status)) {
			return "Đã hủy";
		}
		return status;
	}

	public String statusStyleClass(String status) {
		if (IConstants.DOCUMENT_STATUS_SIGNED.equals(status)) {
			return "badge-success";
		}
		if (IConstants.DOCUMENT_STATUS_CANCELLED.equals(status)) {
			return "badge-danger";
		}
		if (IConstants.DOCUMENT_STATUS_ISSUED.equals(status)) {
			return "badge-processing";
		}
		return "badge-muted";
	}

	public String formatDate(java.time.LocalDateTime value) {
		return value == null ? ""
				: value.format(DateTimeFormatter.ofPattern(
						"dd/MM/yyyy"));
	}

	public LazyDataModel<DocumentView.CustomerContractRow> getContractModel() {
		return contractModel;
	}

	public DocumentView.CustomerContractDetail getSelectedContract() {
		return selectedContract;
	}

	public Integer getDocumentId() { return documentId; }
	public void setDocumentId(Integer value) { documentId = value; }
	public String getStatusFilter() { return statusFilter; }
	public void setStatusFilter(String value) { statusFilter = value; }
	public String getSearchText() { return searchText; }
	public void setSearchText(String value) { searchText = value; }
	public long getTotalCount() { return totalCount; }
	public LazyDataModel<DocumentView.ManagementContractRow>
			getManagementModel() { return managementModel; }
	public DocumentView.ManagementContractDetail
			getSelectedManagementDetail() { return selectedManagementDetail; }
	public LocalDate getFromDate() { return fromDate; }
	public void setFromDate(LocalDate value) { fromDate = value; }
	public LocalDate getToDate() { return toDate; }
	public void setToDate(LocalDate value) { toDate = value; }
	public Map<String, Long> getStatusCounts() { return statusCounts; }
	public long getIssuedCount() {
		return statusCounts.getOrDefault(
				IConstants.DOCUMENT_STATUS_ISSUED, 0L);
	}
	public long getSignedCount() {
		return statusCounts.getOrDefault(
				IConstants.DOCUMENT_STATUS_SIGNED, 0L);
	}
	public long getCancelledCount() {
		return statusCounts.getOrDefault(
				IConstants.DOCUMENT_STATUS_CANCELLED, 0L);
	}
	public String getCancelReason() { return cancelReason; }
	public void setCancelReason(String value) { cancelReason = value; }
	public java.util.List<DocumentView.InvoiceRow> getInvoices() {
		return invoices;
	}
	public String getInvoiceStatusFilter() { return invoiceStatusFilter; }
	public void setInvoiceStatusFilter(String value) {
		invoiceStatusFilter = value;
	}
	public LocalDate getInvoiceFromDate() { return invoiceFromDate; }
	public void setInvoiceFromDate(LocalDate value) {
		invoiceFromDate = value;
	}
	public LocalDate getInvoiceToDate() { return invoiceToDate; }
	public void setInvoiceToDate(LocalDate value) {
		invoiceToDate = value;
	}
	public String getInvoiceSearchText() { return invoiceSearchText; }
	public void setInvoiceSearchText(String value) {
		invoiceSearchText = value;
	}
	public String getInvoiceCancelReason() { return invoiceCancelReason; }
	public void setInvoiceCancelReason(String value) {
		invoiceCancelReason = value;
	}
	public String formatMoney(java.math.BigDecimal amount) {
		java.text.NumberFormat formatter =
				java.text.NumberFormat.getInstance(
						new java.util.Locale("vi", "VN"));
		formatter.setMaximumFractionDigits(0);
		formatter.setMinimumFractionDigits(0);
		return formatter.format(amount == null
				? java.math.BigDecimal.ZERO : amount) + " ₫";
	}
	public BookingDocument getSelectedInvoice() { return selectedInvoice; }


	// Getters and Setters ----------------------------------------

}
