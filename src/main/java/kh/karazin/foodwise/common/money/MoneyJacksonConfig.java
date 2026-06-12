package kh.karazin.foodwise.common.money;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.JacksonModule;

/**
 * Registers {@link MoneyJacksonModule} with the Spring Boot 4 auto-configured Jackson 3
 * {@code JsonMapper}, so REST request/response bodies use the Money wire form
 * {@code {"amount":"300.00","currency":"UAH"}}. Picked up by every service via
 * {@code scanBasePackages = "kh.karazin.foodwise.common"}.
 *
 * <p>The Kafka / outbox path is migrated to the same module in Phase 7 (see ADR 0012).
 */
@Configuration(proxyBeanMethods = false)
public class MoneyJacksonConfig {

    @Bean
    JacksonModule moneyJacksonModule() {
        return new MoneyJacksonModule();
    }
}
