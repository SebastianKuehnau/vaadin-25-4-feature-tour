package com.vaadin.devrel.featuretour.showcase.ai;

import com.vaadin.devrel.featuretour.base.ui.LogTable;
import com.vaadin.devrel.featuretour.base.ui.ShowcaseInfo;
import com.vaadin.devrel.featuretour.base.ui.StatusText;
import com.vaadin.devrel.featuretour.base.ui.Tier;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.ai.grid.AiDataRow;
import com.vaadin.flow.component.ai.grid.GridAiController;
import com.vaadin.flow.component.ai.orchestrator.AiOrchestrator;
import com.vaadin.flow.component.checkbox.Switch;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.messages.MessageInput;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@Route("ai-grid-paging")
@PageTitle("AI Grid Paging")
@Menu(title = "AI Grid Paging", parent = AiArea.class, order = 1)
@ShowcaseInfo(summary = "The AI Grid pages through your QueryExecutor; Message Input blocks submits while busy.",
        tiers = Tier.COMMERCIAL)
public class AiGridView extends AiPage {

    static final String SYSTEM_PROMPT = """
            You help sales managers explore their sales data. Use readable column aliases such as "Revenue (EUR)".
            Round money to whole euros. Don't add a LIMIT unless the user asks for one: the grid pages by itself.
            """;

    final Grid<AiDataRow> grid = new ResultGrid();
    final MessageInput input = new MessageInput();
    final LogTable pagingLog = new LogTable("Page requests from the grid appear here. Scroll the grid to load more.", 12);
    final StatusText status = new StatusText("ai-status");

    public AiGridView(AiSupport ai, SalesDatabase database) {
        super(ai, "AI Grid Paging",
                "The AI Grid no longer loads the whole result of the LLM's query. It pages lazily through your "
                        + "QueryExecutor, so \"show all orders\" works on large tables too.",
                "https://vaadin.com/docs/latest/flow/ai-support/ai-powered-grid",
                Tier.COMMERCIAL);

        addGridDemo(ai, database);
        addSubmitDisabledDemo();
    }

    /** Shows whatever the LLM's query returns. */
    static class ResultGrid extends Grid<AiDataRow> {
        ResultGrid() {
            setHeight("22rem");
            setEmptyStateText("Ask for example: show all orders from 2026 with the newest first");
            setTestId("ai-grid");
        }
    }

    private void addGridDemo(AiSupport ai, SalesDatabase database) {
        input.setWidthFull();
        input.setTestId("ai-input");
        pagingLog.setTestId("paging-log");

        if (ai.isConfigured()) {
            UI ui = UI.getCurrentOrThrow();
            var provider = new PagingQueryExecutor(database.readOnlyDataSource(),
                    line -> ui.access(() -> pagingLog.log(line)));
            AiOrchestrator.builder(ai.newProvider(), SYSTEM_PROMPT)
                    .withInput(input)
                    .withController(new GridAiController(grid, provider))
                    .withRequestListener(event -> status.setText("⏳ Thinking… (submit is disabled meanwhile)"))
                    .withResponseListener(event -> ui.access(() -> status.setText("✅ Done")))
                    .build();
        } else {
            input.setEnabled(false);
        }

        addDemo("Lazy loading through your QueryExecutor",
                "The sales table has 1,500 rows. Ask for all of them and scroll: the grid asks the executor for one page "
                        + "at a time and for the total count. While the LLM works, the orchestrator disables submitting.",
                new VerticalLayout(input, status, grid, pagingLog), """
                        class JdbcQueryExecutor implements QueryExecutor {
                            public String getSchema() { ... }
                            public List<Map<String, Object>> executeQuery(String sql) { ... }

                            // New defaults in 25.4, override them if your SQL dialect pages differently:
                            // **executeQuery(String sql, QueryPage page)** -> ... ORDER BY ... LIMIT ... OFFSET ...
                            // **count(String sql)**                        -> SELECT COUNT(*) FROM (sql)
                        }

                        AiOrchestrator.builder(llmProvider, SYSTEM_PROMPT)
                                .withInput(messageInput) // submit is disabled while a request runs
                                .withController(new **GridAiController(grid, queryExecutor)**)
                                .build();
                        """);
    }

    /** Message input whose submit button a switch disables, while typing still works. */
    static class BusyDemo extends VerticalLayout {
        BusyDemo() {
            var input = new MessageInput();
            input.setWidthFull();
            input.setTestId("manual-input");
            var busy = new Switch("Request running");
            busy.setTestId("busy");
            busy.addValueChangeListener(e -> input.setSubmitDisabled(e.getValue()));
            add(busy, input);
        }
    }

    private void addSubmitDisabledDemo() {
        addDemo("Message Input: submitDisabled",
                "The same API for your own flows, no LLM needed. While submitting is disabled, the user can keep typing "
                        + "the next message, unlike setEnabled(false).",
                new BusyDemo(), """
                        class BusyDemo extends VerticalLayout {
                            BusyDemo() {
                                var input = new MessageInput();
                                var busy = new Switch("Request running");
                                // Typing still works while submitting is disabled
                                busy.addValueChangeListener(e -> input.**setSubmitDisabled(e.getValue())**);
                                add(busy, input);
                            }
                        }
                        """);
    }
}
