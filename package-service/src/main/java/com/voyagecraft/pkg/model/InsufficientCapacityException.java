package com.voyagecraft.pkg.model;

public class InsufficientCapacityException extends RuntimeException {

    public InsufficientCapacityException(Long packageId, int requested, int available) {
        super("Package " + packageId + " has only " + available + " seat(s) left, requested " + requested);
    }
}
