//--------------------------- MAIN ---------------------------//
//  Filename	:	LookupServiceImpl.java
//  Purpose		:	Cai dat LookupService
//  Create date	:	19/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.common;

import com.antravel.entity.Booking;
import com.antravel.entity.DmCategory;
import com.antravel.entity.Tour;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt LookupService.
 * @author Project Team
 */
@Stateless
public class LookupServiceImpl extends AbstractService
		implements LookupService {

	@Override
	public List<Tour> findToursByCreator(Integer creatorId) {
		return em.createQuery(
				"SELECT t FROM Tour t "
				+ "WHERE t.creatorId = :creatorId "
				+ "ORDER BY t.tourName",
				Tour.class)
				.setParameter("creatorId", creatorId)
				.getResultList();
	}

	@Override
	public List<Tour> findAllTours() {
		return em.createQuery(
				"SELECT t FROM Tour t ORDER BY t.tourName",
				Tour.class).getResultList();
	}

	@Override
	public List<DmCategory> findVisibleCategories() {
		return em.createQuery(
				"SELECT c FROM DmCategory c "
				+ "WHERE c.isHidden = FALSE ORDER BY c.categoryName",
				DmCategory.class).getResultList();
	}

	@Override
	public List<String> findProvincesByPlaceType(String placeType) {
		return em.createQuery(
				"SELECT DISTINCT p.province FROM DmPlace p "
				+ "WHERE p.placeType = :placeType "
				+ "AND p.province IS NOT NULL "
				+ "ORDER BY p.province",
				String.class)
				.setParameter("placeType", placeType)
				.getResultList();
	}

	@Override
	public UserAccount findUser(Integer userId) {
		return userId == null ? null : em.find(UserAccount.class, userId);
	}

	@Override
	public Booking findBooking(Integer bookingId) {
		return bookingId == null ? null
				: em.find(Booking.class, bookingId);
	}
}
