//--------------------------- MAIN ---------------------------//
//  Filename	:	PushMessage.java
//  Purpose		:	Mot thong bao dang cho gui toi mot thiet bi
//  Create date	:	26/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.service;

/**
 * Dữ liệu cần để đẩy một thông báo tới một thiết bị.
 * @author Project Team
 * @param subscriptionId Mã đăng ký của thiết bị
 * @param endpoint Địa chỉ đẩy
 * @param publicKey Khóa công khai của thiết bị
 * @param authKey Khóa xác thực của thiết bị
 * @param payload Nội dung JSON
 * @param urgent true nếu là SOS
 */
public record PushMessage(Integer subscriptionId, String endpoint,
		String publicKey, String authKey, String payload, boolean urgent) {
}
