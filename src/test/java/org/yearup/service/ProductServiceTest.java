package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.yearup.models.Product;
import org.yearup.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest
{
    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private Product product(int id, String name, String price, int categoryId, String subCategory, boolean featured)
    {
        return new Product(id, name, new BigDecimal(price), categoryId, name + " description", subCategory, 10, featured, name + ".jpg");
    }

    private List<Integer> ids(List<Product> products)
    {
        return products.stream().map(Product::getProductId).toList();
    }

    @Test
    void search_withNoFilters_returnsAllProductsIncludingNonFeatured()
    {
        // arrange
        Product featured = product(1, "Featured", "100.00", 1, "Electronics", true);
        Product regular = product(2, "Regular", "50.00", 1, "Home", false);
        Product anotherRegular = product(3, "Another Regular", "200.00", 2, "Toys", false);
        when(productRepository.findAll()).thenReturn(List.of(featured, regular, anotherRegular));

        // act
        List<Product> actual = productService.search(null, null, null, null);

        // assert
        verify(productRepository).findAll();
        assertEquals(List.of(1, 2, 3), ids(actual),
                "Search without filters should return every product in the database, featured or not.");
    }

    @Test
    void search_withCategoryId_returnsAllProductsInCategoryIncludingNonFeatured()
    {
        // arrange
        Product featured = product(1, "Featured", "100.00", 1, "Electronics", true);
        Product regular = product(2, "Regular", "50.00", 1, "Home", false);
        when(productRepository.findByCategoryId(1)).thenReturn(List.of(featured, regular));

        // act
        List<Product> actual = productService.search(1, null, null, null);

        // assert
        verify(productRepository).findByCategoryId(1);
        assertEquals(List.of(1, 2), ids(actual),
                "Category search should return every product in the category, featured or not.");
    }

    @Test
    void search_withMinAndMaxPrice_filtersInclusivelyAndKeepsNonFeaturedProducts()
    {
        // arrange
        Product belowMin = product(1, "Below", "49.99", 1, "Home", true);
        Product atMin = product(2, "At Min", "50.00", 1, "Home", false);
        Product withinRange = product(3, "Within", "75.00", 1, "Toys", false);
        Product atMax = product(4, "At Max", "100.00", 1, "Home", true);
        Product aboveMax = product(5, "Above", "100.01", 1, "Home", false);
        when(productRepository.findAll()).thenReturn(List.of(belowMin, atMin, withinRange, atMax, aboveMax));

        // act
        List<Product> actual = productService.search(null, new BigDecimal("50.00"), new BigDecimal("100.00"), null);

        // assert
        assertEquals(List.of(2, 3, 4), ids(actual),
                "Price filters should be inclusive and should not exclude non-featured products.");
    }

    @Test
    void search_withSubCategory_matchesCaseInsensitivelyAndKeepsNonFeaturedProducts()
    {
        // arrange
        Product nonFeaturedMatch = product(1, "Match", "50.00", 1, "Home", false);
        Product featuredMatch = product(2, "Featured Match", "100.00", 1, "HOME", true);
        Product differentSubCategory = product(3, "Other", "75.00", 1, "Toys", true);
        when(productRepository.findAll()).thenReturn(List.of(nonFeaturedMatch, featuredMatch, differentSubCategory));

        // act
        List<Product> actual = productService.search(null, null, null, "home");

        // assert
        assertEquals(List.of(1, 2), ids(actual),
                "Subcategory filtering should ignore case and should not exclude non-featured products.");
    }

    @Test
    void search_withAllFilters_returnsOnlyMatchingProductsIncludingNonFeatured()
    {
        // arrange
        Product matchingNonFeatured = product(1, "Matching", "75.00", 1, "Home", false);
        Product wrongCategory = product(2, "Wrong Category", "75.00", 2, "Home", true);
        Product belowMin = product(3, "Too Cheap", "25.00", 1, "Home", false);
        Product aboveMax = product(4, "Too Expensive", "150.00", 1, "Home", false);
        Product wrongSubCategory = product(5, "Wrong Subcategory", "75.00", 1, "Toys", false);
        when(productRepository.findByCategoryId(1))
                .thenReturn(List.of(matchingNonFeatured, belowMin, aboveMax, wrongSubCategory));

        // act
        List<Product> actual = productService.search(1, new BigDecimal("50.00"), new BigDecimal("100.00"), "HOME");

        // assert
        assertEquals(List.of(1), ids(actual),
                "All filters should combine together and still return matching non-featured products.");
    }

    @Test
    void search_withFiltersThatMatchNothing_returnsEmptyList()
    {
        // arrange
        Product product = product(1, "Product", "50.00", 1, "Home", true);
        when(productRepository.findAll()).thenReturn(List.of(product));

        // act
        List<Product> actual = productService.search(null, new BigDecimal("500.00"), null, null);

        // assert
        assertTrue(actual.isEmpty(), "Search should return an empty list when no products match.");
    }

    @Test
    void update_shouldPersistAllFieldsIncludingStock()
    {
        // arrange
        Product existing = product(1, "Old Name", "10.00", 1, "Old Subcategory", false);
        existing.setDescription("Old Description");
        existing.setStock(5);
        existing.setImageUrl("old.jpg");

        Product changes = product(1, "New Name", "25.50", 2, "New Subcategory", true);
        changes.setDescription("New Description");
        changes.setStock(42);
        changes.setImageUrl("new.jpg");

        when(productRepository.findById(1)).thenReturn(Optional.of(existing));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // act
        Product actual = productService.update(1, changes);

        // assert
        verify(productRepository).save(existing);
        assertAll(
                () -> assertEquals("New Name", actual.getName(), "Name should be updated."),
                () -> assertEquals(new BigDecimal("25.50"), actual.getPrice(), "Price should be updated."),
                () -> assertEquals(2, actual.getCategoryId(), "Category should be updated."),
                () -> assertEquals("New Description", actual.getDescription(), "Description should be updated."),
                () -> assertEquals("New Subcategory", actual.getSubCategory(), "Subcategory should be updated."),
                () -> assertEquals(42, actual.getStock(), "Stock should be updated."),
                () -> assertTrue(actual.isFeatured(), "Featured flag should be updated."),
                () -> assertEquals("new.jpg", actual.getImageUrl(), "Image URL should be updated.")
        );
    }
}
