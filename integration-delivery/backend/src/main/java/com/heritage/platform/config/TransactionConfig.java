package com.heritage.platform.config;

import javax.sql.DataSource;
import org.neo4j.driver.Driver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.neo4j.core.DatabaseSelectionProvider;
import org.springframework.data.neo4j.core.transaction.Neo4jTransactionManager;
import org.springframework.jdbc.support.JdbcTransactionManager;

@Configuration
public class TransactionConfig {
  @Bean
  public JdbcTransactionManager mysqlTransactionManager(DataSource dataSource) {
    return new JdbcTransactionManager(dataSource);
  }

  @Bean
  public Neo4jTransactionManager transactionManager(Driver driver, DatabaseSelectionProvider databaseSelection) {
    return new Neo4jTransactionManager(driver, databaseSelection);
  }
}
