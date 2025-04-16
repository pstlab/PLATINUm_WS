package it.cnr.istc.platinum.ws.app.service.planning;

/**
 * 
 */
public enum PredefinedPlanningScenarios {

    SATELLITE("satellite", "satellite.ddl", "satellite.pdl"),

    HOSPITAL("hospital", "hospital.ddl", "hospital.pdl");

    private String label;
    private String ddl;
    private String pdl;

    private PredefinedPlanningScenarios(String label, String ddl, String pdl) {
        this.label = label;
        this.ddl = ddl;
        this.pdl = pdl;
    }

    /**
     * s
     * @param domainFolder
     * @return
     */
    public String getDDLPath(String domainFolder) {
        return domainFolder + "/" + this.ddl;
    }    

    /**
     * 
     * @param problemFolder
     * @return
     */
    public String getPDLPath(String problemFolder) {
        return problemFolder + "/" + this.pdl;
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
    public static PredefinedPlanningScenarios find(String label) {

        PredefinedPlanningScenarios scenario = null;
        for (PredefinedPlanningScenarios s : PredefinedPlanningScenarios.values()) {
            if (s.getLabel().equalsIgnoreCase(label.trim())) {

                scenario = s;
                break;
            }
        }

        return scenario;
    }
}
