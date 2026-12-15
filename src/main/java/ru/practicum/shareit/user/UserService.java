package ru.practicum.shareit.user;

import java.util.List;

public interface UserService {

    UserDto create(UserDto userDto);

    UserDto getById(Long id);

    List<UserDto> getAllUsers();

    UserDto update(Long userId, UserDto userDto);

    void delete(Long userId);
}
