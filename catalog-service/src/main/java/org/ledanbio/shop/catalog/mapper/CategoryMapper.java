package org.ledanbio.shop.catalog.mapper;

import org.ledanbio.shop.catalog.model.dto.CategoryResponse;
import org.ledanbio.shop.catalog.model.entity.Category;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    @Mapping(source = "name", target = "name")
    @Mapping(target = "productCount", ignore = true)
    CategoryResponse toResponse(Category category);
}
