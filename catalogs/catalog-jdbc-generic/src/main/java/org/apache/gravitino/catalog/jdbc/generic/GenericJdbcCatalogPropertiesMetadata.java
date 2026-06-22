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

import static org.apache.gravitino.connector.PropertyEntry.stringOptionalPropertyEntry;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import java.util.List;
import java.util.Map;
import org.apache.gravitino.catalog.jdbc.JdbcCatalogPropertiesMetadata;
import org.apache.gravitino.catalog.jdbc.config.JdbcConfig;
import org.apache.gravitino.connector.PropertyEntry;

/** Catalog property metadata for the generic JDBC catalog. */
public class GenericJdbcCatalogPropertiesMetadata extends JdbcCatalogPropertiesMetadata {

  private static final List<String> GENERIC_JDBC_PROPERTIES =
      ImmutableList.<String>builder()
          .add(JdbcConfig.JDBC_URL.getKey())
          .add(JdbcConfig.JDBC_DRIVER.getKey())
          .add(JdbcConfig.USERNAME.getKey())
          .add(JdbcConfig.PASSWORD.getKey())
          .add(JdbcConfig.POOL_MIN_SIZE.getKey())
          .add(JdbcConfig.POOL_MAX_SIZE.getKey())
          .add(JdbcConfig.TEST_ON_BORROW.getKey())
          .addAll(GenericJdbcConfig.METADATA_PROPERTIES)
          .build();

  private static final Map<String, PropertyEntry<?>> PROPERTIES_METADATA;

  static {
    List<PropertyEntry<?>> propertyEntries =
        ImmutableList.of(
            stringOptionalPropertyEntry(
                GenericJdbcConfig.METADATA_CATALOG_PATTERN,
                "The JDBC catalog pattern passed to DatabaseMetaData metadata calls.",
                false /* immutable */,
                null /* defaultValue */,
                false /* hidden */),
            stringOptionalPropertyEntry(
                GenericJdbcConfig.METADATA_SCHEMA_PATTERN,
                "The JDBC schema pattern passed to DatabaseMetaData metadata calls.",
                false /* immutable */,
                GenericJdbcConfig.DEFAULT_SCHEMA_PATTERN,
                false /* hidden */),
            stringOptionalPropertyEntry(
                GenericJdbcConfig.METADATA_TABLE_TYPES,
                "Comma-separated JDBC table types to expose, such as TABLE,VIEW.",
                false /* immutable */,
                GenericJdbcConfig.DEFAULT_TABLE_TYPES,
                false /* hidden */),
            stringOptionalPropertyEntry(
                GenericJdbcConfig.METADATA_INCLUDE_SCHEMAS,
                "Comma-separated JDBC schema names to include.",
                false /* immutable */,
                null /* defaultValue */,
                false /* hidden */),
            stringOptionalPropertyEntry(
                GenericJdbcConfig.METADATA_EXCLUDE_SCHEMAS,
                "Comma-separated JDBC schema names to exclude.",
                false /* immutable */,
                null /* defaultValue */,
                false /* hidden */));
    PROPERTIES_METADATA =
        ImmutableMap.<String, PropertyEntry<?>>builder()
            .putAll(Maps.uniqueIndex(propertyEntries, PropertyEntry::getName))
            .build();
  }

  @Override
  protected Map<String, PropertyEntry<?>> specificPropertyEntries() {
    return ImmutableMap.<String, PropertyEntry<?>>builder()
        .putAll(super.specificPropertyEntries())
        .putAll(PROPERTIES_METADATA)
        .build();
  }

  @Override
  public Map<String, String> transformProperties(Map<String, String> properties) {
    Map<String, String> result = Maps.newHashMap();
    properties.forEach(
        (key, value) -> {
          if (GENERIC_JDBC_PROPERTIES.contains(key)) {
            result.put(key, value);
          }
        });
    return result;
  }
}
