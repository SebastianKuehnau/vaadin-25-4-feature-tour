package com.vaadin.devrel.featuretour.showcase.components;

import com.vaadin.browserless.BrowserlessApplicationContext;
import com.vaadin.browserless.BrowserlessUIContext;
import com.vaadin.browserless.ExecutedJavaScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class TextSelectionViewTest {

    @Autowired
    BrowserlessApplicationContext app;
    BrowserlessUIContext window;
    TextSelectionView view;

    @BeforeEach
    void open() {
        window = app.newUser().newWindow();
        view = window.navigate(TextSelectionView.class);
    }

    @AfterEach
    void closeUser() {
        window.getUser().close();
    }

    String result() {
        return window.findSpan().withTestId("version-result").getText();
    }

    @Test
    void invalid_part_is_found() {
        assertThat(TextSelectionView.firstInvalidIndex("25.4.0-rc1")).isEqualTo(-1);
        assertThat(TextSelectionView.firstInvalidIndex("25.4.0-betta2")).isEqualTo(10);
        assertThat(TextSelectionView.firstInvalidIndex("25.x")).isEqualTo(3);
    }

    @Test
    void failed_validation_selects_the_invalid_part() {
        var version = window.findTextField().withTestId("version");
        version.setValue("25.4.0-betta2");
        var executed = ExecutedJavaScript.capture(window.getUI());

        view.versionForm.validate();

        assertThat(version.component().isInvalid()).isTrue();
        assertThat(version.component().getErrorMessage()).startsWith("\"ta2\" doesn't fit");
        assertThat(result()).as("one error message, in the field").isEmpty();
        // The selection is declared JavaScript: check the call that was sent to the browser
        assertThat(executed.getExecutions(version.component()))
                .flatMap(execution -> execution.getJsCall().stream().toList()).anySatisfy(call -> {
            assertThat(call.methodName()).isEqualTo("setSelectionRange");
            assertThat(call.arguments()).containsExactly(10, 13);
        });
    }

    @Test
    void valid_version_is_saved() {
        var version = window.findTextField().withTestId("version");
        version.setValue("25.4.0-rc1");

        window.findButton().withTestId("save-version").click();

        assertThat(version.component().isInvalid()).isFalse();
        assertThat(result()).isEqualTo("✅ Saved 25.4.0-rc1");
    }

    @Test
    void editing_the_value_clears_the_previous_result() {
        var version = window.findTextField().withTestId("version");
        version.setValue("25.4.0");
        window.findButton().withTestId("save-version").click();
        assertThat(result()).isEqualTo("✅ Saved 25.4.0");

        version.setValue("25.4.1");

        assertThat(result()).isEmpty();
    }
}
