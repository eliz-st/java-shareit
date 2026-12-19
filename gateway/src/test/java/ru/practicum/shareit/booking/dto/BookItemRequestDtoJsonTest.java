package ru.practicum.shareit.booking.dto;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class BookItemRequestDtoJsonTest {

    @Autowired
    private JacksonTester<BookItemRequestDto> json;

    @Test
    void shouldDeserializeBookingDates() throws Exception {
        String content = "{\"itemId\":2,"
                + "\"start\":\"2030-01-10T10:00:00\","
                + "\"end\":\"2030-01-11T10:00:00\"}";

        BookItemRequestDto result = json.parseObject(content);

        assertThat(result.getItemId()).isEqualTo(2L);
        assertThat(result.getStart())
                .isEqualTo(LocalDateTime.of(2030, 1, 10, 10, 0));
        assertThat(result.getEnd())
                .isEqualTo(LocalDateTime.of(2030, 1, 11, 10, 0));
    }

    @Test
    void shouldSerializeDatesAndExcludeValidationProperty() throws Exception {
        BookItemRequestDto dto = new BookItemRequestDto(
                2L,
                LocalDateTime.of(2030, 1, 10, 10, 0),
                LocalDateTime.of(2030, 1, 11, 10, 0));

        String content = json.write(dto).getJson();

        assertThat(content).contains("\"itemId\":2");
        assertThat(content).contains("\"start\":\"2030-01-10T10:00:00\"");
        assertThat(content).contains("\"end\":\"2030-01-11T10:00:00\"");
        assertThat(content).doesNotContain("endAfterStart");
    }

    @Test
    void shouldKeepMissingDatesNull() throws Exception {
        BookItemRequestDto result = json.parseObject("{\"itemId\":2}");

        assertThat(result.getItemId()).isEqualTo(2L);
        assertThat(result.getStart()).isNull();
        assertThat(result.getEnd()).isNull();
    }
}