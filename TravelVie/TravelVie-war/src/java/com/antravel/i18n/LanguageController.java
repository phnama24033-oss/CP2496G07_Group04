package com.antravel.i18n;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import jakarta.servlet.http.Cookie;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Named("languageController")
@RequestScoped
public class LanguageController implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final String LANGUAGE_COOKIE = "antravel_language";
	private static final int COOKIE_MAX_AGE = 31_536_000;

	private String localeCode = "en";

	@PostConstruct
	public void init() {
		FacesContext context = FacesContext.getCurrentInstance();
		ExternalContext external = context.getExternalContext();
		localeCode = resolveLocaleCode(external);
	}

	public void changeLanguage() {
		FacesContext context = FacesContext.getCurrentInstance();
		ExternalContext external = context.getExternalContext();
		localeCode = normalize(localeCode);
		if (!isSupported(localeCode)) {
			localeCode = "en";
		}
		context.getViewRoot().setLocale(Locale.forLanguageTag(localeCode));

		Map<String, Object> properties = new HashMap<>();
		String contextPath = external.getRequestContextPath();
		properties.put("path", contextPath.isEmpty() ? "/" : contextPath);
		properties.put("maxAge", COOKIE_MAX_AGE);
		properties.put("httpOnly", true);
		properties.put("secure", external.isSecure());
		external.addResponseCookie(LANGUAGE_COOKIE, localeCode, properties);
	}

	public void changeLanguageTo(String localeCode) {
		setLocaleCode(localeCode);
		changeLanguage();
	}

	public String getLocaleCode() {
		return localeCode;
	}

	public void setLocaleCode(String localeCode) {
		String normalized = normalize(localeCode);
		this.localeCode = isSupported(normalized) ? normalized : "en";
	}

	static String resolveLocaleCode(ExternalContext external) {
		Object cookieValue = external.getRequestCookieMap()
				.get(LANGUAGE_COOKIE);
		if (cookieValue instanceof Cookie) {
			String code = normalize(((Cookie) cookieValue).getValue());
			if (isSupported(code)) {
				return code;
			}
		}
		return "en";
	}

	private static String normalize(String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
	}

	private static boolean isSupported(String value) {
		return "en".equals(value) || "vi".equals(value);
	}
}
