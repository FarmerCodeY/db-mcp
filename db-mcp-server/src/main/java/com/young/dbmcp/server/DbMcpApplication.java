package com.young.dbmcp.server;

import com.young.dbmcp.mysql.MySqlAdapter;
import com.young.dbmcp.server.config.Inventory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableConfigurationProperties(Inventory.class)
public class DbMcpApplication {
    public static void main(String[] args) {
        SpringApplication.run(DbMcpApplication.class, args);
    }

    @Bean
    MySqlAdapter mysqlAdapter() { return new MySqlAdapter(); }
}
