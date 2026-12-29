//--------------------------- MAIN ---------------------------//
//  Filename	:	EventCustomerAccessService.java
//  Purpose		:	Quan ly quyen xem su kien cua tai khoan khach hang
//  Create date	:	22/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events
package com.antravel.event.service;

import jakarta.ejb.Local;
import java.util.List;

/**
 * Quản lý chia sẻ sự kiện cho khách hàng. Module: event.
 * @author Project Team
 */
@Local
public interface EventCustomerAccessService {

	List<EventCustomerAccessView> findAccessList(Integer eventId,
			Integer actorId);

	List<CustomerEventView> findCustomerEvents(Integer customerId);

	List<CustomerEventView> findInvitations(Integer customerId);

	CustomerEventView findCustomerEvent(Integer eventId,
			Integer customerId);

	void invite(Integer eventId, Integer customerId, String accessRole,
			Integer actorId);

	void revoke(Integer eventId, Integer accessId, Integer actorId);

	void publishToCustomers(Integer eventId, Integer actorId);

	void unpublishFromCustomers(Integer eventId, Integer actorId);

	void acceptInvitation(Integer accessId, Integer customerId);
}
