package com.antravel.catalog.service;

import java.util.List;

public interface RestaurantLocationService {

	List<RestaurantPlaceSuggestion> searchRestaurants(String query);
}
