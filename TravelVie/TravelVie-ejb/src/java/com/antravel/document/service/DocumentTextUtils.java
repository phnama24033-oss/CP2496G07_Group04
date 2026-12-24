package com.antravel.document.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class DocumentTextUtils {

	private static final String[] ONES = {
		"", "một", "hai", "ba", "bốn", "năm", "sáu",
		"bảy", "tám", "chín"
	};

	private DocumentTextUtils() {
	}

	public static String escapeHtml(String value) {
		if (value == null) {
			return "";
		}
		return value.replace("&", "&amp;")
				.replace("<", "&lt;")
				.replace(">", "&gt;")
				.replace("\"", "&quot;")
				.replace("'", "&#x27;");
	}

	public static String formatMoney(BigDecimal amount) {
		BigDecimal value = amount == null ? BigDecimal.ZERO
				: amount.setScale(0, RoundingMode.HALF_UP);
		String digits = value.abs().toBigInteger().toString();
		StringBuilder grouped = new StringBuilder();
		for (int index = 0; index < digits.length(); index++) {
			if (index > 0 && (digits.length() - index) % 3 == 0) {
				grouped.append('.');
			}
			grouped.append(digits.charAt(index));
		}
		if (value.signum() < 0) {
			grouped.insert(0, '-');
		}
		return grouped + " ₫";
	}

	public static String formatMoneyWithoutSymbol(BigDecimal amount) {
		return formatMoney(amount).replace(" ₫", "");
	}

	public static String numberToVietnameseText(BigDecimal amount) {
		if (amount == null) {
			return "Không đồng";
		}
		long value;
		try {
			value = amount.setScale(0, RoundingMode.HALF_UP).longValueExact();
		} catch (ArithmeticException e) {
			value = amount.setScale(0, RoundingMode.HALF_UP).longValue();
		}
		if (value == 0) {
			return "Không đồng";
		}
		if (value < 0) {
			return "Âm " + numberToVietnameseText(
					BigDecimal.valueOf(-value)).toLowerCase();
		}
		return capitalize(readNumber(value) + " đồng");
	}

	public static String numberToVietnameseText(long value) {
		return numberToVietnameseText(BigDecimal.valueOf(value));
	}

	private static String readUnderOneMillion(long value) {
		if (value == 0) {
			return "";
		}
		if (value < 10) {
			return ONES[(int) value];
		}
		if (value < 100) {
			String text = ONES[(int) (value / 10)];
			if (value / 10 == 1) {
				text = "mười";
			} else {
				text += " mươi";
			}
			int unit = (int) (value % 10);
			if (unit == 1) {
				text += " mốt";
			} else if (unit == 4) {
				text += " tư";
			} else if (unit == 5) {
				text += " lăm";
			} else if (unit > 0) {
				text += " " + ONES[unit];
			}
			return text;
		}
		if (value < 1000) {
			long hundreds = value / 100;
			long rest = value % 100;
			String text = ONES[(int) hundreds] + " trăm";
			if (rest == 0) {
				return text;
			}
			return text + " " + (rest < 10 ? "lẻ " : "")
					+ readUnderOneMillion(rest);
		}
		if (value < 1_000_000) {
			long thousands = value / 1000;
			long rest = value % 1000;
			String text = readUnderOneMillion(thousands) + " nghìn";
			if (rest == 0) {
				return text;
			}
			return text + " " + readUnderOneMillion(rest);
		}
		return "";
	}

	private static String readNumber(long value) {
		if (value == 0) {
			return "";
		}
		String text = "";
		long billions = value / 1_000_000_000L;
		value %= 1_000_000_000L;
		if (billions > 0) {
			text += readUnderOneMillion(billions) + " tỷ ";
		}
		long millions = value / 1_000_000L;
		value %= 1_000_000L;
		if (millions > 0) {
			text += readUnderOneMillion(millions) + " triệu ";
		}
		long thousands = value / 1000L;
		long remainder = value % 1000L;
		if (thousands > 0) {
			text += readUnderOneMillion(thousands) + " nghìn ";
		}
		if (remainder > 0) {
			text += readUnderOneMillion(remainder);
		}
		return text.trim();
	}

	private static String capitalize(String value) {
		if (value == null || value.isEmpty()) {
			return value;
		}
		return Character.toUpperCase(value.charAt(0)) + value.substring(1);
	}

}
