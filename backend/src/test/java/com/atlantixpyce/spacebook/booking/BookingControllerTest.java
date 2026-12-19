package com.atlantixpyce.spacebook.booking;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atlantixpyce.spacebook.booking.dto.BookingResponse;
import com.atlantixpyce.spacebook.common.ConflictException;
import com.atlantixpyce.spacebook.common.ForbiddenException;
import com.atlantixpyce.spacebook.common.TimeConfig;
import com.atlantixpyce.spacebook.security.AppUserPrincipal;
import com.atlantixpyce.spacebook.security.JwtConfig;
import com.atlantixpyce.spacebook.security.JwtProperties;
import com.atlantixpyce.spacebook.security.SecurityConfig;
import com.atlantixpyce.spacebook.security.SecurityProblemHandler;
import com.atlantixpyce.spacebook.security.TokenService;
import com.atlantixpyce.spacebook.user.Role;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BookingController.class)
@EnableConfigurationProperties(JwtProperties.class)
@Import({SecurityConfig.class, JwtConfig.class, SecurityProblemHandler.class, TokenService.class, TimeConfig.class})
class BookingControllerTest {

    private static final Instant START = Instant.parse("2027-01-15T10:00:00Z");
    private static final Instant END = Instant.parse("2027-01-15T11:00:00Z");
    private static final String BODY = """
            {"resourceId": 1, "startAt": "2027-01-15T10:00:00Z", "endAt": "2027-01-15T11:00:00Z"}
            """;

    @Autowired private MockMvc mvc;
    @Autowired private TokenService tokens;
    @MockitoBean private BookingService service;
    @MockitoBean private UserDetailsService userDetailsService;

    @Test
    void createReturns201WithLocationForTheUserInTheToken() throws Exception {
        when(service.create(eq(2L), any())).thenReturn(new BookingResponse(7L, 1L, "Sala Atlas", START, END,
                BookingStatus.PENDING, new BigDecimal("25.00"), START));

        mvc.perform(post("/api/bookings").header(HttpHeaders.AUTHORIZATION, bearer(Role.ROLE_USER))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "/api/bookings/7"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void conflictIsReturnedAs409ProblemDetail() throws Exception {
        when(service.create(any(), any())).thenThrow(new ConflictException("BOOKING_CONFLICT", "Already booked"));

        mvc.perform(post("/api/bookings").header(HttpHeaders.AUTHORIZATION, bearer(Role.ROLE_USER))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOKING_CONFLICT"));
    }

    @Test
    void missingFieldsAreReturnedAs400() throws Exception {
        mvc.perform(post("/api/bookings").header(HttpHeaders.AUTHORIZATION, bearer(Role.ROLE_USER))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.resourceId").exists());
        verifyNoInteractions(service);
    }

    @Test
    void cancellingSomeoneElsesBookingIs403() throws Exception {
        when(service.cancel(eq(7L), any(), any())).thenThrow(new ForbiddenException("Not yours"));

        mvc.perform(post("/api/bookings/7/cancel").header(HttpHeaders.AUTHORIZATION, bearer(Role.ROLE_USER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void cancelPassesTheReasonAndTheAdminFromTheToken() throws Exception {
        mvc.perform(post("/api/bookings/7/cancel").header(HttpHeaders.AUTHORIZATION, bearer(Role.ROLE_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\": \"Maintenance\"}"))
                .andExpect(status().isOk());
        verify(service).cancel(eq(7L), argThat(AppUserPrincipal::isAdmin), eq("Maintenance"));
    }

    @Test
    void requestWithoutTokenIs401() throws Exception {
        mvc.perform(get("/api/bookings/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void requestWithInvalidTokenIs401() throws Exception {
        mvc.perform(get("/api/bookings/me").header(HttpHeaders.AUTHORIZATION, "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void adminRoutesAreForbiddenForRegularUsers() throws Exception {
        mvc.perform(get("/api/admin/anything").header(HttpHeaders.AUTHORIZATION, bearer(Role.ROLE_USER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    private String bearer(Role role) {
        return "Bearer " + tokens.issue(new AppUserPrincipal(2L, "test@spacebook.dev", null, role)).accessToken();
    }
}
