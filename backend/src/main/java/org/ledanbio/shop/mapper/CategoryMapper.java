package org.ledanbio.shop.mapper;

import org.ledanbio.shop.model.dto.CategoryResponse;
import org.ledanbio.shop.model.entity.Category;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    @Mapping(source = "name", target = "name")
    @Mapping(target = "productCount", ignore = true)
    CategoryResponse toResponse(Category category);
}
