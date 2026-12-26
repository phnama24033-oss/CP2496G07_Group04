//--------------------------- MAIN ---------------------------//
//  Filename	:	EventCustomerAccessServiceImpl.java
//  Purpose		:	Quan ly quyen xem su kien cua tai khoan khach hang
//  Create date	:	22/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events
package com.antravel.event.service;

import com.antravel.account.service.AccountService;
import com.antravel.catalog.service.PlaceService;
import com.antravel.common.IConstants;
import com.antravel.entity.DmPlace;
import com.antravel.entity.EventCustomerAccess;
import com.antravel.entity.EventPlan;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Kiểm tra quyền cấp, thu hồi và sử dụng quyền xem sự kiện của khách hàng.
 * @author Project Team
 */
@Stateless
public class EventCustomerAccessServiceImpl extends AbstractEventService
		implements EventCustomerAccessService {

	private static final List<String> CUSTOMER_VISIBLE_STATUSES = List.of(
			IConstants.EVENT_APPROVED, IConstants.EVENT_PREPARING,
			IConstants.EVENT_RUNNING, IConstants.EVENT_COMPLETED,
			IConstants.EVENT_CANCELLED);

	@EJB
	private AccountService accountService;

	@EJB
	private PlaceService placeService;


	// Methods ---------------------------------------------------

	@Override
	public List<EventCustomerAccessView> findAccessList(Integer eventId,
			Integer actorId) {
		EventPlan plan = requireEvent(eventId);
		List<EventCustomerAccess> accessList = null;
		List<EventCustomerAccessView> viewList =
				new ArrayList<EventCustomerAccessView>();

		requireManager(plan, actorId);
		accessList = em.createQuery("SELECT a FROM EventCustomerAccess a "
				+ "WHERE a.eventId = :eventId ORDER BY a.invitedAt DESC, "
				+ "a.accessId DESC", EventCustomerAccess.class)
				.setParameter("eventId", eventId).getResultList();
		for (EventCustomerAccess access : accessList) {
			UserAccount user = accountService.findUser(access.getUserId());

			if (user != null) {
				viewList.add(new EventCustomerAccessView(access, user));
			}
		}
		return viewList;
	}

	@Override
	public List<CustomerEventView> findCustomerEvents(Integer customerId) {
		return findCustomerItems(customerId, "ACTIVE");
	}

	@Override
	public List<CustomerEventView> findInvitations(Integer customerId) {
		return findCustomerItems(customerId, "INVITED");
	}

	@Override
	public CustomerEventView findCustomerEvent(Integer eventId,
			Integer customerId) {
		EventCustomerAccess access = null;
		EventPlan plan = null;

		requireCustomer(customerId);
		check(eventId != null, "Thiếu mã sự kiện.");
		access = findAccess(eventId, customerId);
		check(access != null && "ACTIVE".equals(access.getAccessStatus()),
				"Bạn chưa được cấp quyền xem sự kiện này.");
		plan = requireEvent(eventId);
		check(isCustomerVisible(plan),
				"Thông tin sự kiện chưa được chia sẻ hoặc đã được thu hồi.");
		return toCustomerView(plan, access);
	}

	@Override
	public void invite(Integer eventId, Integer customerId, String accessRole,
			Integer actorId) {
		EventPlan plan = requireEventForUpdate(eventId);
		EventCustomerAccess access = null;
		UserAccount customer = null;
		LocalDateTime now = LocalDateTime.now();
		Map<String, Object> extra = new LinkedHashMap<String, Object>();
		String dbAction = "INSERT";

		requireManager(plan, actorId);
		check(customerId != null, "Hãy chọn tài khoản khách hàng.");
		check("OWNER".equals(accessRole) || "VIEWER".equals(accessRole),
				"Quyền khách hàng không hợp lệ.");
		customer = requireCustomer(customerId);
		access = findAccess(eventId, customerId);
		check(access == null || "REVOKED".equals(access.getAccessStatus()),
				"Tài khoản này đã được mời hoặc đang có quyền xem.");
		if ("OWNER".equals(accessRole)) {
			check(!hasOwnerReservation(eventId),
					"Sự kiện đã có đại diện khách hàng đang được mời "
					+ "hoặc đang hoạt động.");
		}
		if (access == null) {
			access = new EventCustomerAccess();
			access.setEventId(eventId);
			access.setUserId(customer.getUserId());
			em.persist(access);
		} else {
			dbAction = "UPDATE";
			access.setAcceptedAt(null);
			access.setRevokedAt(null);
		}
		access.setAccessRole(accessRole);
		access.setAccessStatus("INVITED");
		access.setInvitedBy(actorId);
		access.setInvitedAt(now);
		extra.put("customerId", customerId);
		extra.put("accessRole", accessRole);
		logEvent(actorId, eventId, dbAction, "CUSTOMER_INVITE",
				"Tạo lời mời xem sự kiện", extra);
	}

	@Override
	public void revoke(Integer eventId, Integer accessId, Integer actorId) {
		EventPlan plan = requireEventForUpdate(eventId);
		EventCustomerAccess access = null;

		requireManager(plan, actorId);
		access = requireAccess(eventId, accessId);
		check(!"REVOKED".equals(access.getAccessStatus()),
				"Quyền xem này đã được thu hồi.");
		access.setAccessStatus("REVOKED");
		access.setRevokedAt(LocalDateTime.now());
		logEvent(actorId, eventId, IConstants.ACTION_UPDATE,
				"CUSTOMER_ACCESS_REVOKE", "Thu hồi quyền xem của khách hàng",
				Map.of("customerId", access.getUserId()));
	}

	@Override
	public void publishToCustomers(Integer eventId, Integer actorId) {
		EventPlan plan = requireEventForUpdate(eventId);
		long accessCount = 0;

		requireManager(plan, actorId);
		check(CUSTOMER_VISIBLE_STATUSES.contains(plan.getStatus()),
				"Chỉ công bố cho khách khi kế hoạch đã được duyệt.");
		accessCount = em.createQuery("SELECT COUNT(a) "
				+ "FROM EventCustomerAccess a WHERE a.eventId = :eventId "
				+ "AND a.accessStatus IN :statusList", Long.class)
				.setParameter("eventId", eventId)
				.setParameter("statusList", List.of("INVITED", "ACTIVE"))
				.getSingleResult();
		check(accessCount > 0,
				"Hãy mời ít nhất một tài khoản khách hàng trước khi công bố.");
		check(plan.getCustomerPublishedAt() == null,
				"Sự kiện đã được công bố cho khách hàng.");
		plan.setCustomerPublishedAt(LocalDateTime.now());
		logEvent(actorId, eventId, IConstants.ACTION_UPDATE,
				"CUSTOMER_PUBLISH", "Công bố thông tin sự kiện cho khách hàng",
				null);
	}

	@Override
	public void unpublishFromCustomers(Integer eventId, Integer actorId) {
		EventPlan plan = requireEventForUpdate(eventId);

		requireManager(plan, actorId);
		check(plan.getCustomerPublishedAt() != null,
				"Sự kiện chưa được công bố cho khách hàng.");
		plan.setCustomerPublishedAt(null);
		logEvent(actorId, eventId, IConstants.ACTION_UPDATE,
				"CUSTOMER_UNPUBLISH",
				"Ẩn thông tin sự kiện khỏi trang khách hàng", null);
	}

	@Override
	public void acceptInvitation(Integer accessId, Integer customerId) {
		EventCustomerAccess access = null;
		EventPlan plan = null;
		LocalDateTime now = LocalDateTime.now();

		requireCustomer(customerId);
		check(accessId != null, "Thiếu mã lời mời.");
		access = em.find(EventCustomerAccess.class, accessId);
		check(access != null && customerId.equals(access.getUserId()),
				"Không tìm thấy lời mời dành cho tài khoản của bạn.");
		plan = requireEventForUpdate(access.getEventId());
		em.refresh(access);
		requireCustomer(customerId);
		check(customerId.equals(access.getUserId())
				&& "INVITED".equals(access.getAccessStatus()),
				"Lời mời này đã được xử lý.");
		check(isCustomerVisible(plan),
				"Nhà tổ chức chưa công bố thông tin sự kiện.");
		if ("OWNER".equals(access.getAccessRole())) {
			check(!hasActiveOwner(plan.getEventId()),
					"Sự kiện đã có đại diện khách hàng khác.");
		}
		access.setAccessStatus("ACTIVE");
		access.setAcceptedAt(now);
		logEvent(customerId, plan.getEventId(), IConstants.ACTION_UPDATE,
				"CUSTOMER_INVITE_ACCEPT", "Khách hàng chấp nhận lời mời xem",
				Map.of("accessId", accessId));
	}


	// Private methods -------------------------------------------

	private List<CustomerEventView> findCustomerItems(Integer customerId,
			String accessStatus) {
		List<EventCustomerAccess> accessList = null;
		List<CustomerEventView> viewList =
				new ArrayList<CustomerEventView>();

		requireCustomer(customerId);
		accessList = em.createQuery("SELECT a FROM EventCustomerAccess a, "
				+ "EventPlan e WHERE e.eventId = a.eventId "
				+ "AND a.userId = :userId AND a.accessStatus = :accessStatus "
				+ "AND e.customerPublishedAt IS NOT NULL "
				+ "AND e.status IN :eventStatusList "
				+ "ORDER BY e.startAt DESC, e.eventId DESC",
				EventCustomerAccess.class)
				.setParameter("userId", customerId)
				.setParameter("accessStatus", accessStatus)
				.setParameter("eventStatusList",
						CUSTOMER_VISIBLE_STATUSES).getResultList();
		for (EventCustomerAccess access : accessList) {
			EventPlan plan = em.find(EventPlan.class, access.getEventId());

			viewList.add(toCustomerView(plan, access));
		}
		return viewList;
	}

	private CustomerEventView toCustomerView(EventPlan plan,
			EventCustomerAccess access) {
		DmPlace place = null;

		if (plan.getPlaceId() != null) {
			place = placeService.find(plan.getPlaceId());
		}
		return new CustomerEventView(plan, access, place);
	}

	private EventCustomerAccess findAccess(Integer eventId,
			Integer customerId) {
		List<EventCustomerAccess> accessList = em.createQuery(
				"SELECT a FROM EventCustomerAccess a "
				+ "WHERE a.eventId = :eventId AND a.userId = :userId",
				EventCustomerAccess.class)
				.setParameter("eventId", eventId)
				.setParameter("userId", customerId).getResultList();

		return accessList.isEmpty() ? null : accessList.get(0);
	}

	private EventCustomerAccess requireAccess(Integer eventId,
			Integer accessId) {
		EventCustomerAccess access = accessId == null ? null
				: em.find(EventCustomerAccess.class, accessId);

		check(access != null && eventId.equals(access.getEventId()),
				"Không tìm thấy quyền truy cập của sự kiện.");
		return access;
	}

	private boolean hasActiveOwner(Integer eventId) {
		Long count = em.createQuery("SELECT COUNT(a) "
				+ "FROM EventCustomerAccess a WHERE a.eventId = :eventId "
				+ "AND a.accessRole = 'OWNER' AND a.accessStatus = 'ACTIVE'",
				Long.class).setParameter("eventId", eventId).getSingleResult();

		return count > 0;
	}

	private boolean hasOwnerReservation(Integer eventId) {
		Long count = em.createQuery("SELECT COUNT(a) "
				+ "FROM EventCustomerAccess a WHERE a.eventId = :eventId "
				+ "AND a.accessRole = 'OWNER' "
				+ "AND a.accessStatus IN ('INVITED', 'ACTIVE')",
				Long.class).setParameter("eventId", eventId).getSingleResult();

		return count > 0;
	}

	private boolean isCustomerVisible(EventPlan plan) {
		return plan != null && plan.getCustomerPublishedAt() != null
				&& CUSTOMER_VISIBLE_STATUSES.contains(plan.getStatus());
	}

	private UserAccount requireCustomer(Integer customerId) {
		UserAccount customer = customerId == null ? null
				: accountService.findUser(customerId);

		check(customer != null
				&& IConstants.ROLE_CUSTOMER.equals(customer.getRoleName())
				&& IConstants.USER_ACTIVE.equals(customer.getStatus()),
				"Tài khoản khách hàng không hợp lệ hoặc đã bị khóa.");
		return customer;
	}

	private void requireManager(EventPlan plan, Integer actorId) {
		UserAccount actor = actorId == null ? null
				: accountService.findUser(actorId);
		boolean admin = actor != null
				&& IConstants.ROLE_ADMIN.equals(actor.getRoleName());
		boolean owner = actor != null
				&& IConstants.ROLE_OPERATOR.equals(actor.getRoleName())
				&& actorId.equals(plan.getOperatorId());

		check(actor != null && IConstants.USER_ACTIVE.equals(actor.getStatus())
				&& (admin || owner),
				"Chỉ quản trị viên hoặc điều hành phụ trách được quản lý "
				+ "quyền xem của khách hàng.");
	}
}
