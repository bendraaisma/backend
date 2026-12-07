from django.http import JsonResponse
from django.views.decorators.http import require_GET

from products.models import Product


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
