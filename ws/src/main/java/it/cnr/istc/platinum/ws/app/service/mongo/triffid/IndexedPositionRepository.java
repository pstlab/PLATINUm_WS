package it.cnr.istc.platinum.ws.app.service.mongo.triffid;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import it.cnr.istc.platinum.ws.app.service.mongo.SymbolGrounding;

/**
 * Interface for MongoDB repository to manage IndexedPosition documents.
 * 
 * It extends MongoRepository to provide basic CRUD operations and defines a custom query method to find a
 */
public interface IndexedPositionRepository extends MongoRepository<IndexedPosition, String> {

    /**
     * Find a position grounding by its symbol.
     * 
     * @param symbol
     * @return
     */
    public Optional<SymbolGrounding> findBySymbol(String symbol);
}
