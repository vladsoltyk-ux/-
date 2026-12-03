package com.ua.amazonua.repository.jpa;

import com.ua.amazonua.AbstractIntegrationTest;
import com.ua.amazonua.domain.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Практичне 2.5: зріз {@code @DataJpaTest} для РЕПОЗИТОРНОГО шару проти РЕАЛЬНОГО
 * PostgreSQL (Testcontainers), а не вбудованої H2.
 *
 * {@code @AutoConfigureTestDatabase(replace = NONE)} вимикає підміну DataSource на
 * вбудовану БД — тому тест іде в контейнер із {@link AbstractIntegrationTest}. Liquibase
 * у зрізі теж запускається, тож схема й FTS-тригер створюються міграціями.
 *
 * АВТОНОМІЯ: {@code @BeforeEach} чистить таблицю, кожен тест сам додає потрібні записи.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProductJpaRepositoryDataJpaTest extends AbstractIntegrationTest {

    @Autowired
    private ProductJpaRepository jpa;

    @BeforeEach
    void cleanState() {
        jpa.deleteAll();
    }

    private void givenProduct(String name, String description) {
        jpa.save(new Product(null, name, new BigDecimal("100.00"), "/images/test.svg",
                List.of("/images/test.svg"), description, "Тест", List.of()));
    }

    @Test
    void searchFullText_findsByWord_andRanks() {
        givenProduct("Навушники бездротові", "Аудіо для дому");
        givenProduct("Клавіатура ігрова", "Периферія");

        List<Product> found = jpa.searchFullText("бездротові");

        assertThat(found).hasSize(1);
        assertThat(found.get(0).getName()).isEqualTo("Навушники бездротові");
    }

    @Test
    void searchFullText_multiWord_narrowsResults() {
        givenProduct("Навушники бездротові", "Аудіо");
        givenProduct("Навушники дротові", "Аудіо");

        // plainto_tsquery ставить AND: обидва слова мають бути в документі
        List<Product> found = jpa.searchFullText("навушники бездротові");

        assertThat(found).hasSize(1);
        assertThat(found.get(0).getName()).isEqualTo("Навушники бездротові");
    }
}
