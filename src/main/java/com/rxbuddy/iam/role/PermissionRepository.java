package com.rxbuddy.iam.role;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, Long> {

    List<Permission> findByModule(String module);

    List<Permission> findAllByOrderByModuleAscActionAsc();
}
