package com.vaadin.devrel.featuretour.showcase.security;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import com.vaadin.devrel.featuretour.base.ui.LogTable;
import com.vaadin.devrel.featuretour.base.ui.ShowcaseInfo;
import com.vaadin.devrel.featuretour.base.ui.ShowcasePage;
import com.vaadin.devrel.featuretour.base.ui.StatusText;
import com.vaadin.devrel.featuretour.base.ui.Tier;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.Table;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.ContentSecurityPolicyMode;
import com.vaadin.flow.server.ContentSecurityPolicyViolationException;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.shared.Registration;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

@Route("strict-csp")
@PageTitle("Strict CSP")
@Menu(title = "Strict CSP", parent = SecurityArea.class, order = 1)
@ShowcaseInfo(summary = "vaadin.contentSecurityPolicy=off|warn|strict: find and remove JavaScript sent as strings.", tiers = Tier.FREE)
public class StrictCspView extends ShowcasePage {

    /** The logger that WARN mode writes to. */
    static final String REPORTER = "com.vaadin.flow.internal.ContentSecurityPolicyViolationReporter";

    @JsDefinition
    public interface TextJs extends JsInvokers {
        @JsExpression("this.textContent = $0")
        void setText(String text);
    }

    final Span target = new Span("Waiting for JavaScript…");
    final StatusText status = new StatusText("csp-status");
    final WarningLog warnings = new WarningLog();

    public StrictCspView() {
        super("Strict CSP",
                "Flow can now run under a nonce-based Content-Security-Policy without 'unsafe-eval'. "
                        + "Set vaadin.contentSecurityPolicy=warn to find every call that sends JavaScript as a string, fix them, then switch to strict.",
                "https://vaadin.com/docs/latest/flow/security/protections/content-security-policy");

        addModeDemo();
        addLegacyDemo();
        addNote("Strict mode is a preview. Chart options that take a JavaScript function as a string throw: use a format "
                + "string or a ChartFunction. Add-ons that send strings throw too, unless you declare their strings in a "
                + "@JsStringFallback interface. Run with warn first, then test a production build in strict mode.");
    }

    /** The configured CSP mode as a colored badge. */
    static class ModeBadge extends Badge {
        ModeBadge(ContentSecurityPolicyMode mode) {
            super("vaadin.contentSecurityPolicy=" + mode.name().toLowerCase());
            addThemeVariants(switch (mode) {
                case OFF -> BadgeVariant.CONTRAST;
                case WARN -> BadgeVariant.WARNING;
                case STRICT -> BadgeVariant.SUCCESS;
            });
        }
    }

    /** What each mode does, in development and in production. */
    static class ModeTable extends Table {
        ModeTable() {
            addClassName("csp-table");
            addHeaderRow("Mode", "JavaScript sent as a string", "Header");
            addRowWithHeader("off", "Default. Runs, nothing is checked.", "No header.");
            addRowWithHeader("warn",
                    "Runs, and each call site is logged once with a stack trace to your code.",
                    "Content-Security-Policy-Report-Only: the browser console lists what would be blocked.");
            addRowWithHeader("strict", "Throws ContentSecurityPolicyViolationException, in development mode too.",
                    "Enforced in production, report-only in development.");
        }
    }

    private void addModeDemo() {
        var config = VaadinService.getCurrent().getDeploymentConfiguration();
        var mode = new StatusText("csp-mode", (config.isProductionMode() ? "Production" : "Development")
                + " mode. Restart with VAADIN_CSP=off|warn|strict to switch.");

        addDemo("The current mode",
                "The mode applies to development and production alike. The only difference is in strict mode: "
                        + "the browser enforces the nonce-based policy in production, and only reports in development.",
                new VerticalLayout(new FlexLayout(new ModeBadge(config.getContentSecurityPolicyMode())), mode, new ModeTable()), """
                        # application.properties
                        **vaadin.contentSecurityPolicy=warn**

                        ContentSecurityPolicyMode mode = VaadinService.getCurrent()
                                .getDeploymentConfiguration().**getContentSecurityPolicyMode()**; // OFF, WARN or STRICT

                        // Allow another origin. This app loads its font from Google Fonts:
                        event.addIndexHtmlRequestListener(response -> {
                            ContentSecurityPolicy policy = response.**getContentSecurityPolicy()**; // null when off
                            if (policy != null) {
                                policy.**addSources("font-src", "https://fonts.gstatic.com")**;
                            }
                        });
                        """);
    }

    /** Sends JavaScript as a string, which a strict policy blocks. */
    class LegacyButton extends Button {
        LegacyButton() {
            super("Legacy: executeJs(String)");
            setTestId("csp-legacy");
            addClickListener(e -> {
                try {
                    target.getElement().executeJs("this.textContent = $0", "Set by a string, compiled in the browser");
                    status.setText("Ran. In warn mode the first call from this line is logged below.");
                } catch (ContentSecurityPolicyViolationException violation) {
                    status.setText("Blocked: " + violation.getClass().getSimpleName() + " (strict mode)");
                }
            });
        }
    }

    /** Calls JavaScript that was collected into the bundle at build time. */
    class DeclaredButton extends Button {
        DeclaredButton() {
            super("Declared: executeJs(TextJs.class)");
            setTestId("csp-declared");
            addClickListener(e -> {
                target.getElement().executeJs(TextJs.class).setText("Set by declared JavaScript from the bundle");
                status.setText("Ran. Declared JavaScript is never reported: nothing is compiled in the browser.");
            });
        }
    }

    private void addLegacyDemo() {
        target.setTestId("csp-target");
        target.addClassName("csp-target");

        var buttons = new FlexLayout(new LegacyButton(), new DeclaredButton());
        buttons.addClassName("showcase-row");
        addDemo("A legacy call next to its declared replacement",
                "Both buttons set the text below. The first sends JavaScript as a string, which a strict policy blocks. "
                        + "The second calls an interface method whose JavaScript is collected into the bundle at build time. "
                        + "Warnings from the CSP reporter's logger appear below as they are logged.",
                new VerticalLayout(buttons, target, status, warnings), """
                        class LegacyButton extends Button {
                            LegacyButton() {
                                super("Legacy: executeJs(String)");
                                // Compiled from a string in the browser: blocked by a strict policy
                                addClickListener(e -> target.getElement().executeJs("this.textContent = $0", text));
                            }
                        }

                        **@JsDefinition**
                        public interface TextJs extends JsInvokers {
                            **@JsExpression("this.textContent = $0")**
                            void setText(String text);
                        }

                        class DeclaredButton extends Button {
                            DeclaredButton() {
                                super("Declared: executeJs(TextJs.class)");
                                // Bundled at build time, called by id
                                addClickListener(e -> target.getElement().**executeJs(TextJs.class).setText(text)**);
                            }
                        }
                        """);
    }

    /** Shows what WARN mode logs while it is attached: time, level and the call site in your code. */
    static class WarningLog extends LogTable {
        WarningLog() {
            super("No warnings captured yet.");
            addClassName("csp-warnings");
            whenAttached(this::captureWarnings);
        }

        private Registration captureWarnings(UI ui) {
            var logger = (Logger) LoggerFactory.getLogger(REPORTER);
            var appender = new AppenderBase<ILoggingEvent>() {
                @Override
                protected void append(ILoggingEvent event) {
                    String callSite = event.getThrowableProxy() == null ? "" : Arrays.stream(
                                    event.getThrowableProxy().getStackTraceElementProxyArray())
                            .map(frame -> frame.getStackTraceElement())
                            .filter(frame -> !frame.getClassName().startsWith("com.vaadin.flow."))
                            .findFirst().map(StackTraceElement::toString).orElse("Vaadin internals");
                    ui.access(() -> log("WARN", callSite));
                }
            };
            appender.setContext(logger.getLoggerContext());
            appender.start();
            logger.addAppender(appender);
            return () -> {
                logger.detachAppender(appender);
                appender.stop();
            };
        }
    }
}
