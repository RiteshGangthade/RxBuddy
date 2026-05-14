package com.rxbuddy.platform.plan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeatureRepository extends JpaRepository<Feature, Long> {

    Optional<Feature> findByCode(String code);

    List<Feature> findByModuleOrderByNameAsc(String module);

    List<Feature> findAllByOrderByModuleAscNameAsc();
}
