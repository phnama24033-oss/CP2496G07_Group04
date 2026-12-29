//--------------------------- MAIN ---------------------------//
//  Filename	:	FilterController.java
//  Purpose		:	Backing bean cua bộ lọc từ khóa cấm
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

// [BỔ SUNG CỦA LOAN - TỪ KHÓA CẤM]
// Tìm kiếm local danh sách từ khóa trên CSDL hiện có.

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.content.service.FilterService;
import com.antravel.entity.BannedWord;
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
 * Backing bean: Bộ lọc từ khóa cấm.
 * @author Project Team
 */
@Named
@ViewScoped
public class FilterController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private FilterService filterService;
	private List<BannedWord> words = new ArrayList<>();
	private String word;
	private String searchText = "";

	@PostConstruct
	public void init() {
		load();
	}

	public void load() {
		words = filterService.findWords();
	}

	// [BỔ SUNG CỦA LOAN - TỪ KHÓA CẤM]
	public List<BannedWord> getFilteredWords() {
		String text = searchText == null ? "" : searchText.trim().toLowerCase(Locale.ROOT);
		return words == null ? List.of() : words.stream()
				.filter(b -> text.isEmpty()
						|| (b.getWord() != null
							&& b.getWord().toLowerCase(Locale.ROOT).contains(text)))
				.collect(Collectors.toList());
	}

	public void clearWordFilters() {
		searchText = "";
	}

	public void add() {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Chỉ quản trị viên được quản lý từ khóa cấm.");
			return;
		}
		if (runAction(() -> filterService.addWord(word),
				"Đã thêm từ khóa cấm.")) {
			word = null;
			load();
		}
	}

	public void remove(BannedWord banned) {
		if (!IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Chỉ quản trị viên được quản lý từ khóa cấm.");
			return;
		}
		runAction(() -> filterService.removeWord(banned.getWord()),
				"Đã bỏ từ khóa cấm.");
		load();
	}

	public List<BannedWord> getWords() { return words; }
	public String getWord() { return word; }
	public void setWord(String word) { this.word = word; }
	public String getSearchText() { return searchText; }
	public void setSearchText(String searchText) { this.searchText = searchText; }
}
