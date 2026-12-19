package ru.practicum.shareit.request.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class ItemRequestResponseDto {

    private Long id;
    private String description;
    private LocalDateTime created;
    private List<ItemRequestItemDto> items = new ArrayList<>();

}
