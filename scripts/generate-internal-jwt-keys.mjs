import { generateKeyPairSync } from 'node:crypto';
import { existsSync, mkdirSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';

const secretsDir = resolve('secrets');
const privatePath = resolve(secretsDir, 'internal-jwt-private.env');
const publicPath = resolve(secretsDir, 'internal-jwt-public.env');

if (existsSync(privatePath) || existsSync(publicPath)) {
  throw new Error('Internal JWT key files already exist; refusing to overwrite them.');
}

const { privateKey, publicKey } = generateKeyPairSync('rsa', {
  modulusLength: 2048,
  privateKeyEncoding: { type: 'pkcs8', format: 'der' },
  publicKeyEncoding: { type: 'spki', format: 'der' },
});

mkdirSync(secretsDir, { recursive: true, mode: 0o700 });
writeFileSync(privatePath, `INTERNAL_JWT_PRIVATE_KEY_BASE64=${privateKey.toString('base64')}\n`, { mode: 0o600 });
writeFileSync(publicPath, `INTERNAL_JWT_PUBLIC_KEY_BASE64=${publicKey.toString('base64')}\n`, { mode: 0o600 });

console.log('Created ignored development keys in secrets/. Restart the gateway and service callers to load them.');
