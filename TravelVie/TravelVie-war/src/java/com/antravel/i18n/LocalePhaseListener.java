package com.antravel.i18n;

import jakarta.faces.context.FacesContext;
import jakarta.faces.event.PhaseEvent;
import jakarta.faces.event.PhaseId;
import jakarta.faces.event.PhaseListener;
import java.io.Serializable;
import java.util.Locale;

public class LocalePhaseListener implements PhaseListener, Serializable {

	private static final long serialVersionUID = 1L;

	@Override
	public void afterPhase(PhaseEvent event) {
		FacesContext context = event.getFacesContext();
		if (context.getViewRoot() != null) {
			String language = LanguageController.resolveLocaleCode(
					context.getExternalContext());
			context.getViewRoot().setLocale(Locale.forLanguageTag(language));
		}
	}

	@Override
	public void beforePhase(PhaseEvent event) {
	}

	@Override
	public PhaseId getPhaseId() {
		return PhaseId.RESTORE_VIEW;
	}
}
