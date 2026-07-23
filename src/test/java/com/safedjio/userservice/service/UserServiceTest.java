package com.safedjio.userservice.service;

import com.safedjio.userservice.dto.PaymentCardDTO;
import com.safedjio.userservice.entity.PaymentCard;
import com.safedjio.userservice.entity.User;
import com.safedjio.userservice.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void shouldThrowExceptionWhenAddingSixthCard() {
        User user = new User();
        user.setId(1L);
        user.setPaymentCards(List.of(
                new PaymentCard(), new PaymentCard(), new PaymentCard(),
                new PaymentCard(), new PaymentCard() // Уже 5 карт
        ));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        PaymentCardDTO newCard = new PaymentCardDTO();

        assertThrows(IllegalStateException.class, () -> userService.addCard(1L, newCard));
    }
}