/**
 * Genera el hash bcrypt de una contraseña para guardarla en la tabla users.
 *
 *   node scripts/hash-password.js "MiContraseñaNueva123"
 *
 * Luego, en MySQL:
 *   UPDATE users SET password_hash = '<hash>' WHERE email = 'admin@scanf.com';
 */
import bcrypt from 'bcryptjs';

const password = process.argv[2];
if (!password || password.length < 6) {
  console.error('Uso: node scripts/hash-password.js "<contraseña de al menos 6 caracteres>"');
  process.exit(1);
}
console.log(bcrypt.hashSync(password, 10));
