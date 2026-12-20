package com.library.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables Spring scheduling for hourly reservation hold-expiry checks.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
