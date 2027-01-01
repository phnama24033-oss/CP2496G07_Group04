// [LIÊN KẾT CHỨC NĂNG - LOAN] DTO bản nháp Cẩm nang chỉ gồm văn bản.
package com.antravel.content.service;

import java.io.Serializable;

public class GuideTextDraft implements Serializable {

	private static final long serialVersionUID = 1L;
	private final String title;
	private final String content;

	public GuideTextDraft(String title, String content) {
		this.title = title;
		this.content = content;
	}

	public String getTitle() {
		return title;
	}

	public String getContent() {
		return content;
	}
}
