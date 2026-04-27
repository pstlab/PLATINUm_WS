package it.cnr.istc.platinum.ws.app.service.mongo.triffid;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import it.cnr.istc.platinum.ws.app.service.mongo.SymbolGrounding;

/**
 * Class to represent the grounding of a position symbol, which can be an area or a point with specific coordinates.
 */
@Document(collection = "positions")
public class IndexedPosition implements SymbolGrounding {

    @Id
    private String id; 

    private String symbol;

    private String type;            // area or point
    private double radius;          // for area
    private double[] coordinates;   // coordinate data points

    /**
     * Create an empty position grounding with default values. 
     */
    public IndexedPosition() {
        // default constructor
        this.coordinates = new double[0];
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public double[] getCoordinates() {
        return coordinates;
    }

    public double getRadius() {
        return radius;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getType() {
        return type;
    }

    public void setCoordinates(double[] coordinates) {
        this.coordinates = coordinates;
    }
    
    public void setRadius(double radius) {
        this.radius = radius;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public void setType(String type) {
        this.type = type;
    }

    /**
     * Method to convert the symbol grounding into a JSON string to be sent to the client.
     *
     * @return
     */
    @Override
    public String toJsonString() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"label\":\"").append(symbol).append("\",");
        sb.append("\"type\":\"").append(type).append("\",");

        // check type 
        if (type.equalsIgnoreCase("point-3d")) {

            // set coordinate x
            sb.append("\"coordinate-x\": ").append(this.coordinates.length > 0 ? 
                Double.toString(this.coordinates[0]) : Double.toString(0.0))
                .append(",");

            // set coordinate y
            sb.append("\"coordinate-y\": ").append(this.coordinates.length > 1 ? 
                Double.toString(this.coordinates[1]) : Double.toString(0.0))
                .append(",");

            // set coordinate z
            sb.append("\"coordinate-z\": ").append(this.coordinates.length > 2 ? 
                Double.toString(this.coordinates[2]) : Double.toString(0.0));

        } else if (type.equalsIgnoreCase("point-gnss")) {

            // set latitude
            sb.append("\"latitude\": ").append(this.coordinates.length > 0 ? 
                this.coordinates[0] : 0.0)
                .append(",");

            // set coordinate longitude
            sb.append("\"longitude\": ").append(this.coordinates.length > 1 ? 
                this.coordinates[1] : 0.0);

        } else if (type.equalsIgnoreCase("area")) {

            // set centroid coordinate x
            sb.append("\"centroid-coordinate-x\": ").append(this.coordinates.length > 0 ? 
                this.coordinates[0] : 0.0)
                .append(",");

            // set centroid coordinate y
            sb.append("\"centroid-coordinate-y\": ").append(this.coordinates.length > 1 ? 
                this.coordinates[1] : 0.0)
                .append(",");

            // set centroid coordinate z
            sb.append("\"centroid-coordinate-z\": ").append(this.coordinates.length > 2 ? 
                this.coordinates[2] : 0.0)
                .append(",");

            // set radius
            sb.append("\"radius\": ").append(this.radius);

        } else if (type.equalsIgnoreCase("area-gnss")) {

            // set centroid latitude
            sb.append("\"centroid-latitude\": ").append(this.coordinates.length > 0 ? 
                this.coordinates[0] : 0.0)
                .append(",");

            // set centroid longitude
            sb.append("\"centroid-longitude\": ").append(this.coordinates.length > 1 ? 
                this.coordinates[1] : 0.0)
                .append(",");

            // set radius
            sb.append("\"radius\": ").append(this.radius);

        } else {
            // nothing to specify
        }

        sb.append("}");
        return sb.toString();
    }

    /**
     * Method to convert the symbol grounding into a string (JSON format) to be sent to the client.
     */
    @Override
    public String toString() {
        return this.toJsonString();
    }

}
