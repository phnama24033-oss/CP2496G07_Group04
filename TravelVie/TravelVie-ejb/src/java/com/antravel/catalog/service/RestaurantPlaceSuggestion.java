package com.antravel.catalog.service;

import java.io.Serializable;
import java.math.BigDecimal;

public class RestaurantPlaceSuggestion implements Serializable {

	private static final long serialVersionUID = 1L;

	private final String name;
	private final String address;
	private final String province;
	private final String country;
	private final String phone;
	private final String cuisineType;
	private final BigDecimal latitude;
	private final BigDecimal longitude;

	public RestaurantPlaceSuggestion(String name, String address,
			String province, String country, String phone,
			String cuisineType, BigDecimal latitude,
			BigDecimal longitude) {
		this.name = name;
		this.address = address;
		this.province = province;
		this.country = country;
		this.phone = phone;
		this.cuisineType = cuisineType;
		this.latitude = latitude;
		this.longitude = longitude;
	}

	public String getName() {
		return name;
	}

	public String getAddress() {
		return address;
	}

	public String getProvince() {
		return province;
	}

	public String getCountry() {
		return country;
	}

	public String getPhone() {
		return phone;
	}

	public String getCuisineType() {
		return cuisineType;
	}

	public BigDecimal getLatitude() {
		return latitude;
	}

	public BigDecimal getLongitude() {
		return longitude;
	}
}
