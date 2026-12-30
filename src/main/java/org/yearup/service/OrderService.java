package org.yearup.service;

import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.*;
import org.yearup.repository.OrderLineItemRepository;
import org.yearup.repository.OrderRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {
    private final OrderRepository orderRepository;
    private final OrderLineItemRepository orderLineItemRepository;
    private final ShoppingCartService shoppingCartService;
    private final ProfileService profileService;

    public OrderService(OrderRepository orderRepository,
                        OrderLineItemRepository orderLineItemRepository,
                        ShoppingCartService shoppingCartService,
                        ProfileService profileService)
    {
        this.orderRepository = orderRepository;
        this.orderLineItemRepository = orderLineItemRepository;
        this.shoppingCartService = shoppingCartService;
        this.profileService = profileService;
    }

    @Transactional
    public Order checkout(int userId)
    {
        //? Call for the cart
        ShoppingCart cart = shoppingCartService.getByUserId(userId);

        //* check if the cart is empty
        if (cart.getItems().isEmpty())
        {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty.");
        }

        //? Calling the profile
        Profile profile = profileService.getByUserId(userId);

        //*Check if the profile has a shipping address
        if (profile == null
                || profile.getAddress() == null || profile.getAddress().isBlank()
                || profile.getCity() == null || profile.getCity().isBlank()
                || profile.getState() == null || profile.getState().isBlank()
                || profile.getZip() == null || profile.getZip().isBlank())
        {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Shipping address is incomplete.");
        }

        //* Check the address given
        if (profile.getAddress().length() > 100)
        {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Shipping address is too long.");
        }

        //?Creating the Order with the users info
        Order order = new Order();
        order.setUserId(userId);
        order.setDate(LocalDate.now());
        order.setAddress(profile.getAddress());
        order.setCity(profile.getCity());
        order.setState(profile.getState());
        order.setZip(profile.getZip());
        order.setShippingAmount(BigDecimal.ZERO);

        Order savedOrder = orderRepository.save(order);
        //? Adding the products to the order
        List<OrderLineItem> lineItems = new ArrayList<>();
        //*loop to go through all products in the cart
        for(ShoppingCartItem cartItem : cart.getItems().values()){
            Product product = cartItem.getProduct();

            OrderLineItem item = new OrderLineItem();
            item.setOrder(savedOrder);
            item.setProductId(product.getProductId());
            item.setProduct(product);
            item.setQuantity(cartItem.getQuantity());
            item.setSalesPrice(product.getPrice());
            item.setDiscount(BigDecimal.ZERO);

            lineItems.add(item);
        }
        //? insert each line item into order_line_items
        orderLineItemRepository.saveAll(lineItems);
        //? attach them to the object for the JSON response
        savedOrder.setLineItems(lineItems);
        //? clear cart after checkout is complete
        shoppingCartService.clearCart(userId);

        return savedOrder;


    }
}
