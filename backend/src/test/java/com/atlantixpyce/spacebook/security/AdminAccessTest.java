package com.atlantixpyce.spacebook.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atlantixpyce.spacebook.booking.BookingAdminController;
import com.atlantixpyce.spacebook.booking.BookingAdminService;
import com.atlantixpyce.spacebook.common.TimeConfig;
import com.atlantixpyce.spacebook.resource.ResourceAdminController;
import com.atlantixpyce.spacebook.resource.ResourceAdminService;
import com.atlantixpyce.spacebook.schedule.ScheduleBlockController;
import com.atlantixpyce.spacebook.schedule.ScheduleBlockService;
import com.atlantixpyce.spacebook.user.Role;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({ResourceAdminController.class, ScheduleBlockController.class, BookingAdminController.class})
@EnableConfigurationProperties(JwtProperties.class)
@Import({SecurityConfig.class, JwtConfig.class, SecurityProblemHandler.class, TokenService.class, TimeConfig.class})
class AdminAccessTest {

    @Autowired private MockMvc mvc;
    @Autowired private TokenService tokens;
    @MockitoBean private ResourceAdminService resourceService;
    @MockitoBean private ScheduleBlockService blockService;
    @MockitoBean private BookingAdminService bookingService;
    @MockitoBean private UserDetailsService userDetailsService;

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/admin/resources",
        "/api/admin/schedule-blocks?from=2027-01-15&to=2027-01-15",
        "/api/admin/bookings?from=2027-01-15&to=2027-01-15",
        "/api/admin/occupancy?from=2027-01-15&to=2027-01-15"
    })
    void onlyAdminsCanAccess(String url) throws Exception {
        mvc.perform(get(url))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(Role.ROLE_USER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(Role.ROLE_ADMIN)))
                .andExpect(status().isOk());
    }

    private String bearer(Role role) {
        return "Bearer " + tokens.issue(new AppUserPrincipal(1L, "test@spacebook.dev", null, role)).accessToken();
    }
}
