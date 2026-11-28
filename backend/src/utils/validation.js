import { z } from 'zod';

/** Código de barras EAN/UPC: 8 a 14 dígitos. */
export const barcodeSchema = z
  .string({ required_error: 'El código de barras es obligatorio' })
  .trim()
  .regex(/^\d{8,14}$/, 'Código de barras no válido (8 a 14 dígitos)');

export const emailSchema = z
  .string({ required_error: 'El correo es obligatorio' })
  .trim()
  .toLowerCase()
  .email('Correo no válido')
  .max(150, 'El correo es demasiado largo');

export const passwordSchema = z
  .string({ required_error: 'La contraseña es obligatoria' })
  .min(6, 'La contraseña debe tener al menos 6 caracteres')
  .max(72, 'La contraseña es demasiado larga');

export const nameSchema = z
  .string({ required_error: 'El nombre es obligatorio' })
  .trim()
  .min(2, 'El nombre debe tener al menos 2 caracteres')
  .max(100, 'El nombre es demasiado largo');

/** Número opcional entre 0 y 99999 (valores nutricionales). */
export const nutrientSchema = z
  .number({ invalid_type_error: 'Debe ser un número' })
  .min(0, 'No puede ser negativo')
  .max(99999, 'Valor demasiado grande')
  .nullish();

export const idParam = z.coerce.number().int().positive();

/** Lee un id numérico de la URL; lanza ZodError (→ 400) si no es válido. */
export const parseId = (value, label = 'id') => {
  const result = idParam.safeParse(value);
  if (!result.success) {
    throw new z.ZodError([{ code: 'custom', path: [label], message: `${label} no válido` }]);
  }
  return result.data;
};

/** Paginación: page >= 1, limit entre 1 y max. */
export function parsePagination(query, { defaultLimit = 20, maxLimit = 100 } = {}) {
  const page = Math.max(1, Number.parseInt(query.page, 10) || 1);
  const limit = Math.min(maxLimit, Math.max(1, Number.parseInt(query.limit, 10) || defaultLimit));
  return { page, limit, offset: (page - 1) * limit };
}

/** Escapa % y _ para usar texto del usuario dentro de un LIKE. */
export const likeTerm = (text) => `%${String(text).trim().replace(/[\\%_]/g, '\\$&')}%`;
