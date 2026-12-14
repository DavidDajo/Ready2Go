package com.example.ready2gobackend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

// Lets the email listener run on Spring Boot's task executor, so SMTP never slows down an HTTP response
@Configuration
@EnableAsync
public class AsyncConfig {
}
