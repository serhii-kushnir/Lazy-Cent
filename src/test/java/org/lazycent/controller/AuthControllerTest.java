package org.lazycent.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void loginPage_isAccessibleAnonymously() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    void registerPage_isAccessibleAnonymously() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"));
    }

    @Test
    void landingPage_isAccessibleAnonymously() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("role=\"progressbar\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Оберіть мову")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Прокрутіть униз — тут більше інформації")));
    }

    @Test
    void landingPage_structuredDataIsValidLocalizedJson() throws Exception {
        String html = mockMvc.perform(get("/").param("lang", "en"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(html)
                .contains("<link rel=\"preload\" as=\"image\"")
                .contains("href=\"/img/lazycent/en/home_en.webp\"")
                .contains("fetchpriority=\"high\"")
                .contains("<img id=\"heroPoster\"")
                .contains("fetchpriority=\"high\"")
                .contains("data-src=\"/video/lazycent-en.mp4\"")
                .doesNotContain("id=\"heroVideo\" autoplay loop muted playsinline preload=\"none\" src=")
                .doesNotContain("rel=\"preload\" as=\"video\"");
        Matcher matcher = Pattern.compile(
                "(?s)<script type=\"application/ld\\+json\">(.*?)</script>").matcher(html);

        assertThat(matcher.find()).isTrue();
        JsonNode structuredData = objectMapper.readTree(matcher.group(1).trim());
        JsonNode app = structuredData.path("@graph").get(1);
        assertThat(app.path("inLanguage").asText()).isEqualTo("en");
        assertThat(app.path("description").asText()).contains("Track");
    }

    @Test
    void languagePrompt_isNotShownAfterLanguageIsSelected() throws Exception {
        mockMvc.perform(get("/").param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("languagePromptTitle"))))
                .andExpect(cookie().exists("LAZYCENT_LANG"));
    }

    @Test
    void guestPages_redirectAuthenticatedUsersToHome() throws Exception {
        mockMvc.perform(get("/login").with(user("signed-in")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home"));

        mockMvc.perform(get("/register").with(user("signed-in")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home"));

        mockMvc.perform(get("/").with(user("signed-in")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home"));

        mockMvc.perform(get("/family-expenses").with(user("signed-in")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home"));
    }

    @Test
    void homePage_redirectsToLogin_forAnonymous() throws Exception {
        mockMvc.perform(get("/home"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void budgetPage_redirectsToLogin_forAnonymous() throws Exception {
        mockMvc.perform(get("/budget"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }
}