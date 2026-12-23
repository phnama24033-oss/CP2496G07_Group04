//--------------------------- MAIN ---------------------------//
//  Filename	:	IncidentService.java
//  Purpose		:	Sự cố phát sinh khi tổ chức sự kiện
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	14/12/2026
//  Content		:	Bổ sung mô tả điều kiện cho các hàm
//  ChangedSign	:	@event

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Chỉ người tham gia sự kiện (điều hành phụ trách, người
//				được giao việc) ghi nhận và xử lý sự cố; resolveIncident
//				nhận thêm người thao tác
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.entity.EventIncident;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Sự cố phát sinh khi tổ chức sự kiện. Module: event. Được gọi bởi: Controller
 * của Phấn.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface IncidentService {

	/**
	 * Ghi nhận sự cố khi sự kiện đang chuẩn bị hoặc đang tổ chức
	 * @author Project Team
	 * @param incident Sự cố
	 * @return EventIncident tương ứng
	 */
	EventIncident recordIncident(EventIncident incident);

	/**
	 * Ghi cách xử lý
	 * @author Project Team
	 * @param incidentId Mã sự cố
	 * @param resolution Cách xử lý
	 * @param actorId Mã người đang thao tác
	 */
	void resolveIncident(Integer incidentId, String resolution,
			Integer actorId);

	/**
	 * Sự cố của sự kiện
	 * @author Project Team
	 * @param eventId Mã sự kiện
	 * @return Danh sách EventIncident
	 */
	List<EventIncident> findIncidents(Integer eventId);
}
