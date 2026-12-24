package com.antravel.i18n;

import jakarta.faces.context.FacesContext;
import java.util.Locale;
import java.util.ResourceBundle;

public final class UiMessageLocalizer {

	private UiMessageLocalizer() {
	}

	public static String localize(String message) {
		if (message == null || message.isEmpty()) {
			return message;
		}
		FacesContext context = FacesContext.getCurrentInstance();
		if (context == null) {
			return message;
		}
		Locale locale = context.getViewRoot() == null
				? null : context.getViewRoot().getLocale();
		if (locale == null || !"en".equals(locale.getLanguage())) {
			return message;
		}
		ResourceBundle bundle = context.getApplication()
				.getResourceBundle(context, "msg");
		String key = "notice." + message;
		return bundle.containsKey(key) ? bundle.getString(key) : message;
	}
}
