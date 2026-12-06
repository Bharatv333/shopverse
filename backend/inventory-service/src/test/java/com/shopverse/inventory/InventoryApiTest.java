package com.shopverse.inventory;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// The two stock tests that used to live in product-service's ApiErrorsTest,
// plus checks that common's plumbing (error handler + request id) works here too.
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureMockMvc
@Transactional
class InventoryApiTest {

    @Autowired MockMvc mvc;

    @Test
    void reserveZeroGives400() throws Exception {
        mvc.perform(post("/api/stock/1/reserve").contentType(MediaType.APPLICATION_JSON).content("""
                {"quantity":0}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("quantity"));
    }

    @Test
    void outOfStockGives409FromTheGlobalHandler() throws Exception {
        mvc.perform(post("/api/stock/4/reserve").contentType(MediaType.APPLICATION_JSON).content("""
                {"quantity":1}
                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflict"));
    }

    @Test
    void unknownProductGives404WithRequestId() throws Exception {
        mvc.perform(get("/api/stock/999").header("X-Request-Id", "abc123"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("X-Request-Id", "abc123"))       // from common's RequestIdFilter
                .andExpect(jsonPath("$.title").value("Not Found"))          // from common's GlobalExceptionHandler
                .andExpect(jsonPath("$.requestId").value("abc123"));
    }

    @Test
    void healthIsUpAndChecksTheDatabase() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.db.status").value("UP"));
    }
}