package com.antravel.catalog.service;

import java.util.List;

public interface PlaceGeocodingService {

	List<LocationSuggestion> searchLocations(String query);
}
