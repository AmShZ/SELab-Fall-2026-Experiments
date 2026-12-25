import test from 'node:test';
import assert from 'node:assert/strict';
import { formatDateTime, gradeLabel, roleLabel } from '../frontend/src/format.js';

test('dates: missing, invalid and padded', () => {
  assert.equal(formatDateTime(null), '—');
  assert.equal(formatDateTime('invalid'), '—');
  assert.equal(formatDateTime('2026-01-05T07:04'), '2026-01-05 07:04');
});
test('distinguish zero and absent grades', () => {
  assert.equal(gradeLabel(null), 'نمره‌داده‌نشده');
  assert.equal(gradeLabel(0, 'F'), '0 (F)');
  assert.equal(gradeLabel(18), '18');
});
test('roles', () => {
  assert.equal(roleLabel('STUDENT'), 'دانشجو');
  assert.equal(roleLabel('INSTRUCTOR'), 'استاد');
});
