//--------------------------- MAIN ---------------------------//
//  Filename	:	CategoryController.java
//  Purpose		:	Mau chuan: backing bean danh muc tour
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.catalog.controller;

import com.antravel.catalog.service.CategoryService;
import com.antravel.common.BaseController;
import com.antravel.entity.DmCategory;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * MẪU CHUẨN cho mọi màn hình danh sách và cập nhật. Trang giao diện:
 * DM_DSCategory.xhtml và UI_DM_CNCategory.xhtml. Copy cấu trúc này.
 * @author Project Team
 */
@Named
@ViewScoped
public class CategoryController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private CategoryService categoryService;

	private List<DmCategory> categoryList = new ArrayList<DmCategory>();
	private DmCategory updateCategory = new DmCategory();
	private boolean showEdit;
	private boolean showHidden;


	// Constructors -------------------------------------------------

	public CategoryController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	@PostConstruct
	public void init() {
		loadCategoryList();
	}

	/**
	 * Khi người dùng nhấn nút Thêm
	 * @author Project Team
	 */
	public void preAddCategory() {
		updateCategory = new DmCategory();
		showEdit = true;
	}

	/**
	 * Khi người dùng nhấn nút Sửa
	 * @author Project Team
	 * @param category Dòng được chọn
	 */
	public void preEditCategory(DmCategory category) {
		updateCategory = category;
		showEdit = true;
	}

	/**
	 * Khi người dùng nhấn nút Lưu
	 * @author Project Team
	 */
	public void actionSaveCategory() {
		boolean saved = runAction(() -> categoryService.save(updateCategory),
				"Đã lưu danh mục.");

		if (saved) {
			showEdit = false;
			loadCategoryList();
		}
	}

	public void actionChangeHidden(DmCategory category) {
		boolean hidden = !category.getIsHidden();

		runAction(() -> categoryService.changeHidden(
				category.getCategoryId(), hidden), null);
		loadCategoryList();
	}

	public void actionChangeFilter() {
		loadCategoryList();
	}


	// Methods ---------------------------------------------------

	private void loadCategoryList() {
		categoryList = categoryService.findAll(showHidden);
	}


	// Getters and Setters ----------------------------------------

	public List<DmCategory> getCategoryList() {
		return categoryList;
	}

	public DmCategory getUpdateCategory() {
		return updateCategory;
	}

	public boolean getShowEdit() {
		return showEdit;
	}

	public boolean getShowHidden() {
		return showHidden;
	}

	public void setShowHidden(boolean showHidden) {
		this.showHidden = showHidden;
	}
}
