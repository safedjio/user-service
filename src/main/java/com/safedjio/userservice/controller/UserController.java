package com.safedjio.userservice.controller;

import com.safedjio.userservice.dto.PaymentCardDTO;
import com.safedjio.userservice.dto.UserDTO;
import com.safedjio.userservice.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    public ResponseEntity<UserDTO> createUser(@Valid @RequestBody UserDTO userDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(userDTO));
    }

    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal")
    @GetMapping("/{id}")
    public ResponseEntity<UserDTO> getUser(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<Page<UserDTO>> getAllUsers(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String surname,
            Pageable pageable) {
        return ResponseEntity.ok(userService.getAllUsers(name, surname, pageable));
    }

    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal")
    @PutMapping("/{id}")
    public ResponseEntity<UserDTO> updateUser(@PathVariable Long id, @Valid @RequestBody UserDTO userDTO) {
        return ResponseEntity.ok(userService.updateUser(id, userDTO));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> changeUserStatus(@PathVariable Long id, @RequestParam boolean active) {
        userService.changeUserStatus(id, active);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal")
    @PostMapping("/{id}/cards")
    public ResponseEntity<PaymentCardDTO> addCard(@PathVariable Long id, @Valid @RequestBody PaymentCardDTO cardDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.addCard(id, cardDTO));
    }

    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal")
    @GetMapping("/{id}/cards")
    public ResponseEntity<List<PaymentCardDTO>> getCards(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserCards(id));
    }

    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal")
    @PatchMapping("/{userId}/cards/{cardId}/status")
    public ResponseEntity<Void> changeCardStatus(
            @PathVariable Long userId,
            @PathVariable Long cardId,
            @RequestParam boolean active) {
        userService.changeCardStatus(userId, cardId, active);
        return ResponseEntity.noContent().build();
    }
}