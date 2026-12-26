package com.antravel.catalog.service;

import com.antravel.common.BusinessException;
import jakarta.ejb.Stateless;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.json.JsonValue;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

@Stateless
public class NominatimRestaurantLocationService
		implements RestaurantLocationService, PlaceGeocodingService {

	private static final Logger LOG =
			Logger.getLogger(NominatimRestaurantLocationService.class
					.getName());
	private static final String DEFAULT_BASE_URL =
			"https://nominatim.openstreetmap.org";
	private static final String USER_AGENT =
			"TravelVie/1.0 (+https://github.com/"
			+ "phnama24033-oss/CP2496G07_Group04)";
	private static final int MAX_RESULTS = 5;
	private static final int MAX_CACHE_ENTRIES = 200;
	private static final long CACHE_MILLIS = 12L * 60L * 60L * 1000L;
	private static final long MIN_REQUEST_INTERVAL_MILLIS = 1000L;
	private static final HttpClient CLIENT = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(5))
			.build();
	private static final ConcurrentHashMap<String, CachedResults> CACHE =
			new ConcurrentHashMap<String, CachedResults>();
	private static final ConcurrentHashMap<String,
			CachedLocationResults> LOCATION_CACHE =
					new ConcurrentHashMap<String, CachedLocationResults>();
	private static long nextRequestAt;

	@Override
	public List<RestaurantPlaceSuggestion> searchRestaurants(String query) {
		String normalizedQuery = normalizeQuery(query);
		CachedResults cached = CACHE.get(normalizedQuery);

		if (cached != null && cached.expiresAt > System.currentTimeMillis()) {
			return cached.results;
		}
		if (cached != null) {
			CACHE.remove(normalizedQuery, cached);
		}
		try {
			waitForRateLimit();
			List<RestaurantPlaceSuggestion> results =
					parseRestaurantResults(sendSearchRequest(normalizedQuery));

			if (CACHE.size() >= MAX_CACHE_ENTRIES) {
				CACHE.clear();
			}
			CACHE.put(normalizedQuery, new CachedResults(
					results, System.currentTimeMillis() + CACHE_MILLIS));
			return results;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new BusinessException(
					"Yêu cầu tìm nhà hàng đã bị gián đoạn.");
		} catch (IOException e) {
			LOG.log(Level.WARNING, "OpenStreetMap request failed: {0}",
					e.getClass().getSimpleName());
			throw new BusinessException(
					"Không kết nối được OpenStreetMap. Vui lòng thử lại.");
		}
	}

	@Override
	public List<LocationSuggestion> searchLocations(String query) {
		String normalizedQuery = normalizeLocationQuery(query);
		CachedLocationResults cached = LOCATION_CACHE.get(normalizedQuery);

		if (cached != null && cached.expiresAt > System.currentTimeMillis()) {
			return cached.results;
		}
		if (cached != null) {
			LOCATION_CACHE.remove(normalizedQuery, cached);
		}
		try {
			waitForRateLimit();
			List<LocationSuggestion> results =
					parseLocationResults(sendSearchRequest(normalizedQuery));

			if (LOCATION_CACHE.size() >= MAX_CACHE_ENTRIES) {
				LOCATION_CACHE.clear();
			}
			LOCATION_CACHE.put(normalizedQuery, new CachedLocationResults(
					results, System.currentTimeMillis() + CACHE_MILLIS));
			return results;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new BusinessException(
					"Yêu cầu tìm địa điểm đã bị gián đoạn.");
		} catch (IOException e) {
			LOG.log(Level.WARNING, "OpenStreetMap request failed: {0}",
					e.getClass().getSimpleName());
			throw new BusinessException(
					"Không kết nối được OpenStreetMap. Vui lòng thử lại.");
		}
	}

	private String normalizeQuery(String query) {
		if (query == null || query.trim().length() < 3) {
			throw new BusinessException(
					"Nhập ít nhất 3 ký tự tên địa điểm hoặc khu vực.");
		}
		String normalized = query.trim().replaceAll("\\s+", " ");
		if (normalized.length() > 120) {
			throw new BusinessException(
					"Từ khóa tìm kiếm không được vượt quá 120 ký tự.");
		}
		return normalized.toLowerCase(Locale.ROOT);
	}

	private String normalizeLocationQuery(String query) {
		if (query == null) {
			throw new BusinessException(
					"Thông tin địa điểm chưa đủ để tra cứu.");
		}
		String normalized = query.trim().replaceAll("\\s+", " ");
		if (normalized.length() < 3) {
			throw new BusinessException(
					"Thông tin địa điểm chưa đủ để tra cứu.");
		}
		if (normalized.length() > 500) {
			throw new BusinessException(
					"Thông tin tra cứu địa điểm quá dài.");
		}
		return normalized.toLowerCase(Locale.ROOT);
	}

	private String sendSearchRequest(String query)
			throws IOException, InterruptedException {
		String url = getBaseUrl() + "/search?format=jsonv2"
				+ "&addressdetails=1&extratags=1&namedetails=1"
				+ "&limit=" + MAX_RESULTS
				+ "&q=" + URLEncoder.encode(query, StandardCharsets.UTF_8);
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(10))
				.header("User-Agent", USER_AGENT)
				.header("Accept-Language", "vi,en;q=0.8")
				.GET()
				.build();
		HttpResponse<String> response = CLIENT.send(request,
				HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

		if (response.statusCode() == 429) {
			throw new BusinessException(
					"OpenStreetMap đang giới hạn yêu cầu. Vui lòng đợi rồi thử lại.");
		}
		if (response.statusCode() < 200 || response.statusCode() >= 300) {
			LOG.log(Level.WARNING, "OpenStreetMap returned HTTP {0}",
					response.statusCode());
			throw new BusinessException(
					"OpenStreetMap chưa thể tra cứu lúc này. Vui lòng thử lại sau.");
		}
		return response.body();
	}

	private List<RestaurantPlaceSuggestion> parseRestaurantResults(
			String responseBody) {
		JsonArray results;

		try (JsonReader reader = Json.createReader(
				new StringReader(responseBody))) {
			results = reader.readArray();
		} catch (RuntimeException e) {
			LOG.log(Level.WARNING, "Invalid OpenStreetMap response: {0}",
					e.getClass().getSimpleName());
			throw new BusinessException(
					"OpenStreetMap trả về dữ liệu không hợp lệ.");
		}

		List<RestaurantPlaceSuggestion> suggestions =
				new ArrayList<RestaurantPlaceSuggestion>();
		for (JsonValue value : results) {
			if (value.getValueType() != JsonValue.ValueType.OBJECT) {
				continue;
			}
			JsonObject result = value.asJsonObject();
			if (!isRestaurant(result)) {
				continue;
			}
			RestaurantPlaceSuggestion suggestion = toSuggestion(result);
			if (suggestion != null) {
				suggestions.add(suggestion);
			}
		}
		return List.copyOf(suggestions);
	}

	private List<LocationSuggestion> parseLocationResults(
			String responseBody) {
		JsonArray results;

		try (JsonReader reader = Json.createReader(
				new StringReader(responseBody))) {
			results = reader.readArray();
		} catch (RuntimeException e) {
			LOG.log(Level.WARNING, "Invalid OpenStreetMap response: {0}",
					e.getClass().getSimpleName());
			throw new BusinessException(
					"OpenStreetMap trả về dữ liệu không hợp lệ.");
		}

		List<LocationSuggestion> suggestions =
				new ArrayList<LocationSuggestion>();
		for (JsonValue value : results) {
			if (value.getValueType() != JsonValue.ValueType.OBJECT) {
				continue;
			}
			JsonObject result = value.asJsonObject();
			BigDecimal latitude = decimal(result, "lat");
			BigDecimal longitude = decimal(result, "lon");
			String displayName = text(result, "display_name");
			String name = text(result, "name");

			if (name.isEmpty()) {
				name = text(object(result, "namedetails"), "name");
			}
			if (name.isEmpty() && !displayName.isEmpty()) {
				name = displayName.split(",", 2)[0].trim();
			}
			if (latitude == null || longitude == null
					|| latitude.abs().compareTo(BigDecimal.valueOf(90)) > 0
					|| longitude.abs().compareTo(
							BigDecimal.valueOf(180)) > 0
					|| displayName.isEmpty()) {
				continue;
			}
			suggestions.add(new LocationSuggestion(name, displayName,
					latitude, longitude));
		}
		return List.copyOf(suggestions);
	}

	private boolean isRestaurant(JsonObject result) {
		String type = text(result, "type");
		String category = text(result, "category");
		if (category.isEmpty()) {
			category = text(result, "class");
		}
		return "restaurant".equalsIgnoreCase(type)
				&& ("amenity".equalsIgnoreCase(category)
						|| category.isEmpty());
	}

	private RestaurantPlaceSuggestion toSuggestion(JsonObject result) {
		JsonObject address = object(result, "address");
		JsonObject extraTags = object(result, "extratags");
		String name = text(result, "name");
		if (name.isEmpty()) {
			name = text(object(result, "namedetails"), "name");
		}
		if (name.isEmpty()) {
			return null;
		}
		String fullAddress = text(result, "display_name");

		return new RestaurantPlaceSuggestion(
				name,
				addressLine(address, fullAddress),
				firstText(address, "state", "province", "region",
						"county", "city"),
				text(address, "country"),
				normalizePhone(firstText(extraTags,
						"phone", "contact:phone")),
				cuisineCode(text(extraTags, "cuisine")),
				decimal(result, "lat"),
				decimal(result, "lon"));
	}

	private String normalizePhone(String phone) {
		String normalized = phone.replaceAll("[\\s().-]", "");
		if (normalized.matches("(?:\\+84|0)[0-9]{9,10}")
				|| normalized.matches("[0-9]{10,11}")) {
			return normalized;
		}
		return "";
	}

	private String addressLine(JsonObject address, String fallback) {
		List<String> parts = new ArrayList<String>();
		String houseNumber = text(address, "house_number");
		String road = text(address, "road");
		String locality = firstText(address, "neighbourhood", "suburb",
				"quarter", "city_district");

		if (!houseNumber.isEmpty()) {
			parts.add(houseNumber);
		}
		if (!road.isEmpty()) {
			parts.add(road);
		}
		if (!locality.isEmpty() && !locality.equalsIgnoreCase(road)) {
			parts.add(locality);
		}
		return parts.isEmpty() ? fallback : String.join(", ", parts);
	}

	private String cuisineCode(String cuisine) {
		String value = cuisine.toLowerCase(Locale.ROOT);

		if (value.contains("vegetarian") || value.contains("vegan")) {
			return "VEGETARIAN";
		}
		if (value.contains("buffet")) {
			return "BUFFET";
		}
		if (value.contains("vietnamese") || value.contains("regional")
				|| value.contains("local")) {
			return "LOCAL";
		}
		if (value.contains("european") || value.contains("italian")
				|| value.contains("french") || value.contains("spanish")) {
			return "EUROPEAN";
		}
		if (value.contains("asian") || value.contains("chinese")
				|| value.contains("japanese") || value.contains("korean")
				|| value.contains("thai") || value.contains("indian")) {
			return "ASIAN";
		}
		return "";
	}

	private BigDecimal decimal(JsonObject object, String key) {
		String value = text(object, key);
		if (value.isEmpty()) {
			return null;
		}
		try {
			return new BigDecimal(value);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private String firstText(JsonObject object, String... keys) {
		for (String key : keys) {
			String value = text(object, key);
			if (!value.isEmpty()) {
				return value;
			}
		}
		return "";
	}

	private String text(JsonObject object, String key) {
		if (object == null || !object.containsKey(key)
				|| object.get(key).getValueType()
						!= JsonValue.ValueType.STRING) {
			return "";
		}
		return object.getString(key).trim();
	}

	private JsonObject object(JsonObject object, String key) {
		if (object == null || !object.containsKey(key)
				|| object.get(key).getValueType()
						!= JsonValue.ValueType.OBJECT) {
			return null;
		}
		return object.getJsonObject(key);
	}

	private String getBaseUrl() {
		String value = System.getProperty("antravel.nominatim.baseUrl");
		if (value == null || value.trim().isEmpty()) {
			value = System.getenv("NOMINATIM_BASE_URL");
		}
		if (value == null || value.trim().isEmpty()) {
			return DEFAULT_BASE_URL;
		}
		String baseUrl = value.trim().replaceAll("/+$", "");
		URI uri;
		try {
			uri = URI.create(baseUrl);
		} catch (IllegalArgumentException e) {
			throw new BusinessException(
					"Địa chỉ dịch vụ OpenStreetMap được cấu hình không hợp lệ.");
		}
		if (!"https".equalsIgnoreCase(uri.getScheme())
				|| uri.getHost() == null || uri.getRawUserInfo() != null
				|| uri.getQuery() != null || uri.getFragment() != null) {
			throw new BusinessException(
					"Địa chỉ dịch vụ OpenStreetMap phải là URL HTTPS hợp lệ.");
		}
		return baseUrl;
	}

	private static synchronized void waitForRateLimit()
			throws InterruptedException {
		long waitMillis = nextRequestAt - System.currentTimeMillis();
		if (waitMillis > 0) {
			Thread.sleep(waitMillis);
		}
		nextRequestAt = System.currentTimeMillis()
				+ MIN_REQUEST_INTERVAL_MILLIS;
	}

	private static final class CachedResults {

		private final List<RestaurantPlaceSuggestion> results;
		private final long expiresAt;

		CachedResults(List<RestaurantPlaceSuggestion> results,
				long expiresAt) {
			this.results = results;
			this.expiresAt = expiresAt;
		}
	}

	private static final class CachedLocationResults {

		private final List<LocationSuggestion> results;
		private final long expiresAt;

		CachedLocationResults(List<LocationSuggestion> results,
				long expiresAt) {
			this.results = results;
			this.expiresAt = expiresAt;
		}
	}
}
