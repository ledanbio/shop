package org.ledanbio.shop.order.mapper;

import org.ledanbio.shop.order.model.dto.OrderItemResponse;
import org.ledanbio.shop.order.model.dto.OrderResponse;
import org.ledanbio.shop.order.model.entity.Order;
import org.ledanbio.shop.order.model.entity.OrderItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OrderMapper {

    OrderResponse toResponse(Order order);

    @Mapping(source = "productId", target = "productId")
    @Mapping(source = "productNameSnapshot", target = "productName")
    @Mapping(source = "productImageSnapshot", target = "productImageUrl")
    @Mapping(source = "subtotal", target = "subtotal")
    OrderItemResponse toItemResponse(OrderItem item);
}