package com.library.web;

import com.library.domain.Role;
import com.library.domain.User;
import com.library.repository.LoanRepository;
import com.library.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.Objects;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityWebTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private LoanRepository loanRepository;

    @Test
    void anonymousIsRedirectedToLoginOnProtectedRoutes() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "member1", roles = "USER")
    void userGetsForbiddenOnAdminRoutes() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminCanAccessDashboard() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "member1", roles = "USER")
    void postRequiresCsrfToken() throws Exception {
        mockMvc.perform(post("/queries")
                        .param("subject", "Test")
                        .param("message", "Hello"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "member2", roles = "USER")
    void userCannotReturnAnotherUsersLoan() throws Exception {
        User member1 = userRepository.findByUsername("member1").orElseThrow();
        Long member1LoanId = loanRepository.findByMemberIdOrderByIssueDateDescIdDesc(member1.getId())
                .get(0).getId();

        mockMvc.perform(post("/loans/" + member1LoanId + "/return").with(Objects.requireNonNull(csrf())))
                .andExpect(status().is3xxRedirection());

        // Ensure loan is still ACTIVE
        var after = loanRepository.findById(Objects.requireNonNull(member1LoanId)).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(com.library.domain.LoanStatus.ACTIVE, after.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals(Role.USER, member1.getRole());
    }
}
