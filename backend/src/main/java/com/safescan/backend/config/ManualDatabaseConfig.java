package com.safescan.backend.config;

import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.orm.jpa.EntityManagerFactoryBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;

@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(
        entityManagerFactoryRef = "manualEntityManagerFactory",
        transactionManagerRef = "manualTransactionManager",
        basePackages = {"com.safescan.backend.repository.manual"} // New package for manual DB repos
)
public class ManualDatabaseConfig {

    @Bean(name = "manualDataSourceProperties")
    @ConfigurationProperties("spring.datasource.manual")
    public DataSourceProperties manualDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean(name = "manualDataSource")
    @ConfigurationProperties("spring.datasource.manual.hikari")
    public DataSource manualDataSource(@Qualifier("manualDataSourceProperties") DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().type(HikariDataSource.class).build();
    }

    @Bean(name = "manualEntityManagerFactory")
    public LocalContainerEntityManagerFactoryBean manualEntityManagerFactory(
            EntityManagerFactoryBuilder builder,
            @Qualifier("manualDataSource") DataSource dataSource) {
        return builder
                .dataSource(dataSource)
                .packages("com.safescan.backend.entity.manual") // New package for manual DB entities
                .persistenceUnit("manual")
                .build();
    }

    @Bean(name = "manualTransactionManager")
    public PlatformTransactionManager manualTransactionManager(
            @Qualifier("manualEntityManagerFactory") EntityManagerFactory manualEntityManagerFactory) {
        return new JpaTransactionManager(manualEntityManagerFactory);
    }
}
