//--------------------------- MAIN ---------------------------//
//  Filename	:	TourPlanRequest.java
//  Purpose		:	Tiêu chí để hệ thống gợi ý tour
//  Create date	:	31/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.common.IConstants;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Tiêu chí người tạo tour nhập. Danh mục chỉ có giá bữa ăn, nên giá xe, phòng,
 * vé là đơn giá ước tính có sẵn mức gợi ý và người dùng sửa được.
 * @author Project Team
 */
public class TourPlanRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private String tourType = IConstants.TOUR_TYPE_GROUP;
	private List<String> provinces = new ArrayList<String>();
	private Integer durationDays = 2;
	private Integer guestCount = 20;
	private BigDecimal budget;
	private LocalDate startDate;
	private BigDecimal profitRate = new BigDecimal("15");
	private BigDecimal reserveRate = new BigDecimal("5");
	private BigDecimal seatPrice = new BigDecimal("100000");
	private BigDecimal roomPrice = new BigDecimal("500000");
	private BigDecimal ticketPrice = new BigDecimal("80000");
	private BigDecimal mealPrice = new BigDecimal("150000");
	private BigDecimal otherPrice = new BigDecimal("50000");

	// Getters and Setters ----------------------------------------

	public String getTourType() {
		return tourType;
	}

	public void setTourType(String tourType) {
		this.tourType = tourType;
	}

	/**
	 * @return Các tỉnh thành muốn đi
	 */
	public List<String> getProvinces() {
		return provinces;
	}

	public void setProvinces(List<String> provinces) {
		this.provinces = provinces;
	}

	public Integer getDurationDays() {
		return durationDays;
	}

	public void setDurationDays(Integer durationDays) {
		this.durationDays = durationDays;
	}

	/**
	 * @return Số khách dự kiến trả tiền trên một chuyến
	 */
	public Integer getGuestCount() {
		return guestCount;
	}

	public void setGuestCount(Integer guestCount) {
		this.guestCount = guestCount;
	}

	/**
	 * @return Giá bán tối đa mỗi khách, null nếu không giới hạn
	 */
	public BigDecimal getBudget() {
		return budget;
	}

	public void setBudget(BigDecimal budget) {
		this.budget = budget;
	}

	/**
	 * @return Ngày đi dự kiến để kiểm tra xe và hướng dẫn viên, có thể null
	 */
	public LocalDate getStartDate() {
		return startDate;
	}

	public void setStartDate(LocalDate startDate) {
		this.startDate = startDate;
	}

	/**
	 * @return Lợi nhuận mong muốn, tính theo phần trăm giá bán
	 */
	public BigDecimal getProfitRate() {
		return profitRate;
	}

	public void setProfitRate(BigDecimal profitRate) {
		this.profitRate = profitRate;
	}

	/**
	 * @return Dự phòng phát sinh, tính theo phần trăm chi phí
	 */
	public BigDecimal getReserveRate() {
		return reserveRate;
	}

	public void setReserveRate(BigDecimal reserveRate) {
		this.reserveRate = reserveRate;
	}

	/**
	 * @return Giá thuê xe cho mỗi chỗ ngồi mỗi ngày
	 */
	public BigDecimal getSeatPrice() {
		return seatPrice;
	}

	public void setSeatPrice(BigDecimal seatPrice) {
		this.seatPrice = seatPrice;
	}

	/**
	 * @return Giá phòng đôi mỗi đêm ở mức tiêu chuẩn
	 */
	public BigDecimal getRoomPrice() {
		return roomPrice;
	}

	public void setRoomPrice(BigDecimal roomPrice) {
		this.roomPrice = roomPrice;
	}

	/**
	 * @return Giá vé trung bình mỗi điểm tham quan mỗi khách
	 */
	public BigDecimal getTicketPrice() {
		return ticketPrice;
	}

	public void setTicketPrice(BigDecimal ticketPrice) {
		this.ticketPrice = ticketPrice;
	}

	/**
	 * @return Giá bữa ăn dùng khi nhà hàng chưa có giá trong danh mục
	 */
	public BigDecimal getMealPrice() {
		return mealPrice;
	}

	public void setMealPrice(BigDecimal mealPrice) {
		this.mealPrice = mealPrice;
	}

	/**
	 * @return Chi phí khác mỗi khách mỗi ngày: nước uống, phí cầu đường
	 */
	public BigDecimal getOtherPrice() {
		return otherPrice;
	}

	public void setOtherPrice(BigDecimal otherPrice) {
		this.otherPrice = otherPrice;
	}
}
