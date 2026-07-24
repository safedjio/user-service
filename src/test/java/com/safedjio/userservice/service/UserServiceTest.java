package com.safedjio.userservice.service;

import com.safedjio.userservice.dto.UserDTO;
import com.safedjio.userservice.entity.User;
import com.safedjio.userservice.exception.ResourceNotFoundException;
import com.safedjio.userservice.mapper.UserMapper;
import com.safedjio.userservice.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    @Test
    void getUserById_Success() {
        User user = new User();
        user.setId(1L);
        user.setName("Ivan");

        UserDTO userDTO = new UserDTO();
        userDTO.setName("Ivan");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userMapper.toDto(any(User.class))).thenReturn(userDTO);

        UserDTO result = userService.getUserById(1L);
        assertEquals("Ivan", result.getName());
    }

    @Test
    void getUserById_ThrowsNotFoundException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.getUserById(1L));
    }
}