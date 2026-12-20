package com.movie.features.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record RoleRequest(String code, @NotBlank @Size(max = 100) String name, @Size(max = 500) String description,
                          @Size(max = 40) Set<String> permissions) {}
