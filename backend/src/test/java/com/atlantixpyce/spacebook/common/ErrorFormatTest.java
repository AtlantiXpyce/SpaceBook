package com.atlantixpyce.spacebook.common;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atlantixpyce.spacebook.auth.AuthController;
import com.atlantixpyce.spacebook.auth.AuthService;
import com.atlantixpyce.spacebook.booking.AvailabilityService;
import com.atlantixpyce.spacebook.resource.ResourceController;
import com.atlantixpyce.spacebook.resource.ResourceRepository;
import com.atlantixpyce.spacebook.security.JwtConfig;
import com.atlantixpyce.spacebook.security.JwtProperties;
import com.atlantixpyce.spacebook.security.SecurityConfig;
import com.atlantixpyce.spacebook.security.SecurityProblemHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Los errores de petición en rutas públicas llegan como ProblemDetail y no como un 401. */
@WebMvcTest({ResourceController.class, AuthController.class})
@EnableConfigurationProperties(JwtProperties.class)
@Import({SecurityConfig.class, JwtConfig.class, SecurityProblemHandler.class})
class ErrorFormatTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private ResourceRepository resources;
    @MockitoBean private AvailabilityService availability;
    @MockitoBean private AuthService authService;
    @MockitoBean private UserDetailsService userDetailsService;

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/resources/1/availability",
        "/api/resources/1/availability?date=tomorrow",
        "/api/resources/abc/availability?date=2027-01-15"
    })
    void invalidParametersAre400(String url) throws Exception {
        mvc.perform(get(url))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void malformedJsonIs400() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void unknownRouteIs404() throws Exception {
        mvc.perform(get("/api/resources/1/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
