const fs = require('node:fs');
const { normalize } = require('./normalize-nullable.cjs');

const document = JSON.parse(fs.readFileSync('../springboot/build/openapi.generated.json', 'utf8'));
for (const [path, method] of [['/api/ai/status', 'get'], ['/api/ai/chat', 'post']]) {
  const operation = document.paths[path];
  if (!operation || Object.keys(operation).some(key => key !== method) || !operation[method]) {
    throw new Error(`Unexpected Spring Boot AI extension: ${path}`);
  }
  delete document.paths[path];
}
normalize(document);
fs.writeFileSync('../springboot/build/openapi.common.json', JSON.stringify(document));
