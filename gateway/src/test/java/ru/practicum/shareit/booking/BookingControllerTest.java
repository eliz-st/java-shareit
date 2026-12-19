package ru.practicum.shareit.booking;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.dto.BookItemRequestDto;

import java.time.LocalDateTime;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookingClient bookingClient;

    @Test
    void shouldForwardValidBooking() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(2).withNano(0);
        LocalDateTime end = start.plusDays(1);

        when(bookingClient.bookItem(eq(1L), any(BookItemRequestDto.class)))
                .thenReturn(ResponseEntity.ok(Map.of("id", 3)));

        mockMvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("2", start, end)))
                .andExpect(status().isOk());

        verify(bookingClient).bookItem(eq(1L), argThat(dto ->
                Long.valueOf(2L).equals(dto.getItemId())
                        && start.equals(dto.getStart())
                        && end.equals(dto.getEnd())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "0", "-1"})
    void shouldRejectInvalidItemId(String itemId) throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(2).withNano(0);

        reject(body(itemId, start, start.plusDays(1)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"itemId\":2}",
            "{\"itemId\":2,\"start\":null,\"end\":null}",
            "{\"itemId\":2,\"start\":\"invalid\",\"end\":\"invalid\"}"
    })
    void shouldRejectMissingOrMalformedDates(String body) throws Exception {
        reject(body);
    }

    @Test
    void shouldRejectPastStart() throws Exception {
        LocalDateTime now = LocalDateTime.now().withNano(0);

        reject(body("2", now.minusDays(1), now.plusDays(1)));
    }

    @Test
    void shouldRejectPastEnd() throws Exception {
        LocalDateTime now = LocalDateTime.now().withNano(0);

        reject(body("2", now.plusDays(1), now.minusDays(1)));
    }

    @Test
    void shouldRejectEndBeforeStart() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(3).withNano(0);

        reject(body("2", start, start.minusDays(1)));
    }

    @Test
    void shouldRejectEqualDates() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(2).withNano(0);

        reject(body("2", start, start));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/bookings", "/bookings/owner"})
    void shouldRejectNegativeFrom(String path) throws Exception {
        mockMvc.perform(get(path)
                        .header("X-Sharer-User-Id", 1L)
                        .param("from", "-1"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/bookings", "/bookings/owner"})
    void shouldRejectZeroSize(String path) throws Exception {
        mockMvc.perform(get(path)
                        .header("X-Sharer-User-Id", 1L)
                        .param("size", "0"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    private void reject(String body) throws Exception {
        mockMvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    private String body(
            String itemId, LocalDateTime start, LocalDateTime end) {
        return "{\"itemId\":" + itemId
                + ",\"start\":\"" + start
                + "\",\"end\":\"" + end + "\"}";
    }
}