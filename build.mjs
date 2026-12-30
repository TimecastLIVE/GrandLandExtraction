import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const buildDir = path.join(__dirname, 'build', 'classes');
const distDir = path.join(__dirname, 'dist');
fs.rmSync(buildDir, { recursive: true, force: true });
fs.mkdirSync(buildDir, { recursive: true });
fs.mkdirSync(distDir, { recursive: true });

const libsDir = path.join(__dirname, '..', 'GDTaxRunner', 'libs');
const libs = fs.readdirSync(libsDir)
  .filter((f) => f.endsWith('.jar'))
  .map((f) => path.join(libsDir, f))
  .join(path.delimiter);
const srcDir = path.join(__dirname, 'src', 'java', 'com', 'grandland', 'extraction');
const srcFiles = fs.readdirSync(srcDir)
  .filter((f) => f.endsWith('.java'))
  .map((f) => path.join(srcDir, f));

console.log(`Compiling ${srcFiles.length} Java source file(s)...`);
execFileSync('javac', [
  '--release', '17',
  '-encoding', 'UTF-8',
  '-cp', libs,
  '-d', buildDir,
  ...srcFiles,
], { stdio: 'inherit' });

for (const file of fs.readdirSync(path.join(__dirname, 'src', 'resources'))) {
  fs.copyFileSync(
    path.join(__dirname, 'src', 'resources', file),
    path.join(buildDir, file)
  );
}

const outJar = path.join(distDir, 'GrandLandExtraction-1.11.18.jar');
console.log('Packaging', outJar);
execFileSync('jar', ['cf', outJar, '-C', buildDir, '.'], { stdio: 'inherit' });
console.log('Built:', outJar, `(${fs.statSync(outJar).size} bytes)`);
