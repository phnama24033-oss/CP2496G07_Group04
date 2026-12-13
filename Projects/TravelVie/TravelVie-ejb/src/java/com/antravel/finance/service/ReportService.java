//--------------------------- MAIN ---------------------------//
//  Filename	:	ReportService.java
//  Purpose		:	Báo cáo tài chính và đặt tour
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.finance.service;

import jakarta.ejb.Local;
import java.time.LocalDate;
import java.util.List;

/**
 * Báo cáo tài chính và đặt tour. Module: finance. Được gọi bởi: Controller của
 * Nhân.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface ReportService {

	/**
	 * Báo cáo doanh thu
	 * @author Project Team
	 * @param fromDate Từ ngày
	 * @param toDate Đến ngày
	 * @return Danh sách dòng dữ liệu
	 */
	List<Object[]> findRevenueReport(LocalDate fromDate, LocalDate toDate);

	/**
	 * Báo cáo chi tiết đặt tour, theo tour, danh mục, hướng dẫn viên
	 * @author Project Team
	 * @param fromDate Từ ngày
	 * @param toDate Đến ngày
	 * @param tourId Mã tour
	 * @param categoryId Mã danh mục
	 * @param guideId Mã hướng dẫn viên
	 * @return Danh sách dòng dữ liệu
	 */
	List<Object[]> findBookingReport(LocalDate fromDate, LocalDate toDate,
			Integer tourId, Integer categoryId, Integer guideId);

	/**
	 * Báo cáo đơn chờ xử lý
	 * @author Project Team
	 * @return Danh sách dòng dữ liệu
	 */
	List<Object[]> findPendingBookings();

	/**
	 * Báo cáo tài chính
	 * @author Project Team
	 * @param fromDate Từ ngày
	 * @param toDate Đến ngày
	 * @return Danh sách dòng dữ liệu
	 */
	List<Object[]> findFinanceReport(LocalDate fromDate, LocalDate toDate);

	/**
	 * Người tạo tour xem doanh thu tour của mình
	 * @author Project Team
	 * @param creatorId Mã người tạo tour
	 * @param fromDate Từ ngày
	 * @param toDate Đến ngày
	 * @return Danh sách dòng dữ liệu
	 */
	List<Object[]> findCreatorRevenue(Integer creatorId, LocalDate fromDate,
			LocalDate toDate);

	/**
	 * Doanh thu từ bảo hiểm
	 * @author Project Team
	 * @param fromDate Từ ngày
	 * @param toDate Đến ngày
	 * @return Danh sách dòng dữ liệu
	 */
	List<Object[]> findInsuranceRevenue(LocalDate fromDate, LocalDate toDate);

	/**
	 * Xuất báo cáo ra tệp
	 * @author Project Team
	 * @param reportName Tên báo cáo
	 * @param fromDate Từ ngày
	 * @param toDate Đến ngày
	 * @return Nội dung tệp
	 */
	byte[] exportReport(String reportName, LocalDate fromDate,
			LocalDate toDate);
}
