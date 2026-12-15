package com.airport.entity;

public record Gate(int id) {

    @Override
    public String toString() {
        return "Gate#" + id;
    }
}
