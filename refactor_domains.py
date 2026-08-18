#!/usr/bin/env python3
"""One-shot refactor for plan step 1: group modular monolith into domain packages.

Moves classes under org.ledanbio.shop into domain packages
(user, catalog, cart, order, review, media, common) and rewrites package
declarations / imports / inline FQNs accordingly.
"""
import os
import re
import shutil

BASE = "backend/src/main/java/org/ledanbio/shop"
TEST_BASE = "backend/src/test/java/org/ledanbio/shop"

# old relative path -> new relative path (relative to BASE)
MOVES = {
    # config
    "config/AdminBootstrapRunner.java": "user/config/AdminBootstrapRunner.java",
    # common: jwt
    "security/JwtAuthenticationFilter.java": "common/jwt/JwtAuthenticationFilter.java",
    "service/JwtService.java": "common/jwt/JwtService.java",
    # common: problem details
    "handler/GlobalExceptionHandler.java": "common/problemdetails/GlobalExceptionHandler.java",
    "handler/ProblemType.java": "common/problemdetails/ProblemType.java",
    "handler/exception/BadRequestException.java": "common/problemdetails/exception/BadRequestException.java",
    "handler/exception/ExpiredJwtException.java": "common/problemdetails/exception/ExpiredJwtException.java",
    "handler/exception/InsufficientStockException.java": "common/problemdetails/exception/InsufficientStockException.java",
    "handler/exception/ResourceNotFoundException.java": "common/problemdetails/exception/ResourceNotFoundException.java",
    "model/dto/ProblemDetailResponse.java": "common/problemdetails/model/dto/ProblemDetailResponse.java",
    # user domain
    "controller/AuthController.java": "user/controller/AuthController.java",
    "controller/ProfileController.java": "user/controller/ProfileController.java",
    "controller/AdminUserController.java": "user/controller/AdminUserController.java",
    "service/AuthService.java": "user/service/AuthService.java",
    "service/ProfileService.java": "user/service/ProfileService.java",
    "service/AdminUserService.java": "user/service/AdminUserService.java",
    "repository/UserRepository.java": "user/repository/UserRepository.java",
    "repository/SavedAddressRepository.java": "user/repository/SavedAddressRepository.java",
    "security/CustomUserDetailsService.java": "user/security/CustomUserDetailsService.java",
    "model/entity/User.java": "user/model/entity/User.java",
    "model/entity/SavedAddress.java": "user/model/entity/SavedAddress.java",
    "model/enums/ROLE.java": "user/model/enums/ROLE.java",
    "model/dto/AuthResponse.java": "user/model/dto/AuthResponse.java",
    "model/dto/LoginRequest.java": "user/model/dto/LoginRequest.java",
    "model/dto/RegisterRequest.java": "user/model/dto/RegisterRequest.java",
    "model/dto/RefreshTokenRequest.java": "user/model/dto/RefreshTokenRequest.java",
    "model/dto/ProfileResponse.java": "user/model/dto/ProfileResponse.java",
    "model/dto/UpdateProfileRequest.java": "user/model/dto/UpdateProfileRequest.java",
    "model/dto/SavedAddressRequest.java": "user/model/dto/SavedAddressRequest.java",
    "model/dto/SavedAddressResponse.java": "user/model/dto/SavedAddressResponse.java",
    "model/dto/AdminUserResponse.java": "user/model/dto/AdminUserResponse.java",
    # catalog domain
    "controller/ProductController.java": "catalog/controller/ProductController.java",
    "controller/CategoryController.java": "catalog/controller/CategoryController.java",
    "controller/ProductFilterController.java": "catalog/controller/ProductFilterController.java",
    "controller/AdminProductController.java": "catalog/controller/AdminProductController.java",
    "controller/AdminCategoryController.java": "catalog/controller/AdminCategoryController.java",
    "service/ProductService.java": "catalog/service/ProductService.java",
    "service/CategoryService.java": "catalog/service/CategoryService.java",
    "service/ProductFilterService.java": "catalog/service/ProductFilterService.java",
    "service/ProductAttributeValidator.java": "catalog/service/ProductAttributeValidator.java",
    "service/SearchNormalizer.java": "catalog/service/SearchNormalizer.java",
    "repository/ProductRepository.java": "catalog/repository/ProductRepository.java",
    "repository/CategoryRepository.java": "catalog/repository/CategoryRepository.java",
    "repository/projection/FilterOptionProjection.java": "catalog/repository/projection/FilterOptionProjection.java",
    "repository/projection/PriceRangeProjection.java": "catalog/repository/projection/PriceRangeProjection.java",
    "repository/specification/ProductSpecification.java": "catalog/repository/specification/ProductSpecification.java",
    "mapper/ProductMapper.java": "catalog/mapper/ProductMapper.java",
    "mapper/CategoryMapper.java": "catalog/mapper/CategoryMapper.java",
    "model/entity/Product.java": "catalog/model/entity/Product.java",
    "model/entity/Category.java": "catalog/model/entity/Category.java",
    "model/dto/ProductRequest.java": "catalog/model/dto/ProductRequest.java",
    "model/dto/ProductResponse.java": "catalog/model/dto/ProductResponse.java",
    "model/dto/ProductFilterRequest.java": "catalog/model/dto/ProductFilterRequest.java",
    "model/dto/ProductFiltersResponse.java": "catalog/model/dto/ProductFiltersResponse.java",
    "model/dto/ProductImageUploadRequest.java": "catalog/model/dto/ProductImageUploadRequest.java",
    "model/dto/CategoryRequest.java": "catalog/model/dto/CategoryRequest.java",
    "model/dto/CategoryResponse.java": "catalog/model/dto/CategoryResponse.java",
    "model/dto/AttributeFilterResponse.java": "catalog/model/dto/AttributeFilterResponse.java",
    "model/dto/FilterOptionResponse.java": "catalog/model/dto/FilterOptionResponse.java",
    "model/dto/PriceRangeResponse.java": "catalog/model/dto/PriceRangeResponse.java",
    # cart domain
    "controller/CartController.java": "cart/controller/CartController.java",
    "controller/FavoriteController.java": "cart/controller/FavoriteController.java",
    "service/CartService.java": "cart/service/CartService.java",
    "service/FavoriteService.java": "cart/service/FavoriteService.java",
    "repository/FavoriteRepository.java": "cart/repository/FavoriteRepository.java",
    "model/entity/Favorite.java": "cart/model/entity/Favorite.java",
    "model/dto/CartItemRequest.java": "cart/model/dto/CartItemRequest.java",
    "model/dto/CartResponse.java": "cart/model/dto/CartResponse.java",
    "model/dto/FavoriteResponse.java": "cart/model/dto/FavoriteResponse.java",
    # order domain
    "controller/OrderController.java": "order/controller/OrderController.java",
    "controller/AdminOrderController.java": "order/controller/AdminOrderController.java",
    "service/OrderService.java": "order/service/OrderService.java",
    "repository/OrderRepository.java": "order/repository/OrderRepository.java",
    "mapper/OrderMapper.java": "order/mapper/OrderMapper.java",
    "model/entity/Order.java": "order/model/entity/Order.java",
    "model/entity/OrderItem.java": "order/model/entity/OrderItem.java",
    "model/enums/OrderStatus.java": "order/model/enums/OrderStatus.java",
    "model/dto/CreateOrderRequest.java": "order/model/dto/CreateOrderRequest.java",
    "model/dto/OrderResponse.java": "order/model/dto/OrderResponse.java",
    "model/dto/OrderItemResponse.java": "order/model/dto/OrderItemResponse.java",
    "model/dto/UpdateOrderStatusRequest.java": "order/model/dto/UpdateOrderStatusRequest.java",
    # review domain
    "controller/ReviewController.java": "review/controller/ReviewController.java",
    "controller/AdminReviewController.java": "review/controller/AdminReviewController.java",
    "service/ReviewService.java": "review/service/ReviewService.java",
    "service/ReviewRatingScheduler.java": "review/service/ReviewRatingScheduler.java",
    "repository/ReviewRepository.java": "review/repository/ReviewRepository.java",
    "model/entity/Review.java": "review/model/entity/Review.java",
    "model/enums/ReviewStatus.java": "review/model/enums/ReviewStatus.java",
    "model/dto/CreateReviewRequest.java": "review/model/dto/CreateReviewRequest.java",
    "model/dto/ReviewResponse.java": "review/model/dto/ReviewResponse.java",
    "model/dto/UpdateReviewStatusRequest.java": "review/model/dto/UpdateReviewStatusRequest.java",
    # media domain
    "service/FileStorageService.java": "media/service/FileStorageService.java",
}

TEST_MOVES = {
    "service/ProductAttributeValidatorTest.java": "catalog/service/ProductAttributeValidatorTest.java",
    "service/SearchNormalizerTest.java": "catalog/service/SearchNormalizerTest.java",
}

# Files that use `import org.ledanbio.shop.model.dto.*;` -> expand to explicit imports.
WILDCARD_FIX = {
    "catalog/service/ProductFilterService.java": [
        "AttributeFilterResponse", "FilterOptionResponse", "PriceRangeResponse", "ProductFiltersResponse"],
    "user/service/ProfileService.java": [
        "ProfileResponse", "UpdateProfileRequest", "SavedAddressRequest", "SavedAddressResponse"],
    "user/controller/ProfileController.java": [
        "ProfileResponse", "UpdateProfileRequest", "SavedAddressRequest", "SavedAddressResponse"],
}

# Extra imports needed because classes that lived in the same package now belong
# to different domains (previously implicit same-package references).
EXTRA_IMPORTS = {
    "order/model/entity/Order.java": ["org.ledanbio.shop.user.model.entity.User"],
    "order/model/entity/OrderItem.java": ["org.ledanbio.shop.catalog.model.entity.Product"],
    "review/model/entity/Review.java": [
        "org.ledanbio.shop.user.model.entity.User",
        "org.ledanbio.shop.catalog.model.entity.Product"],
    "cart/model/entity/Favorite.java": [
        "org.ledanbio.shop.user.model.entity.User",
        "org.ledanbio.shop.catalog.model.entity.Product"],
    "order/service/OrderService.java": ["org.ledanbio.shop.cart.service.CartService"],
    "catalog/service/ProductService.java": ["org.ledanbio.shop.media.service.FileStorageService"],
    "user/service/AuthService.java": ["org.ledanbio.shop.common.jwt.JwtService"],
}


def dotted(rel: str) -> str:
    """Convert a relative path (without filename) to a dotted package."""
    parts = os.path.dirname(rel).split(os.sep) if os.sep in os.path.dirname(rel) else []
    return ".".join(parts) if parts else ""


def class_name(rel: str) -> str:
    return os.path.basename(rel)[:-5]  # strip ".java"


def build_fqn_map(moves: dict) -> dict:
    fqn_map = {}
    for old_rel, new_rel in moves.items():
        old_pkg = "org.ledanbio.shop" + (("." + dotted(old_rel)) if dotted(old_rel) else "")
        new_pkg = "org.ledanbio.shop" + (("." + dotted(new_rel)) if dotted(new_rel) else "")
        cls = class_name(old_rel)
        old_fqn = old_pkg + "." + cls
        new_fqn = new_pkg + "." + cls
        fqn_map[old_fqn] = new_fqn
    return fqn_map


def new_package(new_rel: str) -> str:
    pkg = "org.ledanbio.shop" + (("." + dotted(new_rel)) if dotted(new_rel) else "")
    return pkg


def rewrite_package(content: str, new_pkg: str) -> str:
    return re.sub(r"^package\s+[\w.]+;", f"package {new_pkg};", content, count=1, flags=re.MULTILINE)


def insert_imports(content: str, imports: list) -> str:
    missing = [imp for imp in imports if imp not in content]
    if not missing:
        return content
    pkg_match = re.match(r"^(package\s+[\w.]+;\n+)", content)
    if not pkg_match:
        return content
    header = pkg_match.group(1)
    block = "\n".join(f"import {imp};" for imp in sorted(set(missing)))
    return content.replace(header, header + block + "\n", 1)


def expand_wildcard(content: str, simple_names: list, fqn_map: dict) -> str:
    pattern = re.compile(r"^import org\.ledanbio\.shop\.model\.dto\.\*;.*$", re.MULTILINE)
    if not pattern.search(content):
        return content
    lines = [f"import {fqn_map.get(cls, cls)};" for cls in sorted(set(simple_names))]
    return pattern.sub("\n".join(lines), content)


def main():
    fqn_map = build_fqn_map(MOVES)
    fqn_map.update(build_fqn_map(TEST_MOVES))
    # longest first to avoid prefix collisions
    ordered = sorted(fqn_map.items(), key=lambda kv: len(kv[0]), reverse=True)

    def rewrite(text: str, rel: str, new_rel: str | None) -> str:
        if rel in WILDCARD_FIX:
            text = expand_wildcard(text, WILDCARD_FIX[rel], fqn_map)
        for old_fqn, new_fqn in ordered:
            text = text.replace(old_fqn, new_fqn)
        if new_rel is not None:
            text = rewrite_package(text, new_package(new_rel))
            if new_rel in EXTRA_IMPORTS:
                text = insert_imports(text, EXTRA_IMPORTS[new_rel])
        return text

    # Move main files
    moved_new = []
    for old_rel, new_rel in MOVES.items():
        src = os.path.join(BASE, old_rel)
        dst = os.path.join(BASE, new_rel)
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        with open(src, "r", encoding="utf-8") as f:
            text = f.read()
        text = rewrite(text, old_rel, new_rel)
        with open(dst, "w", encoding="utf-8") as f:
            f.write(text)
        os.remove(src)
        moved_new.append(new_rel)

    # Move test files
    for old_rel, new_rel in TEST_MOVES.items():
        src = os.path.join(TEST_BASE, old_rel)
        dst = os.path.join(TEST_BASE, new_rel)
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        with open(src, "r", encoding="utf-8") as f:
            text = f.read()
        text = rewrite(text, old_rel, new_rel)
        with open(dst, "w", encoding="utf-8") as f:
            f.write(text)
        os.remove(src)

    # Rewrite all remaining files (unchanged locations) for import/FQN changes
    for base in (BASE, TEST_BASE):
        for root, _dirs, files in os.walk(base):
            for name in files:
                if not name.endswith(".java"):
                    continue
                rel = os.path.relpath(os.path.join(root, name), base)
                path = os.path.join(root, name)
                with open(path, "r", encoding="utf-8") as f:
                    text = f.read()
                new_text = rewrite(text, rel, None)
                if new_text != text:
                    with open(path, "w", encoding="utf-8") as f:
                        f.write(new_text)

    # Clean up empty directories left behind under BASE
    for base in (BASE, TEST_BASE):
        for root, dirs, _files in os.walk(base, topdown=False):
            for d in dirs:
                full = os.path.join(root, d)
                try:
                    os.rmdir(full)
                except OSError:
                    pass

    print(f"Moved {len(MOVES) + len(TEST_MOVES)} files. FQN replacements: {len(fqn_map)}")


if __name__ == "__main__":
    main()
