package ru.practicum.shareit.booking.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * TODO Sprint add-bookings.
 */
@Getter
@Setter
public class BookingDto {

    @NotNull(message = "Необходимо указать вещь")
    private Long itemId;

    @NotNull(message = "Укажите начало бронирования")
    private LocalDateTime start;

    @NotNull(message = "Укажите окончание бронирования")
    private LocalDateTime end;
}
