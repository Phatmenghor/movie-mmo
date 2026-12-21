package com.resourcestorage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resourcestorage.config.WebMvcConfig;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.http.MediaType;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@SpringJUnitConfig({WebMvcConfig.class, JacksonAutoConfiguration.class})
class WebMvcConfigTest {
    @Autowired private WebMvcConfig advice;
    @Autowired private ObjectMapper mapper;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc =
                MockMvcBuilders.standaloneSetup(new TestController())
                        .setControllerAdvice(advice)
                        .setMessageConverters(
                                new StringHttpMessageConverter(),
                                new MappingJackson2HttpMessageConverter(mapper))
                        .build();
    }

    @Test
    void trimsQueryParamsAndModelAttributesBeforeValidation() throws Exception {
        mvc.perform(get("/strings").param("prefix", "  id  ").param("name", "  Ada  "))
                .andExpect(status().isOk())
                .andExpect(
                        result ->
                                assertEquals("id:Ada", result.getResponse().getContentAsString()));
    }

    @Test
    void trimsJsonStringsBeforeValidation() throws Exception {
        mvc.perform(
                        post("/strings")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"name\":\"  Ada  \"}"))
                .andExpect(status().isOk())
                .andExpect(
                        result -> assertEquals("Ada", result.getResponse().getContentAsString()));

        mvc.perform(
                        post("/strings")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @RestController
    static class TestController {
        @GetMapping("/strings")
        String query(@RequestParam("prefix") String prefix, @Valid @ModelAttribute Name input) {
            return prefix + ":" + input.name();
        }

        @PostMapping("/strings")
        String json(@Valid @RequestBody Name input) {
            return input.name();
        }
    }

    record Name(@NotBlank @Size(max = 3) String name) {}
}
