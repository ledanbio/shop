package org.ledanbio.shop.mapper;

import org.ledanbio.shop.model.dto.OrderItemResponse;
import org.ledanbio.shop.model.dto.OrderResponse;
import org.ledanbio.shop.model.entity.Order;
import org.ledanbio.shop.model.entity.OrderItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OrderMapper {

    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "user.email", target = "userEmail")
    OrderResponse toResponse(Order order);

    @Mapping(source = "product.id", target = "productId")
    @Mapping(source = "productNameSnapshot", target = "productName")
    @Mapping(source = "productImageSnapshot", target = "productImageUrl")
    @Mapping(source = "subtotal", target = "subtotal")
    OrderItemResponse toItemResponse(OrderItem item);
}
