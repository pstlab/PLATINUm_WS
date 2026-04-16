package it.cnr.istc.platinum.ws.app.service.mongo;

/**
 * Interface to represent the grounding of a symbol, e.g., a position symbol can be grounded to an area or a point with specific coordinates.
 */
public interface SymbolGrounding {

    /**
     * Method to convert the symbol grounding into a JSON string to be sent to the client.
      *
     * @return
     */
    public String toJsonString();
}
