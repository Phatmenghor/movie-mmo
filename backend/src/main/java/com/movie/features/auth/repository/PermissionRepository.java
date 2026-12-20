package com.movie.features.auth.repository;

import com.movie.features.auth.models.Permission;
import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface PermissionRepository extends JpaRepository<Permission, String> {
    @Query("select p.code from Permission p order by p.code")
    List<String> codes();

    @Query(value = "SELECT permission_code FROM role_permissions WHERE role_code=:role ORDER BY permission_code", nativeQuery = true)
    List<String> forRole(String role);

    @Modifying
    @Query(value = "DELETE FROM role_permissions WHERE role_code=:role", nativeQuery = true)
    void removeFromRole(String role);

    @Modifying
    @Query(value = "INSERT INTO role_permissions(role_code,permission_code) VALUES (:role,:permission)", nativeQuery = true)
    void grant(String role, String permission);
}
