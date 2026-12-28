package org.yearup.service;

import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import org.yearup.models.CartItem;
import org.yearup.models.ShoppingCart;
import org.yearup.models.ShoppingCartItem;
import org.yearup.models.User;
import org.yearup.repository.ShoppingCartRepository;
import org.yearup.repository.UserRepository;

import java.util.List;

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

    //! Get user id from db then create a shopping cart for them
    @Transactional
    public ShoppingCart getByUserId(int userId)
    {
        //?Creating a Shopping cart
        ShoppingCart cart = new ShoppingCart();

        //?Putting my products into a list of cart items
        List<CartItem> cartRows = shoppingCartRepository.findByUserId(userId);
        //?Looping over list of cart items to make them shopping cart items
        for (CartItem row : cartRows){
            ShoppingCartItem item = new ShoppingCartItem();
            item.setProduct(row.getProduct());
            item.setQuantity(row.getQuantity());
            cart.add(item);
        }
            return cart;
    }

    //!Add to the shopping cart or just increment quantity if item is already in the cart
    @Transactional
    public void addProduct(int userId, int productId)
    {
        //?Creating the items
        CartItem cartItem = shoppingCartRepository.findByUserIdAndProductId(userId, productId);

        //*Checking whether the item exist
        if (cartItem == null){
            cartItem = new CartItem();
            cartItem.setUserId(userId);
            cartItem.setProductId(productId);
            cartItem.setQuantity(1);
        }else {
            cartItem.setQuantity(cartItem.getQuantity() + 1);
        }

        shoppingCartRepository.save(cartItem);

    }

    //!Change the quantity
    @Transactional
    public void updateCart(int userId, int productId, int quantity)
    {
        CartItem cartItem = shoppingCartRepository.findByUserIdAndProductId(userId, productId);
        //?if not found do nothing
        if (cartItem == null){
            return;
        }
        //*Updating the quantity
        cartItem.setQuantity(quantity);
        shoppingCartRepository.save(cartItem);
    }

    @Transactional
    public void clearCart(int userId)
    {
        shoppingCartRepository.deleteByUserId(userId);
    }

}
