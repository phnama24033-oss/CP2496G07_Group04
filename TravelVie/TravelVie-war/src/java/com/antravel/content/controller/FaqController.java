//--------------------------- MAIN ---------------------------//
//  Filename	:	FaqController.java
//  Purpose		:	Backing bean cua câu hỏi thường gặp
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.content.controller;

// [BỔ SUNG CỦA LOAN - FAQ]
// Tìm kiếm/lọc local và dashboard count trên dữ liệu CSDL hiện có.

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.content.service.FaqService;
import com.antravel.entity.Faq;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Backing bean: Câu hỏi thường gặp.
 * @author Project Team
 */
@Named
@ViewScoped
public class FaqController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private FaqService faqService;
	private List<Faq> faqs = new ArrayList<>();
	private Faq current = new Faq();
	private boolean showEdit;
	private String searchText = "";
	private String statusFilter = "";
	private int activeTabIndex;

	@PostConstruct
	public void init() {
		load();
	}

	public void load() {
		faqs = faqService.findFaqs(false);
	}

	// [BỔ SUNG CỦA LOAN - FAQ]
	// Lọc local trên dữ liệu đã load; phù hợp CSDL hiện có, không đổi service/schema.
	public List<Faq> getFilteredFaqs() {
		String text = searchText == null ? "" : searchText.trim().toLowerCase(Locale.ROOT);
		return faqs == null ? List.of() : faqs.stream()
				.filter(f -> text.isEmpty()
						|| contains(f.getQuestion(), text)
						|| contains(f.getKeywords(), text)
						|| contains(f.getAnswer(), text))
				.filter(f -> statusFilter == null || statusFilter.isEmpty()
						|| ("ACTIVE".equals(statusFilter)
							&& Boolean.TRUE.equals(f.getIsActive()))
						|| ("INACTIVE".equals(statusFilter)
							&& !Boolean.TRUE.equals(f.getIsActive())))
				.collect(Collectors.toList());
	}

	public void clearFaqFilters() {
		searchText = "";
		statusFilter = "";
	}

	private boolean contains(String value, String text) {
		return value != null && value.toLowerCase(Locale.ROOT).contains(text);
	}

	public void preAdd() {
		current = new Faq();
		current.setIsActive(true);
		showEdit = true;
	}

	public void preEdit(Faq faq) {
		current = faq;
		showEdit = true;
	}

	public void save() {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Chỉ quản trị viên được quản lý FAQ.");
			return;
		}
		if (runAction(() -> faqService.saveFaq(current), "Đã lưu FAQ.")) {
			showEdit = false;
			load();
		}
	}

	// [BỔ SUNG CỦA LOAN - NỘI DUNG] Đóng form soạn FAQ.
	public void cancelEdit() {
		showEdit = false;
	}

	public void toggle(Faq faq) {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Chỉ quản trị viên được quản lý FAQ.");
			return;
		}
		runAction(() -> faqService.changeActive(faq.getFaqId(),
				!Boolean.TRUE.equals(faq.getIsActive())),
				"Đã đổi trạng thái FAQ.");
		load();
	}

	// [BỔ SUNG CỦA LOAN - FAQ] Xóa FAQ khỏi kho dữ liệu.
	public void delete(Faq faq) {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Chỉ quản trị viên được xóa FAQ.");
			return;
		}
		if (faq == null) {
			addError("Không tìm thấy FAQ.");
			return;
		}
		if (runAction(() -> faqService.deleteFaq(faq.getFaqId()),
				"Đã xóa FAQ.")) {
			showEdit = false;
			load();
		}
	}

	public List<Faq> getFaqs() { return faqs; }
	public Faq getCurrent() { return current; }
	public boolean isShowEdit() { return showEdit; }
	public String getSearchText() { return searchText; }
	public void setSearchText(String searchText) { this.searchText = searchText; }
	public String getStatusFilter() { return statusFilter; }
	public void setStatusFilter(String statusFilter) { this.statusFilter = statusFilter; }
	public int getActiveTabIndex() { return activeTabIndex; }
	public void setActiveTabIndex(int activeTabIndex) {
		this.activeTabIndex = activeTabIndex;
	}

	// Loan bổ sung thêm: thống kê FAQ đang bật cho giao diện danh mục.
	public long getActiveCount() {
		return faqs == null ? 0 : faqs.stream()
				.filter(faq -> Boolean.TRUE.equals(faq.getIsActive())).count();
	}
}
