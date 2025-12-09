package com.hadesdc.hadesGens.gens;

import org.bukkit.Material;

public class Gen {

    private String name;
    private Material material;
    private double productionRate;
    private double cost;

    public Gen(String name, Material material, double productionRate, double cost) {
        this.name = name;
        this.material = material;
        this.productionRate = productionRate;
        this.cost = cost;
    }

    public String getName() {
        return name;
    }

    public Material getMaterial() {
        return material;
    }

    public double getProductionRate() {
        return productionRate;
    }

    public double getCost() {
        return cost;
    }
}