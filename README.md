# Vaadin 25.4 Feature Tour

*A Vaadin DevRel demo app.*

A hands-on tour of [Vaadin 25.4](https://github.com/vaadin/platform/releases/tag/25.4.0): every page is a live
demo of one release feature, with the Java code behind it and a link to the documentation. The successor of the
[Vaadin 25.3 Feature Tour](https://github.com/SebastianKuehnau/vaadin-25-3-feature-tour).

Built with Vaadin Flow 25.4.0, Spring Boot 4.2 and the Aura theme.

## What's inside

| Area | Page | Feature | License |
|---|---|---|---|
| Security | Strict CSP | `vaadin.contentSecurityPolicy` = `off` / `warn` / `strict`, a legacy string `executeJs` next to its declared replacement, CSP warnings captured live | Free |
| | Declared JavaScript | `@JsDefinition` + `@JsExpression`, typed `JavaScriptResult<T>` (clipboard, a record), `DomEventFilter` + `addEventDataPath()`, old vs. new | Free |
| Flow | Media & Native Form | `Video`, `Audio`, `Source` from range-enabled `DownloadHandler`s with a live log of byte ranges, `NativeForm` login | Free |
| | Downloads Everywhere | `Download.onClick()` on a Card, `DownloadTarget.NEW_TAB`, `Button.setDownloadHandler()`, Menu Bar and Context Menu items | Free |
| | Hierarchical Menus | `@Menu(parent = ...)` and `MenuConfiguration.getMenuEntriesTree()` build this app's own side nav | Free |
| | Lifecycle Events | Request and navigation start/end with handler, outcome and duration; `vaadin-request` / `vaadin-server-message` round trips in the browser | Free |
| | Styling | `@StyleSheet(layer = "...")` losing to app styles on purpose | Free |
| | Runtime ES Modules | `@JavaScript(type = MODULE)` loads a plain ES module at runtime without Vite, `Page.addJavaScript(url, loadMode, type)` | Free |
| | Everyday API Upgrades | `ExtendedClientDetails.getZoneId()` and `getBrowserDateTime()`, `withNullSafeConverter`, `Component.findAncestor(predicate)`, `RouteConfiguration.getUrl()` with query parameters | Free |
| Components | PDF Viewer | From a URL and a `DownloadHandler`, page navigation and zoom from Java, page signals, custom toolbar button | Commercial, preview |
| | Forms: Labels Aside | `LABEL_ASIDE` on eight field types, `FormLayout.setLabelTextAlign()` | Free |
| | Multi-Select Combo Box | Select All / Select Filtered, hidden with lazy data | Free |
| | Text Selection | `setSelectionRange()` on the invalid part after validation, `selectAll()`, `setCursorPosition()` | Free |
| | Double-Click Protection | `DisableOnClickMode.UNTIL_RESPONSE` vs. no protection vs. `setDisableOnClick(true)`, with a 2 s listener | Free |
| | Smarter Grid | Multi-select by row click, `getColumnBySortProperty()`, context menu that knows the clicked column | Free |
| | Now Stable | Switch and Breadcrumbs without feature flags | Free |
| | Camera Capture | `UploadButton.setCapture()` opens the phone camera, with an `UploadDropZone` and `UploadFileList` sharing one `UploadManager` | Free |
| | Component Polish | Heading levels (Dialog, Confirm Dialog, Card), Dialog `aria-describedby`, `findTabContaining()`, `Notification.getText()`, Slider variants | Free |
| AI | AI Grid Paging | `GridAiController` paging through `QueryExecutor.executeQuery(sql, QueryPage)` and `count(sql)`, `submitDisabled` | Commercial |
| Tooling | Copilot 25.4 | Guided page: Browserless tests from the recorder, Kotlin views, auto-responsive Form Layout, Component Gallery, drilldown, optimistic updates | – |
| | Under the Hood | Hilla TypeScript in Java, leaner `vaadin-spring`, Node.js 26, Spring Boot 4.2, CDI/Quarkus versioning, breaking changes | – |

## Running the app

Requirements: Java 21 or later. Maven and Node.js are handled by the wrapper and the Vaadin plugin (it downloads
Node.js 26 into `~/.vaadin` if needed).

```bash
./mvnw
```

Then open http://localhost:8888. Set `PORT` to use a different port.

The app runs with `vaadin.contentSecurityPolicy=warn`. Switch the mode with `VAADIN_CSP`:

```bash
VAADIN_CSP=strict ./mvnw
```

Commercial features (PDF Viewer, AI Grid) ask for a Vaadin license in the browser the first time you use them. A
[free trial](https://vaadin.com/trial) works. The PDF Viewer is a preview and is enabled in
`src/main/resources/vaadin-featureflags.properties`.

### AI demos

The AI Grid page talks to an LLM through Spring AI. OpenAI is the default:

```bash
export OPENAI_API_KEY=sk-...
./mvnw
```

To use Anthropic instead:

```bash
export AI_PROVIDER=anthropic
export ANTHROPIC_API_KEY=sk-ant-...
./mvnw
```

The models are set in `application.properties` (`gpt-5.4-mini`, `claude-sonnet-5-5`). Without a key, the AI page
shows a hint instead of the live demo. The grid runs the SQL written by the LLM as a read-only H2 user. The LLM sees
the schema, never the rows. Ask for "all orders" and scroll: the paging log shows each page the grid fetches.

## Tests

```bash
./mvnw test
```

Browserless tests using the application context API instead of a base class: a
`SpringBrowserlessApplicationContext` bean (`BrowserlessContextConfiguration`) shared by the tests, and a user with a
window of its own in each test. Highlights:

- Typed locators for every lookup, such as `window.findButton().withTestId("save-version").click()` (the demo
  components have test IDs)
- `window.reload()` in the Hierarchical Menus and Lifecycle Events tests
- `roundTrip()` to run the Lifecycle dashboard's `UI.access()` refresh
- `UploadButton`, `UploadDropZone` and `UploadFileList` testers with successful, failed, aborted and rejected uploads
- Dedicated tests for Text Selection (it checks the declared `setSelectionRange` call), Button `UNTIL_RESPONSE` and
  Labels Aside
- The `QueryExecutor` paging defaults behind the AI Grid, against H2 without an LLM
- A smoke test that opens every page

## Project structure

```
src/main/java/com/vaadin/devrel/featuretour
├── base/ui              MainLayout (side nav from the menu tree + breadcrumbs), ShowcasePage, AreaPage,
│                        ShowcaseInfo, Tier badges
└── showcase
    ├── home             Overview page
    ├── security         Strict CSP, declared JavaScript
    ├── flow             Media & native form, downloads, menus, lifecycle events, styling, small API wins
    ├── components       PDF Viewer, labels aside, multi-select combo box, text selection, button, grid, ...
    ├── ai               AI Grid paging, LLM and database setup
    └── tooling          Copilot 25.4, under the hood
src/main/resources
├── META-INF/resources
│   ├── styles.css             App styles
│   ├── vaadin-blue-inter.css  Aura theme configuration (Vaadin blue accent, Inter)
│   ├── styles/                The cascade layer demo style sheet
│   ├── js/                    The runtime ES module demo
│   └── pdf/                   Sample PDF (a tagged 4-page cheat sheet)
└── media/                     Generated test video and audio for the media demo
```

Every page declares its area with `@Menu(parent = ...)` and its card text and badges with `@ShowcaseInfo`. The side
nav, the Home page and the area pages are all built from `MenuConfiguration.getMenuEntriesTree()`.

## Notes on 25.4.0

Where the release differs from its release notes, or from what you might expect:

- **The CSP property is `vaadin.contentSecurityPolicy`.** The release notes still call it `vaadin.csp`, its name in the
  betas.
- **Strict CSP also matters in development.** String JavaScript throws `ContentSecurityPolicyViolationException` in both
  modes. The browser enforces the policy in production only; in development, and with `warn`, it's sent as
  `Content-Security-Policy-Report-Only`. `FontSources` adds the origins of the app's Google font to the policy.
- **`OpenInNewTab.onClick()`** from the release notes is not public API. Use
  `Download.onClick(component, handler, DownloadTarget.NEW_TAB)`, as the Downloads page does.
- **`DatabaseProvider` is now `QueryExecutor`**, and the AI classes are named `Ai...` and `Llm...` instead of `AI...` and
  `LLM...`. The AI integration is no longer a preview, so it needs no feature flag.
- **`NavigationEndedEvent` has no duration.** The Lifecycle page pairs it with `NavigationStartedEvent` per UI.
  The first request of a page load starts before the session exists.
- **`RouteConfiguration.getUrl()` with query parameters** only exists as `getUrl(target, RouteParameters,
  QueryParameters)`; pass `RouteParameters.empty()`.
- **Browserless**: `reload()` reports the new navigation with the trigger `PROGRAMMATIC`, not `REFRESH`.
  A button locator's `click()` runs the before-response callbacks itself, so an `UNTIL_RESPONSE` button is enabled again when
  `click()` returns (the test checks the disabled state from a click listener).
- **Not verified** when this tour was upgraded to 25.4.0, because no license covering the commercial components and no
  LLM API key were available: PDF Viewer rendering, the AI Grid page, a production build
  with the commercial components (strict CSP was checked in one without them), and the Copilot features (guided page
  only).
  The paging defaults of the AI Grid are covered by `PagingQueryExecutorTest`.

## Links

- [Release notes 25.4.0](https://github.com/vaadin/platform/releases/tag/25.4.0)
- [Upgrading from 25.3 to 25.4](https://vaadin.com/docs/latest/upgrading/25-3-to-25-4)
- [Vaadin documentation](https://vaadin.com/docs/latest)
- [Vaadin 25.3 Feature Tour](https://github.com/SebastianKuehnau/vaadin-25-3-feature-tour)
