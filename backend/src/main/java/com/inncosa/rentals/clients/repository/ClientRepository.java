package com.inncosa.rentals.clients.repository;

import com.inncosa.rentals.clients.domain.Client;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClientRepository extends JpaRepository<Client, UUID> {

    @Query("""
            select c from Client c
            where lower(c.name) like lower(:pattern) escape '!'
               or lower(c.identityNumber) like lower(:pattern) escape '!'
               or lower(c.phone) like lower(:pattern) escape '!'
               or lower(c.rtn) like lower(:pattern) escape '!'
            order by lower(c.name), c.id
            """)
    List<Client> search(@Param("pattern") String pattern);
}
