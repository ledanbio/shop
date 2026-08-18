package org.ledanbio.shop.mapper;




import org.ledanbio.shop.model.dto.ProductResponse;
import org.ledanbio.shop.model.entity.Product;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProductMapper {

    @Mapping(source = "category.name", target = "categoryName")
    @Mapping(target = "reviewsCountLabel", ignore = true)
    ProductResponse toResponse(Product product);
}
