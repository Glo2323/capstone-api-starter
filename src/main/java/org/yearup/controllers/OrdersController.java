package org.yearup.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.yearup.models.Order;
import org.yearup.models.User;
import org.yearup.service.OrderService;
import org.yearup.service.UserService;
import java.security.Principal;

//? the annotations to make this a REST controller
@RestController
//? annotation to allow cross site origin requests
@CrossOrigin("*")
//? the annotation to make this controller the endpoint for the following url
@RequestMapping("orders")
//? only logged-in users have access to these actions
@PreAuthorize("isAuthenticated()")
public class OrdersController
{
    //? Initialize profileService and serviceService to add to the constructor
    private final OrderService orderService;
    private final UserService userService;

    //? Generate constructor for profile
    public OrdersController(OrderService orderService, UserService userService)
    {
        this.orderService = orderService;
        this.userService = userService;
    }
    //! POST /orders - checkout the current user's shopping car
    @PostMapping("")
    public ResponseEntity<Order> checkout(Principal principal)
    {   //*Get user info
        int userId = getUserId(principal);

        //* convert the user's cart into an order and clear the cart
        Order order = orderService.checkout(userId);

        //* return 201 Created with the newly created order and its line items
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }
    //!Creating a method that only identify the current user
    private int getUserId(Principal principal)
    {   //* get the currently logged-in username
        String userName = principal.getName();
        //* find database user by username
        User user = userService.getByUserName(userName);
        //* return the user's database id
        return user.getId();
    }
}