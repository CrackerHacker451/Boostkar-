package com.boostkar.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class LearningProfileTest {
    @Test public void learnsWeightedHistory(){assertEquals(80.0,LearningProfile.ema(0,80,0),0.001);assertEquals(85.0,LearningProfile.ema(80,100,2),0.001);}
    @Test public void adjustsDifficulty(){assertEquals(1200,LearningProfile.nextWindow(1300,10,0,0,300));assertEquals(1450,LearningProfile.nextWindow(1300,4,6,0,900));}
    @Test public void limitsAndInsufficientData(){assertEquals(450,LearningProfile.nextWindow(450,10,0,0,100));assertEquals(2200,LearningProfile.nextWindow(2200,0,10,0,Double.NaN));assertEquals(1300,LearningProfile.nextWindow(1300,1,0,0,100));}
}