Supermarket Distribution and Stock Optimisation System
Project assessment 2 for data structure and algorithms.
A Java application that manages stock across distribution centres and
retail stores, registers replenishment requests and allocates available
stock to stores based on request priority.

Development environment:
IDE: IntelliJ IDEA
Language: Java SE 21+
JDK: Oracle OpenJDK 26.0.1
Version control: Git and GitHub

Other tools:
Draw.io 
Microsoft word 
Microsoft Excel

Libraries used:
Java SE standard library only (HashMap, PriorityQueue, ArrayList)
JUnit 

Requirements:
Java 21 or higher

How to run:
StockApp: the Swing window. Use File and Load demo data to start.
Main: a short console walk through of the basic features.
AllocationDemo: compares the four strategies on a small shortage.
Simulator: 30 day simulation, supply sweep, seed study, scaling table.
Benchmark: timings for sorting, searching, replenishment and demand analysis.
StrategyBenchmark: timings and fairness for the four strategies.

How to run the tests:
Right-click the `test` folder and choose Run, or run any test class on
its own.

Using the window
Products: search by category, supplier or name, add or remove products.
Network and stock: stores and centres with their stock and minimum levels.
Requests: raise requests for low stock, process the next or all requests,
cancel, change priority, raise requests near their deadline or for spikes.
Demand: sales analysis, top products, consistently high stores, spikes.
Compare strategies: split the stock of one product between its pending
requests using each of the four strategies. Nothing is changed.
Simulation: runs the 30 day simulation for all four strategies.
Charts: stock per store, and a chart of one fairness measure per strategy.
Use Assumed centre stock to create a shortage.
File menu: load demo data, save data, load data.
Saved data goes to a data folder as four CSV files (products, locations,
stock, minimum levels). Requests are not saved, they are rebuilt from stock
levels after loading.

Project structure:
StockLocation - abstract parent class holding stock for a location
Store - retail store with minimum stock levels
DistributionCentre - warehouse that supplies stores
Product - product details (code, name, category, supplier)
ReplenishmentRequest - a store's request for more stock
IndexedRequestQueue - heap with a position map (O(log n) add, poll, cancel, update)
RequestManager - priority ordering of pending requests
AllocationResult - outcome of allocating stock to a request
AllocationStrategy - interface for allocation methods
GreedyPriorityStrategy, ProportionalStrategy, WeightedScoreStrategy,
ReservedStockStrategy - the four allocation strategies
AllocationUtil - helpers shared by the strategies
StrategyEvaluator - urgent fill, fully met, lowest fill, Jain index
InventoryManager - holds all data; searches, allocation, rankings,
deliveries, re-prioritisation, shortage detection
SortUtil - own merge sort and insertion sort
SaleRecord, DemandAnalyser - sales and demand analysis
ShortageWarning - a store predicted to run out soon
Simulator - retail network simulation
StockApp - Swing interface
Benchmark, StrategyBenchmark, AllocationDemo, Main - experiments and demos

DOCUMENTATION

docs/class-diagram.png, class-diagram.png,
docs/benchmark-results.txt, strategy-benchmark-results.txt,
allocation-comparison.txt, simulation-results.txt
docs/benchmark-charts.xlsx and the chart png files

LIMITATIONS

- Requests are not saved to file.
- The simulation uses synthetic data, not real sales.
- Timings depend on the machine they were run on (AMD Ryzen 7 6800H,
  15.2 GB RAM, Windows).


By: Saksham Gurung (2506241)