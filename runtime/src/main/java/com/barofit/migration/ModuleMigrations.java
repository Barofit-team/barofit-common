package com.barofit.migration;

import com.barofit.common.migration.ModuleSchema;
import java.util.List;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.flywaydb.core.Flyway;

/** 모듈 schema마다 Flyway를 따로 실행한다 */
@Slf4j
public class ModuleMigrations {

  // RDS가 재시작 직후 아직 연결을 받지 못하는 몇 분(~3분) 사이에 Pod가 뜨면 재시도 없이 바로
  // 크래시하던 문제(trouble/2026-12-01 RDS 재시작 크래시 조사 참고) 완화용. k8s startupProbe
  // 허용 시간(10분)보다 짧게 잡아 Flyway가 재시도하는 동안 startup probe가 먼저 죽이지 않게 한다.
  private static final int CONNECT_RETRIES = 20;
  private static final int CONNECT_RETRIES_INTERVAL_SECONDS = 15;

  ModuleMigrations(DataSource dataSource, List<ModuleSchema> schemas) {
    this(dataSource, schemas, CONNECT_RETRIES, CONNECT_RETRIES_INTERVAL_SECONDS);
  }

  ModuleMigrations(
      DataSource dataSource,
      List<ModuleSchema> schemas,
      int connectRetries,
      int connectRetriesIntervalSeconds) {
    for (ModuleSchema schema : schemas) {
      var result =
          Flyway.configure()
              .dataSource(dataSource)
              .schemas(schema.name())
              .locations(schema.migrationLocation())
              .createSchemas(true)
              .connectRetries(connectRetries)
              .connectRetriesInterval(connectRetriesIntervalSeconds)
              .load()
              .migrate();
      log.info(
          "Flyway migrated schema '{}' ({} migrations applied)",
          schema.name(),
          result.migrationsExecuted);
    }
  }
}
