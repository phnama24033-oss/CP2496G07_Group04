// [LIÊN KẾT CHỨC NĂNG - LOAN] Interface tạo bản nháp Cẩm nang bằng văn bản.
package com.antravel.content.service;

import jakarta.ejb.Local;

@Local
public interface GuideTextDraftService {

	GuideTextDraft generate(Integer userId, String audience, String tone,
			String verifiedNotes, String verifiedTourEventFacts);

	boolean isConfigured();
}
