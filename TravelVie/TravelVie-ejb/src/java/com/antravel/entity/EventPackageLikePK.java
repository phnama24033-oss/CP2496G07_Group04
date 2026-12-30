package com.antravel.entity;

import java.io.Serializable;
import java.util.Objects;

/** Khoa cua bang EventPackageLike. */
public class EventPackageLikePK implements Serializable {

	private static final long serialVersionUID = 1L;

	private Integer packageId;
	private Integer userId;

	public EventPackageLikePK() {
	}

	public EventPackageLikePK(Integer packageId, Integer userId) {
		this.packageId = packageId;
		this.userId = userId;
	}

	@Override
	public boolean equals(Object other) {
		if (!(other instanceof EventPackageLikePK)) {
			return false;
		}
		EventPackageLikePK key = (EventPackageLikePK) other;
		return Objects.equals(packageId, key.packageId)
				&& Objects.equals(userId, key.userId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(packageId, userId);
	}
}
