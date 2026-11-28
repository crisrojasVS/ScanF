/** Conversión de filas MySQL (snake_case) a las respuestas JSON que espera la app (camelCase). */

export const iso = (date) => (date ? new Date(date).toISOString() : null);

export const userDto = (row) => ({
  id: row.id,
  name: row.name,
  email: row.email,
  role: row.role,
});

export const adminUserDto = (row) => ({
  ...userDto(row),
  isActive: Boolean(row.is_active),
  createdAt: iso(row.created_at),
});

/** Producto completo (ficha, administración). */
export const productDto = (row) => ({
  id: row.id,
  barcode: row.barcode,
  name: row.name,
  brand: row.brand,
  quantity: row.quantity,
  imageUrl: row.image_url,
  nutriscore: row.nutriscore,
  novaGroup: row.nova_group,
  nutrition: {
    calories100g: row.calories_100g,
    fat100g: row.fat_100g,
    sugars100g: row.sugars_100g,
    salt100g: row.salt_100g,
    proteins100g: row.proteins_100g,
  },
  ingredients: row.ingredients,
});

/** Producto resumido para el historial: la app lo guarda en Room (necesita barcode y quantity). */
export const productSummaryDto = (row) => ({
  id: row.product_id,
  barcode: row.barcode,
  name: row.name,
  brand: row.brand,
  quantity: row.quantity,
  imageUrl: row.image_url,
  nutriscore: row.nutriscore,
});

export const scanItemDto = (row) => ({
  id: row.id,
  scannedAt: iso(row.scanned_at),
  isFavorite: Boolean(row.is_favorite),
  product: productSummaryDto(row),
});

export const notificationDto = (row) => ({
  id: row.id,
  title: row.title,
  body: row.body,
  type: row.type,
  refId: row.ref_id,
  barcode: row.barcode ?? null,
  isRead: Boolean(row.is_read),
  createdAt: iso(row.created_at),
});

export const listDto = (row) => ({
  id: row.id,
  name: row.name,
  itemCount: Number(row.item_count ?? 0),
  checkedCount: Number(row.checked_count ?? 0),
});

export const listItemDto = (row) => ({
  id: row.id,
  name: row.name,
  quantity: row.quantity,
  isChecked: Boolean(row.is_checked),
  product: row.product_id
    ? {
        id: row.product_id,
        barcode: row.barcode,
        brand: row.brand,
        imageUrl: row.image_url,
        nutriscore: row.nutriscore,
      }
    : null,
});

export const contactDto = (row) => ({
  id: row.id,
  name: row.name,
  email: row.email,
  subject: row.subject,
  message: row.message,
  status: row.status,
  adminResponse: row.admin_response,
  createdAt: iso(row.created_at),
});

/** Reporte de la bandeja del administrador (incluye al usuario que reportó). */
export const adminReportDto = (row) => ({
  id: row.id,
  type: row.type,
  description: row.description,
  status: row.status,
  adminResponse: row.admin_response,
  createdAt: iso(row.created_at),
  product: { id: row.product_id, barcode: row.barcode, name: row.product_name },
  user: { id: row.user_id, name: row.user_name, email: row.user_email },
});

/** Reporte visto por el usuario que lo creó. */
export const myReportDto = (row) => ({
  id: row.id,
  type: row.type,
  description: row.description,
  status: row.status,
  adminResponse: row.admin_response,
  createdAt: iso(row.created_at),
  product: { id: row.product_id, barcode: row.barcode, name: row.product_name },
});
