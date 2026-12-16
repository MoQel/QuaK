import { defineConfig } from 'eslint/config';
import js from '@eslint/js';
import globals from 'globals';
import reactHooks from 'eslint-plugin-react-hooks';
import reactRefresh from 'eslint-plugin-react-refresh';
import tseslint from 'typescript-eslint';
import eslintConfigPrettier from 'eslint-config-prettier';

// One config for the whole monorepo. The areas differ in what they may assume: the web IDE, the circuit editor and the
// UI primitives are React in a browser, circuit-core and qasm-transform have neither React nor DOM, the extension host
// is Node, and the extension webview is React in a browser again.

export default defineConfig(
    // ANTLR output: regenerating overwrites any fix.
    {
        ignores: [
            '**/dist/**',
            '**/coverage/**',
            '**/.vscode-test/**',
            'backend/**',
            'packages/qasm-transform/src/generated/**',
            // Local agent worktrees, full copies of the repo.
            '.claude/**',
        ],
    },

    // Baseline for every TypeScript file.
    {
        extends: [js.configs.recommended, ...tseslint.configs.recommended],
        files: ['**/*.{ts,tsx}'],
        languageOptions: {
            ecmaVersion: 2020,
        },
        rules: {
            '@typescript-eslint/no-unused-vars': [
                'error',
                {
                    argsIgnorePattern: '^_',
                    varsIgnorePattern: '^_',
                    caughtErrorsIgnorePattern: '^_',
                },
            ],
        },
    },

    // React in a browser: the web IDE, the shared circuit editor and UI primitives, and the extension webview (a
    // sandboxed browser frame).
    {
        files: [
            'frontend/**/*.{ts,tsx}',
            'packages/circuit-editor/**/*.{ts,tsx}',
            'packages/ui/**/*.{ts,tsx}',
            'vscode-extension/src/webview/**/*.{ts,tsx}',
        ],
        languageOptions: {
            globals: globals.browser,
        },
        plugins: {
            'react-hooks': reactHooks,
            'react-refresh': reactRefresh,
        },
        rules: {
            ...reactHooks.configs.recommended.rules,
            'react-refresh/only-export-components': 'off',
            // The editor's effects list fewer dependencies than the rule wants, on purpose; see the comments there.
            'react-hooks/exhaustive-deps': 'off',
            'react-hooks/set-state-in-effect': 'warn',
            'react-hooks/refs': 'warn',
            'react-hooks/error-boundaries': 'warn',
            'react-hooks/preserve-manual-memoization': 'warn',
            'react-hooks/purity': 'warn',
        },
    },

    // Shared non-UI packages: plain TypeScript, no React and no DOM.
    {
        files: ['packages/circuit-core/**/*.ts', 'packages/qasm-transform/**/*.ts'],
        languageOptions: {
            globals: {},
        },
    },

    // Extension host and its shared protocol: run in Node (the shared part must stay environment-neutral, so it gets no
    // browser globals either).
    {
        files: ['vscode-extension/src/**/*.ts'],
        ignores: ['vscode-extension/src/webview/**'],
        languageOptions: {
            globals: globals.node,
        },
    },

    eslintConfigPrettier, // Has to be last argument
);
