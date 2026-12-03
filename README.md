Supermarket Distribution and Stock Optimisation System
Project assessment 2 for data structure and algorithms.
A Java application that manages stock across distribution centres and
retail stores, registers replenishment requests and allocates available
stock to stores based on request priority.

Development environment:
IDE: IntelliJ IDEA
Language: Java SE 21+ 
Version control: Git and GitHub

Other tools:
Draw.io 
Microsoft word 

Libraries used:
Java SE standard library only (HashMap, PriorityQueue, ArrayList)
JUnit 

Requirements:
Java 21 or higher

How to run:
Open the project in IntelliJ IDEA, make sure `src` is marked as the sources root, then run `Main.java`.

Project structure:
StockLocation - abstract parent class holding stock for a location
Store - retail store with minimum stock levels
DistributionCentre - warehouse that supplies stores
Product - product details 
ReplenishmentRequest - a store's request for more stock
RequestManager - priority queue of pending requests
AllocationResult - outcome of allocating stock to a request
InventoryManager - holds all data, runs searches and allocation
Main - demo of the system

Data structures and algorithms:
1. HashMap for products, stores, centres and stock levels
2. PriorityQueue for replenishment requests
3. Greedy allocation: highest priority first, from the centre with most stock

Current status:
Basic requirements implemented (stock representation, replenishment
requests, searches, simple allocation, inventory updates).

......

By: Saksham Gurung (2506241)