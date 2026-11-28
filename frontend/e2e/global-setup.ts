import { execFileSync } from 'node:child_process';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const repositoryRoot = resolve(dirname(fileURLToPath(import.meta.url)), '../..');
const composeArgs = ['compose', '-p', 'tick-e2e', '-f', 'compose.e2e.yaml'];

export default function globalSetup() {
  execFileSync('docker', [...composeArgs, 'down', '--volumes', '--remove-orphans'], {
    cwd: repositoryRoot,
    stdio: 'inherit',
  });
  execFileSync('docker', [...composeArgs, 'up', '-d', '--wait'], {
    cwd: repositoryRoot,
    stdio: 'inherit',
  });
}
