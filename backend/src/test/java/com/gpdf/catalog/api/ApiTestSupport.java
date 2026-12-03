package com.gpdf.catalog.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.gpdf.catalog.TestcontainersConfiguration;
import com.gpdf.catalog.client.ViaCepClient;
import com.gpdf.catalog.entity.Product;
import com.gpdf.catalog.repository.ProductRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
abstract class ApiTestSupport {

    protected static final RequestPostProcessor ADMIN = httpBasic("admin", "admin123");
    protected static final RequestPostProcessor MARIA = httpBasic("maria", "cliente123");
    protected static final RequestPostProcessor JOAO = httpBasic("joao", "cliente123");

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ProductRepository productRepository;

    @MockitoBean
    protected ViaCepClient viaCepClient;

    protected Product createProduct(String name, String price, int stock) {
        return productRepository.save(Product.builder()
                .name(name)
                .description("Produto de teste")
                .price(new BigDecimal(price))
                .stock(stock)
                .build());
    }

    protected int stockOf(Product product) {
        return productRepository.findById(product.getId()).orElseThrow().getStock();
    }

    protected String manualAddress() {
        return """
            {"cep": "57000000", "street": "Rua do Sol", "number": "10", "neighborhood": "Centro", "city": "Maceió", "state": "AL"}
            """;
    }
}
