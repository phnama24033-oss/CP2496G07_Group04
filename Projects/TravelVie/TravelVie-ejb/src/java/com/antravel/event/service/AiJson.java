//--------------------------- MAIN ---------------------------//
//  Filename	:	AiJson.java
//  Purpose		:	Đọc và ghi JSON nhỏ gọn cho phần trả lời của AI
//  Create date	:	16/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	16/12/2026
//  Content		:	Tích hợp AI Gemini hỗ trợ tổ chức sự kiện
//  ChangedSign	:	@event
package com.antravel.event.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bộ đọc/ghi JSON nhỏ gọn, không phụ thuộc thư viện ngoài. Đọc ra
 * Map (object), List (array), String, BigDecimal, Boolean hoặc null.
 * @author Project Team
 */
public final class AiJson {

	private static final int MAX_DEPTH = 40;

	private final String text;
	private int pos;

	private AiJson(String text) {
		this.text = text;
	}


	// Methods ---------------------------------------------------

	/**
	 * Đọc một chuỗi JSON.
	 * @author Project Team
	 * @param json Chuỗi JSON
	 * @return Map, List, String, BigDecimal, Boolean hoặc null
	 * @throws IllegalArgumentException khi JSON sai cú pháp
	 */
	public static Object parse(String json) {
		AiJson reader = new AiJson(json == null ? "" : json.trim());
		Object value = reader.readValue(0);

		reader.skipSpace();
		if (reader.pos < reader.text.length()) {
			throw reader.error("Còn ký tự thừa");
		}
		return value;
	}

	/**
	 * Ghi một giá trị ra chuỗi JSON.
	 * @author Project Team
	 * @param value Map, List, String, Number, Boolean hoặc null
	 * @return Chuỗi JSON
	 */
	public static String write(Object value) {
		StringBuilder out = new StringBuilder();

		writeValue(value, out);
		return out.toString();
	}

	/**
	 * Lấy object con từ Map.
	 * @author Project Team
	 * @param value Giá trị bất kỳ
	 * @return Map, rỗng nếu không phải object
	 */
	@SuppressWarnings("unchecked")
	public static Map<String, Object> asMap(Object value) {
		if (value instanceof Map) {
			return (Map<String, Object>) value;
		}
		return new LinkedHashMap<String, Object>();
	}

	/**
	 * Lấy mảng từ giá trị.
	 * @author Project Team
	 * @param value Giá trị bất kỳ
	 * @return List, rỗng nếu không phải mảng
	 */
	@SuppressWarnings("unchecked")
	public static List<Object> asList(Object value) {
		if (value instanceof List) {
			return (List<Object>) value;
		}
		return new ArrayList<Object>();
	}

	/**
	 * Lấy chuỗi đã cắt khoảng trắng.
	 * @author Project Team
	 * @param map Object nguồn
	 * @param key Tên trường
	 * @return Chuỗi, rỗng nếu không có
	 */
	public static String text(Map<String, Object> map, String key) {
		Object value = map.get(key);

		if (value == null) {
			return "";
		}
		return String.valueOf(value).trim();
	}

	/**
	 * Lấy số nguyên, sai kiểu thì trả mặc định.
	 * @author Project Team
	 * @param map Object nguồn
	 * @param key Tên trường
	 * @param fallback Giá trị mặc định
	 * @return Số nguyên
	 */
	public static long number(Map<String, Object> map, String key,
			long fallback) {
		Object value = map.get(key);

		if (value instanceof BigDecimal) {
			return ((BigDecimal) value).longValue();
		}
		if (value instanceof String) {
			try {
				return new BigDecimal(((String) value).trim()).longValue();
			} catch (NumberFormatException e) {
				return fallback;
			}
		}
		return fallback;
	}


	// Private methods -------------------------------------------

	private Object readValue(int depth) {
		char ch = 0;

		check(depth <= MAX_DEPTH, "JSON lồng quá sâu");
		skipSpace();
		check(pos < text.length(), "JSON bị cụt");
		ch = text.charAt(pos);
		if (ch == '{') {
			return readObject(depth);
		}
		if (ch == '[') {
			return readArray(depth);
		}
		if (ch == '"') {
			return readString();
		}
		if (text.startsWith("true", pos)) {
			pos += 4;
			return Boolean.TRUE;
		}
		if (text.startsWith("false", pos)) {
			pos += 5;
			return Boolean.FALSE;
		}
		if (text.startsWith("null", pos)) {
			pos += 4;
			return null;
		}
		return readNumber();
	}

	private Map<String, Object> readObject(int depth) {
		Map<String, Object> map = new LinkedHashMap<String, Object>();
		String key = null;

		pos++;
		skipSpace();
		if (peek() == '}') {
			pos++;
			return map;
		}
		while (true) {
			skipSpace();
			check(peek() == '"', "Thiếu tên trường");
			key = readString();
			skipSpace();
			check(peek() == ':', "Thiếu dấu hai chấm");
			pos++;
			map.put(key, readValue(depth + 1));
			skipSpace();
			if (peek() == ',') {
				pos++;
				continue;
			}
			check(peek() == '}', "Object chưa đóng");
			pos++;
			return map;
		}
	}

	private List<Object> readArray(int depth) {
		List<Object> list = new ArrayList<Object>();

		pos++;
		skipSpace();
		if (peek() == ']') {
			pos++;
			return list;
		}
		while (true) {
			list.add(readValue(depth + 1));
			skipSpace();
			if (peek() == ',') {
				pos++;
				continue;
			}
			check(peek() == ']', "Mảng chưa đóng");
			pos++;
			return list;
		}
	}

	private String readString() {
		StringBuilder out = new StringBuilder();
		char ch = 0;

		pos++;
		while (pos < text.length()) {
			ch = text.charAt(pos++);
			if (ch == '"') {
				return out.toString();
			}
			if (ch != '\\') {
				out.append(ch);
				continue;
			}
			check(pos < text.length(), "Chuỗi bị cụt");
			ch = text.charAt(pos++);
			switch (ch) {
			case 'n':
				out.append('\n');
				break;
			case 't':
				out.append('\t');
				break;
			case 'r':
				out.append('\r');
				break;
			case 'b':
				out.append('\b');
				break;
			case 'f':
				out.append('\f');
				break;
			case 'u':
				check(pos + 4 <= text.length(), "Mã \\u bị cụt");
				out.append((char) parseHex(text.substring(pos, pos + 4)));
				pos += 4;
				break;
			default:
				out.append(ch);
				break;
			}
		}
		throw error("Chuỗi chưa đóng");
	}

	private int parseHex(String hex) {
		try {
			return Integer.parseInt(hex, 16);
		} catch (NumberFormatException e) {
			throw error("Mã \\u sai");
		}
	}

	private BigDecimal readNumber() {
		int begin = pos;

		while (pos < text.length()
				&& "+-0123456789.eE".indexOf(text.charAt(pos)) >= 0) {
			pos++;
		}
		check(pos > begin, "Giá trị không hợp lệ");
		try {
			return new BigDecimal(text.substring(begin, pos));
		} catch (NumberFormatException e) {
			throw error("Số không hợp lệ");
		}
	}

	private void skipSpace() {
		while (pos < text.length()
				&& Character.isWhitespace(text.charAt(pos))) {
			pos++;
		}
	}

	private char peek() {
		return pos < text.length() ? text.charAt(pos) : 0;
	}

	private void check(boolean valid, String message) {
		if (!valid) {
			throw error(message);
		}
	}

	private IllegalArgumentException error(String message) {
		return new IllegalArgumentException(message + " (vị trí " + pos + ")");
	}

	private static void writeValue(Object value, StringBuilder out) {
		boolean first = true;

		if (value == null) {
			out.append("null");
		} else if (value instanceof Map) {
			out.append('{');
			for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
				if (!first) {
					out.append(',');
				}
				first = false;
				writeString(String.valueOf(entry.getKey()), out);
				out.append(':');
				writeValue(entry.getValue(), out);
			}
			out.append('}');
		} else if (value instanceof List) {
			out.append('[');
			for (Object item : (List<?>) value) {
				if (!first) {
					out.append(',');
				}
				first = false;
				writeValue(item, out);
			}
			out.append(']');
		} else if (value instanceof Number || value instanceof Boolean) {
			out.append(value);
		} else {
			writeString(String.valueOf(value), out);
		}
	}

	private static void writeString(String value, StringBuilder out) {
		char ch = 0;

		out.append('"');
		for (int i = 0; i < value.length(); i++) {
			ch = value.charAt(i);
			switch (ch) {
			case '"':
				out.append("\\\"");
				break;
			case '\\':
				out.append("\\\\");
				break;
			case '\n':
				out.append("\\n");
				break;
			case '\r':
				out.append("\\r");
				break;
			case '\t':
				out.append("\\t");
				break;
			default:
				if (ch < 0x20) {
					out.append(String.format("\\u%04x", (int) ch));
				} else {
					out.append(ch);
				}
				break;
			}
		}
		out.append('"');
	}
}
