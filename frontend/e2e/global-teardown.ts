import { execFileSync } from 'node:child_process';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const repositoryRoot = resolve(dirname(fileURLToPath(import.meta.url)), '../..');

export default function globalTeardown() {
  execFileSync(
    'docker',
    ['compose', '-p', 'tick-e2e', '-f', 'compose.e2e.yaml', 'down', '--volumes', '--remove-orphans'],
    { cwd: repositoryRoot, stdio: 'inherit' },
  );
}
