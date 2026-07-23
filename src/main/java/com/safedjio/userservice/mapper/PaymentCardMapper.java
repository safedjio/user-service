package com.safedjio.userservice.mapper;

import com.safedjio.userservice.dto.PaymentCardDTO;
import com.safedjio.userservice.entity.PaymentCard;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, builder = @Builder(disableBuilder = true))
public interface PaymentCardMapper {

    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "user.id", source = "userId")
    PaymentCard toEntity(PaymentCardDTO dto);

    @Mapping(target = "userId", source = "user.id")
    PaymentCardDTO toDto(PaymentCard entity);
}