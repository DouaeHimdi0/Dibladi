package com.dibladi.dibladibackend.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ClientSummaryResponse {
    private Long id;
    private Long userId;
    private String status;
    private String statusReason;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    private String phone;
    private String city;
    private String address;
    private Long ordersCount;
}
