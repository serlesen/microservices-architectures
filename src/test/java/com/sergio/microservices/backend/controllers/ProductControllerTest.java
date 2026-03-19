package com.sergio.microservices.backend.controllers;

import tools.jackson.databind.ObjectMapper;
import com.sergio.microservices.backend.dtos.CreateProductRequest;
import com.sergio.microservices.backend.dtos.ProductDTO;
import com.sergio.microservices.backend.services.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
@Import(JacksonAutoConfiguration.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductService productService;

    private final ProductDTO productDTO = new ProductDTO(1L, "Laptop", "A powerful laptop", new BigDecimal("999.99"), 10);

    @Test
    void create_shouldReturn201WithProduct() throws Exception {
        CreateProductRequest request = new CreateProductRequest("Laptop", "A powerful laptop", new BigDecimal("999.99"), 10);
        when(productService.create(any())).thenReturn(productDTO);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Laptop"))
                .andExpect(jsonPath("$.price").value(999.99));
    }

    @Test
    void findAll_shouldReturn200WithList() throws Exception {
        when(productService.findAll()).thenReturn(List.of(productDTO));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Laptop"));
    }

    @Test
    void findById_whenExists_shouldReturn200() throws Exception {
        when(productService.findById(1L)).thenReturn(Optional.of(productDTO));

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void findById_whenNotExists_shouldReturn404() throws Exception {
        when(productService.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_whenExists_shouldReturn200() throws Exception {
        CreateProductRequest request = new CreateProductRequest("Updated", "Updated desc", new BigDecimal("1099.99"), 5);
        ProductDTO updated = new ProductDTO(1L, "Updated", "Updated desc", new BigDecimal("1099.99"), 5);
        when(productService.update(eq(1L), any())).thenReturn(Optional.of(updated));

        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated"));
    }

    @Test
    void update_whenNotExists_shouldReturn404() throws Exception {
        when(productService.update(eq(99L), any())).thenReturn(Optional.empty());

        mockMvc.perform(put("/api/products/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProductRequest("X", "Y", BigDecimal.ONE, 1))))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_whenExists_shouldReturn204() throws Exception {
        when(productService.delete(1L)).thenReturn(true);

        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_whenNotExists_shouldReturn404() throws Exception {
        when(productService.delete(99L)).thenReturn(false);

        mockMvc.perform(delete("/api/products/99"))
                .andExpect(status().isNotFound());
    }
}
