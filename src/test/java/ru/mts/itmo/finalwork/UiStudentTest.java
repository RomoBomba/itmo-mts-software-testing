package ru.mts.itmo.finalwork;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("assignment")
@Tag("ui")
class UiStudentTest {

    @Test
    @Tag("smoke")
    @DisplayName("UI01: Создание, просмотр и отмена заказа в браузере")
    void UI01_createAndCancelInBrowser() throws Exception {
        try (TestSupport t = new TestSupport()) {
            Page page = t.page();
            page.getByLabel("Название заказа").fill("Ноутбук");
            page.getByLabel("Количество").fill("3");
            page.getByText("Создать заказ").click();

            assertThat(page.getByRole(AriaRole.ALERT)).hasText("Заказ создан");
            Locator row = page.locator("#orders tr").filter(new Locator.FilterOptions().setHasText("Ноутбук"));
            assertThat(row.getByText("2700")).isVisible();
            assertThat(row.getByText("NEW")).isVisible();

            row.getByText("Подробнее").click();
            Locator details = page.locator("#details");
            assertThat(details).containsText("Ноутбук");
            Order order = App.JSON.readValue(details.textContent(), Order.class);
            assertEquals(row.getAttribute("data-id"), order.id());
            assertEquals(3, order.quantity());
            assertEquals("NEW", order.status());
            assertEquals(2700, order.totalRub());

            row.getByText("Отменить").click();
            assertThat(page.getByRole(AriaRole.ALERT)).hasText("Заказ отменён");
            assertThat(row.getByText("CANCELLED")).isVisible();
            assertThat(row.getByText("Отменить")).isDisabled();
        }
    }

    @Test
    @DisplayName("UI02: При пустом названии видна ошибка сервера и список остаётся пустым")
    void UI02_showServerValidationError() throws Exception {
        try (TestSupport t = new TestSupport()) {
            Page page = t.page();
            page.getByLabel("Название заказа").fill("");
            page.getByLabel("Количество").fill("2");

            var response = page.waitForResponse(
                    r -> r.url().endsWith("/api/orders") && r.request().method().equals("POST"),
                    () -> page.getByText("Создать заказ").click());
            assertEquals(400, response.status());
            var error = App.JSON.readTree(response.text());
            assertEquals("VALIDATION", error.path("code").asText());
            String message = "Название: от 1 до 80 символов после удаления пробелов по краям";
            assertEquals(message, error.path("message").asText());
            assertThat(page.getByRole(AriaRole.ALERT)).hasText(message);
            assertThat(page.locator("#orders tr")).hasCount(0);
        }
    }
}
