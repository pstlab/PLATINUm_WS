package it.cnr.istc.platinum.ws.app.service.planning;

/**
 * 
 */
public enum PlanningModelLibrary {

    SATELLITE("SATELLITE", "Simple scenario taken from the paper (Cialdea et al. ActaInformatica 2016) with the coordination of the science operations of a satellite", "satellite.ddl", "satellite.pdl"),

    NAO_CAMPUS("NAO CAMPUS", "Scenario entailing a social robot (NAO) to interact with patients during rehabilitation sesssions for profiling and personalized stimulation", "nao_campus.ddl", "nao_campus.pdl"),

    HOSPITAL("HOSPITAL", "Scenario entailing a social robot to autonomously carry out socially assistive tasks in a hospital.", "hospital.ddl", "hospital.pdl"),
    
    RESCUE("RESCUE", "First very simple scenario of a mobile robot supperting rescue missions.", "rescue.ddl", "rescue.pdl"),

    TRIFFID_INTEGRATION("TRIFFID_INTEGRATION", "Planing model used for the module integraiton of the TRIFFID project.", "triffid_integration.ddl", "triffid_integration.pdl");

    private String label;
    private String description;
    private String ddl;
    private String pdl;

    /**
     * 
     * @param label
     * @param description
     * @param ddl
     * @param pdl
     */
    private PlanningModelLibrary(String label, String description, String ddl, String pdl) {
        this.label = label;
        this.ddl = ddl;
        this.pdl = pdl;
        this.description = description;
    }

    /**
     * 
     * @return
     */
    public String getDescription() {
        return description;
    }

    /**
     * 
     * @return
     */
    public String getDdl() {
        return ddl;
    }

    /**
     * 
     * @return
     */
    public String getPdl() {
        return pdl;
    }

    /**
     * 
     * @return
     */
    public String getLabel() {
        return label;
    }

    /**
     * 
     * @param label
     * @return
     */
    public static PlanningModelLibrary find(String label) {

        PlanningModelLibrary scenario = null;
        for (PlanningModelLibrary s : PlanningModelLibrary.values()) {
            if (s.getLabel().equalsIgnoreCase(label.trim())) {
                scenario = s;
                break;
            }
        }

        return scenario;
    }
}
