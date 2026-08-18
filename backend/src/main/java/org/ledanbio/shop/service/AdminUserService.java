package org.ledanbio.shop.service;

import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.handler.exception.BadRequestException;
import org.ledanbio.shop.handler.exception.ResourceNotFoundException;
import org.ledanbio.shop.model.dto.AdminUserResponse;
import org.ledanbio.shop.model.entity.User;
import org.ledanbio.shop.model.enums.ROLE;
import org.ledanbio.shop.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<AdminUserResponse> getUsers() {
        return userRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AdminUserResponse promote(Long userId) {
        User user = find(userId);
        user.setRole(ROLE.ADMIN);
        return toResponse(user);
    }

    @Transactional
    public AdminUserResponse demote(Long userId, User currentAdmin) {
        User user = find(userId);
        preventSelfChange(user, currentAdmin);
        if (user.getRole() == ROLE.ADMIN && userRepository.countByRole(ROLE.ADMIN) <= 1) {
            throw new BadRequestException("Нельзя удалить последнего администратора");
        }
        user.setRole(ROLE.USER);
        return toResponse(user);
    }

    @Transactional
    public void delete(Long userId, User currentAdmin) {
        User user = find(userId);
        preventSelfChange(user, currentAdmin);
        if (user.getRole() == ROLE.ADMIN && userRepository.countByRole(ROLE.ADMIN) <= 1) {
            throw new BadRequestException("Нельзя удалить последнего администратора");
        }
        userRepository.delete(user);
    }

    private User find(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
    }

    private void preventSelfChange(User target, User currentAdmin) {
        if (target.getId().equals(currentAdmin.getId())) {
            throw new BadRequestException("Нельзя изменить или удалить собственную учётную запись");
        }
    }

    private AdminUserResponse toResponse(User user) {
        return new AdminUserResponse(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(), user.getRole());
    }
}
