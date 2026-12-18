import yaml

from django.conf import settings
from django.http import JsonResponse
from django.shortcuts import render
from django.views.decorators.http import require_GET

from products.models import Product


@require_GET
def openapi_schema(request):
    contract = settings.BASE_DIR / 'openapi.yaml'
    with contract.open(encoding='utf-8') as file:
        return JsonResponse(yaml.safe_load(file))


@require_GET
def swagger_ui(request):
    return render(request, 'products/swagger_ui.html')


@require_GET
def product_list(request):
    products = Product.objects.select_related('category').order_by('id')
    response = [
        {
            'id': product.id,
            'title': product.title,
            'price': float(product.price),
            'description': product.description,
            'category': product.category.name,
            'image': product.image,
            'rating': {
                'rate': (
                    float(product.rating_rate)
                    if product.rating_rate is not None
                    else None
                ),
                'count': product.rating_count,
            },
        }
        for product in products
    ]
    return JsonResponse(response, safe=False)
