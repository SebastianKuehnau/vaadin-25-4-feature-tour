package com.vaadin.devrel.featuretour.showcase.security;

import com.vaadin.flow.server.ContentSecurityPolicy;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/**
 * The theme loads the Inter font from Google Fonts. The default policy only
 * allows the app's own origin, so the font's origins are added to it.
 */
@Component
public class FontSources implements VaadinServiceInitListener {

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(response -> {
            ContentSecurityPolicy policy = response.getContentSecurityPolicy();
            // null when vaadin.contentSecurityPolicy is off
            if (policy != null) {
                policy.addSources("style-src", "https://fonts.googleapis.com");
                policy.addSources("font-src", "https://fonts.gstatic.com");
            }
        });
    }
}
