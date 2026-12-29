package com.antravel.tour.service;

import com.antravel.entity.Departure;
import java.io.Serializable;

/**
 * [LIÊN KẾT CHỨC NĂNG - LOAN] Dữ liệu tổng hợp Departure + Tour + số chỗ,
 * do DepartureServiceImpl tạo và TR_DSChuyen.xhtml hiển thị.
 */
public final class DepartureView implements Serializable {

	private static final long serialVersionUID = 1L;
	private final Departure departure;
	private final String tourName;
	private final int soldCount;
	private final int freeCount;

	public DepartureView(Departure departure, String tourName,
			int soldCount, int freeCount) {
		this.departure = departure;
		this.tourName = tourName;
		this.soldCount = soldCount;
		this.freeCount = freeCount;
	}

	public Departure getDeparture() { return departure; }
	public String getTourName() { return tourName; }
	public int getSoldCount() { return soldCount; }
	public int getFreeCount() { return freeCount; }
}
