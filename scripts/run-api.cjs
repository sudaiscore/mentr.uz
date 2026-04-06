#!/usr/bin/env node
const { mkdirSync, existsSync, readFileSync } = require('fs');
const path = require('path');
const { spawnSync } = require('child_process');

const task = process.argv[2];
if (!task) {
  console.error('Usage: node scripts/run-api.cjs <gradleTask> [-- <args...>]');
  process.exit(1);
}

const extraArgs = process.argv.slice(3);
const repoRoot = path.resolve(__dirname, '..');
const apiDir = path.join(repoRoot, 'apps', 'api');
const tempDir = path.join(repoRoot, '.tmp');
const gradleHome = path.join(repoRoot, '.gradle-home');
const wrapper = process.platform === 'win32' ? 'gradlew.bat' : './gradlew';
const wrapperPath = path.join(apiDir, process.platform === 'win32' ? 'gradlew.bat' : 'gradlew');
const envFilePath = path.join(apiDir, '.env');

if (!existsSync(wrapperPath)) {
  console.error(`Gradle wrapper not found at ${wrapperPath}`);
  process.exit(1);
}

mkdirSync(tempDir, { recursive: true });
mkdirSync(gradleHome, { recursive: true });

function parseDotEnv(content) {
  return content
    .split(/\r?\n/)
    .reduce((acc, line) => {
      const trimmed = line.trim();
      if (!trimmed || trimmed.startsWith('#')) {
        return acc;
      }

      const separatorIndex = trimmed.indexOf('=');
      if (separatorIndex <= 0) {
        return acc;
      }

      const key = trimmed.slice(0, separatorIndex).trim();
      const value = trimmed.slice(separatorIndex + 1).trim();
      acc[key] = value;
      return acc;
    }, {});
}

const fileEnv = existsSync(envFilePath)
  ? parseDotEnv(readFileSync(envFilePath, 'utf8'))
  : {};

const javaTmpArg = `-Djava.io.tmpdir=${tempDir}`;
const currentJavaToolOptions = process.env.JAVA_TOOL_OPTIONS || '';
const nextJavaToolOptions = currentJavaToolOptions.includes('-Djava.io.tmpdir=')
  ? currentJavaToolOptions
  : `${currentJavaToolOptions} ${javaTmpArg}`.trim();

const result = spawnSync(wrapper, [task, ...extraArgs], {
  cwd: apiDir,
  stdio: 'inherit',
  shell: process.platform === 'win32',
  env: {
    ...fileEnv,
    ...process.env,
    TEMP: tempDir,
    TMP: tempDir,
    GRADLE_USER_HOME: gradleHome,
    JAVA_TOOL_OPTIONS: nextJavaToolOptions,
  },
});

if (result.error) {
  console.error(result.error.message);
  process.exit(result.status ?? 1);
}

process.exit(result.status ?? 0);
