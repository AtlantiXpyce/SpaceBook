package com.atlantixpyce.spacebook.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atlantixpyce.spacebook.auth.dto.TokenResponse;
import com.atlantixpyce.spacebook.auth.dto.UserResponse;
import com.atlantixpyce.spacebook.security.JwtConfig;
import com.atlantixpyce.spacebook.security.JwtProperties;
import com.atlantixpyce.spacebook.security.SecurityConfig;
import com.atlantixpyce.spacebook.security.SecurityProblemHandler;
import com.atlantixpyce.spacebook.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@EnableConfigurationProperties(JwtProperties.class)
@Import({SecurityConfig.class, JwtConfig.class, SecurityProblemHandler.class})
class AuthControllerTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private AuthService service;
    @MockitoBean private UserDetailsService userDetailsService;

    @Test
    void loginIsPublicAndReturnsTheToken() throws Exception {
        when(service.login(any())).thenReturn(new TokenResponse("jwt", "Bearer", 3600,
                new UserResponse(2L, "user@spacebook.dev", Role.ROLE_USER)));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"user@spacebook.dev\", \"password\": \"secret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jwt"))
                .andExpect(jsonPath("$.user.role").value("ROLE_USER"));
    }

    @Test
    void badCredentialsAreReturnedAs401() throws Exception {
        when(service.login(any())).thenThrow(new BadCredentialsException("bad"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"user@spacebook.dev\", \"password\": \"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void registerValidatesEmailAndPassword() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"not-an-email\", \"password\": \"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
        verifyNoInteractions(service);
    }
}
