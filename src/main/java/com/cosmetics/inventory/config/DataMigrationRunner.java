package com.cosmetics.inventory.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * One-time, idempotent data backfills for columns added after go-live.
 * Each UPDATE is a no-op once everything is migrated, so they cost a few ms per boot.
 * Exists because filtering in SQL cannot match legacy NULL rows the way the
 * null-tolerant entity getters do in Java.
 */
@Component
public class DataMigrationRunner implements ApplicationRunner {
	private final JdbcTemplate jdbc;

	public DataMigrationRunner(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public void run(ApplicationArguments args) {
		// Legacy stock movements predate the location column; they were all MAIN operations.
		jdbc.update("UPDATE stock_movements SET location = 'MAIN' WHERE location IS NULL");
		// Same for cashier personal-sales records.
		jdbc.update("UPDATE my_sales SET branch = 'MAIN' WHERE branch IS NULL");
	}
}
