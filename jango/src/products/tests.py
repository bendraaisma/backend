from pathlib import Path
from tempfile import TemporaryDirectory

from django.test import TestCase, override_settings
from django.contrib.staticfiles import finders
from jsonschema import Draft202012Validator

from products.models import Product


class ProductListIntegrationTests(TestCase):
    def test_openapi_uses_project_local_document(self):
        with TemporaryDirectory() as directory:
            (Path(directory) / 'openapi.yaml').write_text(
                'info:\n  title: Local document\n', encoding='utf-8'
            )
            with override_settings(BASE_DIR=Path(directory)):
                response = self.client.get('/openapi.json')

        self.assertEqual(response.json()['info']['title'], 'Local document')

    def test_get_products_returns_catalogue_in_java_api_format(self):
        response = self.client.get('/api/products')

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response['Content-Type'], 'application/json')

        products = response.json()
        self.assertEqual(len(products), 20)
        self.assertEqual([product['id'] for product in products], list(range(1, 21)))
        self.assertEqual(
            products[0],
            {
                'id': 1,
                'title': 'Fjallraven - Foldsack No. 1 Backpack, Fits 15 Laptops',
                'price': 109.95,
                'description': (
                    'Your perfect pack for everyday use and walks in the forest. '
                    'Stash your laptop (up to 15 inches) in the padded sleeve, your everyday'
                ),
                'category': "men's clothing",
                'image': '81fPKd-2AYL._AC_SL1500_t.png',
                'rating': {'rate': 3.9, 'count': 120},
            },
        )

    def test_products_endpoint_does_not_allow_writes(self):
        response = self.client.post('/api/products', data={}, content_type='application/json')

        self.assertEqual(response.status_code, 405)

    def test_openapi_and_swagger_document_the_actual_catalogue(self):
        response = self.client.get('/')
        self.assertRedirects(response, '/docs/')
        document = self.client.get('/openapi.json').json()
        self.assertEqual(document['info']['title'], 'Showcase Product Catalogue API')
        self.assertEqual(
            document['info']['description'],
            'The common, unauthenticated, read-only catalogue API. '
            'Search and category filtering are performed by clients.',
        )
        self.assertEqual(document['paths']['/api/products']['get']['operationId'], 'listProducts')
        self.assertEqual(document['paths']['/api/products']['get']['tags'], ['Products'])
        schema = {
            **document,
            '$ref': '#/paths/~1api~1products/get/responses/200/content/application~1json/schema',
        }
        validator = Draft202012Validator(schema)
        validator.validate(self.client.get('/api/products').json())
        Product.objects.filter(id=1).update(description=None, image=None, rating_rate=None)
        validator.validate(self.client.get('/api/products').json())

        response = self.client.get('/docs/')
        self.assertEqual(response.status_code, 200)
        self.assertContains(response, '/openapi.json')
        self.assertIsNotNone(finders.find('drf_spectacular_sidecar/swagger-ui-dist/swagger-ui-bundle.js'))
