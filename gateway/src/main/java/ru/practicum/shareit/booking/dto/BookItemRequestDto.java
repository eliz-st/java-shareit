package ru.practicum.shareit.booking.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class BookItemRequestDto {

	@NotNull
	@Positive
	private Long itemId;

	@FutureOrPresent
	@NotNull
	private LocalDateTime start;

	@Future
	@NotNull
	private LocalDateTime end;

	@AssertTrue(message = "Окончание бронирования должно быть позже начала")
	@JsonIgnore
	public boolean isEndAfterStart() {

		if (start == null || end == null) {
			return true;
		} else {
			return end.isAfter(start);
		}
	}
}
