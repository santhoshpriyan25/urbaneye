package com.civicpulse.entity;

/** How many people are affected by the issue. Weight feeds the priority rules. */
public enum ImpactLevel {
    INDIVIDUAL(1), STREET(2), NEIGHBOURHOOD(3), CITY_WIDE(4);

    private final int weight;
    ImpactLevel(int weight) { this.weight = weight; }
    public int getWeight() { return weight; }
}
