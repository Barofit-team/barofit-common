package com.barofit.migration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.barofit.common.migration.ModuleSchema;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;

class ModuleMigrationsTest {

  @Test
  void retries_for_the_configured_duration_before_giving_up() {
    var start = Instant.now();

    assertThatThrownBy(() ->
            new ModuleMigrations(
                unreachableDataSource(), List.of(new ModuleSchema("unused")), 2, 1))
        .hasMessageContaining("Unable to obtain connection from database");

    // connectRetries=2, connectRetriesInterval=1초 -> 재시도 사이 대기만으로 최소 2초가 걸려야 한다.
    assertThat(Duration.between(start, Instant.now()))
        .isGreaterThanOrEqualTo(Duration.ofSeconds(2));
  }

  @Test
  void fails_immediately_when_no_retries_are_configured() {
    var start = Instant.now();

    assertThatThrownBy(() ->
        new ModuleMigrations(unreachableDataSource(), List.of(new ModuleSchema("unused")), 0, 1));

    assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofSeconds(1));
  }

  private static DataSource unreachableDataSource() {
    var dataSource = new PGSimpleDataSource();
    // 포트 1은 리스너가 없어 즉시 "Connection refused"로 실패한다 (RDS 재시작 중 겪는 증상과 동일).
    dataSource.setServerNames(new String[] {"127.0.0.1"});
    dataSource.setPortNumbers(new int[] {1});
    dataSource.setDatabaseName("unreachable");
    return dataSource;
  }
}
