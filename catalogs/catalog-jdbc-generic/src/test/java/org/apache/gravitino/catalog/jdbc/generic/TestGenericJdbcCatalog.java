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
import org.apache.gravitino.NameIdentifier;
import org.apache.gravitino.catalog.jdbc.config.JdbcConfig;
import org.apache.gravitino.connector.PropertiesMetadata;
import org.apache.gravitino.rel.TableChange;
import org.apache.gravitino.rel.expressions.distributions.Distributions;
import org.apache.gravitino.rel.indexes.Indexes;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class TestGenericJdbcCatalog {

  @Test
  public void testCatalogProviderBasics() {
    GenericJdbcCatalog catalog = new GenericJdbcCatalog();
    Assertions.assertEquals("jdbc-generic", catalog.shortName());

    PropertiesMetadata propertiesMetadata = catalog.catalogPropertiesMetadata();
    Assertions.assertTrue(propertiesMetadata.containsProperty(JdbcConfig.JDBC_URL.getKey()));
    Assertions.assertTrue(
        propertiesMetadata.containsProperty(GenericJdbcConfig.METADATA_SCHEMA_PATTERN));
    Assertions.assertEquals(
        GenericJdbcConfig.DEFAULT_TABLE_TYPES,
        propertiesMetadata.getDefaultValue(GenericJdbcConfig.METADATA_TABLE_TYPES));
  }

  @Test
  public void testCatalogOperationsAreReadOnly() {
    GenericJdbcCatalogOperations operations =
        new GenericJdbcCatalogOperations(
            new org.apache.gravitino.catalog.jdbc.converter.JdbcExceptionConverter() {},
            new GenericJdbcTypeConverter(),
            new GenericJdbcDatabaseOperations(),
            new GenericJdbcTableOperations(),
            new org.apache.gravitino.catalog.jdbc.converter.JdbcColumnDefaultValueConverter());

    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () -> operations.createSchema(NameIdentifier.of("schema"), null, ImmutableMap.of()));
    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () -> operations.alterSchema(NameIdentifier.of("schema")));
    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () -> operations.dropSchema(NameIdentifier.of("schema"), false));
    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () ->
            operations.createTable(
                NameIdentifier.of("schema", "table"),
                new org.apache.gravitino.rel.Column[0],
                null,
                ImmutableMap.of(),
                null,
                Distributions.NONE,
                null,
                Indexes.EMPTY_INDEXES));
    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () ->
            operations.alterTable(
                NameIdentifier.of("schema", "table"), TableChange.rename("new_table")));
    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () -> operations.dropTable(NameIdentifier.of("schema", "table")));
    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () -> operations.purgeTable(NameIdentifier.of("schema", "table")));
  }
}
