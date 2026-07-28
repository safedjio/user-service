package com.safedjio.userservice.mapper;

import com.safedjio.userservice.dto.UserDTO;
import com.safedjio.userservice.entity.User;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, uses = PaymentCardMapper.class, builder = @Builder(disableBuilder = true))
public interface UserMapper {

    @Mapping(target = "paymentCards", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    User toEntity(UserDTO dto);

    UserDTO toDto(User entity);
}