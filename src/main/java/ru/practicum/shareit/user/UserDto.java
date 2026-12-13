package ru.practicum.shareit.user;

import jakarta.validation.constraints.Email;
import lombok.Data;

@Data
public class UserDto {

    private Long id;
    private String name;

    @Email(message = "Некорректный email")
    private String email;


}
