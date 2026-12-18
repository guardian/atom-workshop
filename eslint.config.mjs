import guardian from '@guardian/eslint-config';

export default [
  {
    ignores: ['node_modules/', 'public/build/', 'target/'],
  },
  ...guardian.configs.recommended,
  ...guardian.configs.jest,
  ...guardian.configs.react,
  {
    settings: {
      react: {
        version: 'detect',
      },
    },
    rules: {
      'import/no-default-export': 'off',
      'react/jsx-uses-react': 'error',
    },
    languageOptions: {
      globals: {
        window: 'readonly',
        document: 'readonly',
        location: 'readonly',
        fetch: 'readonly',
        MessageEvent: 'readonly',
        Promise: 'readonly',
      },
    },
  },
];
