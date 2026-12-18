"""
URL configuration for config project.

The `urlpatterns` list routes URLs to views. For more information please see:
    https://docs.djangoproject.com/en/6.1/topics/http/urls/
Examples:
Function views
    1. Add an import:  from my_app import views
    2. Add a URL to urlpatterns:  path('', views.home, name='home')
Class-based views
    1. Add an import:  from other_app.views import Home
    2. Add a URL to urlpatterns:  path('', Home.as_view(), name='home')
Including another URLconf
    1. Import the include() function: from django.urls import include, path
    2. Add a URL to urlpatterns:  path('blog/', include('blog.urls'))
"""
from django.urls import path
from django.views.generic import RedirectView
from products.views import openapi_schema, product_list, swagger_ui

urlpatterns = [
    path('', RedirectView.as_view(pattern_name='swagger-ui', permanent=False), name='home'),
    path('api/products', product_list, name='product-list'),
    path('openapi.json', openapi_schema, name='openapi-schema'),
    path('docs/', swagger_ui, name='swagger-ui'),
]
