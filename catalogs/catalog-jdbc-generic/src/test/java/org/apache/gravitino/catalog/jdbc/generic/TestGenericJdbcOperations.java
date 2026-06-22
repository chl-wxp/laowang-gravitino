/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *  http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.gravitino.catalog.jdbc.generic;

import com.google.common.collect.ImmutableMap;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.apache.gravitino.catalog.jdbc.JdbcTable;
import org.apache.gravitino.catalog.jdbc.config.JdbcConfig;
import org.apache.gravitino.catalog.jdbc.converter.JdbcColumnDefaultValueConverter;
import org.apache.gravitino.catalog.jdbc.converter.JdbcExceptionConverter;
import org.apache.gravitino.exceptions.NoSuchSchemaException;
import org.apache.gravitino.exceptions.NoSuchTableException;
import org.apache.gravitino.rel.Column;
import org.apache.gravitino.rel.TableChange;
import org.apache.gravitino.rel.expressions.distributions.Distributions;
import org.apache.gravitino.rel.indexes.Index;
import org.apache.gravitino.rel.indexes.Indexes;
import org.apache.gravitino.rel.types.Types;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class TestGenericJdbcOperations {

  private static final String SCHEMA_NAME = "APP";
  private static final String EXCLUDED_SCHEMA_NAME = "ARCHIVE";
  private static final String TABLE_NAME = "PEOPLE";
  private static final String VIEW_NAME = "PEOPLE_VIEW";

  private JdbcDataSource dataSource;
  private GenericJdbcDatabaseOperations databaseOperations;
  private GenericJdbcTableOperations tableOperations;

  @BeforeEach
  public void setUp() throws SQLException {
    dataSource = new JdbcDataSource();
    dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    dataSource.setUser("sa");
    dataSource.setPassword("");

    try (Connection connection = dataSource.getConnection();
        Statement statement = connection.createStatement()) {
      statement.execute("CREATE SCHEMA APP");
      statement.execute("CREATE SCHEMA ARCHIVE");
      statement.execute(
          "CREATE TABLE APP.PEOPLE ("
              + "ID INTEGER NOT NULL PRIMARY KEY, "
              + "NAME VARCHAR(32), "
              + "AMOUNT DECIMAL(10, 2), "
              + "PAYLOAD BINARY(8))");
      statement.execute("CREATE UNIQUE INDEX UK_PEOPLE_NAME ON APP.PEOPLE(NAME)");
      statement.execute("CREATE VIEW APP.PEOPLE_VIEW AS SELECT ID, NAME FROM APP.PEOPLE");
      statement.execute("COMMENT ON TABLE APP.PEOPLE IS 'people table'");
      statement.execute("COMMENT ON COLUMN APP.PEOPLE.NAME IS 'person name'");
    }

    JdbcExceptionConverter exceptionConverter = new JdbcExceptionConverter() {};
    Map<String, String> conf =
        ImmutableMap.of(
            JdbcConfig.JDBC_URL.getKey(),
            dataSource.getUrl(),
            GenericJdbcConfig.METADATA_TABLE_TYPES,
            "BASE TABLE,TABLE,VIEW",
            GenericJdbcConfig.METADATA_INCLUDE_SCHEMAS,
            SCHEMA_NAME + "," + EXCLUDED_SCHEMA_NAME,
            GenericJdbcConfig.METADATA_EXCLUDE_SCHEMAS,
            EXCLUDED_SCHEMA_NAME);
    databaseOperations = new GenericJdbcDatabaseOperations();
    databaseOperations.initialize(dataSource, exceptionConverter, conf);
    tableOperations = new GenericJdbcTableOperations();
    tableOperations.initialize(
        dataSource,
        exceptionConverter,
        new GenericJdbcTypeConverter(),
        new JdbcColumnDefaultValueConverter(),
        conf);
  }

  @Test
  public void testListAndLoadSchemas() {
    Assertions.assertEquals(List.of(SCHEMA_NAME), databaseOperations.listDatabases());
    Assertions.assertTrue(databaseOperations.exist(SCHEMA_NAME));
    Assertions.assertFalse(databaseOperations.exist(EXCLUDED_SCHEMA_NAME));
    Assertions.assertEquals(SCHEMA_NAME, databaseOperations.load(SCHEMA_NAME).name());
    Assertions.assertThrows(
        NoSuchSchemaException.class, () -> databaseOperations.load(EXCLUDED_SCHEMA_NAME));
  }

  @Test
  public void testListTablesWithTableTypeFiltering() throws NoSuchSchemaException {
    Assertions.assertEquals(
        List.of(TABLE_NAME, VIEW_NAME), tableOperations.listTables(SCHEMA_NAME));

    GenericJdbcTableOperations viewOnlyOperations = new GenericJdbcTableOperations();
    viewOnlyOperations.initialize(
        dataSource,
        new JdbcExceptionConverter() {},
        new GenericJdbcTypeConverter(),
        new JdbcColumnDefaultValueConverter(),
        ImmutableMap.of(GenericJdbcConfig.METADATA_TABLE_TYPES, "VIEW"));

    Assertions.assertEquals(List.of(VIEW_NAME), viewOnlyOperations.listTables(SCHEMA_NAME));
    Assertions.assertThrows(
        NoSuchSchemaException.class, () -> tableOperations.listTables("MISSING_SCHEMA"));
  }

  @Test
  public void testLoadTableMetadata() {
    JdbcTable table = tableOperations.load(SCHEMA_NAME, TABLE_NAME);

    Assertions.assertEquals(TABLE_NAME, table.name());
    Assertions.assertEquals("people table", table.comment());
    Assertions.assertEquals(4, table.columns().length);

    Map<String, Column> columns =
        Arrays.stream(table.columns()).collect(Collectors.toMap(Column::name, column -> column));
    Assertions.assertEquals(Types.IntegerType.get(), columns.get("ID").dataType());
    Assertions.assertFalse(columns.get("ID").nullable());
    Assertions.assertEquals(Types.VarCharType.of(32), columns.get("NAME").dataType());
    Assertions.assertEquals("person name", columns.get("NAME").comment());
    Assertions.assertEquals(Types.DecimalType.of(10, 2), columns.get("AMOUNT").dataType());
    Assertions.assertEquals(Types.BinaryType.get(), columns.get("PAYLOAD").dataType());
    Assertions.assertEquals(Distributions.NONE, table.distribution());

    Assertions.assertTrue(
        Arrays.stream(table.index())
            .anyMatch(
                index ->
                    index.type() == Index.IndexType.PRIMARY_KEY
                        && Arrays.deepEquals(new String[][] {{"ID"}}, index.fieldNames())));
    Assertions.assertTrue(
        Arrays.stream(table.index())
            .anyMatch(
                index ->
                    index.type() == Index.IndexType.UNIQUE_KEY
                        && Arrays.deepEquals(new String[][] {{"NAME"}}, index.fieldNames())));
  }

  @Test
  public void testMissingTable() {
    Assertions.assertThrows(
        NoSuchTableException.class, () -> tableOperations.load(SCHEMA_NAME, "MISSING_TABLE"));
  }

  @Test
  public void testLowLevelWriteOperationsAreReadOnly() {
    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () -> databaseOperations.create("NEW_SCHEMA", null, ImmutableMap.of()));
    Assertions.assertThrows(
        UnsupportedOperationException.class, () -> databaseOperations.delete(SCHEMA_NAME, false));
    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () ->
            tableOperations.create(
                SCHEMA_NAME,
                "NEW_TABLE",
                new org.apache.gravitino.catalog.jdbc.JdbcColumn[0],
                null,
                ImmutableMap.of(),
                null,
                Distributions.NONE,
                Indexes.EMPTY_INDEXES));
    Assertions.assertThrows(
        UnsupportedOperationException.class, () -> tableOperations.drop(SCHEMA_NAME, TABLE_NAME));
    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () -> tableOperations.alterTable(SCHEMA_NAME, TABLE_NAME, TableChange.rename("NEW_NAME")));
    Assertions.assertThrows(
        UnsupportedOperationException.class, () -> tableOperations.purge(SCHEMA_NAME, TABLE_NAME));
  }
}
