package org.yearup.service;

import org.springframework.stereotype.Service;
import org.yearup.models.Profile;
import org.yearup.repository.ProfileRepository;

@Service
public class ProfileService
{
    private final ProfileRepository profileRepository;

    public ProfileService(ProfileRepository profileRepository)
    {
        this.profileRepository = profileRepository;
    }
    //!Method to find the user by their ID
    public Profile getByUserId(int userId) {
        return profileRepository.findByUserId(userId);
    }

    //!Creating new profiles
    public Profile create(Profile profile)
    {
        return profileRepository.save(profile);
    }

    //!For users to update their profile
    public Profile update(int userId, Profile profile) {

        //*Initialize existing profile
        Profile existing = profileRepository.findByUserId(userId);

        //*if statement for if the profile exists already
        if (existing == null) {
            existing = new Profile();
            existing.setUserId(userId);
        }

        //Fields to update new profile
        existing.setFirstName(profile.getFirstName());
        existing.setLastName(profile.getLastName());
        existing.setPhone(profile.getPhone());
        existing.setEmail(profile.getEmail());
        existing.setAddress(profile.getAddress());
        existing.setCity(profile.getCity());
        existing.setState(profile.getState());
        existing.setZip(profile.getZip());

        return profileRepository.save(existing);
    }
}
