
package com.luxeretail.category.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import tools.jackson.databind.json.JsonMapper;
import com.luxeretail.category.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class CategoryApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper mapper;

    @Autowired
    private CategoryRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    private ResultActions create(String json) throws Exception {
        return mvc.perform(
                post("/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        );
    }

    private long createId(String name) throws Exception {
        String body = create("{\"name\":\"" + name + "\"}")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return mapper.readTree(body).get("id").asLong();
    }

    @Test
    void fullCrudLifecycle() throws Exception {
        long id = createId("Watches");

        mvc.perform(get("/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Watches"));

        mvc.perform(get("/categories/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdAt").exists());

        mvc.perform(put("/categories/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Jewellery\",\"description\":\"Rings\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jewellery"));

        mvc.perform(delete("/categories/{id}", id))
                .andExpect(status().isNoContent());

        mvc.perform(get("/categories/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsLocationHeader() throws Exception {
        create("{\"name\":\"Shoes\"}")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"));
    }

    @Test
    void rejectsDuplicateNamesIgnoringCase() throws Exception {
        createId("Watches");

        create("{\"name\":\" watches \"}")
                .andExpect(status().isConflict());

        long bags = createId("Bags");

        mvc.perform(put("/categories/{id}", bags)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"WATCHES\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        create("{\"name\":\"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name")
                        .value("Name is required"));

        create("{\"name\":\"<script>\"}")
                .andExpect(status().isBadRequest());

        create("{\"name\":\"" + "a".repeat(101) + "\"}")
                .andExpect(status().isBadRequest());

        create("{not json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.trace").doesNotExist());

        mvc.perform(get("/categories/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsNotFound() throws Exception {
        mvc.perform(get("/categories/999"))
                .andExpect(status().isNotFound());

        mvc.perform(put("/categories/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bags\"}"))
                .andExpect(status().isNotFound());

        mvc.perform(delete("/categories/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void healthEndpointIsUp() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
