package com.boostkar.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class SmartAdvisorTest {
    @Test public void firstSampleInitializesBaseline(){assertEquals(35.0,SmartAdvisor.updatedMean(0,35,0),0.001);}
    @Test public void baselineAdaptsGradually(){assertEquals(35.6,SmartAdvisor.updatedMean(35,39,5),0.001);}
    @Test public void anomalyRequiresHistoryAndDifference(){
        assertFalse(SmartAdvisor.unusualHeat(42,35,4));
        assertFalse(SmartAdvisor.unusualHeat(38,35,10));
        assertTrue(SmartAdvisor.unusualHeat(40,35,5));
        assertFalse(SmartAdvisor.unusualHeat(Double.NaN,35,8));
    }
}
