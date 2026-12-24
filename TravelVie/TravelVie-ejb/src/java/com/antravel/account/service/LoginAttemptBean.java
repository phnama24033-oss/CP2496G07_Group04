//--------------------------- MAIN ---------------------------//
//  Filename	:	LoginAttemptBean.java
//  Purpose		:	Dem lan dang nhap sai (giao dich rieng)
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.account.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;

/**
 * Ghi nhận lần đăng nhập sai trong giao dịch RIÊNG. Khi đăng nhập thất bại,
 * AccountServiceImpl ném BusinessException làm hoàn tác giao dịch chính,
 * nên bộ đếm phải lưu ở giao dịch độc lập này mới không bị mất.
 * @author Project Team
 */
@Stateless
public class LoginAttemptBean extends AbstractService {

	// Methods ---------------------------------------------------

	/**
	 * Tăng số lần sai, đủ số lần quy định thì khóa tạm.
	 * @author Project Team
	 * @param userId Mã tài khoản đăng nhập sai
	 * @return Số lần còn được thử, 0 nếu vừa bị khóa tạm
	 */
	@TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
	public int recordFailure(Integer userId) {
		UserAccount user = em.find(UserAccount.class, userId,
				LockModeType.PESSIMISTIC_WRITE);
		int failed = user.getFailedCount() + 1;

		if (failed >= IConstants.MAX_FAILED_COUNT) {
			user.setLockedUntil(LocalDateTime.now()
					.plusMinutes(IConstants.LOCK_MINUTES));
			user.setFailedCount(0);
			return 0;
		}
		user.setFailedCount(failed);
		return IConstants.MAX_FAILED_COUNT - failed;
	}
}
