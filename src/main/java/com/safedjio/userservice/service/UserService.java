package com.safedjio.userservice.service;

import com.safedjio.userservice.dto.PaymentCardDTO;
import com.safedjio.userservice.dto.UserDTO;
import com.safedjio.userservice.entity.PaymentCard;
import com.safedjio.userservice.entity.User;
import com.safedjio.userservice.exception.CardLimitExceededException;
import com.safedjio.userservice.exception.ResourceNotFoundException;
import com.safedjio.userservice.mapper.PaymentCardMapper;
import com.safedjio.userservice.mapper.UserMapper;
import com.safedjio.userservice.repository.PaymentCardRepository;
import com.safedjio.userservice.repository.UserRepository;
import com.safedjio.userservice.repository.specification.UserSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PaymentCardRepository cardRepository;
    private final UserMapper userMapper;
    private final PaymentCardMapper cardMapper;

    @Transactional
    public UserDTO createUser(UserDTO userDTO) {
        log.info("Creating user with email={}", userDTO.getEmail());

        User user = userMapper.toEntity(userDTO);
        User savedUser = userRepository.save(user);
        log.info("User successfully created with id: {}", savedUser.getId());
        return userMapper.toDto(savedUser);
    }

    @Cacheable(value = "users", key = "#id")
    public UserDTO getUserById(Long id) {
        log.debug("Fetching user id={} (cache miss)", id);
        return userRepository.findById(id)
                .map(userMapper::toDto)
                .orElseThrow(() -> { log.warn("User not found, id={}", id);
                    return new ResourceNotFoundException("User not found: " + id);
                });
    }

    public Page<UserDTO> getAllUsers(String name, String surname, Pageable pageable) {
        log.debug("Fetching users page={} size={} filter(name={}, surname={})",
                pageable.getPageNumber(), pageable.getPageSize(), name, surname);
        return userRepository.findAll(UserSpecification.filterByNameAndSurname(name, surname), pageable)
                .map(userMapper::toDto);
    }

    @Transactional
    @CachePut(value = "users", key = "#id")
    public UserDTO updateUser(Long id, UserDTO userDTO) {
        log.info("Updating user id={}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Update failed, user not found, id={}", id);
                    return new ResourceNotFoundException("User not found: " + id);
                });
        user.setName(userDTO.getName());
        user.setSurname(userDTO.getSurname());
        user.setEmail(userDTO.getEmail());
        user.setBirthDate(userDTO.getBirthDate());
        User savedUser = userRepository.save(user);
        log.info("User updated, id={}", id);
        return userMapper.toDto(savedUser);
    }

    @Transactional
    @CacheEvict(value = "users", key = "#id")
    public void changeUserStatus(Long id, boolean active) {
        log.info("Changing user status, id={}, active={}", id, active);
        userRepository.updateUserStatus(id, active);
    }

    @Transactional
    @CacheEvict(value = "users", key = "#userId")
    public PaymentCardDTO addCard(Long userId, PaymentCardDTO cardDTO) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> {
                    log.warn("Add card failed, user not found, id={}", userId);
                    return new ResourceNotFoundException("User not found: " + userId);
                });

        if (user.getPaymentCards().size() >= 5) {
            log.warn("Add card rejected, userId={} already has max cards", userId);
            throw new CardLimitExceededException("User cannot have more than 5 cards");
        }

        PaymentCard card = cardMapper.toEntity(cardDTO);
        card.setUser(user);
        PaymentCard savedCard = cardRepository.save(card);
        log.info("Card added, userId={}, cardId={}", userId, savedCard.getId());
        return cardMapper.toDto(savedCard);
    }

    public List<PaymentCardDTO> getUserCards(Long userId) {
        log.debug("Fetching cards for userId={}", userId);
        return cardRepository.findAllByUserId(userId).stream()
                .map(cardMapper::toDto)
                .toList();
    }

    @Transactional
    @CacheEvict(value = "users", key = "#userId")
    public void changeCardStatus(Long userId, Long cardId, boolean active) {
        log.info("Changing card status, userId={}, cardId={}, active={}", userId, cardId, active);
        cardRepository.updateCardStatusNative(cardId, active);
    }
}