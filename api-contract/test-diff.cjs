const assert = require('node:assert/strict');
const { spawnSync } = require('node:child_process');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const test = require('node:test');
const { normalize } = require('./normalize-nullable.cjs');

const original = JSON.parse(fs.readFileSync('../fast/openapi.generated.json', 'utf8'));
const cli = path.resolve('node_modules/.bin/redocly');

test('normalizes nullable types without losing constraints', () => {
  const schema = { type: ['string', 'null'], maxLength: 255 };
  normalize(schema);
  assert.deepEqual(schema, {
    maxLength: 255,
    anyOf: [{ type: 'string' }, { type: 'null' }],
  });
  assert.throws(() => normalize({ type: ['string', 'null'], anyOf: [] }));
  const withExamples = {
    properties: { example: { type: ['string', 'null'] } },
    example: { type: ['string', 'null'] },
  };
  normalize(withExamples);
  assert.deepEqual(withExamples.properties.example.anyOf, [{ type: 'string' }, { type: 'null' }]);
  assert.deepEqual(withExamples.example.type, ['string', 'null']);
  const operation = { responses: {}, parameters: [] };
  normalize(operation);
  assert.deepEqual(operation, { responses: {} });
});

function checkDrift(mutate) {
  const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'showcase-contract-'));
  const baseline = path.join(directory, 'baseline.json');
  const changed = path.join(directory, 'changed.json');
  try {
    const revision = structuredClone(original);
    mutate(revision);
    fs.writeFileSync(baseline, JSON.stringify(original));
    fs.writeFileSync(changed, JSON.stringify(revision));
    const compare = (left, right) => {
      const result = spawnSync(cli, ['diff', left, right], { encoding: 'utf8' });
      if (result.error) throw result.error;
      assert.notEqual(result.status, null, result.stderr);
      if (result.status !== 0) {
        assert.match(result.stdout + result.stderr, /Diff failed with/);
      }
      return result.status;
    };
    const forward = compare(baseline, changed);
    const reverse = compare(changed, baseline);
    assert.ok(forward === 1 || reverse === 1, 'Contract drift was not detected');
  } finally {
    if (fs.existsSync(baseline)) fs.unlinkSync(baseline);
    if (fs.existsSync(changed)) fs.unlinkSync(changed);
    fs.rmdirSync(directory);
  }
}

test('detects a missing endpoint', () => checkDrift(spec => {
  delete spec.paths['/api/products'];
}));

test('detects an unexpected method', () => checkDrift(spec => {
  spec.paths['/api/products'].post = { responses: { 200: { description: 'OK' } } };
}));

test('detects an unexpected query parameter', () => checkDrift(spec => {
  spec.paths['/api/products'].get.parameters = [
    { name: 'limit', in: 'query', schema: { type: 'integer' } },
  ];
}));

test('detects a missing required response property', () => checkDrift(spec => {
  const product = spec.components.schemas.Product;
  product.required = product.required.filter(name => name !== 'title');
}));

test('detects a changed response property type', () => checkDrift(spec => {
  spec.components.schemas.Product.properties.title.type = 'number';
}));

test('detects a changed status code', () => checkDrift(spec => {
  const responses = spec.paths['/api/products'].get.responses;
  responses['201'] = responses['200'];
  delete responses['200'];
}));

test('detects a new authentication requirement', () => checkDrift(spec => {
  spec.components.securitySchemes = { bearer: { type: 'http', scheme: 'bearer' } };
  spec.paths['/api/products'].get.security = [{ bearer: [] }];
}));
