---
title: "Generic JDBC Catalog"
slug: "/jdbc-generic-catalog"
keywords:
- jdbc
- generic jdbc
- metadata
license: "This software is licensed under the Apache License version 2."
---

## Introduction

Apache Gravitino provides a generic read-only JDBC catalog for best-effort metadata discovery from JDBC-compatible databases that do not yet have dedicated Gravitino catalogs.

The generic JDBC catalog uses standard `java.sql.DatabaseMetaData` APIs to discover schemas, tables, views, columns, primary keys, and unique keys. It is not intended to replace dedicated JDBC catalogs such as MySQL or PostgreSQL when full dialect-specific support is required.

## Catalog

### Catalog Capabilities

- Gravitino catalog corresponds to a JDBC data source.
- Supports read-only metadata discovery for schemas, tables, views, columns, primary keys, and unique keys.
- Preserves unknown or vendor-specific JDBC types as Gravitino external types.
- Does not support schema or table DDL operations.

### Catalog Properties

If you use the generic JDBC catalog, you must provide `jdbc-url`, `jdbc-driver`, `jdbc-user`, and `jdbc-password` to catalog properties. Besides the [common catalog properties](./gravitino-server-config.md#catalog-properties-configuration), the generic JDBC catalog has the following properties:

| Configuration item                 | Description                                                                 | Default value | Required | Since Version |
|------------------------------------|-----------------------------------------------------------------------------|---------------|----------|---------------|
| `jdbc-url`                         | JDBC URL for connecting to the database.                                     | (none)        | Yes      | 0.3.0         |
| `jdbc-driver`                      | The driver of the JDBC connection.                                           | (none)        | Yes      | 0.3.0         |
| `jdbc-user`                        | The JDBC user name.                                                          | (none)        | Yes      | 0.3.0         |
| `jdbc-password`                    | The JDBC password.                                                           | (none)        | Yes      | 0.3.0         |
| `jdbc.pool.min-size`               | The minimum number of connections in the pool.                               | `2`           | No       | 0.3.0         |
| `jdbc.pool.max-size`               | The maximum number of connections in the pool.                               | `10`          | No       | 0.3.0         |
| `jdbc.pool.max-wait-ms`            | The maximum Duration that the pool will wait for a connection to be returned.| `30000`       | No       | 1.1.0         |
| `jdbc.metadata.catalog-pattern`    | Catalog pattern passed to JDBC metadata calls.                               | (none)        | No       | 1.1.0         |
| `jdbc.metadata.schema-pattern`     | Schema pattern passed to JDBC metadata calls.                                | `%`           | No       | 1.1.0         |
| `jdbc.metadata.table-types`        | Comma-separated JDBC table types to expose.                                  | `TABLE,VIEW`  | No       | 1.1.0         |
| `jdbc.metadata.include-schemas`    | Comma-separated schema names to include.                                     | (none)        | No       | 1.1.0         |
| `jdbc.metadata.exclude-schemas`    | Comma-separated schema names to exclude.                                     | (none)        | No       | 1.1.0         |

:::caution
Download the corresponding JDBC driver to the `catalogs/jdbc-generic/libs` directory.
:::

### Catalog Operations

Refer to [Manage Relational Metadata Using Gravitino](./manage-relational-metadata-using-gravitino.md#catalog-operations) for more details.

## Schema

### Schema Capabilities

- Lists and loads schemas from `DatabaseMetaData.getSchemas`.
- Does not support creating, altering, or dropping schemas.

### Schema Properties

- Doesn't support any schema property settings.

## Table

### Table Capabilities

- Lists and loads tables and views from `DatabaseMetaData.getTables`.
- Loads columns from `DatabaseMetaData.getColumns`.
- Loads primary keys and unique keys from `DatabaseMetaData.getPrimaryKeys` and `DatabaseMetaData.getIndexInfo`.
- Does not support creating, altering, dropping, or purging tables.

### Table Column Types

The generic JDBC catalog maps standard `java.sql.Types` conservatively:

| JDBC Type | Gravitino Type |
|-----------|----------------|
| `BOOLEAN`, `BIT` | `Boolean` |
| `TINYINT` | `Byte` |
| `SMALLINT` | `Short` |
| `INTEGER` | `Integer` |
| `BIGINT` | `Long` |
| `FLOAT`, `REAL` | `Float` |
| `DOUBLE` | `Double` |
| `DECIMAL`, `NUMERIC` | `Decimal` when precision and scale are valid |
| `CHAR`, `NCHAR` | `FixedChar` when length is available |
| `VARCHAR`, `NVARCHAR` | `VarChar` when length is available |
| `LONGVARCHAR`, `LONGNVARCHAR`, `CLOB`, `NCLOB` | `String` |
| `DATE` | `Date` |
| `TIME` | `Time` |
| `TIMESTAMP` | `Timestamp` |
| `TIMESTAMP_WITH_TIMEZONE` | `Timestamp_tz` |
| `BINARY`, `VARBINARY`, `LONGVARBINARY`, `BLOB` | `Binary` |
| Unknown or unsafe types | `ExternalType` |
