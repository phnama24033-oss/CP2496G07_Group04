//--------------------------- MAIN ---------------------------//
//  Filename	:	AuditController.java
//  Purpose		:	Backing bean nhat ky thay doi du lieu
//  Create date	:	14/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.account.controller;

import com.antravel.account.service.AccountService;
import com.antravel.account.service.AuditService;
import com.antravel.common.BaseController;
import com.antravel.entity.AuditLog;
import com.antravel.entity.UserAccount;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Backing bean của AC_DSAudit.xhtml và UI_AC_XemAudit.xhtml: Admin xem và
 * lọc nhật ký thay đổi dữ liệu, xem dữ liệu trước và sau khi sửa.
 * @author Project Team
 */
@Named
@ViewScoped
public class AuditController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private AuditService auditService;

	@EJB
	private AccountService accountService;

	private List<AuditLog> logList = new ArrayList<AuditLog>();
	private List<UserAccount> userList = new ArrayList<UserAccount>();
	private List<String> moduleList = new ArrayList<String>();
	private Map<Integer, String> userNameMap = new HashMap<Integer, String>();
	private AuditLog selectedLog;
	private Integer filterUserId;
	private String filterModule;
	private String filterAction;
	private LocalDateTime fromTime;
	private LocalDateTime toTime;
	private boolean showDetail;


	// Constructors -------------------------------------------------

	public AuditController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	@PostConstruct
	public void init() {
		userList = accountService.findUsers(null);
		for (UserAccount user : userList) {
			userNameMap.put(user.getUserId(), user.getFullName());
		}
		moduleList = auditService.findModuleNames();
		loadLogList();
	}

	/**
	 * Khi người dùng nhấn nút Tìm
	 * @author Project Team
	 */
	public void actionSearch() {
		if (fromTime != null && toTime != null && toTime.isBefore(fromTime)) {
			addError("Thời điểm kết thúc phải sau thời điểm bắt đầu.");
			return;
		}
		showDetail = false;
		loadLogList();
	}

	/**
	 * Khi người dùng nhấn nút Xóa lọc
	 * @author Project Team
	 */
	public void actionClearFilter() {
		filterUserId = null;
		filterModule = null;
		filterAction = null;
		fromTime = null;
		toTime = null;
		showDetail = false;
		loadLogList();
	}

	/**
	 * Khi người dùng nhấn nút Xem
	 * @author Project Team
	 * @param log Dòng được chọn
	 */
	public void preViewLog(AuditLog log) {
		boolean found = runAction(() ->
				selectedLog = auditService.findLog(log.getLogId()), null);

		showDetail = found;
	}

	public void actionCloseDetail() {
		showDetail = false;
	}


	// Methods ---------------------------------------------------

	/**
	 * @param userId Mã người thực hiện
	 * @return Họ tên, hoặc mã nếu không tìm thấy
	 */
	public String getUserName(Integer userId) {
		String name = userNameMap.get(userId);

		return name == null ? "#" + userId : name;
	}

	private void loadLogList() {
		logList = auditService.findLogs(filterUserId, filterModule,
				filterAction, fromTime, toTime);
	}


	// Getters and Setters ----------------------------------------

	public List<AuditLog> getLogList() {
		return logList;
	}

	public List<UserAccount> getUserList() {
		return userList;
	}

	public List<String> getModuleList() {
		return moduleList;
	}

	public AuditLog getSelectedLog() {
		return selectedLog;
	}

	public boolean getShowDetail() {
		return showDetail;
	}

	public Integer getFilterUserId() {
		return filterUserId;
	}

	public void setFilterUserId(Integer filterUserId) {
		this.filterUserId = filterUserId;
	}

	public String getFilterModule() {
		return filterModule;
	}

	public void setFilterModule(String filterModule) {
		this.filterModule = filterModule;
	}

	public String getFilterAction() {
		return filterAction;
	}

	public void setFilterAction(String filterAction) {
		this.filterAction = filterAction;
	}

	public LocalDateTime getFromTime() {
		return fromTime;
	}

	public void setFromTime(LocalDateTime fromTime) {
		this.fromTime = fromTime;
	}

	public LocalDateTime getToTime() {
		return toTime;
	}

	public void setToTime(LocalDateTime toTime) {
		this.toTime = toTime;
	}
}
