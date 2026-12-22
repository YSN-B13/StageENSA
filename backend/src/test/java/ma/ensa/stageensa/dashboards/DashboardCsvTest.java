package ma.ensa.stageensa.dashboards;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DashboardCsvTest {
    @Test
    void quotesSeparatorsAndPreventsSpreadsheetFormulaEvaluation() {
        assertEquals("\"Khouribga; Maroc\"", DashboardService.cell("Khouribga; Maroc"));
        assertEquals("\"'	=SOMME(A1)\"", DashboardService.cell("\t=SOMME(A1)"));
        assertEquals("\"Offre \"\"PFE\"\"\"", DashboardService.cell("Offre \"PFE\""));
    }
}
