//--------------------------- MAIN ---------------------------//
//  Filename	:	GuestLimiter.java
//  Purpose		:	Chống gửi dồn dập từ khách vãng lai
//  Create date	:	24/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.socket;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Đếm trong bộ nhớ: 8 tin mỗi 10 giây cho một phiên, 5 phiên mới mỗi giờ
 * cho một địa chỉ IP.
 * @author Project Team
 */
public final class GuestLimiter {

	public static final int MAX_LENGTH = 500;
	private static final Map<String, Deque<Long>> HIT_MAP =
			new ConcurrentHashMap<String, Deque<Long>>();

	private GuestLimiter() {
	}

	public static boolean allowMessage(int requestId) {
		return allow("m" + requestId, 8, 10_000L);
	}

	public static boolean allowOpen(String address) {
		return allow("o" + address, 5, 3_600_000L);
	}

	private static boolean allow(String key, int max, long window) {
		long now = System.currentTimeMillis();
		Deque<Long> hits = HIT_MAP.computeIfAbsent(key,
				k -> new ArrayDeque<Long>());
		synchronized (hits) {
			while (!hits.isEmpty() && now - hits.peekFirst() > window) {
				hits.pollFirst();
			}
			if (hits.size() >= max) {
				return false;
			}
			hits.addLast(now);
			return true;
		}
	}
}
