//--------------------------- MAIN ---------------------------//
//  Filename	:	RoleAccess.java
//  Purpose		:	Bang phan quyen trang theo vai tro (dung chung)
//  Create date	:	13/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:	14/12/2026
//  Content		:	Thêm quyền chat, quản lý sự kiện
//  ChangedSign	:

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Mở trang sự kiện cho Guide, Accountant theo từng mục
//  ChangedSign	:	@event
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	26/12/2026
//  Content		:	Quyền trang cài đặt thông báo
//  ChangedSign	:	@webpush
package com.antravel.common;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Nơi DUY NHẤT khai báo trang nào vai trò nào được vào. AuthFilter dùng để
 * chặn truy cập, RoleBean dùng để ẩn/hiện menu nên hai bên không lệch nhau.
 * Người phụ trách module thêm trang mới bằng một dòng rule(...) ở khối
 * static bên dưới. Trang chưa khai báo chỉ ADMIN được vào.
 * @author Project Team
 */
public final class RoleAccess {

	private static final String ADMIN = IConstants.ROLE_ADMIN;
	private static final String OPERATOR = IConstants.ROLE_OPERATOR;
	private static final String GUIDE = IConstants.ROLE_GUIDE;
	private static final String ACCOUNTANT = IConstants.ROLE_ACCOUNTANT;
	private static final String CUSTOMER = IConstants.ROLE_CUSTOMER;

	private static final Set<String> ALL_ROLES = Set.of(ADMIN, OPERATOR,
			GUIDE, ACCOUNTANT, CUSTOMER);

	// Khóa là tiền tố đường dẫn, luật có tiền tố dài nhất được áp dụng
	private static final Map<String, Set<String>> RULES =
			new LinkedHashMap<String, Set<String>>();

	static {
		// Trang chủ theo vai trò ---------------------------------
		rule("/HM_Admin", ADMIN);
		rule("/HM_Operator", OPERATOR);
		rule("/HM_Guide", GUIDE);
		rule("/HM_Accountant", ACCOUNTANT);
		rule("/HM_Customer", CUSTOMER);

		// Tài khoản: ai đăng nhập cũng được đổi mật khẩu ---------
		rule("/AC_CNPassword", ALL_ROLES.toArray(new String[0]));

		// Thông tin cá nhân: ai đăng nhập cũng được xem và sửa của mình
		rule("/AC_Profile", ALL_ROLES.toArray(new String[0]));

		// Quản lý nhân viên và nhật ký hệ thống: chỉ ADMIN ---------
		rule("/AC_DSStaff", ADMIN);
		rule("/UI_AC_CNStaff", ADMIN);
		rule("/AC_DSResetRequest", ADMIN);
		rule("/AC_DSAudit", ADMIN);
		rule("/UI_AC_XemAudit", ADMIN);

		// Danh mục -------------------------------------------------
		rule("/DM_DSInsurance", ADMIN);
		rule("/UI_DM_CNInsurance", ADMIN);
		rule("/DM_DSPartner", ADMIN);
		rule("/UI_DM_CNPartner", ADMIN);
		rule("/DM_DSRestaurant", ADMIN);
		rule("/UI_DM_CNRestaurant", ADMIN);
		rule("/DM_", ADMIN, OPERATOR);
		rule("/UI_DM_", ADMIN, OPERATOR);

		// Đặt tour và xử lý đơn -----------------------------------
		rule("/BK_DatTour", CUSTOMER);
		rule("/BK_DatHo", OPERATOR);
		rule("/BK_PhieuGiuCho", OPERATOR);
		rule("/BK_InHoaDon", OPERATOR);
		rule("/UI_BK_GhiNhanTT", OPERATOR);
		rule("/BK_ThanhToan", CUSTOMER);
		rule("/BK_KetQuaThanhToan", CUSTOMER);
		rule("/BK_GiaoDichCuaToi", CUSTOMER);
		rule("/PAY_Gateway", CUSTOMER);
		rule("/BK_DSTheoChuyen", ADMIN, OPERATOR);
		rule("/booking/ticket-qr", CUSTOMER);
		rule("/BK_DonChoXuLy", OPERATOR);
		rule("/BK_LichSu", CUSTOMER);

		// Hợp đồng và hóa đơn -------------------------------------
		rule("/DC_HopDongCuaToi", CUSTOMER);
		rule("/DC_DSHopDong", ADMIN, ACCOUNTANT);
		rule("/DC_DSHoaDon", ADMIN, ACCOUNTANT);

		// Tài chính, đối chiếu và kê khai -------------------------
		rule("/FN_DoiChieu", ADMIN, ACCOUNTANT);
		rule("/FN_DonThanhToan", ADMIN, ACCOUNTANT);
		rule("/FN_XacNhanThanhToan", ACCOUNTANT);
		rule("/FN_GiaoDichLoi", ACCOUNTANT);
		rule("/FN_HoanTien", ACCOUNTANT);
		rule("/FN_SoThuChi", ADMIN, ACCOUNTANT);
		rule("/FN_CongNo", ADMIN, ACCOUNTANT);
		rule("/FN_KeKhaiThue", ACCOUNTANT);
		rule("/FN_ThueSuat", ACCOUNTANT);
		rule("/FN_ChinhSachHuy", ACCOUNTANT);
		rule("/FN_HoaHong", ACCOUNTANT);
		rule("/FN_BaoCaoTaiChinh", ADMIN, ACCOUNTANT);
		rule("/FN_BaoCaoDoanhThu", ADMIN, ACCOUNTANT);

		// Báo cáo quản trị và hướng dẫn viên ----------------------
		rule("/RP_DoanhThuTourCuaToi", OPERATOR);
		rule("/RP_", ADMIN);
		rule("/TR_HoaHongCuaToi", GUIDE);
		rule("/TR_LichSuDanTour", GUIDE);
		rule("/TR_DSTour", ADMIN, OPERATOR);
		rule("/UI_TR_CNTour", OPERATOR);
		rule("/TR_DSChuyen", ADMIN, OPERATOR);
		rule("/UI_TR_CNChuyen", OPERATOR);
		rule("/TR_PhanCongNhanSu", ADMIN, OPERATOR);
		rule("/TR_ChuyenDangChay", ADMIN, OPERATOR);
		rule("/TR_ThongKeTour", ADMIN, OPERATOR);
		rule("/TR_TimTour", CUSTOMER);
		rule("/TR_ChiTietTour", CUSTOMER);
		rule("/TR_LichCaNhan", GUIDE);
		rule("/TR_ThoiKhoaBieu", OPERATOR, GUIDE, ACCOUNTANT);
		rule("/TR_ThucHienTour", GUIDE);
		rule("/TR_TheoDoiTour", CUSTOMER);
		rule("/TR_QuanLyLink", CUSTOMER);
		rule("/TR_TheoDoiCongKhai", ALL_ROLES.toArray(new String[0]));
		rule("/tour-image", ALL_ROLES.toArray(new String[0]));
		rule("/DC_DSTemplate", ADMIN, OPERATOR, ACCOUNTANT);

		// Chat hỗ trợ ----------------------------------------------
		rule("/ws/chat", CUSTOMER, OPERATOR, GUIDE);
		rule("/chat-image", CUSTOMER, OPERATOR, GUIDE);
		// SOS ---------------------------------------------------------
		rule("/HT_GuiSOS", CUSTOMER);
		rule("/HT_XuLySOS", ADMIN, OPERATOR, GUIDE);
		rule("/HT_ThongBaoKhan", GUIDE);
		rule("/HT_BaoCaoSOS", ADMIN);
		// Quản lý sự kiện --------------------------------------------
		rule("/EV_", ADMIN, OPERATOR, GUIDE, ACCOUNTANT);
		rule("/EV_NgayDienRa", ADMIN, OPERATOR, GUIDE);
		rule("/EV_CongViecCuaToi", ADMIN, OPERATOR, GUIDE, ACCOUNTANT);
		rule("/EV_LichNhanSu", ADMIN, OPERATOR);
		rule("/UI_EV_", ADMIN, OPERATOR, GUIDE, ACCOUNTANT);
		rule("/EV_DSCost", ADMIN, OPERATOR, ACCOUNTANT);
		rule("/EV_DSTask", ADMIN, OPERATOR, GUIDE);
		rule("/EV_DSIncident", ADMIN, OPERATOR, GUIDE);
		rule("/EV_XemAi", ADMIN, OPERATOR);
		rule("/CUS_", CUSTOMER);

		// @webpush: ai đăng nhập cũng được cài đặt thông báo
		rule("/HT_CNThongBao", ALL_ROLES.toArray(new String[0]));
		rule("/push", ALL_ROLES.toArray(new String[0]));

		// Bài viết cẩm nang, FAQ, báo cáo nội dung và khách sạn ----
		rule("/NT_DSBaiViet", ADMIN, OPERATOR, GUIDE);
		rule("/NT_QLBaiCongDong", ADMIN, OPERATOR, GUIDE, CUSTOMER);
		rule("/NT_QlyFAQ", ADMIN);
		rule("/NT_AnhBinhLuan", ADMIN, OPERATOR);
		rule("/NT_BaoCao", ADMIN);
		rule("/DM_DSKhachSan", ADMIN);

		rule("/EV_DSYeuCauGoi", ADMIN, OPERATOR);
		rule("/EV_DSEventPackage", ADMIN, OPERATOR);
		rule("/avatar-image", ALL_ROLES.toArray(new String[0]));

		// Module khác: thêm rule("/TiềnTố", VAI_TRÒ...) tại đây ----
	}

	private RoleAccess() {
	}


	// Methods ---------------------------------------------------

	private static void rule(String prefix, String... roles) {
		RULES.put(prefix, Set.of(roles));
	}

	/**
	 * Kiểm tra vai trò có được vào trang không.
	 * @param roleName Vai trò trong session
	 * @param path Đường dẫn trang, ví dụ /DM_DSCategory.xhtml
	 * @return true nếu được vào
	 */
	public static boolean isAllowed(String roleName, String path) {
		String bestPrefix = null;

		if (roleName == null || path == null) {
			return false;
		}
		if (ADMIN.equals(roleName)) {
			return true;
		}
		for (String prefix : RULES.keySet()) {
			if (path.startsWith(prefix) && (bestPrefix == null
					|| prefix.length() > bestPrefix.length())) {
				bestPrefix = prefix;
			}
		}
		return bestPrefix != null && RULES.get(bestPrefix).contains(roleName);
	}

	/**
	 * Trang chủ riêng của từng vai trò (không có đuôi .xhtml, dùng làm
	 * outcome của JSF).
	 * @param roleName Vai trò
	 * @return Tên trang chủ, "index" nếu vai trò lạ
	 */
	public static String homePage(String roleName) {
		if (ADMIN.equals(roleName)) {
			return "HM_Admin";
		}
		if (OPERATOR.equals(roleName)) {
			return "HM_Operator";
		}
		if (GUIDE.equals(roleName)) {
			return "HM_Guide";
		}
		if (ACCOUNTANT.equals(roleName)) {
			return "HM_Accountant";
		}
		if (CUSTOMER.equals(roleName)) {
			return "HM_Customer";
		}
		return "index";
	}

	/**
	 * Trang chuyển tới sau khi đăng nhập; khách hàng trở về trang chủ chính.
	 * @param roleName Vai trò
	 * @return Tên trang sau đăng nhập
	 */
	public static String loginLandingPage(String roleName) {
		return CUSTOMER.equals(roleName) ? "index" : homePage(roleName);
	}

	/**
	 * Tên hiển thị của vai trò.
	 * @param roleName Vai trò
	 * @return Tên tiếng Việt
	 */
	public static String roleLabel(String roleName) {
		if (ADMIN.equals(roleName)) {
			return "Quản trị viên";
		}
		if (OPERATOR.equals(roleName)) {
			return "Điều hành";
		}
		if (GUIDE.equals(roleName)) {
			return "Hướng dẫn viên";
		}
		if (ACCOUNTANT.equals(roleName)) {
			return "Kế toán";
		}
		if (CUSTOMER.equals(roleName)) {
			return "Khách hàng";
		}
		return "";
	}

	/** @return true nếu là nhân viên (điều hành, HDV, kế toán) */
	public static boolean isStaff(String roleName) {
		return OPERATOR.equals(roleName)
				|| GUIDE.equals(roleName) || ACCOUNTANT.equals(roleName);
	}
}
