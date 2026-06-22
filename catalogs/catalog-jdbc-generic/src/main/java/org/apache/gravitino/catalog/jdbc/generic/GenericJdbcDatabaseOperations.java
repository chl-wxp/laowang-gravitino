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
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.sql.DataSource;
import org.apache.gravitino.catalog.jdbc.JdbcSchema;
import org.apache.gravitino.catalog.jdbc.converter.JdbcExceptionConverter;
import org.apache.gravitino.catalog.jdbc.operation.JdbcDatabaseOperations;
import org.apache.gravitino.exceptions.NoSuchSchemaException;
import org.apache.gravitino.exceptions.SchemaAlreadyExistsException;
import org.apache.gravitino.meta.AuditInfo;

/** Read-only schema operations based on standard JDBC metadata. */
public class GenericJdbcDatabaseOperations extends JdbcDatabaseOperations {

  private String catalogPattern;
  private String schemaPattern;
  private Set<String> includeSchemas;
  private Set<String> excludeSchemas;

  @Override
  public void initialize(
      DataSource dataSource, JdbcExceptionConverter exceptionMapper, Map<String, String> conf) {
    super.initialize(dataSource, exceptionMapper, conf);
    GenericJdbcConfig config = new GenericJdbcConfig(conf);
    this.catalogPattern = config.catalogPattern();
    this.schemaPattern = config.schemaPattern();
    this.includeSchemas = config.includeSchemas();
    this.excludeSchemas = config.excludeSchemas();
  }

  @Override
  public void create(String databaseName, String comment, Map<String, String> properties)
      throws SchemaAlreadyExistsException {
    throw GenericJdbcMetadataUtils.readOnlyException("creating schemas");
  }

  @Override
  public boolean delete(String databaseName, boolean cascade) {
    throw GenericJdbcMetadataUtils.readOnlyException("dropping schemas");
  }

  @Override
  public List<String> listDatabases() {
    List<String> schemaNames = new ArrayList<>();
    try (Connection connection = getConnection()) {
      DatabaseMetaData metaData = connection.getMetaData();
      try (ResultSet schemas = metaData.getSchemas(catalogPattern, schemaPattern)) {
        while (schemas.next()) {
          String schemaName = schemas.getString("TABLE_SCHEM");
          if (GenericJdbcMetadataUtils.acceptSchema(schemaName, includeSchemas, excludeSchemas)) {
            schemaNames.add(schemaName);
          }
        }
      }
      return schemaNames;
    } catch (SQLException se) {
      throw this.exceptionMapper.toGravitinoException(se);
    }
  }

  @Override
  public boolean exist(String databaseName) {
    return listDatabases().contains(databaseName);
  }

  @Override
  public JdbcSchema load(String databaseName) throws NoSuchSchemaException {
    if (!exist(databaseName)) {
      throw new NoSuchSchemaException("Schema %s could not be found", databaseName);
    }

    return JdbcSchema.builder()
        .withName(databaseName)
        .withProperties(ImmutableMap.of())
        .withAuditInfo(AuditInfo.EMPTY)
        .build();
  }

  @Override
  protected boolean supportSchemaComment() {
    return false;
  }

  @Override
  protected Set<String> createSysDatabaseNameSet() {
    return Collections.emptySet();
  }
}
