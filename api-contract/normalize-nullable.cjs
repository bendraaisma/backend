const fs = require('node:fs');

function normalize(value, propertyMap = false) {
  if (Array.isArray(value)) {
    value.forEach(item => normalize(item));
  } else if (value !== null && typeof value === 'object') {
    if ('responses' in value && Array.isArray(value.parameters) && value.parameters.length === 0) {
      delete value.parameters;
    }
    if (Array.isArray(value.type) && value.type.length === 2 && value.type.includes('null')) {
      if ('anyOf' in value) {
        throw new Error('Cannot normalize a nullable type that already has anyOf');
      }
      const nonNullType = value.type.find(type => type !== 'null');
      if (typeof nonNullType !== 'string' || nonNullType === 'null') {
        throw new Error('Invalid nullable type');
      }
      delete value.type;
      value.anyOf = [{ type: nonNullType }, { type: 'null' }];
    }
    for (const [key, child] of Object.entries(value)) {
      if (!propertyMap && ['example', 'examples', 'default', 'enum', 'const'].includes(key)) continue;
      normalize(child, key === 'properties');
    }
  }
}

if (require.main === module) {
  if (process.argv.length !== 4) {
    throw new Error('Usage: node normalize-nullable.cjs input.json output.json');
  }
  const document = JSON.parse(fs.readFileSync(process.argv[2], 'utf8'));
  normalize(document);
  fs.writeFileSync(process.argv[3], JSON.stringify(document));
}

module.exports = { normalize };
