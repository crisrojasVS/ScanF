import mysql from 'mysql2/promise';
import { config } from './config.js';

export const pool = mysql.createPool({
  host: config.db.host,
  port: config.db.port,
  user: config.db.user,
  password: config.db.password,
  database: config.db.database,
  waitForConnections: true,
  connectionLimit: 10,
  charset: 'utf8mb4',
  // Las fechas se manejan siempre en UTC (la app las lee como ISO-8601 con "Z").
  timezone: 'Z',
  // DECIMAL llega como número, no como texto.
  decimalNumbers: true,
});

// Cada conexión trabaja en UTC, sin importar la zona horaria del servidor.
pool.pool.on('connection', (connection) => {
  connection.query("SET time_zone = '+00:00'");
});

/** Ejecuta una consulta y devuelve las filas. */
export async function query(sql, params = []) {
  const [rows] = await pool.query(sql, params);
  return rows;
}

/** Devuelve la primera fila o null. */
export async function queryOne(sql, params = []) {
  const rows = await query(sql, params);
  return rows[0] ?? null;
}

/** Ejecuta INSERT/UPDATE/DELETE y devuelve { insertId, affectedRows }. */
export async function execute(sql, params = []) {
  const [result] = await pool.query(sql, params);
  return result;
}

/** Ejecuta varias operaciones en una transacción. */
export async function transaction(work) {
  const connection = await pool.getConnection();
  try {
    await connection.beginTransaction();
    const result = await work(connection);
    await connection.commit();
    return result;
  } catch (error) {
    await connection.rollback();
    throw error;
  } finally {
    connection.release();
  }
}

export const isDuplicate = (error) => error?.code === 'ER_DUP_ENTRY';
