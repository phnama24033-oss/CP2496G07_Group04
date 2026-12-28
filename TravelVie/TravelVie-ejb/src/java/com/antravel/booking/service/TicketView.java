package com.antravel.booking.service;

import java.io.Serializable;

/**
 * Vé QR của booking đã thanh toán.
 */
public final class TicketView implements Serializable {

	private static final long serialVersionUID = 1L;

	private final Integer bookingId;
	private final String verificationUrl;

	public TicketView(Integer bookingId, String verificationUrl) {
		this.bookingId = bookingId;
		this.verificationUrl = verificationUrl;
	}

	public Integer getBookingId() {
		return bookingId;
	}

	public String getVerificationUrl() {
		return verificationUrl;
	}
}
