package com.mapphotoapp.backend

import org.flywaydb.core.Flyway
import org.slf4j.LoggerFactory
import java.sql.Connection
import java.sql.DriverManager

private val databaseLogger = LoggerFactory.getLogger("liujimap-database")

fun runDatabaseMigrations(config: DatabaseConfig) {
    Flyway.configure()
        .dataSource(config.url, config.user, config.password)
        .locations("classpath:db/migration")
        .baselineOnMigrate(true)
        .load()
        .migrate()
}

fun checkDatabase(config: DatabaseConfig): String {
    return try {
        withConnection(config) { connection ->
            connection.createStatement().use { statement ->
                statement.executeQuery("select 1").use { result ->
                    if (result.next()) "up" else "down"
                }
            }
        }
    } catch (error: Throwable) {
        databaseLogger.warn("Database health check failed: ${error.message}")
        "down"
    }
}

fun <T> withConnection(config: DatabaseConfig, block: (Connection) -> T): T {
    DriverManager.getConnection(config.url, config.user, config.password).use { connection ->
        return block(connection)
    }
}

fun <T> Connection.inTransaction(block: () -> T): T {
    val previousAutoCommit = autoCommit
    autoCommit = false
    try {
        val result = block()
        commit()
        return result
    } catch (error: Throwable) {
        rollback()
        throw error
    } finally {
        autoCommit = previousAutoCommit
    }
}
