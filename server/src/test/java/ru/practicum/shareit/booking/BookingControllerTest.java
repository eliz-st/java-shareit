package ru.practicum.shareit.booking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.dto.BookingDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookingService bookingService;

    @Test
    void shouldCreateBooking() throws Exception {
        when(bookingService.create(eq(1L), any(BookingDto.class)))
                .thenReturn(response(BookingStatus.WAITING));

        mockMvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":2,\"start\":\"2030-01-10T10:00:00\","
                                + "\"end\":\"2030-01-11T10:00:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.status").value("WAITING"));

        verify(bookingService).create(eq(1L), any(BookingDto.class));
    }

    @Test
    void shouldApproveBooking() throws Exception {
        when(bookingService.approve(1L, 3L, true))
                .thenReturn(response(BookingStatus.APPROVED));

        mockMvc.perform(patch("/bookings/3")
                        .header("X-Sharer-User-Id", 1L)
                        .param("approved", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        verify(bookingService).approve(1L, 3L, true);
    }

    @Test
    void shouldRejectBooking() throws Exception {
        when(bookingService.approve(1L, 3L, false))
                .thenReturn(response(BookingStatus.REJECTED));

        mockMvc.perform(patch("/bookings/3")
                        .header("X-Sharer-User-Id", 1L)
                        .param("approved", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        verify(bookingService).approve(1L, 3L, false);
    }

    @Test
    void shouldReturnBookingById() throws Exception {
        when(bookingService.getById(1L, 3L))
                .thenReturn(response(BookingStatus.APPROVED));

        mockMvc.perform(get("/bookings/3")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.status").value("APPROVED"));

        verify(bookingService).getById(1L, 3L);
    }

    @Test
    void shouldUseAllStateByDefaultForBooker() throws Exception {
        when(bookingService.getByBookerId(1L, BookingState.ALL))
                .thenReturn(List.of(response(BookingStatus.WAITING)));

        mockMvc.perform(get("/bookings")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(3));

        verify(bookingService).getByBookerId(1L, BookingState.ALL);
    }

    @Test
    void shouldPassBookerStateToService() throws Exception {
        when(bookingService.getByBookerId(1L, BookingState.FUTURE))
                .thenReturn(List.of(response(BookingStatus.APPROVED)));

        mockMvc.perform(get("/bookings")
                        .header("X-Sharer-User-Id", 1L)
                        .param("state", "FUTURE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("APPROVED"));

        verify(bookingService).getByBookerId(1L, BookingState.FUTURE);
    }

    @Test
    void shouldUseAllStateByDefaultForOwner() throws Exception {
        when(bookingService.getByOwnerId(1L, BookingState.ALL))
                .thenReturn(List.of(response(BookingStatus.WAITING)));

        mockMvc.perform(get("/bookings/owner")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(3));

        verify(bookingService).getByOwnerId(1L, BookingState.ALL);
    }

    @Test
    void shouldPassOwnerStateToService() throws Exception {
        when(bookingService.getByOwnerId(1L, BookingState.WAITING))
                .thenReturn(List.of(response(BookingStatus.WAITING)));

        mockMvc.perform(get("/bookings/owner")
                        .header("X-Sharer-User-Id", 1L)
                        .param("state", "WAITING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("WAITING"));

        verify(bookingService).getByOwnerId(1L, BookingState.WAITING);
    }

    private BookingResponseDto response(BookingStatus status) {
        BookingResponseDto dto = new BookingResponseDto();
        dto.setId(3L);
        dto.setStart(LocalDateTime.of(2030, 1, 10, 10, 0));
        dto.setEnd(LocalDateTime.of(2030, 1, 11, 10, 0));
        dto.setStatus(status);
        return dto;
    }
}
