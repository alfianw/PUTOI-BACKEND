package com.putoi.backend.dto.VisitorDto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VisitorCountryResponse {

    private String countryCode;
    private String countryName;
    private Long total;
}
