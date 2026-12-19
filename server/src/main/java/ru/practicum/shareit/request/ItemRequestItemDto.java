package ru.practicum.shareit.request;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ItemRequestItemDto {

    private Long id;
    private String name;
    private Long ownerId;

}
