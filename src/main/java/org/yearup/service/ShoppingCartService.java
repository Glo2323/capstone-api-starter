package org.yearup.service;

import org.springframework.stereotype.Service;
import org.yearup.models.ShoppingCart;
import org.yearup.models.User;
import org.yearup.repository.ShoppingCartRepository;
import org.yearup.repository.UserRepository;

@Service
public class ShoppingCartService
{
    //* a shopping cart is built from cart rows plus a product lookup for each row
    private final ShoppingCartRepository shoppingCartRepository;
    private final ProductService productService;
    private final UserRepository userRepository;

    public ShoppingCartService(ShoppingCartRepository shoppingCartRepository, ProductService productService, UserRepository userRepository) {
        this.shoppingCartRepository = shoppingCartRepository;
        this.productService = productService;
        this.userRepository = userRepository;
    }

    public ShoppingCart getByUserId(int userId)
    {

        return (ShoppingCart) shoppingCartRepository.findByUserId(userId);
    }

    // add additional methods here
}
