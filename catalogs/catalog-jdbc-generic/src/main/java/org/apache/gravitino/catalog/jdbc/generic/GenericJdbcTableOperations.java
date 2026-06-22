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

import static org.apache.gravitino.rel.Column.DEFAULT_VALUE_NOT_SET;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.apache.commons.lang3.StringUtils;
import org.apache.gravitino.catalog.jdbc.JdbcColumn;
import org.apache.gravitino.catalog.jdbc.bean.JdbcIndexBean;
import org.apache.gravitino.catalog.jdbc.converter.JdbcColumnDefaultValueConverter;
import org.apache.gravitino.catalog.jdbc.converter.JdbcExceptionConverter;
import org.apache.gravitino.catalog.jdbc.converter.JdbcTypeConverter;
import org.apache.gravitino.catalog.jdbc.generic.GenericJdbcTypeConverter.GenericJdbcTypeBean;
import org.apache.gravitino.catalog.jdbc.operation.JdbcTableOperations;
import org.apache.gravitino.exceptions.NoSuchSchemaException;
import org.apache.gravitino.exceptions.NoSuchTableException;
import org.apache.gravitino.exceptions.TableAlreadyExistsException;
import org.apache.gravitino.rel.TableChange;
import org.apache.gravitino.rel.expressions.distributions.Distribution;
import org.apache.gravitino.rel.expressions.sorts.SortOrder;
import org.apache.gravitino.rel.expressions.transforms.Transform;
import org.apache.gravitino.rel.indexes.Index;
import org.apache.gravitino.rel.indexes.Indexes;

/** Read-only table operations based on standard JDBC metadata. */
public class GenericJdbcTableOperations extends JdbcTableOperations {

  private String catalogPattern;
  private String[] tableTypes;

  @Override
  public void initialize(
      DataSource dataSource,
      JdbcExceptionConverter exceptionMapper,
      JdbcTypeConverter jdbcTypeConverter,
      JdbcColumnDefaultValueConverter jdbcColumnDefaultValueConverter,
      Map<String, String> conf) {
    super.initialize(
        dataSource, exceptionMapper, jdbcTypeConverter, jdbcColumnDefaultValueConverter, conf);
    GenericJdbcConfig config = new GenericJdbcConfig(conf);
    this.catalogPattern = config.catalogPattern();
    this.tableTypes = config.tableTypes();
  }

  @Override
  public void create(
      String databaseName,
      String tableName,
      JdbcColumn[] columns,
      String comment,
      Map<String, String> properties,
      Transform[] partitioning,
      Distribution distribution,
      Index[] indexes)
      throws TableAlreadyExistsException {
    throw GenericJdbcMetadataUtils.readOnlyException("creating tables");
  }

  @Override
  public void create(
      String databaseName,
      String tableName,
      JdbcColumn[] columns,
      String comment,
      Map<String, String> properties,
      Transform[] partitioning,
      Distribution distribution,
      Index[] indexes,
      SortOrder[] sortOrders)
      throws TableAlreadyExistsException {
    throw GenericJdbcMetadataUtils.readOnlyException("creating tables");
  }

  @Override
  public boolean drop(String databaseName, String tableName) {
    throw GenericJdbcMetadataUtils.readOnlyException("dropping tables");
  }

  @Override
  public List<String> listTables(String databaseName) throws NoSuchSchemaException {
    List<String> names = new ArrayList<>();
    try (Connection connection = getConnection(databaseName)) {
      if (!schemaExists(connection, databaseName)) {
        throw new NoSuchSchemaException("Schema %s could not be found", databaseName);
      }
      try (ResultSet tables = getTables(connection, databaseName)) {
        while (tables.next()) {
          String schemaName = tables.getString("TABLE_SCHEM");
          if (StringUtils.equals(schemaName, databaseName)) {
            names.add(tables.getString("TABLE_NAME"));
          }
        }
      }
      return names;
    } catch (SQLException se) {
      throw this.exceptionMapper.toGravitinoException(se);
    }
  }

  @Override
  public void rename(String databaseName, String oldTableName, String newTableName)
      throws NoSuchTableException {
    throw GenericJdbcMetadataUtils.readOnlyException("renaming tables");
  }

  @Override
  public void alterTable(String databaseName, String tableName, TableChange... changes)
      throws NoSuchTableException {
    throw GenericJdbcMetadataUtils.readOnlyException("altering tables");
  }

  @Override
  public boolean purge(String databaseName, String tableName) {
    throw GenericJdbcMetadataUtils.readOnlyException("purging tables");
  }

  @Override
  protected Connection getConnection(String catalog) throws SQLException {
    return dataSource.getConnection();
  }

  @Override
  protected ResultSet getTables(Connection connection) throws SQLException {
    return getTables(connection, connection.getSchema());
  }

  @Override
  protected ResultSet getTable(Connection connection, String databaseName, String tableName)
      throws SQLException {
    DatabaseMetaData metaData = connection.getMetaData();
    return metaData.getTables(catalogPattern, databaseName, tableName, tableTypes);
  }

  @Override
  protected ResultSet getColumns(Connection connection, String databaseName, String tableName)
      throws SQLException {
    DatabaseMetaData metaData = connection.getMetaData();
    return metaData.getColumns(catalogPattern, databaseName, tableName, null);
  }

  @Override
  protected ResultSet getIndexInfo(String databaseName, String tableName, DatabaseMetaData metaData)
      throws SQLException {
    return metaData.getIndexInfo(catalogPattern, databaseName, tableName, false, false);
  }

  @Override
  protected ResultSet getPrimaryKeys(
      String databaseName, String tableName, DatabaseMetaData metaData) throws SQLException {
    return metaData.getPrimaryKeys(catalogPattern, databaseName, tableName);
  }

  @Override
  protected List<Index> getIndexes(Connection connection, String databaseName, String tableName)
      throws SQLException {
    DatabaseMetaData metaData = connection.getMetaData();
    List<JdbcIndexBean> indexBeans = new ArrayList<>();

    try (ResultSet primaryKeys = getPrimaryKeys(databaseName, tableName, metaData)) {
      while (primaryKeys.next()) {
        String columnName = primaryKeys.getString("COLUMN_NAME");
        if (StringUtils.isBlank(columnName)) {
          continue;
        }
        indexBeans.add(
            new JdbcIndexBean(
                Index.IndexType.PRIMARY_KEY,
                columnName,
                primaryKeys.getString("PK_NAME"),
                primaryKeys.getInt("KEY_SEQ")));
      }
    }

    Set<String> primaryIndexNames =
        indexBeans.stream().map(JdbcIndexBean::getName).collect(Collectors.toSet());

    try (ResultSet indexInfo = getIndexInfo(databaseName, tableName, metaData)) {
      while (indexInfo.next()) {
        String indexName = indexInfo.getString("INDEX_NAME");
        String columnName = indexInfo.getString("COLUMN_NAME");
        String loadedTableName = indexInfo.getString("TABLE_NAME");
        if (!StringUtils.equals(loadedTableName, tableName)
            || indexInfo.getBoolean("NON_UNIQUE")
            || StringUtils.isBlank(indexName)
            || StringUtils.isBlank(columnName)
            || primaryIndexNames.contains(indexName)) {
          continue;
        }
        indexBeans.add(
            new JdbcIndexBean(
                Index.IndexType.UNIQUE_KEY,
                columnName,
                indexName,
                indexInfo.getInt("ORDINAL_POSITION")));
      }
    }

    return indexBeans.stream()
        .collect(Collectors.groupingBy(JdbcIndexBean::getIndexType))
        .entrySet()
        .stream()
        .flatMap(
            entry ->
                entry.getValue().stream()
                    .collect(Collectors.groupingBy(JdbcIndexBean::getName))
                    .entrySet()
                    .stream()
                    .map(
                        indexEntry ->
                            toIndex(entry.getKey(), indexEntry.getKey(), indexEntry.getValue())))
        .collect(Collectors.toList());
  }

  @Override
  protected JdbcColumn.Builder getColumnBuilder(
      ResultSet columnsResult, String databaseName, String tableName) throws SQLException {
    if (!StringUtils.equals(columnsResult.getString("TABLE_SCHEM"), databaseName)
        || !StringUtils.equals(columnsResult.getString("TABLE_NAME"), tableName)) {
      return null;
    }
    return getBasicJdbcColumnInfo(columnsResult);
  }

  @Override
  protected JdbcColumn.Builder getBasicJdbcColumnInfo(ResultSet column) throws SQLException {
    String typeName = column.getString("TYPE_NAME");
    GenericJdbcTypeBean typeBean = new GenericJdbcTypeBean(column.getInt("DATA_TYPE"), typeName);
    typeBean.setColumnSize(column.getInt("COLUMN_SIZE"));
    if (column.wasNull()) {
      typeBean.setColumnSize(null);
    }
    typeBean.setScale(column.getInt("DECIMAL_DIGITS"));
    if (column.wasNull()) {
      typeBean.setScale(null);
    }
    typeBean.setDatetimePrecision(column.getInt("DECIMAL_DIGITS"));
    if (column.wasNull()) {
      typeBean.setDatetimePrecision(null);
    }

    String comment = column.getString("REMARKS");
    boolean nullable = column.getInt("NULLABLE") == DatabaseMetaData.columnNullable;

    return JdbcColumn.builder()
        .withName(column.getString("COLUMN_NAME"))
        .withType(typeConverter.toGravitino(typeBean))
        .withComment(StringUtils.isEmpty(comment) ? null : comment)
        .withNullable(nullable)
        .withDefaultValue(DEFAULT_VALUE_NOT_SET);
  }

  @Override
  protected boolean getAutoIncrementInfo(ResultSet resultSet) throws SQLException {
    try {
      return "YES".equalsIgnoreCase(resultSet.getString("IS_AUTOINCREMENT"));
    } catch (SQLException se) {
      return false;
    }
  }

  @Override
  protected String generateCreateTableSql(
      String tableName,
      JdbcColumn[] columns,
      String comment,
      Map<String, String> properties,
      Transform[] partitioning,
      Distribution distribution,
      Index[] indexes) {
    throw GenericJdbcMetadataUtils.readOnlyException("generating create table SQL");
  }

  @Override
  protected String generatePurgeTableSql(String tableName) {
    throw GenericJdbcMetadataUtils.readOnlyException("generating purge table SQL");
  }

  @Override
  protected String generateAlterTableSql(
      String databaseName, String tableName, TableChange... changes) {
    throw GenericJdbcMetadataUtils.readOnlyException("generating alter table SQL");
  }

  private ResultSet getTables(Connection connection, String schemaName) throws SQLException {
    DatabaseMetaData metaData = connection.getMetaData();
    return metaData.getTables(catalogPattern, schemaName, null, tableTypes);
  }

  private boolean schemaExists(Connection connection, String schemaName) throws SQLException {
    DatabaseMetaData metaData = connection.getMetaData();
    try (ResultSet schemas = metaData.getSchemas(catalogPattern, schemaName)) {
      while (schemas.next()) {
        if (StringUtils.equals(schemaName, schemas.getString("TABLE_SCHEM"))) {
          return true;
        }
      }
      return false;
    }
  }

  private static Index toIndex(
      Index.IndexType indexType, String indexName, List<JdbcIndexBean> indexBeans) {
    String[][] fieldNames =
        indexBeans.stream()
            .sorted(Comparator.comparingInt(JdbcIndexBean::getOrder))
            .map(JdbcIndexBean::getColName)
            .map(columnName -> new String[] {columnName})
            .toArray(String[][]::new);
    return indexType == Index.IndexType.PRIMARY_KEY
        ? Indexes.primary(indexName, fieldNames, Map.of())
        : Indexes.unique(indexName, fieldNames, Map.of());
  }
}
