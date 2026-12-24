package com.inncosa.rentals.clients.service;

import com.inncosa.rentals.clients.domain.Client;
import com.inncosa.rentals.clients.dto.ClientMapper;
import com.inncosa.rentals.clients.dto.ClientRequest;
import com.inncosa.rentals.clients.dto.ClientResponse;
import com.inncosa.rentals.clients.repository.ClientRepository;
import com.inncosa.rentals.shared.error.ResourceNotFoundException;
import com.inncosa.rentals.shared.security.CurrentActor;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClientService {

    private final ClientRepository repository;
    private final ClientMapper mapper;
    private final Clock clock;

    public ClientService(ClientRepository repository, ClientMapper mapper, Clock clock) {
        this.repository = repository;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public ClientResponse create(ClientRequest request) {
        Client client = Client.create(request.name(), request.identityNumber(), request.phone(),
                request.address(), request.rtn(), request.email(), request.notes(), clock.instant(), CurrentActor.name());
        return mapper.toResponse(repository.save(client));
    }

    @Transactional(readOnly = true)
    public List<ClientResponse> findAll(String search) {
        String literal = search.trim().replace("!", "!!").replace("%", "!%").replace("_", "!_");
        String pattern = "%" + literal + "%";
        String digits = search.replaceAll("\\D", "");
        String phonePattern = digits.isEmpty() ? pattern : "%" + digits + "%";
        return repository.search(pattern, phonePattern).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ClientResponse findById(UUID id) {
        return mapper.toResponse(getClient(id));
    }

    @Transactional
    public ClientResponse update(UUID id, ClientRequest request) {
        Client client = getClient(id);
        client.updateDetails(request.name(), request.identityNumber(), request.phone(), request.address(),
                request.rtn(), request.email(), request.notes(), clock.instant(), CurrentActor.name());
        return mapper.toResponse(client);
    }

    private Client getClient(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("El cliente no existe."));
    }
}
