package com.inncosa.rentals.clients.dto;

import com.inncosa.rentals.clients.domain.Client;
import org.springframework.stereotype.Component;

@Component
public class ClientMapper {
    public ClientResponse toResponse(Client client) {
        return new ClientResponse(client.getId(), client.getName(), client.getIdentityNumber(),
                client.getPhone(), client.getAddress(), client.getRtn(), client.getEmail(), client.getNotes(),
                client.getCreatedAt(), client.getCreatedBy(), client.getUpdatedAt(), client.getUpdatedBy());
    }
}
