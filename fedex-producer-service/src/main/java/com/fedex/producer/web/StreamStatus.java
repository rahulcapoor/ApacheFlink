package com.fedex.producer.web;

/** Current state of the continuous stream. */
public record StreamStatus(boolean running, int ratePerSecond) {}
