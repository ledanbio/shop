package org.ledanbio.shop.user.service;

import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.user.model.dto.ProfileResponse;
import org.ledanbio.shop.user.model.dto.SavedAddressRequest;
import org.ledanbio.shop.user.model.dto.SavedAddressResponse;
import org.ledanbio.shop.user.model.dto.UpdateProfileRequest;
import org.ledanbio.shop.user.model.entity.SavedAddress;
import org.ledanbio.shop.user.model.entity.User;
import org.ledanbio.shop.user.repository.SavedAddressRepository;
import org.ledanbio.shop.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProfileService {
    private final UserRepository userRepository;
    private final SavedAddressRepository addressRepository;

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(User user) {
        return toProfile(userRepository.findById(user.getId()).orElseThrow());
    }

    @Transactional
    public ProfileResponse updateProfile(User user, UpdateProfileRequest request) {
        User current = userRepository.findById(user.getId()).orElseThrow();
        current.setFirstName(request.firstName());
        current.setLastName(request.lastName());
        current.setPhone(request.phone());
        return toProfile(current);
    }

    @Transactional(readOnly = true)
    public List<SavedAddressResponse> getAddresses(User user) {
        return addressRepository.findByUserIdOrderByDefaultAddressDescCreatedAtDesc(user.getId())
                .stream().map(this::toAddress).toList();
    }

    @Transactional
    public SavedAddressResponse addAddress(User user, SavedAddressRequest request) {
        if (request.defaultAddress()) addressRepository.clearDefaultForUser(user.getId());
        SavedAddress address = SavedAddress.builder().user(user).name(request.name()).address(request.address())
                .phone(request.phone()).defaultAddress(request.defaultAddress()).build();
        return toAddress(addressRepository.save(address));
    }

    @Transactional
    public SavedAddressResponse updateAddress(User user, Long id, SavedAddressRequest request) {
        SavedAddress address = findAddress(user, id);
        if (request.defaultAddress()) addressRepository.clearDefaultForUser(user.getId());
        address.setName(request.name());
        address.setAddress(request.address());
        address.setPhone(request.phone());
        address.setDefaultAddress(request.defaultAddress());
        return toAddress(address);
    }

    @Transactional
    public void deleteAddress(User user, Long id) {
        addressRepository.delete(findAddress(user, id));
    }

    private SavedAddress findAddress(User user, Long id) {
        return addressRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Адрес не найден"));
    }

    private ProfileResponse toProfile(User u) { return new ProfileResponse(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(), u.getPhone()); }
    private SavedAddressResponse toAddress(SavedAddress a) { return new SavedAddressResponse(a.getId(), a.getName(), a.getAddress(), a.getPhone(), a.isDefaultAddress()); }
}
