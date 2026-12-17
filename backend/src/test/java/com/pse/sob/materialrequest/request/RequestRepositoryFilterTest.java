package com.pse.sob.materialrequest.request;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;

class RequestRepositoryFilterTest {
    @Test
    void filtersAcrossTheDatabaseBeforePaginationUsingPhnomPenhDates() {
        var jdbc = mock(JdbcTemplate.class);
        new RequestRepository(jdbc).list("PENDING", "Teacher A",
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 11), 2, 20);

        var sql = ArgumentCaptor.forClass(String.class);
        var arguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).queryForList(sql.capture(), arguments.capture());
        assertTrue(sql.getValue().contains("r.status = ?"));
        assertTrue(sql.getValue().contains("LOWER(u.full_name) LIKE ?"));
        assertTrue(sql.getValue().contains("r.created_at >= ?"));
        assertTrue(sql.getValue().contains("r.created_at < ?"));
        assertTrue(sql.getValue().contains("r.you_are, r.section"));
        assertArrayEquals(new Object[] { "PENDING", "%teacher a%", "%teacher a%",
                LocalDateTime.of(2026, 12, 9, 17, 0), LocalDateTime.of(2026, 12, 11, 17, 0), 20, 40 },
                arguments.getValue());
    }
}
