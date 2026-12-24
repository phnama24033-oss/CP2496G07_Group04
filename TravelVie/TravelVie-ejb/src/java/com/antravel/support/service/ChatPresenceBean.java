//--------------------------- MAIN ---------------------------//
//  Filename	:	ChatPresenceBean.java
//  Purpose		:	Theo dõi người đang mở chat
//  Create date	:	14/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.service;

import jakarta.ejb.ConcurrencyManagement;
import jakarta.ejb.ConcurrencyManagementType;
import jakarta.ejb.Singleton;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Đếm số kết nối chat đang mở của từng người (một người có thể mở nhiều tab).
 * @author Project Team
 */
@Singleton
@ConcurrencyManagement(ConcurrencyManagementType.BEAN)
public class ChatPresenceBean {

	private final Map<Integer, Integer> countMap =
			new ConcurrentHashMap<Integer, Integer>();

	public void connect(Integer userId) {
		countMap.merge(userId, 1, Integer::sum);
	}

	public void disconnect(Integer userId) {
		countMap.computeIfPresent(userId, (k, v) -> v > 1 ? v - 1 : null);
	}

	public boolean isOnline(Integer userId) {
		return countMap.containsKey(userId);
	}

	public Set<Integer> findOnlineIds() {
		return new HashSet<Integer>(countMap.keySet());
	}
}
