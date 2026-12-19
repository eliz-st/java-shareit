package ru.practicum.shareit.user;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserServiceIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldCreateUser() {
        UserDto result = userService.create(
                userDto("Лиза", "liza@example.com"));

        assertNotNull(result.getId());

        entityManager.flush();
        entityManager.clear();

        User saved = userRepository.findById(result.getId()).orElseThrow();

        assertEquals("Лиза", saved.getName());
        assertEquals("liza@example.com", saved.getEmail());
    }

    @Test
    void shouldRejectDuplicateEmailOnCreate() {
        userService.create(userDto("Лиза", "same@example.com"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.create(
                        userDto("Женя", "same@example.com")));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(1L, userRepository.count());
    }

    @Test
    void shouldReturnUserById() {
        UserDto created = userService.create(
                userDto("Лиза", "liza@example.com"));

        entityManager.flush();
        entityManager.clear();

        UserDto result = userService.getById(created.getId());

        assertEquals(created.getId(), result.getId());
        assertEquals("Лиза", result.getName());
        assertEquals("liza@example.com", result.getEmail());
    }

    @Test
    void shouldReturnNotFoundForUnknownUser() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.getById(-1L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldReturnAllUsers() {
        UserDto first = userService.create(
                userDto("Лиза", "liza@example.com"));
        UserDto second = userService.create(
                userDto("Женя", "jenya@example.com"));

        List<UserDto> result = userService.getAllUsers();

        assertEquals(2, result.size());

        List<Long> ids = result.stream().map(UserDto::getId).toList();

        assertTrue(ids.contains(first.getId()));
        assertTrue(ids.contains(second.getId()));
    }

    @Test
    void shouldUpdateNameAndKeepEmail() {
        UserDto created = userService.create(
                userDto("Лиза", "liza@example.com"));

        UserDto update = new UserDto();
        update.setName("Новое имя");

        userService.update(created.getId(), update);

        entityManager.flush();
        entityManager.clear();

        UserDto result = userService.getById(created.getId());

        assertEquals("Новое имя", result.getName());
        assertEquals("liza@example.com", result.getEmail());
    }

    @Test
    void shouldUpdateEmailAndKeepName() {
        UserDto created = userService.create(
                userDto("Лиза", "liza@example.com"));

        UserDto update = new UserDto();
        update.setEmail("new@example.com");

        userService.update(created.getId(), update);

        entityManager.flush();
        entityManager.clear();

        UserDto result = userService.getById(created.getId());

        assertEquals("Лиза", result.getName());
        assertEquals("new@example.com", result.getEmail());
    }

    @Test
    void shouldAllowKeepingOwnEmail() {
        UserDto created = userService.create(
                userDto("Лиза", "liza@example.com"));

        UserDto update = new UserDto();
        update.setEmail("liza@example.com");

        UserDto result = userService.update(created.getId(), update);

        assertEquals(created.getId(), result.getId());
        assertEquals("liza@example.com", result.getEmail());
    }

    @Test
    void shouldRejectAnotherUsersEmailOnUpdate() {
        userService.create(userDto("Лиза", "liza@example.com"));
        UserDto second = userService.create(
                userDto("Женя", "jenya@example.com"));

        UserDto update = new UserDto();
        update.setEmail("liza@example.com");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.update(second.getId(), update));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        entityManager.flush();
        entityManager.clear();

        assertEquals("jenya@example.com",
                userService.getById(second.getId()).getEmail());
    }

    @Test
    void shouldReturnNotFoundOnUpdatingUnknownUser() {
        UserDto update = new UserDto();
        update.setName("Новое имя");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.update(-1L, update));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldDeleteUser() {
        UserDto created = userService.create(
                userDto("Лиза", "liza@example.com"));

        userService.delete(created.getId());

        entityManager.flush();
        entityManager.clear();

        assertFalse(userRepository.existsById(created.getId()));
    }

    @Test
    void shouldReturnNotFoundOnDeletingUnknownUser() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.delete(-1L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    private UserDto userDto(String name, String email) {
        UserDto dto = new UserDto();
        dto.setName(name);
        dto.setEmail(email);
        return dto;
    }
}