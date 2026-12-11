package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.entity.Person;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonRepository extends JpaRepository<Person, UUID> {

    List<Person> findByEmailKeyIn(Collection<String> emailKeys);

    Optional<Person> findByEmailKey(String emailKey);
}
