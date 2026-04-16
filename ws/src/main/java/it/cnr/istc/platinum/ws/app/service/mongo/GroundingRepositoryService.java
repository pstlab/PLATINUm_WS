package it.cnr.istc.platinum.ws.app.service.mongo;

import java.util.Optional;

import org.springframework.stereotype.Service;
import it.cnr.istc.platinum.ws.app.service.mongo.triffid.IndexedPositionRepository;

/**
 * Service class to manage token parameter grounding to associate geometric data when necessary
 */
@Service
public class GroundingRepositoryService {

    private final IndexedPositionRepository repository;

    public GroundingRepositoryService(IndexedPositionRepository repository) {
        this.repository = repository;
    }

    /**
     * Find a position grounding by its symbol.
     * 
     * @param symbol
     * @return
     */
    public Optional<SymbolGrounding> findBySymbol(String symbol) {
        return repository.findBySymbol(symbol);
    }
}
