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

import org.apache.gravitino.catalog.jdbc.generic.GenericJdbcTypeConverter.GenericJdbcTypeBean;
import org.apache.gravitino.rel.types.Types;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class TestGenericJdbcTypeConverter {

  private final GenericJdbcTypeConverter converter = new GenericJdbcTypeConverter();

  @Test
  public void testStandardJdbcTypeMapping() {
    Assertions.assertEquals(
        Types.BooleanType.get(), converter.toGravitino(type(java.sql.Types.BOOLEAN, "BOOLEAN")));
    Assertions.assertEquals(
        Types.BooleanType.get(), converter.toGravitino(type(java.sql.Types.BIT, "BIT")));
    Assertions.assertEquals(
        Types.ByteType.get(), converter.toGravitino(type(java.sql.Types.TINYINT, "TINYINT")));
    Assertions.assertEquals(
        Types.ShortType.get(), converter.toGravitino(type(java.sql.Types.SMALLINT, "SMALLINT")));
    Assertions.assertEquals(
        Types.IntegerType.get(), converter.toGravitino(type(java.sql.Types.INTEGER, "INTEGER")));
    Assertions.assertEquals(
        Types.LongType.get(), converter.toGravitino(type(java.sql.Types.BIGINT, "BIGINT")));
    Assertions.assertEquals(
        Types.FloatType.get(), converter.toGravitino(type(java.sql.Types.FLOAT, "FLOAT")));
    Assertions.assertEquals(
        Types.FloatType.get(), converter.toGravitino(type(java.sql.Types.REAL, "REAL")));
    Assertions.assertEquals(
        Types.DoubleType.get(), converter.toGravitino(type(java.sql.Types.DOUBLE, "DOUBLE")));
    Assertions.assertEquals(
        Types.StringType.get(), converter.toGravitino(type(java.sql.Types.CLOB, "CLOB")));
    Assertions.assertEquals(
        Types.DateType.get(), converter.toGravitino(type(java.sql.Types.DATE, "DATE")));
    Assertions.assertEquals(
        Types.BinaryType.get(), converter.toGravitino(type(java.sql.Types.BLOB, "BLOB")));
  }

  @Test
  public void testParameterizedTypeMapping() {
    GenericJdbcTypeBean decimal = type(java.sql.Types.DECIMAL, "DECIMAL");
    decimal.setColumnSize(10);
    decimal.setScale(2);
    Assertions.assertEquals(Types.DecimalType.of(10, 2), converter.toGravitino(decimal));

    GenericJdbcTypeBean varchar = type(java.sql.Types.VARCHAR, "VARCHAR");
    varchar.setColumnSize(32);
    Assertions.assertEquals(Types.VarCharType.of(32), converter.toGravitino(varchar));

    GenericJdbcTypeBean fixedChar = type(java.sql.Types.CHAR, "CHAR");
    fixedChar.setColumnSize(8);
    Assertions.assertEquals(Types.FixedCharType.of(8), converter.toGravitino(fixedChar));

    GenericJdbcTypeBean time = type(java.sql.Types.TIME, "TIME");
    time.setDatetimePrecision(3);
    Assertions.assertEquals(Types.TimeType.of(3), converter.toGravitino(time));

    GenericJdbcTypeBean timestamp = type(java.sql.Types.TIMESTAMP, "TIMESTAMP");
    timestamp.setDatetimePrecision(6);
    Assertions.assertEquals(
        Types.TimestampType.withoutTimeZone(6), converter.toGravitino(timestamp));
  }

  @Test
  public void testUnsafeOrUnknownTypesBecomeExternalType() {
    GenericJdbcTypeBean invalidDecimal = type(java.sql.Types.DECIMAL, "DECIMAL(100,2)");
    invalidDecimal.setColumnSize(100);
    invalidDecimal.setScale(2);
    Assertions.assertEquals(
        Types.ExternalType.of("DECIMAL(100,2)"), converter.toGravitino(invalidDecimal));

    Assertions.assertEquals(
        Types.ExternalType.of("GEOMETRY"),
        converter.toGravitino(type(java.sql.Types.OTHER, "GEOMETRY")));
  }

  @Test
  public void testFromGravitinoIsReadOnly() {
    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () -> converter.fromGravitino(Types.IntegerType.get()));
  }

  private static GenericJdbcTypeBean type(int jdbcType, String typeName) {
    return new GenericJdbcTypeBean(jdbcType, typeName);
  }
}
