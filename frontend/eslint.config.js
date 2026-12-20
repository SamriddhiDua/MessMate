import js from '@eslint/js';
import globals from 'globals';
export default [{
 files: ['src/**/*.js','src/**/*.jsx'],
 languageOptions: { globals: {...globals.browser,...globals.es2022}, parserOptions: { ecmaFeatures: { jsx: true }, sourceType: 'module' } },
 rules: {...js.configs.recommended.rules, 'no-unused-vars':'off', 'no-undef':'error'}
}];
