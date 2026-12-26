package com.shopverse.inventory;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

// A real MySQL AND a real Kafka in Docker for the tests.
// @ServiceConnection points spring.datasource.* and spring.kafka.bootstrap-servers at them.
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    static final MySQLContainer MYSQL = new MySQLContainer(DockerImageName.parse("mysql:8.4"));
    static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("apache/kafka-native:4.1.1"));

    @Bean
    @ServiceConnection
    MySQLContainer mysql(){
        return MYSQL;
    }

    @Bean
    @ServiceConnection
    KafkaContainer kafka(){
        return KAFKA;
    }
}