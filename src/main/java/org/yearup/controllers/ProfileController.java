package org.yearup.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.yearup.models.Profile;
import org.yearup.models.User;
import org.yearup.service.ProfileService;
import org.yearup.service.UserService;

import java.security.Principal;

//? the annotations to make this a REST controller
@RestController
//? annotation to allow cross site origin requests
@CrossOrigin("*")
//? the annotation to make this controller the endpoint for the following url
@RequestMapping("profile")
//? only logged-in users have access to these actions
@PreAuthorize("isAuthenticated()")
public class ProfileController {

    //? Initialize profileService and serviceService to add to the constructor
    private ProfileService profileService;
    private UserService userService;

    //? Generate constructor for profile
    public ProfileController(ProfileService profileService, UserService userService) {
        this.profileService = profileService;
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
        //* return the user's database id
        return user.getId();
    }


    //! Get method to get user profile
    @GetMapping("")
    public ResponseEntity<Profile> getProfile(Principal principal) {
        //*Get user info
        int userId = getUserId(principal);

        //*Get the users profile
        Profile profile = profileService.getByUserId(userId);

        //* Return the profile with HTTP 200 OK
        return ResponseEntity.ok(profile);
    }

    //! PUT method to update an existing profiles
    @PutMapping("")
    public ResponseEntity<Profile> updateProfile(Principal principal,
                                                 @RequestBody Profile profile) {
        //*Get user info
        int userId = getUserId(principal);

        //*Update the users profile
        Profile updatedProfile = profileService.update(userId, profile);

        //* Return the profile with HTTP 200 OK
        return ResponseEntity.ok(updatedProfile);
    }


}
