from django.test import TestCase


class ProductListIntegrationTests(TestCase):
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
                'image': 'http://showcase-images.web.garage.localhost:3902/81fPKd-2AYL._AC_SL1500_t.png',
                'rating': {'rate': 3.9, 'count': 120},
            },
        )

    def test_products_endpoint_does_not_allow_writes(self):
        response = self.client.post('/api/products', data={}, content_type='application/json')

        self.assertEqual(response.status_code, 405)
