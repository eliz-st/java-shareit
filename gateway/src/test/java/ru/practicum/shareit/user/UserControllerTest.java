package ru.practicum.shareit.user;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
public class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserClient userClient;

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"email\":\"liza@example.com\"}",
            "{\"name\":\"   \",\"email\":\"liza@example.com\"}",
            "{\"name\":\"Лиза\"}",
            "{\"name\":\"Лиза\",\"email\":\"   \"}",
            "{\"name\":\"Лиза\",\"email\":\"invalid-email\"}"
    })
    void shouldRejectInvalidUserOnCreate(String body) throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userClient);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\":\"   \"}",
            "{\"email\":\"   \"}",
            "{\"email\":\"invalid-email\"}"
    })
    void shouldRejectInvalidUserOnUpdate(String body) throws Exception {
        mockMvc.perform(patch("/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userClient);
    }
}
