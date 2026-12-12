package lk.luxeretail.order;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean InventoryClient inventory;

    @Test
    void createsConfirmedOrder() throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"SKU-1\",\"quantity\":1}"))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void rejectsZeroQuantity() throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"SKU-1\",\"quantity\":0}"))
           .andExpect(status().isBadRequest());
    }
}
