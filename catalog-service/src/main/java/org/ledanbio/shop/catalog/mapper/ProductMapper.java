package org.ledanbio.shop.catalog.mapper;




import org.ledanbio.shop.catalog.model.dto.ProductResponse;
import org.ledanbio.shop.catalog.model.entity.Product;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProductMapper {

    @Mapping(source = "category.name", target = "categoryName")
    @Mapping(target = "reviewsCountLabel", ignore = true)
    ProductResponse toResponse(Product product);
}
