//--------------------------- MAIN ---------------------------//
//  Filename	:	PlaceServiceImpl.java
//  Purpose		:	Cai dat PlaceService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.catalog.service;

import com.antravel.entity.DmPlace;
import com.antravel.entity.DmPartner;
import com.antravel.entity.AuditLog;
import com.antravel.entity.UserAccount;
import com.antravel.entity.TourStop;
import com.antravel.entity.EventPlan;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Cài đặt PlaceService. Người phụ trách module catalog viết code trong file
 * này.
 *
 * @author Project Team
 */
@Stateless
public class PlaceServiceImpl extends AbstractCatalogImpl<DmPlace>
		implements PlaceService {

	private static final String ERROR_ACTOR_REQUIRED =
			"Không xác định được người thực hiện thao tác.";
	private static final List<String> PLACE_TYPES = List.of(
			IConstants.PLACE_ATTRACTION, IConstants.PLACE_HOTEL,
			IConstants.PLACE_VENUE, IConstants.PLACE_RESTAURANT,
			IConstants.PLACE_OTHER);

	/**
	 * Chặn các hàm dùng chung vì chữ ký không có người thực hiện, không kiểm
	 * tra quyền và ghi audit được. Dùng các thao tác có adminId tương ứng.
	 */
	@Override
	public DmPlace save(DmPlace entity) {
		throw new BusinessException(ERROR_ACTOR_REQUIRED);
	}

	@Override
	public void changeHidden(Integer id, boolean hidden) {
		throw new BusinessException(ERROR_ACTOR_REQUIRED);
	}

	@Override
	public void changePriority(Integer id, int priority) {
		throw new BusinessException(ERROR_ACTOR_REQUIRED);
	}

	@Override
	public DmPlace savePlace(Integer adminId, DmPlace p) {
		requireAdmin(adminId);
		check(p != null, "Vui lòng nhập thông tin địa điểm.");
		check(!blank(p.getPlaceType()), "Hãy chọn loại.");
		check(PLACE_TYPES.contains(p.getPlaceType()),
				"Loại địa điểm không hợp lệ.");
		check(!blank(p.getPlaceName()), "Hãy nhập tên.");
		check(!blank(p.getProvince()), "Hãy nhập tỉnh/thành.");
		check(p.getLatitude() != null && p.getLatitude().abs().doubleValue() <= 90,
				"Vĩ độ phải từ -90 đến 90.");
		check(p.getLongitude() != null && p.getLongitude().abs().doubleValue() <= 180,
				"Kinh độ phải từ -180 đến 180.");
		check(p.getCapacity() == null || p.getCapacity() > 0,
				"Sức chứa phải lớn hơn 0.");
		check(p.getPriority() != null
				&& p.getPriority() >= IConstants.MIN_PRIORITY
				&& p.getPriority() <= IConstants.MAX_PRIORITY,
				"Mức ưu tiên phải từ 1 đến 5.");
		DmPlace old = p.getPlaceId() == null ? null
				: em.find(DmPlace.class, p.getPlaceId());
		check(p.getPlaceId() == null || old != null,
				"Không tìm thấy địa điểm.");
		if (IConstants.PLACE_HOTEL.equals(p.getPlaceType())) {
			validateHotelPartner(p, old);
		}
		// Lấy dữ liệu cũ trước khi merge vì merge ghi đè lên cùng đối tượng
		String oldData = old == null ? null : placeAudit(old);
		Long duplicate = em.createQuery("SELECT COUNT(x) FROM DmPlace x "
				+ "WHERE x.placeType = :type AND LOWER(x.placeName) = :name "
				+ "AND LOWER(x.province) = :province AND x.placeId <> :id",
				Long.class)
				.setParameter("type", p.getPlaceType())
				.setParameter("name", p.getPlaceName().trim()
						.toLowerCase(java.util.Locale.ROOT))
				.setParameter("province", p.getProvince().trim()
						.toLowerCase(java.util.Locale.ROOT))
				.setParameter("id", p.getPlaceId() == null ? -1 : p.getPlaceId())
				.getSingleResult();
		check(duplicate == 0, "Địa điểm đã tồn tại tại tỉnh/thành này.");
		if (p.getIsHidden() == null) {
			p.setIsHidden(false);
		}
		DmPlace saved = em.merge(p);
		em.flush();
		writeAudit(adminId, old == null ? IConstants.ACTION_INSERT
				: IConstants.ACTION_UPDATE, saved.getPlaceId(), oldData,
				placeAudit(saved));
		return saved;
	}

	@Override
	public void deletePlace(Integer adminId, Integer placeId) {
		requireAdmin(adminId);
		DmPlace place = placeId == null ? null
				: em.find(DmPlace.class, placeId);
		check(place != null, "Không tìm thấy địa điểm.");
		String oldData = placeAudit(place);
		deleteUnusedPlace(placeId);
		writeAudit(adminId, IConstants.ACTION_DELETE, placeId, oldData, null);
	}

	@Override
	public void delete(Integer placeId) {
		throw new BusinessException(ERROR_ACTOR_REQUIRED);
	}

	private void deleteUnusedPlace(Integer placeId) {
		check(placeId != null && em.find(DmPlace.class, placeId) != null,
				"Không tìm thấy địa điểm.");
		long itineraryCount = countUsedInItineraries(placeId);
		long eventPlanCount = countUsedInEvents(placeId);
		Long eventCostCount = em.createQuery(
				"SELECT COUNT(c) FROM EventCost c "
				+ "WHERE c.placeId = :placeId", Long.class)
				.setParameter("placeId", placeId)
				.getSingleResult();
		check(itineraryCount + eventPlanCount
				+ (eventCostCount == null ? 0 : eventCostCount) == 0,
				"Địa điểm đã được sử dụng trong lịch trình hoặc sự kiện và "
				+ "không thể xóa. Hãy ẩn địa điểm để giữ dữ liệu lịch sử.");
		super.delete(placeId);
	}

	@Override
	public void changePlaceHidden(Integer adminId, Integer placeId,
			boolean hidden) {
		requireAdmin(adminId);
		DmPlace place = placeId == null ? null
				: em.find(DmPlace.class, placeId);
		check(place != null, "Không tìm thấy địa điểm.");
		int changed = em.createQuery(
				"UPDATE DmPlace p SET p.isHidden = :hidden "
				+ "WHERE p.placeId = :id AND p.isHidden = :oldHidden")
				.setParameter("hidden", hidden)
				.setParameter("id", placeId)
				.setParameter("oldHidden", !hidden)
				.executeUpdate();
		check(changed == 1, "Trạng thái địa điểm đã thay đổi. "
				+ "Vui lòng tải lại trang.");
		place.setIsHidden(hidden);
		writeAudit(adminId, IConstants.ACTION_UPDATE, placeId,
				"{\"isHidden\":" + !hidden + "}",
				"{\"isHidden\":" + hidden + "}");
	}

	/**
	 * Ghi nhật ký thay đổi địa điểm.
	 * @param adminId Người thực hiện
	 * @param action Hành động, xem IConstants.ACTION_...
	 * @param placeId Mã địa điểm
	 * @param oldData Dữ liệu cũ, null khi thêm mới
	 * @param newData Dữ liệu mới
	 */
	private void writeAudit(Integer adminId, String action, Integer placeId,
			String oldData, String newData) {
		AuditLog audit = new AuditLog();
		audit.setUserId(adminId);
		audit.setModuleName("CATALOG");
		audit.setActionName(action);
		audit.setRecordId(String.valueOf(placeId));
		audit.setOldData(oldData);
		audit.setNewData(newData);
		audit.setCreatedAt(LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh")));
		em.persist(audit);
	}

	@Override
	public List<DmPlace> findByType(String placeType, boolean includeHidden) {
		StringBuilder jpql = new StringBuilder(
				"SELECT p FROM DmPlace p WHERE p.placeType = :placeType");
		if (!includeHidden) {
			jpql.append(" AND p.isHidden = FALSE "
					+ "AND (p.partnerId IS NULL OR p.partnerId IN "
					+ "(SELECT partner.partnerId FROM DmPartner partner "
					+ "WHERE partner.isHidden = FALSE))");
		}
		jpql.append(" ORDER BY p.priority DESC, p.placeName");
		return em.createQuery(jpql.toString(), DmPlace.class)
				.setParameter("placeType", placeType)
				.getResultList();
	}

	private void validateHotelPartner(DmPlace hotel, DmPlace old) {
		check(hotel.getPartnerId() != null,
				"Vui lòng chọn đối tác khách sạn.");
		DmPartner partner = em.find(DmPartner.class, hotel.getPartnerId());
		check(partner != null
				&& IConstants.PARTNER_HOTEL.equals(partner.getPartnerType()),
				"Đối tác được chọn không thuộc lĩnh vực khách sạn.");
		if (Boolean.TRUE.equals(partner.getIsHidden())) {
			check(old != null
					&& IConstants.PLACE_HOTEL.equals(old.getPlaceType())
					&& hotel.getPartnerId().equals(old.getPartnerId()),
					"Đối tác đã ngừng hợp tác, không thể gán cho khách sạn mới.");
		}
	}

	private boolean blank(String text) {
		return text == null || text.trim().isEmpty();
	}

	@Override
	protected Class<DmPlace> getEntityClass() {
		return DmPlace.class;
	}

	@Override
	protected String getIdName() {
		return "placeId";
	}

	@Override
	public List<DmPlace> findRestaurants(Integer partnerId,
			String province, String cuisineType,
			String searchText, boolean includeHidden) {
		StringBuilder jpql = new StringBuilder(
				"SELECT p FROM DmPlace p "
				+ "WHERE p.placeType = :placeType");
		if (!includeHidden) {
			jpql.append(" AND p.isHidden = FALSE");
		}
		if (partnerId != null) {
			jpql.append(" AND p.partnerId = :partnerId");
		}
		if (province != null && !province.trim().isEmpty()) {
			jpql.append(" AND p.province = :province");
		}
		if (cuisineType != null && !cuisineType.trim().isEmpty()) {
			jpql.append(" AND p.cuisineType = :cuisineType");
		}
		if (searchText != null && !searchText.trim().isEmpty()) {
			jpql.append(" AND LOWER(p.placeName) LIKE :search");
		}
		jpql.append(" ORDER BY p.priority DESC, p.placeName");
		jakarta.persistence.TypedQuery<DmPlace> query =
				em.createQuery(jpql.toString(), DmPlace.class)
					.setParameter("placeType",
							IConstants.PLACE_RESTAURANT);
		if (partnerId != null) query.setParameter("partnerId", partnerId);
		if (province != null && !province.trim().isEmpty())
			query.setParameter("province", province);
		if (cuisineType != null && !cuisineType.trim().isEmpty())
			query.setParameter("cuisineType", cuisineType);
		if (searchText != null && !searchText.trim().isEmpty())
			query.setParameter("search",
					"%" + searchText.trim().toLowerCase(
							java.util.Locale.ROOT) + "%");
		return query.getResultList();
	}

	@Override
	public List<DmPartner> findRestaurantPartners() {
		return em.createQuery(
				"SELECT p FROM DmPartner p "
				+ "WHERE p.partnerType = :partnerType "
				+ "AND p.isHidden = FALSE "
				+ "ORDER BY p.partnerName",
				DmPartner.class)
				.setParameter("partnerType",
						IConstants.PARTNER_RESTAURANT)
				.getResultList();
	}

	@Override
	public DmPlace saveRestaurant(Integer adminId, DmPlace restaurant) {
		requireAdmin(adminId);
		check(restaurant != null,
				"Vui lòng nhập tên nhà hàng.");
		check(restaurant.getPlaceName() != null
				&& !restaurant.getPlaceName().trim().isEmpty(),
				"Vui lòng nhập tên nhà hàng.");
		check(restaurant.getPartnerId() != null,
				"Vui lòng chọn đối tác loại Nhà hàng.");
		DmPartner partner = em.find(
				DmPartner.class, restaurant.getPartnerId());
		check(partner != null,
				"Vui lòng chọn đối tác loại Nhà hàng.");
		check(IConstants.PARTNER_RESTAURANT.equals(
				partner.getPartnerType()),
				"Vui lòng chọn đối tác loại Nhà hàng.");
		check(restaurant.getProvince() != null
				&& !restaurant.getProvince().trim().isEmpty(),
				"Vui lòng chọn tỉnh/thành.");
		check(restaurant.getCuisineType() != null
				&& !restaurant.getCuisineType().trim().isEmpty(),
				"Vui lòng chọn loại ẩm thực.");
		check(restaurant.getCapacity() != null
				&& restaurant.getCapacity() > 0,
				"Sức chứa phải lớn hơn 0.");
		check(restaurant.getMealPrice() == null
				|| restaurant.getMealPrice().signum() >= 0,
				"Đơn giá suất thường phải lớn hơn hoặc bằng 0.");
		check(restaurant.getVegPrice() == null
				|| restaurant.getVegPrice().signum() >= 0,
				"Đơn giá suất chay phải lớn hơn hoặc bằng 0.");
		check(restaurant.getLatitude() != null
				&& restaurant.getLongitude() != null,
				"Vui lòng chọn hoặc nhập tọa độ.");
		check(restaurant.getLatitude().compareTo(
				new BigDecimal("-90")) >= 0
				&& restaurant.getLatitude().compareTo(
						new BigDecimal("90")) <= 0,
				"Vĩ độ phải từ -90 đến 90.");
		check(restaurant.getLongitude().compareTo(
				new BigDecimal("-180")) >= 0
				&& restaurant.getLongitude().compareTo(
						new BigDecimal("180")) <= 0,
				"Kinh độ phải từ -180 đến 180.");
		check(restaurant.getPriority() != null
				&& restaurant.getPriority() >= IConstants.MIN_PRIORITY
				&& restaurant.getPriority() <= IConstants.MAX_PRIORITY,
				"Mức ưu tiên phải từ 1 đến 5.");
		if (restaurant.getPhone() != null
				&& !restaurant.getPhone().trim().isEmpty()) {
			String phone = restaurant.getPhone().trim();
			check(phone.matches("(?<!\\S)(\\+84|0)[0-9]{9,10}(?!\\S)")
					|| phone.matches("[0-9]{10,11}"),
					"Số điện thoại không hợp lệ.");
		}
		String normalizedName = restaurant.getPlaceName().trim();
		String normalizedProvince = restaurant.getProvince().trim();
		Long duplicate = em.createQuery(
				"SELECT COUNT(p) FROM DmPlace p "
				+ "WHERE p.placeType = :placeType "
				+ "AND LOWER(p.placeName) = :name "
				+ "AND LOWER(p.province) = :province "
				+ "AND p.placeId <> :id",
				Long.class)
				.setParameter("placeType",
						IConstants.PLACE_RESTAURANT)
				.setParameter("name",
						normalizedName.toLowerCase(
								java.util.Locale.ROOT))
				.setParameter("province",
						normalizedProvince.toLowerCase(
								java.util.Locale.ROOT))
				.setParameter("id",
						restaurant.getPlaceId() == null
								? -1 : restaurant.getPlaceId())
				.getSingleResult();
		check(duplicate == null || duplicate == 0,
				"Nhà hàng '" + normalizedName
				+ "' đã tồn tại ở " + normalizedProvince + ".");
		restaurant.setPlaceName(normalizedName);
		restaurant.setProvince(normalizedProvince);
		restaurant.setPlaceType(IConstants.PLACE_RESTAURANT);
		restaurant.setCountry(restaurant.getCountry() == null
				|| restaurant.getCountry().trim().isEmpty()
				? "Việt Nam" : restaurant.getCountry().trim());
		DmPlace old = restaurant.getPlaceId() == null ? null
				: em.find(DmPlace.class, restaurant.getPlaceId());
		DmPlace saved = restaurant.getPlaceId() == null
				? restaurant : em.merge(restaurant);
		if (restaurant.getPlaceId() == null) {
			em.persist(saved);
		}
		em.flush();
		AuditLog audit = new AuditLog();
		audit.setUserId(adminId);
		audit.setModuleName("CATALOG");
		audit.setActionName(old == null
				? IConstants.ACTION_INSERT
				: IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(saved.getPlaceId()));
		audit.setOldData(old == null ? "{}" : placeAudit(old));
		audit.setNewData(placeAudit(saved));
		audit.setCreatedAt(LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh")));
		em.persist(audit);
		return saved;
	}

	@Override
	public void hideRestaurant(Integer adminId, Integer placeId,
			boolean hidden) {
		requireAdmin(adminId);
		DmPlace place = placeId == null ? null
				: em.find(DmPlace.class, placeId);
		check(place != null
				&& IConstants.PLACE_RESTAURANT.equals(place.getPlaceType()),
				"Không tìm thấy nhà hàng.");
		int changed = em.createQuery(
				"UPDATE DmPlace p SET p.isHidden = :hidden "
				+ "WHERE p.placeId = :id "
				+ "AND p.placeType = :placeType")
				.setParameter("hidden", hidden)
				.setParameter("id", placeId)
				.setParameter("placeType",
						IConstants.PLACE_RESTAURANT)
				.executeUpdate();
		check(changed == 1,
				"Không tìm thấy nhà hàng.");
		place.setIsHidden(hidden);
		AuditLog audit = new AuditLog();
		audit.setUserId(adminId);
		audit.setModuleName("CATALOG");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(placeId));
		audit.setOldData("{\"isHidden\":"
				+ (!Boolean.TRUE.equals(place.getIsHidden())) + "}");
		audit.setNewData("{\"isHidden\":" + hidden + "}");
		audit.setCreatedAt(LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh")));
		em.persist(audit);
	}

	@Override
	public DmPlace cloneRestaurant(Integer adminId, Integer placeId) {
		requireAdmin(adminId);
		DmPlace source = placeId == null ? null
				: em.find(DmPlace.class, placeId);
		check(source != null
				&& IConstants.PLACE_RESTAURANT.equals(source.getPlaceType()),
				"Không tìm thấy nhà hàng.");
		DmPlace clone = new DmPlace();
		clone.setPartnerId(source.getPartnerId());
		clone.setPlaceType(IConstants.PLACE_RESTAURANT);
		clone.setPlaceName(source.getPlaceName() + " - Sao chép");
		clone.setProvince(source.getProvince());
		clone.setCountry(source.getCountry());
		clone.setAddress(source.getAddress());
		clone.setLatitude(source.getLatitude());
		clone.setLongitude(source.getLongitude());
		clone.setCapacity(source.getCapacity());
		clone.setPhone(source.getPhone());
		clone.setCuisineType(source.getCuisineType());
		clone.setMealPrice(source.getMealPrice());
		clone.setVegPrice(source.getVegPrice());
		clone.setPriority(source.getPriority());
		clone.setIsHidden(source.getIsHidden());
		em.persist(clone);
		em.flush();
		AuditLog audit = new AuditLog();
		audit.setUserId(adminId);
		audit.setModuleName("CATALOG");
		audit.setActionName(IConstants.ACTION_INSERT);
		audit.setRecordId(String.valueOf(clone.getPlaceId()));
		audit.setOldData("{\"clonedFrom\":" + placeId + "}");
		audit.setNewData(placeAudit(clone));
		audit.setCreatedAt(LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh")));
		em.persist(audit);
		return clone;
	}

	@Override
	public long countUsedInItineraries(Integer placeId) {
		if (placeId == null) return 0;
		Long count = em.createQuery(
				"SELECT COUNT(s) FROM TourStop s "
				+ "WHERE s.placeId = :placeId",
				Long.class)
				.setParameter("placeId", placeId)
				.getSingleResult();
		return count == null ? 0 : count;
	}

	@Override
	public long countUsedInEvents(Integer placeId) {
		if (placeId == null) return 0;
		Long count = em.createQuery(
				"SELECT COUNT(e) FROM EventPlan e "
				+ "WHERE e.placeId = :placeId",
				Long.class)
				.setParameter("placeId", placeId)
				.getSingleResult();
		return count == null ? 0 : count;
	}

	@Override
	public String checkCapacity(Integer placeId, Integer seatCount) {
		DmPlace place = placeId == null ? null
				: em.find(DmPlace.class, placeId);
		if (place == null
				|| !IConstants.PLACE_RESTAURANT.equals(place.getPlaceType())
				|| Boolean.TRUE.equals(place.getIsHidden())) {
			return "Nhà hàng không khả dụng.";
		}
		if (place.getCapacity() != null
				&& seatCount != null
				&& place.getCapacity() < seatCount) {
			return "Nhà hàng này sức chứa " + place.getCapacity()
					+ " nhỏ hơn số chỗ của chuyến " + seatCount + ".";
		}
		return null;
	}

	private void requireAdmin(Integer adminId) {
		UserAccount user = adminId == null ? null
				: em.find(UserAccount.class, adminId);
		check(user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus())
				&& IConstants.ROLE_ADMIN.equals(user.getRoleName()),
				"Bạn không có quyền thực hiện thao tác này.");
	}

	private String placeAudit(DmPlace place) {
		return "{\"placeType\":\"" + jsonEscape(place.getPlaceType())
				+ "\",\"placeName\":\""
				+ jsonEscape(place.getPlaceName())
				+ "\",\"partnerId\":"
				+ (place.getPartnerId() == null ? "null"
						: place.getPartnerId())
				+ ",\"province\":\""
				+ jsonEscape(place.getProvince())
				+ "\",\"latitude\":" + place.getLatitude()
				+ ",\"longitude\":" + place.getLongitude()
				+ ",\"capacity\":"
				+ (place.getCapacity() == null ? "0"
						: place.getCapacity())
				+ ",\"isHidden\":"
				+ Boolean.TRUE.equals(place.getIsHidden()) + "}";
	}

	private String jsonEscape(String value) {
		if (value == null) return "";
		return value.replace("\\", "\\\\").replace("\"", "\\\"")
				.replace("\r", "\\r").replace("\n", "\\n");
	}
}
