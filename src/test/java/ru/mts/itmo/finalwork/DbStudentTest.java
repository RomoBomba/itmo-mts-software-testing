package ru.mts.itmo.finalwork;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
@Tag("db")
class DbStudentTest {

    @Test
    @DisplayName("DB01: В H2 сохраняются все поля созданного заказа")
    void DB01_savedOrderHasExpectedColumns() throws Exception {
        String sql = "SELECT owner, title, quantity, total_rub, status FROM orders WHERE id = ?";
        try (TestSupport t = new TestSupport();
             var connection = t.app.database().connection();
             var select = connection.prepareStatement(sql)) {
            OrderService service = new OrderService(t.app.database());
            Order order = service.create("bob", "  Тетрадь  ", 5);

            select.setString(1, order.id());
            try (var row = select.executeQuery()) {
                assertTrue(row.next(), "Заказ не найден в БД");
                assertEquals("bob", row.getString("owner"));
                assertEquals("Тетрадь", row.getString("title"));
                assertEquals(5, row.getInt("quantity"));
                assertEquals(4500, row.getInt("total_rub"));
                assertEquals("NEW", row.getString("status"));
                assertFalse(row.next());
            }
        }
    }

    @Test
    @DisplayName("DB02: Ограничение CHECK запрещает запись с нулевым количеством")
    void DB02_databaseRejectsInvalidQuantity() throws Exception {
        String sql = """
                INSERT INTO orders (id, owner, title, quantity, total_rub, status)
                VALUES (?, 'alice', 'Книга', 0, 1000, 'NEW')
                """;
        try (TestSupport t = new TestSupport();
             var connection = t.app.database().connection();
             var insert = connection.prepareStatement(sql);
             var select = connection.prepareStatement("SELECT id FROM orders WHERE id = ?")) {
            String id = UUID.randomUUID().toString();
            insert.setString(1, id);
            SQLException error = assertThrows(SQLException.class, insert::executeUpdate);
            assertEquals("23513", error.getSQLState());

            select.setString(1, id);
            try (var rows = select.executeQuery()) {
                assertFalse(rows.next(), "Заказ с количеством 0 попал в БД");
            }
        }
    }
}
