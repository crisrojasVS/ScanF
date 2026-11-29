import { Router } from 'express';
import rateLimit from 'express-rate-limit';
import { z } from 'zod';
import { config } from '../config.js';
import { execute, query, queryOne } from '../db.js';
import { asyncHandler, badRequest, notFound } from '../errors.js';
import { adminOnly, optionalAuth } from '../middleware/auth.js';
import { clip, notifyAdmins, notifyUsers } from '../services/notificationService.js';
import { contactDto } from '../utils/mappers.js';
import { emailSchema, nameSchema, parseId, parsePagination } from '../utils/validation.js';

export const contactRouter = Router();

const STATUSES = ['new', 'read', 'answered'];

// El formulario es público: se limita para evitar spam.
const limiter = rateLimit({
  windowMs: 60 * 60 * 1000,
  limit: 10,
  standardHeaders: true,
  legacyHeaders: false,
  skip: () => !config.rateLimitEnabled,
  message: {
    error: { code: 'RATE_LIMITED', message: 'Enviaste muchos mensajes. Inténtalo más tarde.' },
  },
});

const messageSchema = z.object({
  name: nameSchema,
  email: emailSchema,
  subject: z.string({ required_error: 'El asunto es obligatorio' }).trim().min(1, 'El asunto es obligatorio').max(150),
  message: z
    .string({ required_error: 'El mensaje es obligatorio' })
    .trim()
    .min(10, 'El mensaje debe tener al menos 10 caracteres')
    .max(1000),
});

const updateSchema = z
  .object({
    status: z.enum(STATUSES).optional(),
    adminResponse: z.string().trim().max(1000).optional(),
  })
  .refine((v) => v.status !== undefined || v.adminResponse !== undefined, {
    message: 'Envía status o adminResponse',
  });

/** Contáctame: público. Si viene un token válido, el mensaje se asocia al usuario. */
contactRouter.post(
  '/',
  limiter,
  optionalAuth,
  asyncHandler(async (req, res) => {
    const { name, email, subject, message } = messageSchema.parse(req.body);
    const result = await execute(
      'INSERT INTO contact_messages (user_id, name, email, subject, message) VALUES (?, ?, ?, ?, ?)',
      [req.user?.id ?? null, name, email, subject, message],
    );
    res.status(201).json({ id: result.insertId, status: 'new' });

    // Los administradores se enteran al momento de que llegó un mensaje.
    notifyAdmins({
      title: 'Nuevo mensaje de Contáctame',
      body: clip(`${name}: ${subject}`, 120),
      type: 'new_message',
      refId: result.insertId,
    });
  }),
);

contactRouter.get(
  '/',
  ...adminOnly,
  asyncHandler(async (req, res) => {
    const { page, limit, offset } = parsePagination(req.query);
    const params = [];
    let where = '';
    if (req.query.status !== undefined) {
      if (!STATUSES.includes(req.query.status)) throw badRequest('VALIDATION_ERROR', 'status no válido');
      where = 'WHERE status = ?';
      params.push(req.query.status);
    }
    const rows = await query(
      `SELECT * FROM contact_messages ${where} ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?`,
      [...params, limit, offset],
    );
    const [{ total }] = await query(`SELECT COUNT(*) AS total FROM contact_messages ${where}`, params);
    res.json({ data: rows.map(contactDto), page, limit, total });
  }),
);

contactRouter.patch(
  '/:id',
  ...adminOnly,
  asyncHandler(async (req, res) => {
    const id = parseId(req.params.id);
    const body = updateSchema.parse(req.body);

    const existing = await queryOne('SELECT * FROM contact_messages WHERE id = ?', [id]);
    if (!existing) throw notFound('NOT_FOUND', 'Mensaje no encontrado');

    const sets = [];
    const params = [];
    if (body.status !== undefined) {
      sets.push('status = ?');
      params.push(body.status);
    }
    if (body.adminResponse !== undefined) {
      sets.push('admin_response = ?');
      params.push(body.adminResponse || null);
    }
    await execute(`UPDATE contact_messages SET ${sets.join(', ')} WHERE id = ?`, [...params, id]);

    const row = await queryOne('SELECT * FROM contact_messages WHERE id = ?', [id]);
    res.json(contactDto(row));

    // Si quien escribió tenía sesión y el admin guardó una respuesta nueva, se le avisa.
    // (Los mensajes enviados sin sesión no se pueden notificar: no hay a quién.)
    const newResponse = body.adminResponse?.trim();
    if (newResponse && existing.user_id && newResponse !== existing.admin_response) {
      notifyUsers([existing.user_id], {
        title: 'Respondimos a tu mensaje',
        body: clip(newResponse, 300),
        inboxType: 'system',
        pushType: 'contact_replied',
        refId: id,
      });
    }
  }),
);

contactRouter.delete(
  '/:id',
  ...adminOnly,
  asyncHandler(async (req, res) => {
    const result = await execute('DELETE FROM contact_messages WHERE id = ?', [parseId(req.params.id)]);
    if (result.affectedRows === 0) throw notFound('NOT_FOUND', 'Mensaje no encontrado');
    res.status(204).end();
  }),
);
