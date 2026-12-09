import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SimulatorTest {

    private Simulator.Config small() {
        Simulator.Config cfg = new Simulator.Config();
        cfg.stores = 10;
        cfg.products = 10;
        cfg.days = 40;
        return cfg;
    }

    @Test
    void sameSeedGivesTheSameOutcome() {
        Simulator.Result a = Simulator.run(small());
        Simulator.Result b = Simulator.run(small());
        assertEquals(a.unitsSold, b.unitsSold);
        assertEquals(a.stockoutDays, b.stockoutDays);
        assertEquals(a.requestsRaised, b.requestsRaised);
    }

    @Test
    void totalDemandDoesNotDependOnTheStrategyOrEarlyWarning() {
        Simulator.Config greedy = small();
        greedy.strategy = new GreedyPriorityStrategy();
        Simulator.Config proportional = small();
        proportional.strategy = new ProportionalStrategy();
        Simulator.Config noWarning = small();
        noWarning.earlyWarning = false;

        Simulator.Result a = Simulator.run(greedy);
        Simulator.Result b = Simulator.run(proportional);
        Simulator.Result c = Simulator.run(noWarning);

        assertEquals(a.unitsSold + a.unitsLost, b.unitsSold + b.unitsLost);
        assertEquals(a.unitsSold + a.unitsLost, c.unitsSold + c.unitsLost);
    }

    @Test
    void plentifulSupplyServesCustomersBetterThanScarceSupply() {
        Simulator.Config scarce = small();
        scarce.supplyFactor = 0.5;
        Simulator.Config plentiful = small();
        plentiful.supplyFactor = 2.0;
        assertTrue(Simulator.run(plentiful).fillRate() > Simulator.run(scarce).fillRate());
    }

    @Test
    void ratesStayBetweenZeroAndOne() {
        Simulator.Result r = Simulator.run(small());
        assertTrue(r.fillRate() > 0 && r.fillRate() <= 1.0);
        assertTrue(r.fulfilledShare() >= 0 && r.fulfilledShare() <= 1.0);
        assertTrue(r.requestsFulfilled <= r.requestsRaised);
        assertTrue(r.salesRecords > 0);
    }
}