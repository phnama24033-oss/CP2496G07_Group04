package com.antravel.catalog.service;

import java.io.Serializable;
import java.math.BigDecimal;

public class LocationSuggestion implements Serializable {

	private static final long serialVersionUID = 1L;

	private final String name;
	private final String displayName;
	private final BigDecimal latitude;
	private final BigDecimal longitude;

	public LocationSuggestion(String name, String displayName,
			BigDecimal latitude, BigDecimal longitude) {
		this.name = name;
		this.displayName = displayName;
		this.latitude = latitude;
		this.longitude = longitude;
	}

	public String getName() {
		return name;
	}

	public String getDisplayName() {
		return displayName;
	}

	public BigDecimal getLatitude() {
		return latitude;
	}

	public BigDecimal getLongitude() {
		return longitude;
	}
}
