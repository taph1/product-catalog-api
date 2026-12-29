package com.musta.product_catalog_api;

import com.musta.product_catalog_api.entity.Category;
import com.musta.product_catalog_api.entity.Product;
import com.musta.product_catalog_api.entity.User;
import com.musta.product_catalog_api.entity.UserRole;
import com.musta.product_catalog_api.repository.CategoryRepository;
import com.musta.product_catalog_api.repository.ProductRepository;
import com.musta.product_catalog_api.repository.UserRepository;
import com.musta.product_catalog_api.security.JwtTokenProvider;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// These requests go through the real security filters, like requests from a browser
@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Products and categories through the security filters")
class ProductControllerTest {

    private static final String PRODUCTS = "/api/v1/products";
    private static final String CATEGORIES = "/api/v1/categories";

    @Autowired private WebApplicationContext context;
    @Autowired private JwtTokenProvider tokens;
    @Autowired private CategoryRepository categories;
    @Autowired private ProductRepository products;
    @Autowired private UserRepository users;

    private MockMvc mockMvc;
    private String admin;
    private String user;
    private Category audio;
    private Product speaker;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class))
                .build();
        admin = "Bearer " + tokens.generateToken("boss", "ADMIN");
        user = "Bearer " + tokens.generateToken("client", "USER");
        audio = categories.save(new Category(null, "Audio"));
        Category home = categories.save(new Category(null, "Home"));
        speaker = products.save(new Product(null, "Speaker", "Loud", new BigDecimal("45.50"), 3, audio));
        products.save(new Product(null, "Headphones", "Quiet", new BigDecimal("89.90"), 0, audio));
        products.save(new Product(null, "Lamp", "Bright", new BigDecimal("32.00"), 9, home));
    }

    private String json(String name, String price, Object categoryId) {
        return """
                {"name":"%s","description":"Something","price":%s,"stockQuantity":5,"categoryId":%s}
                """.formatted(name, price, categoryId);
    }

    private MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", token).contentType(MediaType.APPLICATION_JSON);
    }

    @Test
    @DisplayName("Anyone can read the catalog")
    void publicReading() throws Exception {
        mockMvc.perform(get(PRODUCTS)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3));
        mockMvc.perform(get(PRODUCTS + "/" + speaker.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.categoryName").value("Audio"));
        mockMvc.perform(get(CATEGORIES)).andExpect(status().isOk());
        mockMvc.perform(get(PRODUCTS + "/999999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Filters, sorting and pages work together")
    void filters() throws Exception {
        mockMvc.perform(get(PRODUCTS).param("keyword", "SPEAK")).andExpect(jsonPath("$.data.totalElements").value(1));
        mockMvc.perform(get(PRODUCTS).param("categoryId", audio.getId().toString()).param("inStock", "true"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].name").value("Speaker"));
        mockMvc.perform(get(PRODUCTS).param("minPrice", "45.50").param("maxPrice", "89.90"))
                .andExpect(jsonPath("$.data.totalElements").value(2));
        mockMvc.perform(get(PRODUCTS).param("sortBy", "price").param("direction", "desc").param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.content[0].name").value("Lamp"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"sortBy=password", "direction=up", "page=-1", "size=0", "size=101", "minPrice=abc", "categoryId=x"})
    @DisplayName("Wrong search values get a 400, not a server error")
    void wrongParameters(String query) throws Exception {
        mockMvc.perform(get(PRODUCTS + "?" + query)).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Changes need a valid token (401) from an admin (403)")
    void changesAreProtected() throws Exception {
        String body = json("Radio", "20", audio.getId());
        String one = PRODUCTS + "/" + speaker.getId();
        mockMvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mockMvc.perform(as("Bearer not.a.token", post(PRODUCTS)).content(body)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete(one)).andExpect(status().isUnauthorized());
        mockMvc.perform(as(user, post(PRODUCTS)).content(body)).andExpect(status().isForbidden());
        mockMvc.perform(as(user, put(one)).content(body)).andExpect(status().isForbidden());
        mockMvc.perform(as(user, delete(one))).andExpect(status().isForbidden());
        mockMvc.perform(as(user, post(CATEGORIES)).content("{\"name\":\"X\"}")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("An admin can create, update and delete products")
    void adminManagesProducts() throws Exception {
        mockMvc.perform(as(admin, post(PRODUCTS)).content(json("Radio", "20.99", audio.getId())))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.price").value(20.99));
        String one = PRODUCTS + "/" + speaker.getId();
        mockMvc.perform(as(admin, put(one)).content(json("Big speaker", "60", audio.getId())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.name").value("Big speaker"));
        mockMvc.perform(as(admin, delete(one))).andExpect(status().isOk());
        mockMvc.perform(get(one)).andExpect(status().isNotFound());
        mockMvc.perform(as(admin, delete(one))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Invalid products are refused")
    void invalidProducts() throws Exception {
        mockMvc.perform(as(admin, post(PRODUCTS)).content(json("", "20", audio.getId())))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.data.name").exists());
        for (String price : new String[]{"-1", "0", "null", "1.999", "123456789"}) {
            mockMvc.perform(as(admin, post(PRODUCTS)).content(json("Radio", price, audio.getId())))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.data.price").exists());
        }
        mockMvc.perform(as(admin, post(PRODUCTS)).content(json("Radio", "20", 999999))).andExpect(status().isNotFound());
        mockMvc.perform(as(admin, post(PRODUCTS)).content("{oops")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("A category cannot be repeated, overwritten or deleted while in use")
    void categories() throws Exception {
        String one = CATEGORIES + "/" + audio.getId();
        mockMvc.perform(as(admin, post(CATEGORIES)).content("{\"name\":\"audio\"}")).andExpect(status().isConflict());
        mockMvc.perform(as(admin, delete(one))).andExpect(status().isConflict());
        mockMvc.perform(as(admin, post(CATEGORIES)).content("{\"id\":" + audio.getId() + ",\"name\":\"Garden\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(get(one)).andExpect(jsonPath("$.data.name").value("Audio"));
        mockMvc.perform(as(admin, put(one)).content("{\"name\":\"Sound\"}")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Registering never gives admin rights, and refresh uses the current account")
    void accounts() throws Exception {
        String register = "{\"username\":\"maria\",\"password\":\"Secret@123\",\"confirmPassword\":\"Secret@123\",\"role\":\"ADMIN\"}";
        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(register));
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"maria\",\"password\":\"Secret@123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.role").value("USER"));

        users.save(new User("gone", "hash", UserRole.USER)).setActive(false);
        String gone = "Bearer " + tokens.generateToken("gone", "USER");
        mockMvc.perform(post("/api/v1/auth/refresh").header("Authorization", gone)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/auth/refresh")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Wrong addresses and methods get a clear error")
    void wrongRequests() throws Exception {
        mockMvc.perform(as(admin, get("/api/v1/nothing"))).andExpect(status().isNotFound());
        mockMvc.perform(as(admin, patch(PRODUCTS))).andExpect(status().isMethodNotAllowed());
        mockMvc.perform(post(PRODUCTS).header("Authorization", admin).contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }
}
