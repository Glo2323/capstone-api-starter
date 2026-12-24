package org.yearup.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.Category;
import org.yearup.models.Product;
import org.yearup.service.CategoryService;
import org.yearup.service.ProductService;

import java.util.List;

//? the annotations to make this a REST controller
@RestController
//? annotation to allow cross site origin requests
@CrossOrigin("*")
//? the annotation to make this controller the endpoint for the following url
@RequestMapping("categories")

public class CategoriesController
{
    private CategoryService categoryService;
    private ProductService productService;


    //? create an Autowired constructor to inject the categoryService and productService
    public CategoriesController(CategoryService categoryService, ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    //? the appropriate annotation for a get action
    @GetMapping("")
    @PreAuthorize("permitAll()")
    public List<Category> getAll()
    {
        //* find and return all categories
        return categoryService.getAllCategories();
    }

    //? the appropriate annotation for a get action
    @GetMapping("{id}")
    @PreAuthorize("permitAll()")
    public Category getById(@PathVariable int id)
    {
        Category category = categoryService.getById(id);

        if (category == null){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        //* get the category by id
        return category ;
    }

    //? the url to return all products in category 1 would look like this
    @GetMapping("{categoryId}/products")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public List<Product> getProductsById(@PathVariable int categoryId)
    {
        //* get a list of product by categoryId
        return productService.listByCategoryId(categoryId);
    }

    //? annotation to call this method for a POST action
    @PostMapping()
    //? add annotation to ensure that only an ADMIN can call this function
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<Category> addCategory(@RequestBody Category category)
    {
        Category saved = categoryService.create(category);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // add annotation to call this method for a PUT (update) action - the url path must include the categoryId
    // add annotation to ensure that only an ADMIN can call this function
    public Category updateCategory(@PathVariable int id, @RequestBody Category category)
    {
        // update the category by id and return the updated category (200 OK)
        return null;
    }


    // add annotation to call this method for a DELETE action - the url path must include the categoryId
    // add annotation to ensure that only an ADMIN can call this function
    public ResponseEntity<Void> deleteCategory(@PathVariable int id)
    {
        // delete the category by id and return status 204 No Content
        return null;
    }
}
