package com.antravel.booking.service;

import jakarta.ejb.Local;

/**
 * Tạo và xác minh vé QR cho booking đã thanh toán.
 */
@Local
public interface TicketService {

	TicketView findCustomerTicket(Integer bookingId, Integer customerId);

	boolean verifyTicket(Integer bookingId, String referenceCode,
			String signature);

	boolean isTicketEnabled();
}
