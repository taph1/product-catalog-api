package com.musta.product_catalog_api.config;

import com.musta.product_catalog_api.entity.Category;
import com.musta.product_catalog_api.entity.Product;
import com.musta.product_catalog_api.entity.User;
import com.musta.product_catalog_api.entity.UserRole;
import com.musta.product_catalog_api.repository.CategoryRepository;
import com.musta.product_catalog_api.repository.ProductRepository;
import com.musta.product_catalog_api.repository.UserRepository;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

// Creates the first admin and, in demo mode, some sample products
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository users;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final String adminUsername;
    private final String adminPassword;
    private final boolean demoData;

    public DataInitializer(UserRepository users, CategoryRepository categories, ProductRepository products,
                           @Value("${app.admin.username:}") String adminUsername,
                           @Value("${app.admin.password:}") String adminPassword,
                           @Value("${app.demo-data:false}") boolean demoData) {
        this.users = users;
        this.categories = categories;
        this.products = products;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
        this.demoData = demoData;
    }

    @Override
    public void run(ApplicationArguments args) {
        createAdmin();
        if (demoData && categories.count() == 0) {
            createDemoData();
        }
    }

    private void createAdmin() {
        if (adminUsername.isBlank() || adminPassword.isBlank()) {
            logger.warn("ADMIN_USERNAME and ADMIN_PASSWORD are not set: no admin account was created");
            return;
        }
        if (users.findByUsername(adminUsername).isEmpty()) {
            users.save(new User(adminUsername, BCrypt.hashpw(adminPassword, BCrypt.gensalt(12)), UserRole.ADMIN));
            logger.info("Admin account created");
        }
    }

    private void createDemoData() {
        Category informatica = categories.save(new Category(null, "Informática"));
        Category audio = categories.save(new Category(null, "Audio"));
        Category hogar = categories.save(new Category(null, "Hogar"));
        Category deporte = categories.save(new Category(null, "Deporte"));

        products.saveAll(List.of(
                product("Portátil 14\"", "16 GB de memoria y 512 GB de disco SSD", "749.00", 12, informatica),
                product("Teclado mecánico", "Teclado compacto con luz y teclas silenciosas", "69.90", 40, informatica),
                product("Ratón inalámbrico", "Ratón ergonómico con batería recargable", "29.95", 65, informatica),
                product("Monitor 27\"", "Pantalla QHD con altura regulable", "219.00", 0, informatica),
                product("Auriculares Bluetooth", "Cancelación de ruido y 30 horas de batería", "89.90", 25, audio),
                product("Altavoz portátil", "Resistente al agua, para casa o la playa", "45.50", 33, audio),
                product("Micrófono USB", "Para videollamadas, clases y pódcast", "59.00", 8, audio),
                product("Cafetera italiana", "Seis tazas, apta para inducción", "24.95", 50, hogar),
                product("Lámpara de escritorio", "Luz LED con tres tonos", "32.00", 18, hogar),
                product("Robot aspirador", "Mapa de la casa y control desde el móvil", "199.99", 0, hogar),
                product("Esterilla de yoga", "Antideslizante, de 6 mm", "19.90", 70, deporte),
                product("Botella térmica", "Mantiene el frío 24 horas, 750 ml", "17.50", 90, deporte),
                product("Mochila de montaña", "30 litros, con funda para la lluvia", "54.90", 14, deporte)
        ));
        logger.info("Demo data created");
    }

    private Product product(String name, String description, String price, int stock, Category category) {
        return new Product(null, name, description, new BigDecimal(price), stock, category);
    }
}
