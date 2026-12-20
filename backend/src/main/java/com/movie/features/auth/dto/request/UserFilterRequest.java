package com.movie.features.auth.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.movie.shared.dto.BaseFilterRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class UserFilterRequest extends BaseFilterRequest {
    @Size(max = 50) private String role;
    @Pattern(regexp = "ACTIVE|INACTIVE") private String status;
    @Size(max = 20) private String authProvider;
}
