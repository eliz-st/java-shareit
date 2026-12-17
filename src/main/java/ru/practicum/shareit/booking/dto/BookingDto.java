package ru.practicum.shareit.booking.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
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
    @FutureOrPresent(message = "Начало бронирования не должно быть в прошлом")
    private LocalDateTime start;

    @NotNull(message = "Укажите окончание бронирования")
    @Future(message = "Окончание бронирования должно быть в будущем")
    private LocalDateTime end;
}
