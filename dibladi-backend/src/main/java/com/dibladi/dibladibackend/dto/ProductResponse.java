package com.dibladi.dibladibackend.dto;

import com.dibladi.dibladibackend.entity.Product;
import com.dibladi.dibladibackend.entity.Category;
import com.dibladi.dibladibackend.entity.Vendor;
import com.dibladi.dibladibackend.dto.response.ProductVariantResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.text.Normalizer;

public record ProductResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        BigDecimal oldPrice,
        Integer stockQuantity,
        List<String> images,
        BigDecimal deliveryFee,
        Long categoryId,
        String category,
        Long vendorId,
        String sellerName,
        String sellerShopName,
        Boolean isActive,
        Double averageRating,
        Integer reviewsCount,
        Long subcategoryId,
        String subcategoryName,
        String subcategorySlug,
        Long parentCategoryId,
        String parentCategoryName,
        List<ProductVariantResponse> variants,
        Boolean hasVariants,
        Long variantCount,
        Double sellerRating
) {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public static ProductResponse from(Product product) {
        return from(product, List.of());
    }

    public static ProductResponse from(Product product, List<ProductVariantResponse> variants) {
        return from(product, variants, product.getAverageRating(), product.getReviewsCount(), 0.0);
    }

    public static ProductResponse from(Product product, List<ProductVariantResponse> variants,
                                       Double averageRating, Integer reviewsCount, Double sellerRating) {
        long variantCount = variants == null ? 0 : variants.size();
        boolean hasVariants = variants != null && variants.stream().anyMatch(ProductResponse::requiresSelection);
        return from(product, variants, averageRating, reviewsCount, sellerRating, hasVariants, variantCount);
    }

    public static ProductResponse fromCatalog(Product product, Double averageRating, Integer reviewsCount,
                                              Double sellerRating, boolean hasVariants, long variantCount) {
        return from(product, List.of(), averageRating, reviewsCount, sellerRating, hasVariants, variantCount);
    }

    private static ProductResponse from(Product product, List<ProductVariantResponse> variants,
                                        Double averageRating, Integer reviewsCount, Double sellerRating,
                                        boolean hasVariants, long variantCount) {
        Category category = product.getCategory();
        Vendor vendor = product.getVendor();
        var parentCategory = category != null ? category.getParentCategory() : null;

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getOldPrice(),
                product.getStockQuantity(),
                product.getImages(),
                product.getDeliveryFee(),
                category != null ? category.getId() : null,
                category != null ? category.getSlug() : null,
                vendor != null ? vendor.getId() : null,
                vendor != null ? vendor.getFirstName() + " " + vendor.getLastName() : null,
                vendor != null ? vendor.getShopName() : null,
                product.getIsActive(),
                averageRating != null ? averageRating : 0.0,
                reviewsCount != null ? reviewsCount : 0,
                category != null ? category.getId() : null,
                category != null ? category.getName() : null,
                category != null ? category.getSlug() : null,
                parentCategory != null ? parentCategory.getId() : null,
                parentCategory != null ? parentCategory.getName() : null,
                variants != null ? variants : List.of(),
                hasVariants,
                variantCount,
                sellerRating != null ? sellerRating : 0.0
        );
    }

    private static boolean requiresSelection(ProductVariantResponse variant) {
        return hasSelectableVariantLabel(variant.getCombinationLabel());
    }

    public static boolean hasSelectableVariantLabel(String label) {
        if (label == null || label.isBlank()) {
            return false;
        }
        try {
            JsonNode attributes = OBJECT_MAPPER.readTree(label);
            if (attributes == null || !attributes.isObject()) {
                return false;
            }
            var fields = attributes.fields();
            while (fields.hasNext()) {
                var field = fields.next();
                String key = Normalizer.normalize(field.getKey(), Normalizer.Form.NFD)
                        .replaceAll("\\p{M}", "").toLowerCase();
                JsonNode value = field.getValue();
                if (!key.equals("type") && !key.equals("quantity") && !key.equals("quantite")
                        && !value.isNull() && !value.asText().isBlank()) {
                    return true;
                }
            }
        } catch (Exception ignored) {
            return false;
        }
        return false;
    }
}
