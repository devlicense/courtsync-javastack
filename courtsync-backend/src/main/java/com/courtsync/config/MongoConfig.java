package com.courtsync.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

/**
 * Enables Spring Data MongoDB repositories. The connection URI is picked up
 * from {@code spring.data.mongodb.uri} in application.yml, so the autoconfigured
 * MongoClient is used — no manual bean is needed.
 */
@Configuration
@EnableMongoRepositories(basePackages = "com.courtsync.repositories")
public class MongoConfig {
}
