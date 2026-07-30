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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PaymentCardRepository cardRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PaymentCardMapper cardMapper;

    @InjectMocks
    private UserService userService;

    private User sampleUser(Long id) {
        User user = new User();
        user.setId(id);
        user.setName("Ivan");
        user.setSurname("Ivanov");
        user.setEmail("ivan@example.com");
        user.setBirthDate(LocalDate.of(1990, 1, 1));
        user.setActive(true);
        return user;
    }

    private UserDTO sampleUserDto(Long id) {
        UserDTO dto = new UserDTO();
        dto.setId(id);
        dto.setName("Ivan");
        dto.setSurname("Ivanov");
        dto.setEmail("ivan@example.com");
        dto.setBirthDate(LocalDate.of(1990, 1, 1));
        dto.setActive(true);
        return dto;
    }

    @Test
    void getUserById_returnsMappedUser_whenFound() {
        User user = sampleUser(1L);
        UserDTO dto = sampleUserDto(1L);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userMapper.toDto(user)).thenReturn(dto);

        UserDTO result = userService.getUserById(1L);

        assertEquals("Ivan", result.getName());
    }

    @Test
    void getUserById_throwsResourceNotFoundException_whenMissing() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.getUserById(1L));
    }

    @Test
    void createUser_savesAndReturnsMappedUser() {
        UserDTO inputDto = sampleUserDto(null);
        User entity = sampleUser(null);
        User saved = sampleUser(1L);
        UserDTO savedDto = sampleUserDto(1L);

        when(userMapper.toEntity(inputDto)).thenReturn(entity);
        when(userRepository.save(entity)).thenReturn(saved);
        when(userMapper.toDto(saved)).thenReturn(savedDto);

        UserDTO result = userService.createUser(inputDto);

        assertEquals(1L, result.getId());
        verify(userRepository).save(entity);
    }

    @Test
    void updateUser_updatesFieldsAndReturnsMappedUser_whenFound() {
        User existing = sampleUser(1L);
        UserDTO changes = sampleUserDto(1L);
        changes.setName("Petr");
        changes.setSurname("Petrov");
        changes.setEmail("petr@example.com");
        changes.setBirthDate(LocalDate.of(1991, 2, 2));

        UserDTO updatedDto = sampleUserDto(1L);
        updatedDto.setName("Petr");

        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.save(existing)).thenReturn(existing);
        when(userMapper.toDto(existing)).thenReturn(updatedDto);

        UserDTO result = userService.updateUser(1L, changes);

        assertEquals("Petr", result.getName());
        assertEquals("Petr", existing.getName());
        assertEquals("Petrov", existing.getSurname());
        assertEquals("petr@example.com", existing.getEmail());
        assertEquals(LocalDate.of(1991, 2, 2), existing.getBirthDate());
    }

    @Test
    void updateUser_throwsResourceNotFoundException_whenMissing() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> userService.updateUser(1L, sampleUserDto(1L)));
    }

    @Test
    void changeUserStatus_delegatesToRepository() {
        userService.changeUserStatus(1L, false);

        verify(userRepository).updateUserStatus(1L, false);
    }

    @Test
    void addCard_savesCardAndReturnsMappedDto_whenUnderLimit() {
        User user = sampleUser(1L);
        PaymentCardDTO inputDto = new PaymentCardDTO();
        inputDto.setUserId(1L);
        inputDto.setNumber("4111111111111111");
        inputDto.setHolder("Ivan Ivanov");
        inputDto.setExpirationDate(LocalDate.now().plusYears(2));
        inputDto.setActive(true);

        PaymentCard entity = new PaymentCard();
        PaymentCard saved = PaymentCard.builder().id(10L).build();
        PaymentCardDTO savedDto = new PaymentCardDTO();
        savedDto.setId(10L);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cardMapper.toEntity(inputDto)).thenReturn(entity);
        when(cardRepository.save(entity)).thenReturn(saved);
        when(cardMapper.toDto(saved)).thenReturn(savedDto);

        PaymentCardDTO result = userService.addCard(1L, inputDto);

        assertEquals(10L, result.getId());
        assertEquals(user, entity.getUser());
    }

    @Test
    void addCard_throwsResourceNotFoundException_whenUserMissing() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> userService.addCard(1L, new PaymentCardDTO()));

        verify(cardRepository, never()).save(any());
    }

    @Test
    void addCard_throwsCardLimitExceededException_whenAtLimit() {
        User user = sampleUser(1L);
        for (int i = 0; i < 5; i++) {
            user.getPaymentCards().add(new PaymentCard());
        }

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThrows(CardLimitExceededException.class,
                () -> userService.addCard(1L, new PaymentCardDTO()));

        verify(cardRepository, never()).save(any());
    }

    @Test
    void getUserCards_returnsMappedList() {
        PaymentCard card = PaymentCard.builder().id(10L).build();
        PaymentCardDTO cardDto = new PaymentCardDTO();
        cardDto.setId(10L);

        when(cardRepository.findAllByUserId(1L)).thenReturn(List.of(card));
        when(cardMapper.toDto(card)).thenReturn(cardDto);

        List<PaymentCardDTO> result = userService.getUserCards(1L);

        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).getId());
    }

    @Test
    void changeCardStatus_delegatesToRepository() {
        userService.changeCardStatus(1L, 10L, false);

        verify(cardRepository).updateCardStatusNative(10L, false);
    }
}
