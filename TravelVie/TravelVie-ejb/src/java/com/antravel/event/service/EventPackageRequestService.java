//  Filename	:	EventPackageRequestService.java
//  Purpose	:	Gan bai viet va yeu cau dat goi
//  Create date	:	30/12/2026
//  Author	:	Project Team
//  Version	:	1.0
//  Copyright	:	An Travel and Events
//  ChangedSign	:	
package com.antravel.event.service;

import com.antravel.entity.EventPackage;
import com.antravel.entity.EventPackageRequest;
import jakarta.ejb.Local;
import java.util.List;

/** Khách xem, chọn gói; điều hành xử lý yêu cầu. */
@Local
public interface EventPackageRequestService {

	/** Các gói đã duyệt và đã đăng bài. */
	List<EventPackage> findPublished();

	/** @return gói đang đăng, null nếu không có */
	EventPackage findOpen(Integer packageId);

	boolean isPublished(Integer packageId);

	void publish(Integer packageId, boolean publish, Integer actorId);

	void send(EventPackageRequest request, Integer customerId);

	List<EventPackageRequest> findMine(Integer customerId);

	List<EventPackageRequest> findAll(Integer actorId);

	void changeStatus(Integer requestId, String status, Integer actorId);

	String packageName(Integer packageId);

	/** @return bài viết tạo từ gói đang đăng, null nếu không có */
	Integer findArticleId(Integer packageId);

	/** @return gói đang đăng của bài viết, null nếu bài không từ gói */
	Integer findPackageId(Integer articleId);
}
