//--------------------------- MAIN ---------------------------//
//  Filename	:	BusinessException.java
//  Purpose		:	Loi nghiep vu, hien thong bao cho nguoi dung
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.common;

import jakarta.ejb.ApplicationException;

/**
 * Lỗi nghiệp vụ: ném ra khi dữ liệu hoặc quyền không hợp lệ. Giao dịch
 * được hoàn tác và controller hiện nội dung lỗi cho người dùng.
 * @author Project Team
 */
@ApplicationException(rollback = true)
public class BusinessException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public BusinessException(String message) {
		super(message);
	}
}
