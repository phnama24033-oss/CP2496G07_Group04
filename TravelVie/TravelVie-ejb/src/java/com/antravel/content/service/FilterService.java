//--------------------------- MAIN ---------------------------//
//  Filename	:	FilterService.java
//  Purpose		:	Bộ lọc từ khóa cấm
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.content.service;

import com.antravel.entity.BannedWord;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Bộ lọc từ khóa cấm. Module: content. Được gọi bởi: CommentService,
 * ReviewService.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface FilterService {

	/**
	 * Danh sách từ cấm
	 * @author Project Team
	 * @return Danh sách BannedWord
	 */
	List<BannedWord> findWords();

	/**
	 * Thêm từ cấm
	 * @author Project Team
	 * @param word Từ khóa
	 * @return BannedWord tương ứng
	 */
	BannedWord addWord(String word);

	/**
	 * Bỏ từ cấm
	 * @author Project Team
	 * @param word Từ khóa
	 */
	void removeWord(String word);

	/**
	 * Văn bản có chứa từ cấm không
	 * @author Project Team
	 * @param text Văn bản cần xét
	 * @return true nếu đúng
	 */
	boolean containsBanned(String text);
}
