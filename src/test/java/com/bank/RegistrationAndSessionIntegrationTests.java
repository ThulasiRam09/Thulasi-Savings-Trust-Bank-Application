package com.bank;

import com.bank.model.CustomerIdentity;
import org.springframework.mock.web.MockMultipartFile;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RegistrationAndSessionIntegrationTests extends BankingIntegrationTestSupport {

    @Test
    void registrationPersistsHashedPendingIdentityAndRejectsDuplicateEmailAndMobile() throws Exception {
        String email = uniqueEmail();
        String mobile = uniqueMobile();
        String password = "Strong-Registration-Password-42!";
        String request = """
                {
                  "fullName": "Registered Customer",
                  "email": "%s",
                  "mobile": "%s",
                  "password": "%s",
                  "confirmPassword": "%s"
                }
                """.formatted(email, mobile, password, password);

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        CustomerIdentity saved = customerRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertNotNull(saved.getPasswordHash());
        assertNotEquals(password, saved.getPasswordHash());
        assertTrue(passwordEncoder.matches(password, saved.getPasswordHash()));

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict());

        String duplicateMobileRequest = """
                {
                  "fullName": "Duplicate Mobile",
                  "email": "%s",
                  "mobile": "%s",
                  "password": "%s",
                  "confirmPassword": "%s"
                }
                """.formatted(uniqueEmail(), mobile, password, password);
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateMobileRequest))
                .andExpect(status().isConflict());
    }

    @Test
    void registrationEnforcesEightToSixtyFourCharacterPasswordPolicy() throws Exception {
        assertRegistrationPasswordAccepted("Abcdef1!");
        assertRegistrationPasswordAccepted("Abcdef1!" + "x".repeat(56));

        assertRegistrationPasswordRejected("Abcde1!");
        assertRegistrationPasswordRejected("abcdef1!");
        assertRegistrationPasswordRejected("ABCDEF1!");
        assertRegistrationPasswordRejected("Abcdefg!");
        assertRegistrationPasswordRejected("Abcdefg1");
        assertRegistrationPasswordRejected("Abcdef1 ");
        assertRegistrationPasswordRejected("Abcdef1!" + "x".repeat(57));
    }

    @Test
    void pendingCustomerCannotAuthenticateAndLogoutInvalidatesAnActiveSession() throws Exception {
        String email = uniqueEmail();
        CustomerIdentity pending = new CustomerIdentity(
                "Pending Customer", email, "6301556955", passwordEncoder.encode(TEST_PASSWORD));
        customerRepository.saveAndFlush(pending);

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", email, "password", TEST_PASSWORD))))
                .andExpect(status().isUnauthorized());

        CustomerIdentity active = activeCustomer(uniqueEmail());
        MockHttpSession session = login(active.getEmail(), TEST_PASSWORD);

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(active.getId()));

        mockMvc.perform(post("/api/auth/logout").session(session).with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customersAndAdministratorsCanManagePrivateProfilePhotos() throws Exception {
        byte[] imageBytes = onePixelPng();
        CustomerIdentity customer = activeCustomer(uniqueEmail());
        MockHttpSession customerSession = login(customer.getEmail(), TEST_PASSWORD);
        MockMultipartFile customerImage = new MockMultipartFile(
                "file", "profile.png", MediaType.IMAGE_PNG_VALUE, imageBytes);

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/auth/profile/photo")
                        .file(customerImage)
                        .session(customerSession)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasProfilePhoto").value(true));

        mockMvc.perform(get("/api/auth/profile/photo").session(customerSession))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(imageBytes));

        CustomerIdentity otherCustomer = activeCustomer(uniqueEmail());
        mockMvc.perform(get("/api/auth/profile/photo")
                        .session(login(otherCustomer.getEmail(), TEST_PASSWORD)))
                .andExpect(status().isNotFound());

        CustomerIdentity admin = activeCustomer(uniqueEmail());
        admin.setRole("ADMIN");
        customerRepository.saveAndFlush(admin);
        MockHttpSession adminSession = login(admin.getEmail(), TEST_PASSWORD);
        MockMultipartFile adminImage = new MockMultipartFile(
                "file", "admin.png", MediaType.IMAGE_PNG_VALUE, imageBytes);

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/auth/profile/photo")
                        .file(adminImage)
                        .session(adminSession)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.hasProfilePhoto").value(true));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/auth/profile/photo")
                        .session(customerSession)
                        .with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/me").session(customerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasProfilePhoto").value(false));
    }

    @Test
    void profilePhotoUploadRejectsUnsupportedFilesAndOversizedImages() throws Exception {
        CustomerIdentity customer = activeCustomer(uniqueEmail());
        MockHttpSession session = login(customer.getEmail(), TEST_PASSWORD);

        MockMultipartFile textFile = new MockMultipartFile(
                "file", "profile.txt", MediaType.TEXT_PLAIN_VALUE, "not an image".getBytes());
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/auth/profile/photo")
                        .file(textFile).session(session).with(csrf()))
                .andExpect(status().isBadRequest());

        MockMultipartFile oversized = new MockMultipartFile(
                "file", "large.png", MediaType.IMAGE_PNG_VALUE, new byte[2 * 1024 * 1024 + 1]);
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/auth/profile/photo")
                        .file(oversized).session(session).with(csrf()))
                .andExpect(status().isBadRequest());
    }

    private byte[] onePixelPng() throws Exception {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    private void assertRegistrationPasswordAccepted(String password) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationRequest(password)))
                .andExpect(status().isCreated());
    }

    private void assertRegistrationPasswordRejected(String password) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationRequest(password)))
                .andExpect(status().isBadRequest());
    }

    private String registrationRequest(String password) throws Exception {
        return objectMapper.writeValueAsString(java.util.Map.of(
                "fullName", "Password Policy Customer",
                "email", uniqueEmail(),
                "mobile", uniqueMobile(),
                "password", password,
                "confirmPassword", password));
    }
}
