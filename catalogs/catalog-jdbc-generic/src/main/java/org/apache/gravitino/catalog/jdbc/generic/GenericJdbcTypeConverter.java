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

import org.apache.gravitino.catalog.jdbc.converter.JdbcTypeConverter;
import org.apache.gravitino.rel.types.Type;
import org.apache.gravitino.rel.types.Types;

/** Conservative JDBC type converter for the generic JDBC catalog. */
public class GenericJdbcTypeConverter extends JdbcTypeConverter {

  /** JDBC type bean carrying the standard {@code java.sql.Types} integer code. */
  public static class GenericJdbcTypeBean extends JdbcTypeConverter.JdbcTypeBean {

    private final int jdbcType;

    /**
     * Creates a generic JDBC type bean.
     *
     * @param jdbcType the standard JDBC type code
     * @param typeName the database type name
     */
    public GenericJdbcTypeBean(int jdbcType, String typeName) {
      super(typeName);
      this.jdbcType = jdbcType;
    }

    /**
     * Returns the standard JDBC type code.
     *
     * @return JDBC type code
     */
    public int jdbcType() {
      return jdbcType;
    }
  }

  @Override
  public Type toGravitino(JdbcTypeBean typeBean) {
    if (!(typeBean instanceof GenericJdbcTypeBean)) {
      return Types.ExternalType.of(typeBean.getTypeName());
    }

    GenericJdbcTypeBean genericType = (GenericJdbcTypeBean) typeBean;
    switch (genericType.jdbcType()) {
      case java.sql.Types.BOOLEAN:
      case java.sql.Types.BIT:
        return Types.BooleanType.get();
      case java.sql.Types.TINYINT:
        return Types.ByteType.get();
      case java.sql.Types.SMALLINT:
        return Types.ShortType.get();
      case java.sql.Types.INTEGER:
        return Types.IntegerType.get();
      case java.sql.Types.BIGINT:
        return Types.LongType.get();
      case java.sql.Types.FLOAT:
      case java.sql.Types.REAL:
        return Types.FloatType.get();
      case java.sql.Types.DOUBLE:
        return Types.DoubleType.get();
      case java.sql.Types.DECIMAL:
      case java.sql.Types.NUMERIC:
        return toDecimalOrExternal(genericType);
      case java.sql.Types.CHAR:
      case java.sql.Types.NCHAR:
        return genericType.getColumnSize() == null || genericType.getColumnSize() <= 0
            ? Types.StringType.get()
            : Types.FixedCharType.of(genericType.getColumnSize());
      case java.sql.Types.VARCHAR:
      case java.sql.Types.NVARCHAR:
        return genericType.getColumnSize() == null || genericType.getColumnSize() <= 0
            ? Types.StringType.get()
            : Types.VarCharType.of(genericType.getColumnSize());
      case java.sql.Types.LONGVARCHAR:
      case java.sql.Types.LONGNVARCHAR:
      case java.sql.Types.CLOB:
      case java.sql.Types.NCLOB:
        return Types.StringType.get();
      case java.sql.Types.DATE:
        return Types.DateType.get();
      case java.sql.Types.TIME:
        return genericType.getDatetimePrecision() == null
            ? Types.TimeType.get()
            : Types.TimeType.of(genericType.getDatetimePrecision());
      case java.sql.Types.TIMESTAMP:
        return genericType.getDatetimePrecision() == null
            ? Types.TimestampType.withoutTimeZone()
            : Types.TimestampType.withoutTimeZone(genericType.getDatetimePrecision());
      case java.sql.Types.TIMESTAMP_WITH_TIMEZONE:
        return genericType.getDatetimePrecision() == null
            ? Types.TimestampType.withTimeZone()
            : Types.TimestampType.withTimeZone(genericType.getDatetimePrecision());
      case java.sql.Types.BINARY:
      case java.sql.Types.VARBINARY:
      case java.sql.Types.LONGVARBINARY:
      case java.sql.Types.BLOB:
        return Types.BinaryType.get();
      default:
        return Types.ExternalType.of(genericType.getTypeName());
    }
  }

  @Override
  public String fromGravitino(Type type) {
    throw GenericJdbcMetadataUtils.readOnlyException("converting Gravitino types to JDBC types");
  }

  private static Type toDecimalOrExternal(GenericJdbcTypeBean typeBean) {
    Integer precision = typeBean.getColumnSize();
    Integer scale = typeBean.getScale();
    if (precision == null
        || scale == null
        || precision <= 0
        || precision > 38
        || scale < 0
        || scale > precision) {
      return Types.ExternalType.of(typeBean.getTypeName());
    }
    return Types.DecimalType.of(precision, scale);
  }
}
