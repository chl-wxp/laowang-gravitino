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

import com.google.common.collect.ImmutableList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;

/** Configuration keys for the generic JDBC catalog metadata discovery. */
public class GenericJdbcConfig {

  /** Optional catalog pattern passed to {@code DatabaseMetaData}. */
  public static final String METADATA_CATALOG_PATTERN = "jdbc.metadata.catalog-pattern";

  /** Optional schema pattern passed to {@code DatabaseMetaData}. */
  public static final String METADATA_SCHEMA_PATTERN = "jdbc.metadata.schema-pattern";

  /** Comma-separated JDBC table types to expose. */
  public static final String METADATA_TABLE_TYPES = "jdbc.metadata.table-types";

  /** Comma-separated schema names to include. */
  public static final String METADATA_INCLUDE_SCHEMAS = "jdbc.metadata.include-schemas";

  /** Comma-separated schema names to exclude. */
  public static final String METADATA_EXCLUDE_SCHEMAS = "jdbc.metadata.exclude-schemas";

  /** Default JDBC schema pattern. */
  public static final String DEFAULT_SCHEMA_PATTERN = "%";

  /** Default JDBC table types. */
  public static final String DEFAULT_TABLE_TYPES = "TABLE,VIEW";

  static final List<String> METADATA_PROPERTIES =
      ImmutableList.of(
          METADATA_CATALOG_PATTERN,
          METADATA_SCHEMA_PATTERN,
          METADATA_TABLE_TYPES,
          METADATA_INCLUDE_SCHEMAS,
          METADATA_EXCLUDE_SCHEMAS);

  private final Map<String, String> conf;

  /**
   * Creates a new generic JDBC config.
   *
   * @param conf catalog configuration
   */
  public GenericJdbcConfig(Map<String, String> conf) {
    this.conf = conf;
  }

  /**
   * Returns the catalog pattern for metadata calls.
   *
   * @return catalog pattern, or null when no catalog pattern is configured
   */
  public String catalogPattern() {
    String pattern = conf.get(METADATA_CATALOG_PATTERN);
    if (StringUtils.isBlank(pattern)) {
      return null;
    }
    return normalizePattern(pattern);
  }

  /**
   * Returns the schema pattern for metadata calls.
   *
   * @return schema pattern
   */
  public String schemaPattern() {
    return normalizePattern(conf.getOrDefault(METADATA_SCHEMA_PATTERN, DEFAULT_SCHEMA_PATTERN));
  }

  /**
   * Returns the table types to expose.
   *
   * @return table type array
   */
  public String[] tableTypes() {
    return splitCsv(conf.getOrDefault(METADATA_TABLE_TYPES, DEFAULT_TABLE_TYPES))
        .toArray(new String[0]);
  }

  /**
   * Returns the configured schema include set.
   *
   * @return included schema names
   */
  public Set<String> includeSchemas() {
    return splitCsv(conf.get(METADATA_INCLUDE_SCHEMAS));
  }

  /**
   * Returns the configured schema exclude set.
   *
   * @return excluded schema names
   */
  public Set<String> excludeSchemas() {
    return splitCsv(conf.get(METADATA_EXCLUDE_SCHEMAS));
  }

  private static String normalizePattern(String pattern) {
    return StringUtils.defaultString(pattern).trim().replace('*', '%');
  }

  private static Set<String> splitCsv(String value) {
    if (StringUtils.isBlank(value)) {
      return new LinkedHashSet<>();
    }
    return Arrays.stream(value.split(","))
        .map(String::trim)
        .filter(StringUtils::isNotBlank)
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }
}
