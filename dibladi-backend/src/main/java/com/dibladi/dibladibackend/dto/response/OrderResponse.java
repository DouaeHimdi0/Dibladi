package com.dibladi.dibladibackend.dto.response;

import com.dibladi.dibladibackend.entity.Order;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class OrderResponse {
    @Data
    @Builder
    public static class ClientSummary {
        private Long id;
        private String firstName;
        private String lastName;
        private String phone;
        private String city;
        private String address;
    }

    private Long id;
    private String orderNumber;
    private String status;
    private BigDecimal totalAmount;
    private BigDecimal commission;
    private BigDecimal commissionRate;
    private BigDecimal commissionAmount;
    private BigDecimal vendorAmount;
    private String deliveryFirstName;
    private String deliveryLastName;
    private String deliveryAddress;
    private String deliveryCity;
    private String deliveryPostalCode;
    private String deliveryPhone;
    private LocalDateTime createdAt;
    private List<OrderItemResponse> items;
    private String deliveryStatus;

    // Client info (for admin view)
    private Long clientId;
    private String clientFirstName;
    private String clientLastName;
    private String customerFullName;
    private String customerEmail;
    private String customerPhone;
    private String customerAddress;
    private String customerCity;
    private ClientSummary client;

    public static OrderResponse from(Order order, List<OrderItemResponse> items) {
        String fullName = firstNonBlank(order.getCustomerFullName(),
                String.join(" ", trimToEmpty(order.getDeliveryFirstName()), trimToEmpty(order.getDeliveryLastName())).trim(),
                order.getClient() != null ? (order.getClient().getFirstName() + " " + order.getClient().getLastName()).trim() : null);

        OrderResponseBuilder builder = OrderResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .status(order.getStatus() != null ? order.getStatus().name() : null)
                .totalAmount(order.getTotalAmount())
                .commission(order.getCommission())
                .commissionRate(order.getCommissionRate())
                .commissionAmount(order.getCommissionAmount() != null ? order.getCommissionAmount() : order.getCommission())
                .vendorAmount(order.getVendorAmount())
                .deliveryFirstName(order.getDeliveryFirstName())
                .deliveryLastName(order.getDeliveryLastName())
                .deliveryAddress(order.getDeliveryAddress())
                .deliveryCity(order.getDeliveryCity())
                .deliveryPostalCode(order.getDeliveryPostalCode())
                .deliveryPhone(order.getDeliveryPhone())
                .customerFullName(fullName)
                .customerEmail(firstNonBlank(order.getCustomerEmail(), order.getClient() != null && order.getClient().getUser() != null ? order.getClient().getUser().getEmail() : null))
                .customerPhone(firstNonBlank(order.getCustomerPhone(), order.getDeliveryPhone(), order.getClient() != null ? order.getClient().getPhone() : null))
                .customerAddress(firstNonBlank(order.getCustomerAddress(), order.getDeliveryAddress()))
                .customerCity(firstNonBlank(order.getCustomerCity(), order.getDeliveryCity()))
                .createdAt(order.getCreatedAt())
                .items(items != null ? items : List.of());

            // deliveryStatus will be set by the service if available

        if (order.getClient() != null) {
            builder.clientId(order.getClient().getId())
                   .clientFirstName(firstNonBlank(order.getClient().getFirstName(), order.getDeliveryFirstName()))
                   .clientLastName(firstNonBlank(order.getClient().getLastName(), order.getDeliveryLastName()))
                   .client(ClientSummary.builder()
                           .id(order.getClient().getId())
                           .firstName(firstNonBlank(order.getClient().getFirstName(), order.getDeliveryFirstName()))
                           .lastName(firstNonBlank(order.getClient().getLastName(), order.getDeliveryLastName()))
                           .phone(firstNonBlank(order.getCustomerPhone(), order.getDeliveryPhone(), order.getClient().getPhone()))
                           .address(firstNonBlank(order.getCustomerAddress(), order.getDeliveryAddress()))
                           .city(firstNonBlank(order.getCustomerCity(), order.getDeliveryCity()))
                           .build());
        }

        return builder.build();
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
