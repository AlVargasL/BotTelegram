package com.example.tienda.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.example.tienda.dto.ProductResponse;
import com.example.tienda.exception.InsufficientStockException;
import com.example.tienda.exception.ResourceNotFoundException;
import com.example.tienda.model.Category;
import com.example.tienda.model.Product;
import com.example.tienda.repository.CategoryRepository;
import com.example.tienda.repository.ProductRepository;

@Service
public class ProductService {

    private final ProductRepository repo;
    private final CategoryRepository repoCategory;
    private final RestTemplate restTemplate;

    @Value("${auxiliar.url}")
    private String auxiliarUrl;

    public ProductService(ProductRepository repo, CategoryRepository repoCategory) {
        this.repoCategory = repoCategory;
        this.repo = repo;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(3000);
        this.restTemplate = new RestTemplate(factory);
    }

    // Convierte un Product en ProductResponse consultando al servicio auxiliar de descuentos
    public ProductResponse toResponseWithDiscount(Product product) {
        String catName = product.getCategory().getName();
        Long catId = product.getCategory().getId();

        try {
            Map<String, Object> body = new HashMap<>();
            body.put("precio", product.getPrice());
            body.put("categoria", catName);

            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restTemplate.postForObject(auxiliarUrl + "/descuento", body, Map.class);

            if (resp != null && resp.get("precioFinal") != null) {
                Integer porcentaje = ((Number) resp.get("porcentajeDescuento")).intValue();
                Double precioFinal = ((Number) resp.get("precioFinal")).doubleValue();
                return new ProductResponse(
                        product.getId(),
                        product.getName(),
                        product.getPrice(),
                        product.getStock(),
                        catId,
                        catName,
                        porcentaje,
                        precioFinal,
                        "Descuento aplicado"
                );
            }
        } catch (Exception e) {
            // Regla 7: Si el auxiliar se cae, el principal responde sin descuento y no truena
        }

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getPrice(),
                product.getStock(),
                catId,
                catName,
                null,
                null,
                "Servicio de descuentos no disponible"
        );
    }

    public List<Product> getAll() {
        return repo.findAll();
    }

    public Optional<Product> findById(Long id) {
        return repo.findById(id);
    }

    // Obtiene todos los productos de una categoria (lanza 404 si la categoria no existe)
    public List<Product> findByCategoryId(Long categoryId) {
        Category category = repoCategory.findById(categoryId).orElseThrow(
                () -> new ResourceNotFoundException("Category not found with id: " + categoryId)
        );
        return category.getProducts();
    }

    public Product save(Product product, Long categoryId) {
        Category category = repoCategory.findById(categoryId).orElseThrow(
                () -> new ResourceNotFoundException("Category not found with id: " + categoryId)
        );
        product.setCategory(category);
        return repo.save(product);
    }

    public Product update(long id, Product product, Long categoryId) {
        Product productDb = repo.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Product not found with id: " + id)
        );

        Category category = repoCategory.findById(categoryId).orElseThrow(
                () -> new ResourceNotFoundException("Category not found with id: " + categoryId)
        );
        productDb.setName(product.getName());
        productDb.setPrice(product.getPrice());
        productDb.setStock(product.getStock());
        productDb.setCategory(category);
        return repo.save(productDb);
    }

    public Boolean delete(long id) {
        if (!repo.existsById(id)) {
            return false;
        }
        repo.deleteById(id);
        return true;
    }

    public Product addOrRemove(long id, Product product) {
        Product productDb = repo.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Product not found with id: " + id)
        );
        productDb.setStock(product.getStock());
        return repo.save(productDb);
    }

    public Product updateStock(long id, String action, Integer quantity) {
        Product productDb = repo.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Product not found with id: " + id)
        );

        if ("add".equalsIgnoreCase(action)) {
            productDb.setStock(productDb.getStock() + quantity);
        } else if ("remove".equalsIgnoreCase(action)) {
            if (quantity > productDb.getStock()) {
                throw new InsufficientStockException(
                        "Stock insuficiente. Disponible: " + productDb.getStock() + ", intentas remover: " + quantity
                );
            }
            productDb.setStock(productDb.getStock() - quantity);
        } else {
            throw new ResourceNotFoundException("Acción no válida. Usa 'add' o 'remove'");
        }

        return repo.save(productDb);
    }
}