package org.yearup.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.yearup.models.ShoppingCart;
import org.yearup.models.User;
import org.yearup.service.ShoppingCartService;
import org.yearup.service.UserService;

import java.security.Principal;

//? convert this class to a REST controller
@RestController
//? annotation to allow cross site origin requests
@CrossOrigin("*")
//? the annotation to make this controller the endpoint for the following url
@RequestMapping("cart")
//? only logged-in users have access to these actions
@PreAuthorize("hasRole('USER')")
public class ShoppingCartController
{
    //* a shopping cart controller depends on the service layer
    private ShoppingCartService shoppingCartService;
    private UserService userService;

    //? create an Autowired constructor to inject the categoryService and productService
    public ShoppingCartController(ShoppingCartService shoppingCartService, UserService userService) {
        this.shoppingCartService = shoppingCartService;
        this.userService = userService;
    }

    //! Each method in this controller requires a Principal object as a parameter
    //!Creating a method that only identify the current user
    public int getUserId(Principal principal)
    {
        //* get the currently logged-in username
        String userName = principal.getName();
        //* find database user by username
        User user = userService.getByUserName(userName);

        return user.getId();
    }

    //!Getting the full cart
    @GetMapping("")
    public ShoppingCart getCart(Principal principal)
    {        //*Get user info
            int userId = getUserId(principal);
            //*Get the cart matching user
            return shoppingCartService.getByUserId(userId);
    }

    //?POST method to add a product to the cart - the url should be
    @PostMapping("products/{productId}") //https://localhost:8080/cart/products/15  (15 is the productId to be added)
    public ResponseEntity<ShoppingCart> addProductToCart(@PathVariable Integer productId, Principal principal)
    {  //*Get user info
       int userId = getUserId(principal);
       //*saves the change
       shoppingCartService.addProduct(userId, productId);
       //* getting the updated cart
       ShoppingCart cart = shoppingCartService.getByUserId(userId);

       //? return the updated cart with status 201 Created
        return ResponseEntity.status(HttpStatus.CREATED).body(cart);
    }



    // add a PUT method to update an existing product in the cart - the url should be
    // https://localhost:8080/cart/products/15  (15 is the productId to be updated)
    // the BODY should be a ShoppingCartItem - quantity is the only value that will be updated; return the cart (200 OK)


    // add a DELETE method to clear all products from the current users cart
    // https://localhost:8080/cart  - return the (now empty) cart so the front end can refresh it (200 OK)

}
