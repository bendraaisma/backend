const assert = require('node:assert/strict');
const fs = require('node:fs');
const { normalize } = require('./normalize-nullable.cjs');

const document = JSON.parse(fs.readFileSync('../aspnet/openapi.generated.json', 'utf8'));
const content = document.paths['/api/products'].get.responses['200'].content;
assert.deepEqual(content['text/json'].schema, content['application/json'].schema);
delete content['text/json'];
normalize(document);
fs.writeFileSync('../aspnet/openapi.normalized.json', JSON.stringify(document));
